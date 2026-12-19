package com.example.data.model

import android.content.Context
import com.example.R

/**
 * The measurements of a finished workout.
 *
 * The app had two different ideas of "volume" before this existed: the Progress chart counted the
 * load actually lifted (so a bodyweight set counted the athlete's own weight), while the activity
 * heat map counted only the external load. Two screens showing two different numbers for the same
 * week is not a rounding difference, it is a lie, so there is one definition now and every screen
 * uses it.
 *
 * The same goes for the duration of a session. There is no duration column: it is worked out from
 * the start and end of the session, with the span between the first and the last logged set as a
 * second source, because a workout saved a few seconds after it started has an almost zero
 * end-start difference and would otherwise look like no training at all.
 */
object WorkoutMetrics {

    // 12-002: Epley estimates above this rep count are noise (36x factor at 36+ reps crowned
    // high-rep bodyweight sets as absurd PRs). Best-set selection and the shared formula both cap here.
    private const val MAX_ESTIMATED_REPS = 20

    /** The minutes a session lasted. */
    fun minutes(session: WorkoutSession, sets: List<LoggedSet>): Int {
        val setTimestamps = sets.map { it.timestamp }
        val spanMinutes = if (setTimestamps.size >= 2) {
            ((setTimestamps.max() - setTimestamps.min()) / 60_000L).toInt().coerceAtLeast(0)
        } else {
            0
        }
        val sessionMinutes = if (session.endTime > session.startTime) {
            ((session.endTime - session.startTime) / 60_000L).toInt()
        } else {
            0
        }
        // The session duration wins when it is meaningful, the set span is the fallback.
        return maxOf(sessionMinutes, spanMinutes)
    }

    /**
     * The load a set actually moved, in kilograms.
     *
     * This is the one rule the whole app measures with:
     *
     *  - a barbell set moves the load the athlete put on the bar,
     *  - a weighted bodyweight set moves their own body weight plus the load they added to it,
     *  - a bodyweight set moves their own body weight,
     *  - and a cardio set moves nothing at all, because a run is not lifted. Giving a cardio set
     *    the body weight would invent volume out of a movement that has no load, and would let it
     *    win an estimated one rep max against a real set.
     *
     * @param bodyWeightKg the body weight that applied to the set, or null when it is unknown.
     * @return null when the set cannot be expressed in kilograms at all, which happens to a
     *         bodyweight set with no body weight on record. Such a set is left out rather than
     *         given a made up number.
     */
    fun effectiveWeightKg(set: LoggedSet, bodyWeightKg: Double?): Double? {
        // A cardio row with no recorded load is not lifted. A cardio row that explicitly recorded
        // a load is a different case: the classification must not hide a real value.
        if (
            set.exerciseType == ExerciseType.CARDIO &&
            set.weight <= 0.0 &&
            set.addedWeight <= 0.0
        ) {
            return null
        }
        // Added load is explicit regardless of the classification. A bodyweight pull-up with a
        // belt and a "weighted push-up" stored under a legacy standard type both mean the same
        // thing: body weight plus the added load.
        if (set.addedWeight > 0.0) {
            // Added load is only total load together with the athlete's body weight. Without a
            // recorded body weight the total is unknown; returning the added plates alone would
            // silently understate every weighted pull-up.
            return bodyWeightKg?.let { it + set.addedWeight }
        }
        return when (set.exerciseType) {
            ExerciseType.STANDARD_WEIGHT -> set.weight
            ExerciseType.ADDED_WEIGHT -> bodyWeightKg?.let { it + set.addedWeight }
            ExerciseType.PURE_BODYWEIGHT -> bodyWeightKg
            ExerciseType.CARDIO -> set.weight
            else -> set.weight
        }
    }

    /**
     * The volume of a set, in kilogram-reps.
     *
     * A set whose load is unknown contributes nothing: a number invented here would show up as
     * progress that never happened.
     */
    fun setVolume(set: LoggedSet, bodyWeightKg: Double?): Double =
        (effectiveWeightKg(set, bodyWeightKg) ?: 0.0) * set.reps

    /**
     * The volume of a session, in kilogram-reps.
     *
     * @param bodyWeightForSet the body weight that applied to a given set.
     */
    fun sessionVolume(
        sets: List<LoggedSet>,
        bodyWeightForSet: (LoggedSet) -> Double?
    ): Double = sets.sumOf { setVolume(it, bodyWeightForSet(it)) }

    /**
     * The sets eligible for working-set performance records.
     *
     * Warm-up sets and drop sets are real training volume, but they are not working-set PRs, best
     * sets or estimated 1RM sources. A drop set is deliberately light and high-rep: letting it win
     * a 1RM comparison would create a record for the easiest part of the set. Every peak-performance
     * calculation must go through this filter; volume and repetition totals must not.
     */
    fun workingSets(sets: List<LoggedSet>): List<LoggedSet> =
        sets.filter { !it.isWarmup && !it.isDropSet }

    /** Direct drop-set children, for callers that report main and drop counts separately. */
    fun dropSets(sets: List<LoggedSet>): List<LoggedSet> = sets.filter { it.isDropSet }

