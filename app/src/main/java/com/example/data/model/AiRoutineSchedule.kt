package com.example.data.model

import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

/**
 * Turns the JSON an AI answer carries into the seven weekday slots of a routine.
 *
 * The AI is asked for a schedule, but the app does not trust it to produce a valid one. The model
 * extracts the training meaning; this class applies the scheduling rules, deterministically:
 *
 *  - A weekday the answer named is kept, whatever else the week looks like. "Monday and Wednesday"
 *    stays Monday and Wednesday.
 *  - A workout with no weekday named is laid out on the free weekdays, in order, starting at the
 *    first day of the athlete's week. Four unnamed workouts on a Monday-first week are Monday to
 *    Thursday.
 *  - Two entries that claim the same weekday are merged into it, so nothing is silently lost.
 *  - Every weekday nothing was assigned to is a rest day. A missing day is never filled with a
 *    repeat of the day before it.
 *
 * The result always has seven days. A day with no exercises in it is a rest day.
 */
object AiRoutineSchedule {

    // Generous caps so a runaway answer cannot amplify into an unbounded object graph.
    private const val MAX_DAYS = 31
    private const val MAX_EXERCISES_PER_DAY = 100
    private const val MAX_EXERCISES = 500
    private const val MAX_DROP_SETS_PER_EXERCISE = 50
    private val supersetIdPattern = Regex("[A-Za-z0-9_-]{1,80}")

    private fun finiteInRange(value: Double, max: Double): Double =
        if (value.isFinite()) value.coerceIn(0.0, max) else 0.0

    /**
     * The outcome of reading an AI answer.
     *
     * @param days the seven weekday slots, empty when the answer was not usable.
     * @param isValid false when the answer asked for something the app cannot turn into a routine.
     * @param errorReason why the answer was rejected, shown to the athlete.
     */
    data class Parsed(
        val routineName: String,
        val routineGoal: String,
        val days: List<RoutineDay>,
        val isValid: Boolean,
        val errorReason: String
    ) {
        /** The exercises of every day, in week order. */
        val items: List<RoutineExerciseItem> get() = days.flatMap { it.exercises }

        /** How many days of the week hold a workout. */
        val trainingDays: Int get() = days.count { !it.isRestDay }
    }

