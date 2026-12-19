/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.data.db

import android.util.Log
import androidx.room.withTransaction
import com.example.data.model.RoutineDay
import com.example.data.model.RoutineExerciseItem
import com.example.data.model.RoutineParser
import com.example.data.model.SavedRoutine
import com.example.data.model.ScheduleDaySlot
import com.example.data.model.SchedulePlan
import com.example.data.model.Weekday
import java.util.Locale

/**
 * Converts every old multi-day SavedRoutine into one Schedule plus one standalone Routine per
 * distinct workout day.
 *
 * The conversion is transactional per legacy routine. The old row is retained with
 * `modelVersion = 1` so historical workout links still resolve, but it is hidden from the new
 * Routines page. Running the migration again is safe: only `modelVersion = 0` rows are considered.
 */
object RoutineModelMigration {

    const val LEGACY_HIDDEN = 1
    const val SINGLE_WORKOUT = 2

    private const val TAG = "RoutineModelMigration"

    suspend fun migrate(database: AppDatabase) {
        val routineDao = database.savedRoutineDao()
        val scheduleDao = database.schedulePlanDao()
        val legacy = routineDao.getRoutinesNeedingModelMigration()
        for (routine in legacy) {
            // Parse before opening the transaction: an unreadable routine is skipped with its
            // modelVersion still 0, so a later fix can retry it instead of hiding it behind an
            // empty Schedule.
            val days = try {
                RoutineParser.parseWeek(
                    rawText = routine.exercisesJson,
                    allExercises = emptyList(),
                    weekStartsOnMonday = RoutineScheduleMigration.MIGRATION_WEEK_STARTS_ON_MONDAY
                )
            } catch (throwable: Throwable) {
                Log.e(TAG, "Could not parse legacy routine ${routine.id}; left for a later retry", throwable)
                continue
            }
            val trainingDays = days.filter { it.exercises.isNotEmpty() }
            if (trainingDays.isEmpty() && routine.exercisesJson.isNotBlank()) {
                Log.w(TAG, "Legacy routine ${routine.id} parsed to no exercises; left for a later retry")
                continue
            }
            runCatching {
            database.withTransaction {
                val current = routineDao.getRoutineById(routine.id) ?: return@withTransaction
                if (current.modelVersion != 0 || current.exercisesJson != routine.exercisesJson) {
                    return@withTransaction
                }

                val uniqueRoutines = linkedMapOf<String, Pair<Long, RoutineDay>>()
                val weekdayRoutineIds = mutableMapOf<Int, Long>()
                var createdIndex = 0

                for (day in trainingDays.sortedBy { it.weekday }) {
                    val key = normalizedDayKey(day)
                    val existing = uniqueRoutines[key]
                    val routineId = if (existing != null) {
                        existing.first
                    } else {
                        val name = day.dayTitle.trim().ifBlank {
                            if (trainingDays.size == 1) {
                                routine.name
                            } else {
                                "${routine.name} - ${Weekday.name(day.weekday)}"
                            }
                        }
                        val items = day.exercises.map { item ->
                            item.copy(weekday = 0, dayTitle = "")
                        }
                        val dayNote = day.note.trim().ifBlank {
                            items.firstOrNull { it.dayNote.isNotBlank() }?.dayNote?.trim().orEmpty()
                        }
                        val description = buildString {
                            append(routine.description.trim())
                            if (dayNote.isNotBlank() && !routine.description.contains(dayNote)) {
                                if (isNotEmpty()) append("\n\n")
                                append(dayNote)
                            }
                        }
                        val id = routineDao.insertRoutine(
                            SavedRoutine(
                                name = name.take(120),
                                description = description,
                                daysPerWeek = 1,
                                goal = routine.goal,
                                exercisesJson = RoutineParser.serializeExercises(items),
                                createdAt = routine.createdAt + createdIndex,
                                scheduleVersion = 1,
                                modelVersion = SINGLE_WORKOUT
                            )
                        )
                        createdIndex++
                        uniqueRoutines[key] = id to day
                        id
                    }
                    weekdayRoutineIds[day.weekday] = routineId
                }

                val scheduleId = scheduleDao.insertSchedule(
                    SchedulePlan(
                        name = routine.name,
                        description = routine.description,
                        goal = routine.goal,
                        createdAt = routine.createdAt,
                        legacyRoutineId = routine.id
                    )
                )
                scheduleDao.insertDays(
                    (1..Weekday.COUNT).map { weekday ->
                        ScheduleDaySlot(
                            scheduleId = scheduleId,
                            weekday = weekday,
                            routineId = weekdayRoutineIds[weekday]
                        )
                    }
                )

                routineDao.updateRoutineModelVersion(routine.id, LEGACY_HIDDEN)
            }
            }.onFailure { throwable ->
                Log.e(TAG, "Failed to migrate legacy routine ${routine.id}", throwable)
            }
        }
    }

    /** Meaningful workout configuration, independent of titles, ids and JSON formatting. */
    internal fun normalizedDayKey(day: RoutineDay): String = day.exercises.joinToString("|") { item ->
        normalizedItemKey(item)
    }

    internal fun normalizedItemsKey(items: List<RoutineExerciseItem>): String =
        items.joinToString("|") { normalizedItemKey(it) }

    /** Length-prefixed so free text containing ':' or '|' can never collide with a neighbour. */
    private fun StringBuilder.appendKeyText(value: String) {
        append(value.length)
        append(':')
        append(value)
        append(':')
    }

    private fun normalizedItemKey(item: RoutineExerciseItem): String = buildString {
        append(item.exerciseId)
        append(':')
        appendKeyText(item.exerciseName.trim().lowercase(Locale.ROOT))
        append(item.exerciseType)
        append(':')
        appendKeyText(item.category.trim().lowercase(Locale.ROOT))
        appendKeyText(item.equipment.trim().lowercase(Locale.ROOT))
        append(item.targetSets)
        append(':')
        append(item.targetReps)
        append(':')
        append(item.targetWeight)
        append(':')
        append(item.targetAddedWeightKg)
        append(':')
        append(item.targetHoldSeconds)
        append(':')
        append(item.targetDistanceKm)
        append(':')
        append(item.restSeconds)
        append(':')
        appendKeyText(item.prescription.trim().lowercase(Locale.ROOT))
        appendKeyText(item.dayNote.trim())
        appendKeyText(item.supersetGroupId?.trim().orEmpty())
        append(item.targetEffortRpe?.toString() ?: "null")
        append(':')
        append(item.dropSets.sortedWith(compareBy({ it.mainSetIndex }, { it.dropIndex })).joinToString(",") {
            "${it.mainSetIndex}:${it.dropIndex}:${it.targetReps}:${it.targetHoldSeconds}:" +
                "${it.targetWeight}:${it.targetAddedWeightKg}:${it.targetDistanceKm}:${it.restSeconds}"
        })
        append(':')
        append(item.mainSetDefaults.sortedBy { it.mainSetIndex }.joinToString(",") {
            "${it.mainSetIndex}:${it.targetReps}:${it.targetHoldSeconds}:" +
                "${it.targetWeight}:${it.targetAddedWeightKg}:${it.targetDistanceKm}:${it.restSeconds}"
        })
    }
}