    /** Main sets only, without their children. */
    fun mainSets(sets: List<LoggedSet>): List<LoggedSet> = sets.filter { !it.isDropSet }

    /** The highest rep count in a working set, or 0 when only warm-ups exist. */
    fun maxWorkingReps(sets: List<LoggedSet>): Int =
        workingSets(sets).filter { it.reps > 0 }.maxOfOrNull { it.reps } ?: 0

    /**
     * The rest that applies to a completed set.
     *
     * A set override wins only for that set. Null keeps the existing Routine exercise default or
     * the manual timer behaviour; an explicit 0 means no timer. The global rest setting is never
     * rewritten by this resolution.
     */
    fun effectiveRestSeconds(set: LoggedSet, inheritedDefaultSeconds: Int): Int =
        (set.restSecondsOverride ?: inheritedDefaultSeconds).coerceAtLeast(0)

    /**
     * The working set with the highest estimated 1RM, or null when no working set has a known load.
     *
     * Warm-up sets can never win this comparison, even when their numbers are larger.
     */
    fun bestWorkingSet(
        sets: List<LoggedSet>,
        bodyWeightForSet: (LoggedSet) -> Double?
    ): LoggedSet? = workingSets(sets)
        .filter { it.reps in 1..MAX_ESTIMATED_REPS && effectiveWeightKg(it, bodyWeightForSet(it)) != null }
        .maxByOrNull {
            estimateOneRepMax(effectiveWeightKg(it, bodyWeightForSet(it)) ?: 0.0, it.reps)
        }

    /**
     * The estimated one rep max of a set, in kilograms.
     *
     * The Epley formula, and the same one the Progress chart and the monthly summary use, so the
     * three can never quote a different number for the same set.
     */
    fun estimateOneRepMax(effectiveWeight: Double, reps: Int): Double = when {
        effectiveWeight <= 0.0 -> 0.0
        // A hold-only set has no rep count. Treating it as a one-rep set made a bodyweight plank
        // report an estimated 1RM equal to the athlete's body weight.
        reps <= 0 -> 0.0
        reps == 1 -> effectiveWeight
        else -> effectiveWeight * (36.0 / (37.0 - reps.coerceAtMost(MAX_ESTIMATED_REPS).toDouble()))
    }

    /**
     * The load of a set, written the way the athlete reads it.
     *
     * The same text everywhere a set's load is shown, so the workout history and the Progress tab
     * can never describe the same set two different ways. A bodyweight set says the body weight it
     * was done at rather than a bare zero, which is what made an empty weight field look like the
     * athlete had lifted nothing.
     *
     * @param bodyWeightKg the body weight the set was done at, or null when there is none.
     */
    fun loadLabel(set: LoggedSet, bodyWeightKg: Double?, unit: WeightUnit): String = when {
        set.addedWeight > 0.0 -> {
            // The added load, plus the body weight that applied back then.
            val bw = bodyWeightKg?.let { " (+${format(it, unit)} ${unit.suffix} BW)" } ?: ""
            "+${format(set.addedWeight, unit)} ${unit.suffix}$bw"
        }
        set.exerciseType == ExerciseType.CARDIO -> describeCardioSet(set, unit)
        set.weight > 0.0 -> "${format(set.weight, unit)} ${unit.suffix}"
        // A bodyweight or added weight set with no load: the body weight it was done at.
        ExerciseType.isBodyweight(set.exerciseType) && bodyWeightKg != null ->
            "${format(bodyWeightKg, unit)} ${unit.suffix} BW"
        ExerciseType.isBodyweight(set.exerciseType) ->
            // No weigh-in existed on that day: never borrow today's weight.
            "Own body weight"
        // A barbell set with no load logged: the load really is zero. An unknown type is treated
        // the same way: inventing the athlete's body weight for it would invent volume too.
        else -> "0 ${unit.suffix}"
    }

    /**
     * The work recorded in a set, independent of the four legacy exercise types.
     *
     * Reps, duration and distance are included only when actually recorded. Duration is labelled
     * "hold" for an isometric set and as minutes for a carry/cardio set where distance is present.
     */
    fun recordedEffortLabel(set: LoggedSet, unit: WeightUnit): String {
        val parts = mutableListOf<String>()
        if (set.reps > 0) parts += "${set.reps} reps"
        if (set.holdDurationSeconds > 0) {
            val timedWork = set.distanceKm > 0.0 || set.exerciseType == ExerciseType.CARDIO
            when {
                !timedWork -> parts += "${set.holdDurationSeconds}s hold"
                set.holdDurationSeconds < 60 -> parts += "${set.holdDurationSeconds}s"
                else -> {
                    val minutes = set.holdDurationSeconds / 60
                    val seconds = set.holdDurationSeconds % 60
                    parts += if (seconds == 0) {
                        "$minutes min"
                    } else {
                        "$minutes:${seconds.toString().padStart(2, '0')} min"
                    }
                }
            }
        }
        if (set.distanceKm > 0.0) {
            parts += DistanceFormat.format(set.distanceKm, unit) + " " + DistanceFormat.suffixFor(unit)
        }
        return if (parts.isEmpty()) "-" else parts.joinToString(" · ")
    }