    /**
     * Reads an AI answer.
     *
     * @param rawResponse the text the model returned, which may be wrapped in prose or a code fence.
     * @param resolveExercise maps an exercise name from the answer to a catalog exercise, or null
     *        when the catalog has no such movement. The caller decides what to do with an unknown
     *        movement, because only it knows whether it may create one.
     * @param weekStartsOnMonday where the athlete's week begins. It decides where an unnamed
     *        sequence of workouts starts.
     */
    suspend fun parse(
        rawResponse: String,
        resolveExercise: suspend (String) -> Exercise?,
        weekStartsOnMonday: Boolean
    ): Parsed {
        val cleaned = RoutineParser.extractJson(rawResponse)
        val root = try {
            if (cleaned.trimStart().startsWith("[")) JSONObject("{\"exercises\": $cleaned}")
            else JSONObject(cleaned)
        } catch (_: Exception) {
            return Parsed("", "", emptyList(), false, "The AI answer could not be read as a routine.")
        }

        // The two ways an answer can refuse the request.
        if (root.optBoolean("is_gibberish", false)) {
            return Parsed(
                routineName = root.optString("routine_name", ""),
                routineGoal = root.optString("routine_goal", ""),
                days = emptyList(),
                isValid = false,
                errorReason = root.optString("error_reason", "").ifBlank {
                    "The input appears to be unreadable or does not specify recognizable exercises."
                }
            )
        }
        if (root.has("is_valid_request") && !root.optBoolean("is_valid_request", true)) {
            return Parsed(
                routineName = root.optString("routine_name", ""),
                routineGoal = root.optString("routine_goal", ""),
                days = emptyList(),
                isValid = false,
                errorReason = root.optString("error_reason", "").ifBlank {
                    "The request does not describe a workout routine the app can build."
                }
            )
        }

        val items = mutableListOf<ScheduledWorkout>()

        // The seven day form: a "days" array with one entry per weekday. A day with no exercises in
        // it is a rest day and is kept as such.
        val daysArray = root.optJSONArray("days")
        if (daysArray != null && daysArray.length() > 0) {
            for (d in 0 until minOf(daysArray.length(), MAX_DAYS)) {
                val dayObj = daysArray.optJSONObject(d) ?: continue
                val weekday = weekdayNamedIn(dayObj)
                val focus = dayObj.optString(
                    "focus",
                    dayObj.optString("dayTitle", dayObj.optString("title", ""))
                )
                val note = RoutineParser.cleanNoteText(dayObj.optString("note", ""))
                val exercises = dayObj.optJSONArray("exercises") ?: JSONArray()
                for (j in 0 until minOf(exercises.length(), MAX_EXERCISES_PER_DAY)) {
                    val exObj = exercises.optJSONObject(j) ?: continue
                    val item = readExercise(exObj, resolveExercise, weekday, focus, note)
                    if (item != null) {
                        items.add(
                            ScheduledWorkout(
                                item = item,
                                weekday = weekday,
                                // A day that names its weekday keeps it; a day that does not is
                                // laid out from the start of the athlete's week.
                                slot = d + 1
                            )
                        )
                    }
                }
            }
        }

        // The flat form: one list of exercises, each saying which day it belongs to.
        if (items.isEmpty()) {
            val (notesByWeekday, notesBySlot) = readDayNotes(root.optJSONArray("day_notes"))
            val exercises = root.optJSONArray("exercises")
            if (exercises != null) {
                var slot = 1
                for (i in 0 until minOf(exercises.length(), MAX_EXERCISES)) {
                    val exObj = exercises.optJSONObject(i) ?: continue
                    val weekday = weekdayNamedIn(exObj)
                    val focus = exObj.optString("dayTitle", "")
                    val item = readExercise(exObj, resolveExercise, weekday, focus, "")
                    if (item != null) {
                        val itemSlot = slotOf(exObj, slot)
                        val note = if (weekday > 0) {
                            notesByWeekday[weekday].orEmpty()
                        } else {
                            notesBySlot[itemSlot].orEmpty()
                        }
                        items.add(
                            ScheduledWorkout(
                                item = item.copy(dayNote = note),
                                weekday = weekday,
                                slot = itemSlot
                            )
                        )
                        // A workout with no day of its own is a day of its own.
                        if (weekday == 0 && itemSlot == slot) slot++
                    }
                }
            }
        }

        if (items.isEmpty()) {
            return Parsed(
                routineName = root.optString("routine_name", ""),
                routineGoal = root.optString("routine_goal", ""),
                days = emptyList(),
                isValid = false,
                errorReason = root.optString("error_reason", "").ifBlank {
                    "The AI did not return any usable exercise for this routine."
                }
            )
        }

        return Parsed(
            routineName = root.optString("routine_name", ""),
            routineGoal = root.optString("routine_goal", ""),
            // AI-supplied superset ids are untrusted: keep only valid adjacent same-day pairs.
            days = RoutineSchedule.buildDays(items, weekStartsOnMonday).map { day ->
                day.copy(exercises = SupersetRules.normalize(day.exercises))
            },
            isValid = true,
            errorReason = ""
        )
    }

    /**
     * The weekday an entry names, or 0 when it did not name one.
     *
     * A name is a weekday, whatever the athlete's week starts on. A number in the "weekday" field
     * is the ISO weekday, and a number in the old "day" field is a position in the routine, so it
     * is left unassigned and laid out from the start of the athlete's week.
     */
    fun weekdayNamedIn(obj: JSONObject): Int {
        if (obj.has("weekday")) {
            val text = obj.opt("weekday").toStringText()
            if (text.isNotEmpty()) {
                Weekday.fromName(text)?.let { return it }
            }
        }
        if (obj.has("day")) {
            val raw = obj.opt("day")
            if (raw is String) {
                val text = raw.trim()
                // A number written as a string is still a position, not a weekday. This must be
                // checked before fromName, which would read "3" as the ISO weekday Wednesday.
                if (text.toIntOrNull() != null) return 0
                Weekday.fromName(text)?.let { return it }
                return 0
            }
            // A number: the old position in the routine, which the schedule fills in from the
            // start of the athlete's week.
            return 0
        }
        return 0
    }

    /**
     * The notes the answer attached to its days, keyed by weekday and by numeric day position.
     * Position-keyed notes are resolved through the same slot logic as the exercises, so a note
     * addressed to old-style day 2 is not silently dropped.
     */
    private fun readDayNotes(notes: JSONArray?): Pair<Map<Int, String>, Map<Int, String>> {
        if (notes == null) return emptyMap<Int, String>() to emptyMap()
        val byWeekday = mutableMapOf<Int, String>()
        val bySlot = mutableMapOf<Int, String>()
        for (i in 0 until notes.length()) {
            val obj = notes.optJSONObject(i) ?: continue
            val note = RoutineParser.cleanNoteText(obj.optString("note", ""))
            if (note.isBlank()) continue
            val weekday = weekdayNamedIn(obj)
            if (weekday > 0) {
                byWeekday[weekday] = note
            } else {
                val slot = slotOf(obj, 0)
                if (slot > 0) bySlot[slot] = note
            }
        }
        return byWeekday to bySlot
    }

