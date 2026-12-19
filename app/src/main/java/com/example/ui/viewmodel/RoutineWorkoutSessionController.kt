/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.viewmodel

import com.example.data.model.ActiveRoutineWorkoutState
import com.example.data.model.DropSetRules
import com.example.data.model.EffortScale
import com.example.data.model.Exercise
import com.example.data.model.ExerciseField
import com.example.data.model.ExerciseType
import com.example.data.model.LocalDateKey
import com.example.data.model.LoggedSet
import com.example.data.model.RemovedActiveExercise
import com.example.data.model.RoutineExerciseItem
import com.example.data.model.SupersetRules
import com.example.data.model.RoutineParser
import com.example.data.model.sanitizedFor
import com.example.data.model.SavedRoutine
import com.example.data.model.WorkoutSession
import com.example.data.model.WorkoutStreak
import com.example.data.repository.FitnessRepository
import android.util.Log
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Owns the dedicated routine workout session: prescription resolution, initial sets, drop-set
 * children, exercise add/remove/reorder and finish/cancel persistence.
 *
 * Reordering a routine workout is the one exercise operation that also edits the saved routine.
 * Adding or removing an exercise is session-only. The distinction is enforced here, not in the UI.
 */
class RoutineWorkoutSessionController(
    private val repository: FitnessRepository,
    private val scope: CoroutineScope,
    private val allExercises: () -> List<Exercise>,
    private val weekStartsOnMonday: () -> Boolean,
    private val currentBodyWeightKg: () -> Double,
    private val resolveBodyWeightKg: suspend () -> Double,
    private val defaultRestForExercise: (Long) -> Int,
    private val stopRestTimer: () -> Unit,
    private val clearQuickWorkout: () -> Unit,
    private val clearWorkoutDraft: () -> Unit,
    // Defaults to no-op so existing callers/tests compile; MainViewModel wires the real
    // benchmark refresh (04-001).
    private val refreshBenchmarks: () -> Unit = {},
    private val refreshWidgets: () -> Unit,
    private val onSessionSaved: (Long) -> Unit
) {
    private val _activeRoutineWorkout = MutableStateFlow<ActiveRoutineWorkoutState?>(null)
    val activeRoutineWorkout: StateFlow<ActiveRoutineWorkoutState?> =
        _activeRoutineWorkout.asStateFlow()

    // 04-010: name of a duplicate prescription dropped from this session (template copy
    // is preserved by persistRoutineOrder); the UI surfaces it instead of only logging.
    private val _droppedDuplicateExercise = MutableStateFlow<String?>(null)
    val droppedDuplicateExercise: StateFlow<String?> = _droppedDuplicateExercise.asStateFlow()

    fun consumeDroppedDuplicateExercise() {
        _droppedDuplicateExercise.value = null
    }

    private val routinePersistMutex = Mutex()

    // 04-003: finish in-flight guard + generation token (mirrors the quick controller).
    private val finishingSave = AtomicBoolean(false)
    private val sessionGeneration = AtomicLong(0L)

    fun start(
        routine: SavedRoutine,
        targetWeekday: Int? = null,
        scheduleId: Long = 0L,
        scheduleGoal: String = "",
        plannedDate: Long = 0L
    ) {
        sessionGeneration.incrementAndGet()
        _droppedDuplicateExercise.value = null
        clearQuickWorkout()

        val allEx = allExercises()
        val parsedItems = RoutineParser.parseSingleWorkout(routine.exercisesJson, allEx)
        val weekday = targetWeekday?.takeIf { it in 1..7 } ?: 0
        val dayTitle = routine.name
        val dayNote = ""

        val exMap = allEx.associateBy { it.id }
        val exByName = allEx.associateBy { it.name.trim().lowercase() }
        val resolvedExercises = mutableListOf<Exercise>()
        val resolvedItems = mutableListOf<RoutineExerciseItem>()
        for (item in parsedItems) {
            if (RoutineParser.isCoachNoteLine(item.exerciseName)) continue
            val byId = exMap[item.exerciseId]
            val byName = exByName[item.exerciseName.trim().lowercase()]
            val found = byId ?: byName ?: RoutineParser.findMatchingExercise(item.exerciseName, exByName.values)
            val exercise = when {
                found != null && resolvedExercises.none { it.id == found.id } -> found
                found != null -> {
                    // 04-010: a repeated prescription stays out of the session (sets are keyed
                    // by exercise id), but persist below preserves it in the template.
                    Log.w(
                        "RoutineWorkoutSessionController",
                        "Duplicate prescription for '${found.name}' kept once in session; template copy preserved"
                    )
                    _droppedDuplicateExercise.value = found.name
                    null
                }
                found == null && item.exerciseName.isNotBlank() -> Exercise(
                    id = if (item.exerciseId > 0) item.exerciseId else ((System.currentTimeMillis() % 1000000) + resolvedExercises.size),
                    name = item.exerciseName,
                    category = item.category.ifBlank { "Calisthenics" },
                    exerciseType = item.exerciseType,
                    equipment = item.equipment.ifBlank { "Bodyweight" },
                    description = "Prescribed routine exercise"
                )
                else -> null
            } ?: continue
            resolvedExercises.add(exercise)
            resolvedItems.add(item)
        }

        // A routine saved before the exercise's fields changed can still carry targets the
        // exercise no longer displays. Clear them for this session and rebuild the prescription;
        // the saved routine itself is not rewritten.
        val sanitizedItems = resolvedItems.mapIndexed { index, item ->
            item.sanitizedFor(resolvedExercises[index].exerciseFields)
        }
        resolvedItems.clear()
        resolvedItems.addAll(sanitizedItems)

        if (resolvedExercises.isEmpty() && routine.exercisesJson.isNotBlank()) {
            for (line in routine.exercisesJson.lines()) {
                val clean = line.substringBefore("(").replace("*", "").removePrefix("-").trim().lowercase()
                val matched = exByName[clean]
                if (matched != null && resolvedExercises.none { it.id == matched.id }) {
                    resolvedExercises.add(matched)
                    resolvedItems.add(defaultRoutineItem(matched, weekday, dayTitle))
                }
            }
        }

        val initialSets = mutableListOf<LoggedSet>()
        val now = System.currentTimeMillis()
        resolvedExercises.forEachIndexed { exIndex, ex ->
            val item = resolvedItems.getOrNull(exIndex)
            val numSets = item?.targetSets?.coerceIn(1, 10) ?: 3
            val fields = ex.exerciseFields
            val dropsForExercise = item?.dropSets.orEmpty()
            for (setNum in 1..numSets) {
                val main = item?.defaultForMainSet(setNum)
                val mainUid = LoggedSet.newUid()
                val mainWeight = if (ExerciseField.WEIGHT in fields) main?.targetWeight ?: 0.0 else 0.0
                val mainAdded = if (ExerciseField.ADDED_WEIGHT in fields) {
                    main?.targetAddedWeightKg ?: 0.0
                } else 0.0
                val mainHold = if (
                    ExerciseField.HOLD_SECONDS in fields || ExerciseField.TIME_SECONDS in fields
                ) {
                    main?.targetHoldSeconds ?: 0
                } else 0
                initialSets.add(
                    LoggedSet(
                        sessionId = 0L,
                        exerciseId = ex.id,
                        exerciseName = ex.name,
                        exerciseType = ex.exerciseType,
                        setNumber = setNum,
                        weight = mainWeight,
                        addedWeight = mainAdded,
                        reps = if (ExerciseField.REPS in fields) main?.targetReps ?: 0 else 0,
                        holdDurationSeconds = mainHold,
                        distanceKm = if (ExerciseField.DISTANCE_KM in fields) {
                            main?.targetDistanceKm ?: 0.0
                        } else 0.0,
                        isCompleted = false,
                        timestamp = now,
                        bodyWeightKg = currentBodyWeightKg(),
                        restSecondsOverride = main?.restSeconds?.takeIf { it > 0 }
                            ?: defaultRestForExercise(ex.id).takeIf { it > 0 },
                        setUid = mainUid,
                        supersetGroupId = item?.supersetGroupId,
                        effortRpe = EffortScale.normalize(item?.targetEffortRpe)
                    )
                )
                dropsForExercise
                    .filter { it.mainSetIndex == setNum }
                    .sortedBy { it.dropIndex }
                    .forEach { drop ->
                        initialSets.add(
                            LoggedSet(
                                sessionId = 0L,
                                exerciseId = ex.id,
                                exerciseName = ex.name,
                                exerciseType = ex.exerciseType,
                                setNumber = setNum,
                                weight = if (ExerciseField.WEIGHT in fields) {
                                    drop.targetWeight.takeIf { it > 0.0 } ?: mainWeight
                                } else 0.0,
                                addedWeight = if (ExerciseField.ADDED_WEIGHT in fields) {
                                    drop.targetAddedWeightKg.takeIf { it > 0.0 } ?: mainAdded
                                } else 0.0,
                                reps = if (ExerciseField.REPS in fields) {
                                    drop.targetReps.takeIf { it > 0 } ?: (main?.targetReps ?: 0)
                                } else 0,
                                holdDurationSeconds = if (
                                    ExerciseField.HOLD_SECONDS in fields ||
                                    ExerciseField.TIME_SECONDS in fields
                                ) {
                                    drop.targetHoldSeconds.takeIf { it > 0 } ?: mainHold
                                } else 0,
                                distanceKm = if (ExerciseField.DISTANCE_KM in fields) {
                                    drop.targetDistanceKm.takeIf { it > 0.0 }
                                        ?: (main?.targetDistanceKm ?: 0.0)
                                } else 0.0,
                                isCompleted = false,
                                timestamp = now,
                                bodyWeightKg = currentBodyWeightKg(),
                                setUid = LoggedSet.newUid(),
                                parentSetUid = mainUid,
                                dropIndex = drop.dropIndex.coerceAtLeast(1),
                                restSecondsOverride = drop.restSeconds.takeIf { it > 0 },
                                supersetGroupId = item?.supersetGroupId,
                                effortRpe = EffortScale.normalize(item?.targetEffortRpe)
                            )
                        )
                    }
            }
        }

        val resolvedPlannedDate = if (plannedDate > 0L) {
            plannedDate
        } else if (scheduleId > 0L && weekday in 1..7) {
            WorkoutStreak.dateForWeekdayInWeek(
                weekday = weekday,
                reference = now,
                weekStartsOnMonday = weekStartsOnMonday()
            )
        } else {
            0L
        }
        _activeRoutineWorkout.value = ActiveRoutineWorkoutState(
            routineId = routine.id,
            routineName = routine.name,
            routineGoal = scheduleGoal.ifBlank { routine.goal },
            startTime = now,
            exercises = resolvedExercises,
            routineItems = resolvedItems,
            sets = initialSets,
            weekday = weekday,
            dayTitle = dayTitle,
            dayNote = dayNote,
            plannedDate = resolvedPlannedDate,
            scheduleId = scheduleId,
            scheduleGoal = scheduleGoal
        ).let { state ->
            state.copy(
                plannedDateKey = if (state.plannedDate > 0L) {
                    LocalDateKey.keyOf(state.plannedDate)
                } else {
                    0L
                }
            )
        }
    }

    fun addSet(exercise: Exercise) {
        val current = _activeRoutineWorkout.value ?: return
        val normalized = DropSetRules.normalize(current.sets)
        val existingForEx = normalized.filter { it.exerciseId == exercise.id && !it.isDropSet }
        val nextSetNum = (existingForEx.maxOfOrNull { it.setNumber } ?: 0) + 1
        val lastSet = existingForEx.maxByOrNull { it.setNumber }
        // The routine's own rest wins over the exercise default, and a rest the athlete changed
        // on the previous set is inherited first.
        val routineRest = current.routineItems
            .firstOrNull { it.exerciseId == exercise.id }
            ?.restSeconds
            ?.takeIf { it > 0 }
        val newSet = LoggedSet(
            sessionId = 0L,
            exerciseId = exercise.id,
            exerciseName = exercise.name,
            exerciseType = exercise.exerciseType,
            setNumber = nextSetNum,
            weight = lastSet?.weight ?: 0.0,
            addedWeight = lastSet?.addedWeight ?: 0.0,
            reps = lastSet?.reps ?: 8,
            holdDurationSeconds = lastSet?.holdDurationSeconds ?: 0,
            isCompleted = false,
            timestamp = System.currentTimeMillis(),
            bodyWeightKg = currentBodyWeightKg(),
            restSecondsOverride = lastSet?.restSecondsOverride
                ?: routineRest
                ?: defaultRestForExercise(exercise.id).takeIf { it > 0 },
            setUid = LoggedSet.newUid(),
            supersetGroupId = lastSet?.supersetGroupId,
            effortRpe = lastSet?.effortRpe
        )
        _activeRoutineWorkout.value = current.copy(
            sets = DropSetRules.renumberExerciseSets(normalized + newSet, exercise.id)
        )
    }

    /** Adds one direct child under an existing main set. Never nests another level. */
    fun addDropSet(parent: LoggedSet) {
        val current = _activeRoutineWorkout.value ?: return
        val normalized = DropSetRules.normalize(current.sets)
        val parentSet = normalized.firstOrNull {
            it.setUid == parent.setUid && !it.isDropSet
        } ?: return
        val siblings = DropSetRules.childrenOf(normalized, parentSet.setUid)
        val source = siblings.lastOrNull() ?: parentSet
        val newChild = LoggedSet(
            sessionId = 0L,
            exerciseId = parentSet.exerciseId,
            exerciseName = parentSet.exerciseName,
            exerciseType = parentSet.exerciseType,
            setNumber = parentSet.setNumber,
            weight = source.weight,
            addedWeight = source.addedWeight,
            reps = source.reps,
            holdDurationSeconds = source.holdDurationSeconds,
            distanceKm = source.distanceKm,
            isCompleted = false,
            timestamp = System.currentTimeMillis(),
            bodyWeightKg = currentBodyWeightKg(),
            isWarmup = parentSet.isWarmup,
            restSecondsOverride = source.restSecondsOverride,
            setUid = LoggedSet.newUid(),
            parentSetUid = parentSet.setUid,
            dropIndex = (siblings.maxOfOrNull { it.dropIndex } ?: 0) + 1,
            supersetGroupId = parentSet.supersetGroupId,
            effortRpe = source.effortRpe
        )
        _activeRoutineWorkout.value = current.copy(sets = normalized + newChild)
    }

    fun updateSet(index: Int, updated: LoggedSet) {
        val current = _activeRoutineWorkout.value ?: return
        if (index !in current.sets.indices) return
        val mutableList = current.sets.toMutableList()
        val existing = mutableList[index]
        mutableList[index] = updated.copy(
            setUid = existing.setUid,
            parentSetUid = existing.parentSetUid,
            dropIndex = existing.dropIndex,
            supersetGroupId = existing.supersetGroupId
        )
        _activeRoutineWorkout.value = current.copy(sets = mutableList)
    }

    /** Updates a set by UID, then by row id, then by the old logical key. */
    fun updateSet(setToUpdate: LoggedSet, updated: LoggedSet) {
        val current = _activeRoutineWorkout.value ?: return
        val index = current.sets.indexOfFirst { existing -> sameSet(existing, setToUpdate) }
        if (index >= 0) updateSet(index, updated)
    }

    fun toggleSetCompletion(setToUpdate: LoggedSet, completed: Boolean): Boolean {
        val current = _activeRoutineWorkout.value ?: return false
        val normalized = DropSetRules.normalize(current.sets)
        val existing = normalized.firstOrNull { sameSet(it, setToUpdate) } ?: return false
        _activeRoutineWorkout.value = current.copy(
            sets = DropSetRules.toggleCompletion(normalized, existing.setUid, completed)
        )
        return true
    }

    fun deleteSet(setToDelete: LoggedSet) {
        val current = _activeRoutineWorkout.value ?: return
        val normalized = DropSetRules.normalize(current.sets)
        val existing = normalized.firstOrNull { sameSet(it, setToDelete) } ?: return
        val remaining = DropSetRules.removeSet(normalized, existing.setUid)
        val nextSets = if (remaining.none { it.exerciseId == existing.exerciseId }) {
            SupersetRules.unlinkSets(remaining, existing.exerciseId)
        } else {
            remaining
        }
        _activeRoutineWorkout.value = current.copy(sets = nextSets)
    }

    /** Undo for set deletion (27-005): puts the removed branch back into the session. */
    fun restoreSets(removedSets: List<LoggedSet>) {
        val current = _activeRoutineWorkout.value ?: return
        if (removedSets.isEmpty()) return
        val removedUids = removedSets.map { it.setUid }.toSet()
        val merged = current.sets.filterNot { it.setUid in removedUids } + removedSets
        _activeRoutineWorkout.value = current.copy(sets = DropSetRules.normalize(merged))
    }

    fun deleteSet(index: Int) {
        val current = _activeRoutineWorkout.value ?: return
        if (index !in current.sets.indices) return
        deleteSet(current.sets[index])
    }

    fun addExercise(exercise: Exercise) {
        val current = _activeRoutineWorkout.value ?: return
        if (current.exercises.any { it.id == exercise.id }) return
        val newIndex = current.exercises.size
        val updatedExercises = current.exercises + exercise
        val updatedItems = current.routineItems.toMutableList().apply {
            // Keep the two lists parallel even for a session-only addition.
            while (size < newIndex) {
                add(defaultRoutineItem(updatedExercises[size], current.weekday ?: 0, current.dayTitle.orEmpty()))
            }
            add(defaultRoutineItem(exercise, current.weekday ?: 0, current.dayTitle.orEmpty()))
        }
        val fields = exercise.exerciseFields
        val newSet = LoggedSet(
            sessionId = 0L,
            exerciseId = exercise.id,
            exerciseName = exercise.name,
            exerciseType = exercise.exerciseType,
            setNumber = 1,
            weight = if (ExerciseField.WEIGHT in fields) 60.0 else 0.0,
            addedWeight = 0.0,
            reps = if (ExerciseField.REPS in fields) 8 else 0,
            holdDurationSeconds = 0,
            isCompleted = false,
            timestamp = System.currentTimeMillis(),
            bodyWeightKg = currentBodyWeightKg(),
            setUid = LoggedSet.newUid()
        )
        _activeRoutineWorkout.value = current.copy(
            exercises = updatedExercises,
            routineItems = updatedItems,
            sets = current.sets + newSet,
            sessionOnlyExerciseIds = current.sessionOnlyExerciseIds + exercise.id
        )
    }

    fun removeExercise(exerciseId: Long): RemovedActiveExercise? {
        val current = _activeRoutineWorkout.value ?: return null
        val index = current.exercises.indexOfFirst { it.id == exerciseId }
        if (index < 0) return null
        val removedSets = current.sets.filter { it.exerciseId == exerciseId }
        val linkedItem = current.routineItems.getOrNull(index)
        val nextItems = if (!linkedItem?.supersetGroupId.isNullOrBlank()) {
            SupersetRules.unlink(current.routineItems, index)
        } else {
            current.routineItems
        }
        val nextSets = if (!linkedItem?.supersetGroupId.isNullOrBlank()) {
            SupersetRules.unlinkSets(current.sets, exerciseId)
        } else {
            current.sets
        }
        val snapshot = RemovedActiveExercise(
            exercise = current.exercises[index],
            routineItem = linkedItem?.copy(supersetGroupId = null),
            sets = nextSets.filter { it.exerciseId == exerciseId },
            index = index,
            wasSessionOnly = exerciseId in current.sessionOnlyExerciseIds
        )
        _activeRoutineWorkout.value = current.copy(
            exercises = current.exercises.filterIndexed { i, _ -> i != index },
            routineItems = nextItems.filterIndexed { i, _ -> i != index },
            sets = nextSets.filterNot { it.exerciseId == exerciseId },
            sessionOnlyExerciseIds = current.sessionOnlyExerciseIds - exerciseId
        )
        // 04-002: removal is session-only and must not persist; persisting here unlinked the
        // saved template's superset pair. persistRoutineOrder preserves linked DB groups for
        // session-removed members if a later reorder/link persists.
        return snapshot
    }

    fun restoreExercise(snapshot: RemovedActiveExercise) {
        val current = _activeRoutineWorkout.value ?: return
        if (current.exercises.any { it.id == snapshot.exercise.id }) return
        val index = snapshot.index.coerceIn(0, current.exercises.size)
        val exercises = current.exercises.toMutableList().apply { add(index, snapshot.exercise) }
        val items = current.routineItems.toMutableList().apply {
            val item = snapshot.routineItem
                ?.copy(supersetGroupId = null)
                ?: defaultRoutineItem(snapshot.exercise, current.weekday ?: 0, current.dayTitle.orEmpty())
            add(index.coerceAtMost(size), item)
        }
        val existingUids = current.sets.mapNotNull { it.setUid.takeIf(String::isNotBlank) }.toHashSet()
        val restoredSets = DropSetRules.normalize(snapshot.sets)
            .filterNot { it.setUid in existingUids }
            .map { it.copy(supersetGroupId = null) }
        _activeRoutineWorkout.value = current.copy(
            exercises = exercises,
            routineItems = items,
            sets = DropSetRules.renumberExerciseSets(current.sets + restoredSets, snapshot.exercise.id),
            sessionOnlyExerciseIds = if (snapshot.wasSessionOnly) {
                current.sessionOnlyExerciseIds + snapshot.exercise.id
            } else {
                current.sessionOnlyExerciseIds
            }
        )
    }

    /**
     * Reorders the live exercise sequence. For a routine workout this also rewrites the routine's
     * order without changing its id, so every Schedule slot that references it sees the new order.
     */
    /** Links this exercise to its adjacent partner. Returns false when the pair is not valid. */
    fun linkSuperset(exerciseId: Long, direction: Int): Boolean {
        val current = _activeRoutineWorkout.value ?: return false
        val index = current.exercises.indexOfFirst { it.id == exerciseId }
        if (index < 0) return false
        val items = current.exercises.mapIndexed { i, ex ->
            current.routineItems.getOrNull(i)
                ?: defaultRoutineItem(ex, current.weekday ?: 0, current.dayTitle.orEmpty())
        }
        if (!SupersetRules.canLink(items, index, direction)) return false
        val partnerIndex = index + direction
        val partnerId = current.exercises[partnerIndex].id
        if (!SupersetRules.canLinkSets(current.sets, exerciseId, partnerId)) return false
        val linkedItems = SupersetRules.link(items, index, direction)
        _activeRoutineWorkout.value = current.copy(
            routineItems = linkedItems,
            sets = SupersetRules.linkSets(current.sets, exerciseId, partnerId)
        )
        persistRoutineOrder()
        return true
    }

    /** Removes the pair containing this exercise from both the live session and the saved routine. */
    fun unlinkSuperset(exerciseId: Long): Boolean {
        val current = _activeRoutineWorkout.value ?: return false
        val index = current.exercises.indexOfFirst { it.id == exerciseId }
        if (index < 0) return false
        val items = current.exercises.mapIndexed { i, ex ->
            current.routineItems.getOrNull(i)
                ?: defaultRoutineItem(ex, current.weekday ?: 0, current.dayTitle.orEmpty())
        }
        if (items.getOrNull(index)?.supersetGroupId.isNullOrBlank()) return false
        _activeRoutineWorkout.value = current.copy(
            routineItems = SupersetRules.unlink(items, index),
            sets = SupersetRules.unlinkSets(current.sets, exerciseId)
        )
        persistRoutineOrder()
        return true
    }

    fun moveExercise(fromIndex: Int, toIndex: Int) {
        val current = _activeRoutineWorkout.value ?: return
        if (fromIndex !in current.exercises.indices) return
        if (toIndex !in current.exercises.indices || fromIndex == toIndex) return
        val exercises = current.exercises.toMutableList()
        val items = current.exercises.mapIndexed { index, ex ->
            current.routineItems.getOrNull(index)
                ?: defaultRoutineItem(ex, current.weekday ?: 0, current.dayTitle.orEmpty())
        }.toMutableList()
        // The live sets are the source of truth for an existing pair. If a stale draft lost the
        // routine item's group id, repair it before moving so a drag can never split the pair.
        val liveGroupId = SupersetRules.groupIdForExercise(current.sets, exercises[fromIndex].id)
        val partner = if (liveGroupId != null) {
            items.indices.firstOrNull { candidate ->
                candidate != fromIndex &&
                    SupersetRules.groupIdForExercise(current.sets, exercises[candidate].id) == liveGroupId
            }
        } else {
            SupersetRules.partnerIndex(items, fromIndex)
        }
        if (liveGroupId != null && partner != null) {
            items[fromIndex] = items[fromIndex].copy(supersetGroupId = liveGroupId)
            items[partner] = items[partner].copy(supersetGroupId = liveGroupId)
        }
        val start = if (partner == null) fromIndex else minOf(fromIndex, partner)
        val size = if (partner == null) 1 else 2
        val end = start + size
        if (toIndex in start until end) return
        // Never land inside another pair; that would silently merge or split groups.
        if (size == 2 &&
            items.getOrNull(toIndex)?.supersetGroupId
                ?.let { it != items[fromIndex].supersetGroupId } == true
        ) {
            return
        }
        fun <T> moveBlock(list: MutableList<T>): MutableList<T> {
            val block = list.subList(start, end).toList()
            repeat(size) { list.removeAt(start) }
            val insertAt = (if (toIndex > start) toIndex - size + 1 else toIndex)
                .coerceIn(0, list.size)
            list.addAll(insertAt, block)
            return list
        }
        _activeRoutineWorkout.value = current.copy(
            exercises = moveBlock(exercises),
            routineItems = moveBlock(items)
        )
        persistRoutineOrder()
    }

    fun stop() {
        sessionGeneration.incrementAndGet()
        stopRestTimer()
        _activeRoutineWorkout.value = null
        clearQuickWorkout()
        clearWorkoutDraft()
    }

    fun finish(notes: String) {
        // 04-003: ignore repeat finishes while a save is in flight (mirrors quick controller).
        if (!finishingSave.compareAndSet(false, true)) return
        val current = _activeRoutineWorkout.value ?: run {
            finishingSave.set(false)
            return
        }
        val generation = sessionGeneration.get()
        stopRestTimer()
        scope.launch(Dispatchers.IO) {
          try {
            val savedAt = System.currentTimeMillis()
            val finalBodyWeightKg = resolveBodyWeightKg()
            // Discarded/superseded during the save window: do not insert the snapshot.
            if (sessionGeneration.get() != generation) {
                Log.w("RoutineWorkoutSessionController", "finish aborted: session superseded during save")
                return@launch
            }
            val repaired = SupersetRules.normalizeSets(repairCompletedChildren(current.sets))
            // 04-009: preserve per-set timestamps; only nudge duplicates to keep list order.
            var lastTimestamp = 0L
            val setsToSave = repaired
                .filter { it.isCompleted }
                .map { set ->
                    val base = set.timestamp.takeIf { it > 0L } ?: savedAt
                    val timestamp = maxOf(base, lastTimestamp + 1L)
                    lastTimestamp = timestamp
                    set.copy(
                        timestamp = timestamp,
                        bodyWeightKg = finalBodyWeightKg.takeIf { it > 0.0 } ?: set.bodyWeightKg
                    )
                }

            var savedSessionId: Long? = null
            if (setsToSave.isNotEmpty()) {
                val sessionTitle = if (!current.dayTitle.isNullOrBlank() &&
                    !current.routineName.contains(current.dayTitle, ignoreCase = true)
                ) {
                    "${current.routineName} (${current.dayTitle})"
                } else {
                    current.routineName
                }
                val session = WorkoutSession(
                    title = sessionTitle,
                    startTime = current.startTime,
                    endTime = current.startTime + elapsedMillis(current, savedAt),
                    notes = notes.trim(),
                    routineId = current.routineId,
                    routineWeekday = current.weekday ?: 0,
                    plannedDate = current.plannedDate,
                    plannedDateKey = current.plannedDateKey.takeIf { it > 0L }
                        ?: LocalDateKey.keyOf(current.plannedDate),
                    scheduleId = current.scheduleId,
                    scheduleGoal = current.scheduleGoal
                )
                val sessionId = repository.insertSessionWithSets(session, setsToSave)
                savedSessionId = sessionId
                // 04-001: routine finishes refresh benchmarks like quick finishes do.
                refreshBenchmarks()
            }

            withContext(Dispatchers.Main) {
                // Only clear if no new/discarded session superseded this save (04-003).
                if (sessionGeneration.get() == generation) {
                    _activeRoutineWorkout.value = null
                    clearQuickWorkout()
                }
            }
            if (sessionGeneration.get() == generation) {
                clearWorkoutDraft()
            }
            refreshWidgets()
            savedSessionId?.let(onSessionSaved)
          } catch (e: CancellationException) {
            throw e
          } catch (e: Exception) {
            // 04-004: keep the live session for retry instead of crashing on a storage failure.
            Log.e("RoutineWorkoutSessionController", "finish failed; session kept for retry", e)
          } finally {
            finishingSave.set(false)
          }
        }
    }

    fun clearLiveState() {
        sessionGeneration.incrementAndGet()
        _activeRoutineWorkout.value = null
    }

    fun restore(state: ActiveRoutineWorkoutState) {
        sessionGeneration.incrementAndGet()
        val exercises = state.exercises
        val items = state.routineItems.toMutableList()
        while (items.size < exercises.size) {
            val ex = exercises[items.size]
            items.add(defaultRoutineItem(ex, state.weekday ?: 0, state.dayTitle.orEmpty()))
        }
        _activeRoutineWorkout.value = state.copy(
            routineItems = SupersetRules.normalize(items),
            sets = SupersetRules.normalizeSets(DropSetRules.normalize(state.sets))
        )
    }

    fun pauseTimer() {
        val current = _activeRoutineWorkout.value ?: return
        if (current.timerPaused) return
        val segmentStart = current.timerSegmentStartMillis.takeIf { it > 0L } ?: current.startTime
        _activeRoutineWorkout.value = current.copy(
            timerAccumulatedMillis = current.timerAccumulatedMillis +
                (System.currentTimeMillis() - segmentStart).coerceAtLeast(0L),
            timerPaused = true
        )
    }

    fun resumeTimer() {
        val current = _activeRoutineWorkout.value ?: return
        if (!current.timerPaused) return
        _activeRoutineWorkout.value = current.copy(
            timerSegmentStartMillis = System.currentTimeMillis(),
            timerPaused = false
        )
    }

    fun toggleTimer() {
        if (_activeRoutineWorkout.value?.timerPaused == true) resumeTimer() else pauseTimer()
    }

    /** Elapsed milliseconds excluding paused spans, for the saved session end time. */
    fun elapsedMillis(state: ActiveRoutineWorkoutState, now: Long = System.currentTimeMillis()): Long {
        if (state.timerPaused) return state.timerAccumulatedMillis
        val segmentStart = state.timerSegmentStartMillis.takeIf { it > 0L } ?: state.startTime
        return state.timerAccumulatedMillis + (now - segmentStart).coerceAtLeast(0L)
    }

    fun rename(title: String) {
        _activeRoutineWorkout.value?.let { routine ->
            _activeRoutineWorkout.value = routine.copy(routineName = title)
        }
    }

    private fun sameSet(a: LoggedSet, b: LoggedSet): Boolean =
        (b.setUid.isNotBlank() && a.setUid == b.setUid) ||
            (b.id != 0L && a.id == b.id) ||
            (a.exerciseId == b.exerciseId &&
                a.setNumber == b.setNumber &&
                a.parentSetUid == b.parentSetUid &&
                a.dropIndex == b.dropIndex)

    private fun defaultRoutineItem(exercise: Exercise, weekday: Int, dayTitle: String): RoutineExerciseItem {
        val fields = exercise.exerciseFields
        val item = RoutineExerciseItem(
            exerciseId = exercise.id,
            exerciseName = exercise.name,
            exerciseType = exercise.exerciseType,
            category = exercise.category,
            equipment = exercise.equipment,
            targetSets = 1,
            targetReps = if (ExerciseField.REPS in fields) 8 else 0,
            targetHoldSeconds = when {
                ExerciseField.HOLD_SECONDS in fields -> 30
                ExerciseField.TIME_SECONDS in fields -> 600
                else -> 0
            },
            targetDistanceKm = if (ExerciseField.DISTANCE_KM in fields) 1.0 else 0.0,
            restSeconds = defaultRestForExercise(exercise.id),
            prescription = "",
            weekday = weekday,
            dayTitle = dayTitle
        )
        return item.copy(prescription = RoutineParser.buildPrescription(item))
    }

    /**
     * Adds the persisted routine order operation to a serialized queue. The live state is read
     * inside the lock, so several fast drags converge on the final order rather than racing.
     */
    private fun persistRoutineOrder() {
        val routineId = _activeRoutineWorkout.value?.routineId ?: return
        if (routineId <= 0L) return
        scope.launch(Dispatchers.IO) {
          try {
            routinePersistMutex.withLock {
                val live = _activeRoutineWorkout.value ?: return@withLock
                if (live.routineId != routineId) return@withLock
                val routine = repository.getSavedRoutineById(routineId) ?: return@withLock
                val dbItems = RoutineParser.parseSingleWorkout(routine.exercisesJson, allExercises())
                val dbById = dbItems.associateBy { it.exerciseId }
                val currentItems = mutableListOf<RoutineExerciseItem>()
                live.exercises.forEachIndexed { index, exercise ->
                    if (exercise.id in live.sessionOnlyExerciseIds) return@forEachIndexed
                    val item = live.routineItems.getOrNull(index)
                        ?: dbById[exercise.id]
                        ?: defaultRoutineItem(exercise, live.weekday ?: 0, live.dayTitle.orEmpty())
                    currentItems.add(item)
                }
                // 04-010: count occurrences, not ids, so a second DB prescription for the same
                // exercise survives a session that only kept one copy. (No id-based dedupe below.)
                val liveCounts = currentItems.groupingBy { it.exerciseId }.eachCount()
                val seenInDb = HashMap<Long, Int>()
                val missing = mutableListOf<Pair<Int, RoutineExerciseItem>>()
                dbItems.forEachIndexed { dbIndex, item ->
                    val occurrence = (seenInDb[item.exerciseId] ?: 0) + 1
                    seenInDb[item.exerciseId] = occurrence
                    if (occurrence > (liveCounts[item.exerciseId] ?: 0)) {
                        missing.add(dbIndex to item)
                    }
                }
                // 04-002: a session-removed superset member is "missing" above; keep its DB group
                // on the live partner so normalization does not unlink the saved pair.
                val missingGroupIds = missing.mapNotNull { (_, item) ->
                    item.supersetGroupId?.takeIf { it.isNotBlank() }
                }.toHashSet()
                val preservedItems = currentItems.map { item ->
                    val dbGroupId = dbById[item.exerciseId]?.supersetGroupId
                    if (item.supersetGroupId.isNullOrBlank() &&
                        !dbGroupId.isNullOrBlank() && dbGroupId in missingGroupIds
                    ) {
                        item.copy(supersetGroupId = dbGroupId)
                    } else {
                        item
                    }
                }
                val merged = preservedItems.toMutableList()
                missing.forEach { (originalIndex, item) ->
                    merged.add(originalIndex.coerceIn(0, merged.size), item)
                }
                repository.updateSavedRoutine(
                    routine.copy(
                        exercisesJson = RoutineParser.serializeExercises(
                            SupersetRules.normalize(merged)
                        )
                    )
                )
            }
          } catch (e: CancellationException) {
            throw e
          } catch (e: Exception) {
            // 04-004: a failed reorder persist leaves the template unchanged; log and continue.
            Log.e("RoutineWorkoutSessionController", "persistRoutineOrder failed", e)
          }
        }
    }

    private fun repairCompletedChildren(sets: List<LoggedSet>): List<LoggedSet> {
        val normalized = DropSetRules.normalize(sets)
        val completedChildParents = normalized
            .filter { it.isDropSet && it.isCompleted }
            .mapNotNull { it.parentSetUid }
            .toHashSet()
        return normalized.map { set ->
            if (!set.isDropSet && set.setUid in completedChildParents) {
                set.copy(isCompleted = true)
            } else {
                set
            }
        }
    }
}