    /**
     * A single compact line for history surfaces that have no separate load column.
     *
     * A distance/time-only set is described by its effort alone; adding "0 kg" in front of a run
     * is noise. Everything else keeps the existing "load · work" shape.
     */
    fun historyLine(set: LoggedSet, bodyWeightKg: Double?, unit: WeightUnit): String {
        val effort = recordedEffortLabel(set, unit)
        val distanceOnly = set.distanceKm > 0.0 &&
            set.reps <= 0 &&
            set.weight <= 0.0 &&
            set.addedWeight <= 0.0
        val holdOnly = set.holdDurationSeconds > 0 &&
            set.reps <= 0 &&
            set.weight <= 0.0 &&
            set.addedWeight <= 0.0
        if (distanceOnly || holdOnly) return effort
        return loadLabel(set, bodyWeightKg, unit) + "  " + effort
    }

    /** A weight in the athlete's unit, without the trailing ",0" noise. */
    private fun format(kg: Double, unit: WeightUnit): String =
        WeightConversion.format(kg, unit, decimals = 1, withUnit = false)

    // ---- Display-only resource path -------------------------------------------------------
    // The builders above are the canonical text used by exports and history snapshots and are
    // left intact. These overloads assemble the same structure with translated words; numbers,
    // unit symbols and separators stay language-independent.

    /** Localized counterpart of [loadLabel]. */
    fun loadLabel(
        context: Context,
        set: LoggedSet,
        bodyWeightKg: Double?,
        unit: WeightUnit
    ): String {
        val suffix = context.getString(unit.suffixResId())
        return when {
            set.addedWeight > 0.0 -> {
                val bw = bodyWeightKg?.let {
                    context.getString(
                        R.string.exercise_load_body_weight_note,
                        format(it, unit),
                        suffix
                    )
                }.orEmpty()
                context.getString(
                    R.string.exercise_load_added,
                    format(set.addedWeight, unit),
                    suffix
                ) + bw
            }
            set.exerciseType == ExerciseType.CARDIO -> describeCardioSet(set, unit)
            set.weight > 0.0 ->
                context.getString(R.string.exercise_load_value, format(set.weight, unit), suffix)
            ExerciseType.isBodyweight(set.exerciseType) && bodyWeightKg != null ->
                context.getString(
                    R.string.exercise_load_body_weight_only,
                    format(bodyWeightKg, unit),
                    suffix
                )
            ExerciseType.isBodyweight(set.exerciseType) ->
                context.getString(R.string.exercise_load_own_body_weight)
            else -> context.getString(R.string.exercise_load_value, "0", suffix)
        }
    }

    /** Localized counterpart of [recordedEffortLabel]. */
    fun recordedEffortLabel(context: Context, set: LoggedSet, unit: WeightUnit): String {
        val parts = mutableListOf<String>()
        if (set.reps > 0) {
            parts += context.getString(R.string.exercise_effort_reps, set.reps.toString())
        }
        if (set.holdDurationSeconds > 0) {
            val timedWork = set.distanceKm > 0.0 || set.exerciseType == ExerciseType.CARDIO
            when {
                !timedWork -> parts += context.getString(
                    R.string.exercise_effort_hold,
                    set.holdDurationSeconds.toString()
                )
                set.holdDurationSeconds < 60 -> parts += context.getString(
                    R.string.exercise_effort_seconds,
                    set.holdDurationSeconds.toString()
                )
                else -> {
                    val minutes = set.holdDurationSeconds / 60
                    val seconds = set.holdDurationSeconds % 60
                    parts += if (seconds == 0) {
                        context.getString(
                            R.string.exercise_effort_minutes,
                            minutes.toString()
                        )
                    } else {
                        context.getString(
                            R.string.exercise_effort_minutes_seconds,
                            minutes.toString(),
                            seconds.toString().padStart(2, '0')
                        )
                    }
                }
            }
        }
        if (set.distanceKm > 0.0) {
            parts += DistanceFormat.format(set.distanceKm, unit) + " " +
                context.getString(DistanceFormat.suffixResId(unit))
        }
        return if (parts.isEmpty()) {
            context.getString(R.string.exercise_effort_empty)
        } else {
            parts.joinToString(" · ")
        }
    }

    /** Localized counterpart of [historyLine]. */
    fun historyLine(
        context: Context,
        set: LoggedSet,
        bodyWeightKg: Double?,
        unit: WeightUnit
    ): String {
        val effort = recordedEffortLabel(context, set, unit)
        val distanceOnly = set.distanceKm > 0.0 &&
            set.reps <= 0 &&
            set.weight <= 0.0 &&
            set.addedWeight <= 0.0
        val holdOnly = set.holdDurationSeconds > 0 &&
            set.reps <= 0 &&
            set.weight <= 0.0 &&
            set.addedWeight <= 0.0
        if (distanceOnly || holdOnly) return effort
        return loadLabel(context, set, bodyWeightKg, unit) + "  " + effort
    }
}