    /**
     * The position of a workout within the routine.
     *
     * A number in the old "day" field is a position, and the workouts that share it belong to the
     * same day. Anything else keeps the position it was given.
     */
    private fun slotOf(obj: JSONObject, fallback: Int): Int {
        val dayRaw = obj.opt("day")
        if (dayRaw != null && dayRaw != JSONObject.NULL && dayRaw !is String) {
            val slot = obj.optInt("day", 0)
            if (slot > 0) return slot
        }
        if (dayRaw is String) {
            val asNumber = dayRaw.trim().toIntOrNull()
            if (asNumber != null && asNumber > 0) return asNumber
        }
        return fallback
    }

    /**
     * Reads one exercise of the answer.
     *
     * @param weekday the weekday the entry sits on, 0 when the answer did not name one.
     * @param focus the focus of the day, e.g. "Upper Body Push".
     * @param note the note of the day, if there is one.
     * @return null when the entry is not an exercise the app can log.
     */
    private suspend fun readExercise(
        obj: JSONObject,
        resolveExercise: suspend (String) -> Exercise?,
        weekday: Int,
        focus: String,
        note: String
    ): RoutineExerciseItem? {
        val name = obj.optString("name").trim()
        // A greeting or a sentence that leaked into the exercises list is never logged.
        if (name.isBlank()) return null
        if (RoutineParser.looksLikeProseNotExercise(name)) return null

        val matched = resolveExercise(name)
        // The exercise's explicit configuration is authoritative. A model that still emits an old
        // field combination must not put a value into a column the UI will never show.
        val fields = matched?.exerciseFields
        fun supports(field: ExerciseField): Boolean = fields == null || field in fields

        val sets = obj.optInt("sets", 3).coerceIn(1, 10)
        var hold = obj.optInt("holdSeconds", 0).coerceIn(0, 86400)
        var reps = obj.optInt("reps", 8).coerceIn(0, 100)
        // A rep based movement must never end up as a hold only set.
        if (reps <= 0 && hold <= 0) reps = 8
        var weight = finiteInRange(obj.optDouble("weight", 0.0), 1000.0)
        var addedWeight = finiteInRange(obj.optDouble("addedWeight", 0.0), 1000.0)
        var distanceKm = finiteInRange(obj.optDouble("distanceKm", 0.0), 1000.0)
        if (!supports(ExerciseField.REPS)) reps = 0
        if (!supports(ExerciseField.HOLD_SECONDS) && !supports(ExerciseField.TIME_SECONDS)) hold = 0
        if (!supports(ExerciseField.WEIGHT)) weight = 0.0
        if (!supports(ExerciseField.ADDED_WEIGHT)) addedWeight = 0.0
        if (!supports(ExerciseField.DISTANCE_KM)) distanceKm = 0.0
        // Field gating must not leave an all-zero set behind (e.g. a hold prescription for an
        // exercise resolved without a hold field): fall back to the default rep prescription.
        if (reps <= 0 && hold <= 0 && distanceKm <= 0.0 && supports(ExerciseField.REPS)) reps = 8

        val equipment = matched?.equipment ?: obj.optString("equipment", "").trim()

        val prescription = RoutineParser.shortPrescription(
            obj.optString("prescription", ""),
            equipment
        ).ifBlank {
            when {
                hold > 0 && reps > 0 -> "$sets sets x $reps reps / ${hold}s"
                hold > 0 -> "$sets sets x ${hold}s"
                distanceKm > 0.0 -> "$sets sets x ${distanceKm} km"
                else -> "$sets sets x $reps reps"
            }
        }

        val effortRpe = when {
            obj.has("targetEffortRpe") && !obj.isNull("targetEffortRpe") ->
                EffortScale.normalize(obj.optDouble("targetEffortRpe", Double.NaN))
            obj.has("rpe") && !obj.isNull("rpe") ->
                EffortScale.normalize(obj.optDouble("rpe", Double.NaN))
            obj.has("rir") && !obj.isNull("rir") -> {
                val rir = obj.optDouble("rir", Double.NaN)
                if (rir.isFinite()) EffortScale.rirToRpe(rir.roundToInt()) else null
            }
            else -> null
        }
        val supersetGroupId = obj.optString("supersetGroupId").trim()
            .takeIf { supersetIdPattern.matches(it) }
        val exerciseType = matched?.exerciseType
            ?: obj.optString("type", ExerciseType.STANDARD_WEIGHT).trim().uppercase()
                .takeIf { it in ExerciseType.ALL } ?: ExerciseType.STANDARD_WEIGHT

        val item = RoutineExerciseItem(
            exerciseId = matched?.id ?: obj.optLong("id", 0L),
            exerciseName = matched?.name ?: name,
            exerciseType = exerciseType,
            category = matched?.category ?: obj.optString("category", "").trim(),
            equipment = equipment,
            targetSets = sets,
            targetReps = reps,
            targetWeight = weight,
            targetAddedWeightKg = addedWeight,
            targetHoldSeconds = hold,
            targetDistanceKm = distanceKm,
            prescription = prescription,
            weekday = weekday,
            dayTitle = focus,
            dayNote = note,
            dropSets = readDropSets(obj, sets, fields),
            supersetGroupId = supersetGroupId,
            targetEffortRpe = effortRpe
        )
        // shortPrescription intentionally drops a trailing hold/distance. Rebuild only in that case
        // so a rep range or a hand-written prescription otherwise survives untouched.
        return if (hold > 0 || distanceKm > 0.0) {
            item.copy(prescription = RoutineParser.buildPrescription(item))
        } else {
            item
        }
    }

    /**
     * Reads optional drop-set children from an AI answer.
     *
     * The provider may use either the compact keys the app writes (`mainSet`, `drop`) or the
     * longer descriptive keys. A child is clamped to a real main set and its siblings are
     * renumbered, so a malformed answer can never produce an orphan or a duplicate child index.
     */
    private fun readDropSets(
        obj: JSONObject,
        mainSetCount: Int,
        fields: List<ExerciseField>?
    ): List<RoutineDropSet> {
        val array = obj.optJSONArray("dropSets") ?: return emptyList()
        val result = mutableListOf<RoutineDropSet>()
        fun supports(field: ExerciseField): Boolean = fields == null || field in fields
        for (i in 0 until minOf(array.length(), MAX_DROP_SETS_PER_EXERCISE)) {
            val drop = array.optJSONObject(i) ?: continue
            val mainSet = drop.optInt(
                "mainSet",
                drop.optInt("mainSetIndex", 1)
            ).coerceIn(1, mainSetCount.coerceAtLeast(1))
            result += RoutineDropSet(
                mainSetIndex = mainSet,
                dropIndex = drop.optInt("drop", drop.optInt("dropIndex", i + 1)).coerceAtLeast(1),
                targetReps = if (supports(ExerciseField.REPS)) {
                    drop.optInt("reps", 0).coerceIn(0, 100)
                } else {
                    0
                },
                targetHoldSeconds = if (
                    supports(ExerciseField.HOLD_SECONDS) || supports(ExerciseField.TIME_SECONDS)
                ) {
                    drop.optInt("holdSeconds", 0).coerceIn(0, 86400)
                } else {
                    0
                },
                targetDistanceKm = if (supports(ExerciseField.DISTANCE_KM)) {
                    finiteInRange(drop.optDouble("distanceKm", 0.0), 1000.0)
                } else {
                    0.0
                },
                targetWeight = if (supports(ExerciseField.WEIGHT)) {
                    finiteInRange(drop.optDouble("weight", drop.optDouble("weightKg", 0.0)), 1000.0)
                } else {
                    0.0
                },
                targetAddedWeightKg = if (supports(ExerciseField.ADDED_WEIGHT)) {
                    finiteInRange(
                        drop.optDouble(
                            "addedWeight",
                            drop.optDouble("addedWeightKg", 0.0)
                        ),
                        1000.0
                    )
                } else {
                    0.0
                },
                restSeconds = drop.optInt("restSeconds", 0).coerceIn(0, 600)
            )
        }
        return result
            .groupBy { it.mainSetIndex }
            .flatMap { (_, rows) ->
                rows.sortedBy { it.dropIndex }.mapIndexed { index, drop ->
                    drop.copy(dropIndex = index + 1)
                }
            }
    }

    /** Reads a JSON value as text, without turning a missing value into the word "null". */
    private fun Any?.toStringText(): String {
        if (this == null || this == JSONObject.NULL) return ""
        val text = toString().trim()
        return if (text == "null") "" else text
    }
}
