/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.data.model

import android.content.Context
import com.example.R

/**
 * One input a set can record.
 *
 * Field identity is independent of [ExerciseType]. An exercise may support any combination of
 * these fields; its exercise type only supplies a default suggestion and the badge/fallback
 * metadata. New fields must be added here first, with a storage mapping, so an exercise cannot be
 * configured with an identifier that the UI or calculations do not understand.
 */
enum class ExerciseField(
    val id: String,
    /** Stable ordering within a generated default configuration. */
    val order: Int,
    /** Whether the value is a whole number. */
    val integral: Boolean
) {
    REPS("reps", 10, true),
    WEIGHT("weight", 20, false),
    ADDED_WEIGHT("addedWeight", 30, false),
    HOLD_SECONDS("holdSeconds", 40, true),
    TIME_SECONDS("timeSeconds", 50, true),
    DISTANCE_KM("distanceKm", 60, false);

    companion object {
        private val byId = entries.associateBy { it.id }

        fun fromId(id: String): ExerciseField? = byId[id.trim()]

        fun requireId(id: String): ExerciseField =
            fromId(id) ?: throw IllegalArgumentException("Unknown exercise field: $id")
    }
}

/** How a field is presented in the active workout and routine editor. */
enum class FieldPlacement { PRIMARY, DETAILS }

/**
 * The field catalogue and the legacy-type fallback.
 *
 * The first two fields of an exercise's configured list are the compact inline inputs. Any further
 * fields are rendered inside the existing per-set expansion. That rule is deliberately uniform: it
 * works for Plank (hold + added weight), a carry (weight + time + distance) and ordinary rep work
 * (weight + reps) without any exercise-name exceptions.
 */
object ExerciseFieldCatalog {

    /** Fields used when an old exercise row has no explicit configuration. */
    fun defaultsForType(exerciseType: String): List<ExerciseField> = when (exerciseType) {
        ExerciseType.ADDED_WEIGHT -> listOf(
            ExerciseField.ADDED_WEIGHT,
            ExerciseField.REPS
        )
        ExerciseType.PURE_BODYWEIGHT -> listOf(
            ExerciseField.REPS,
            ExerciseField.HOLD_SECONDS
        )
        ExerciseType.CARDIO -> listOf(
            ExerciseField.TIME_SECONDS,
            ExerciseField.DISTANCE_KM
        )
        else -> listOf(
            ExerciseField.WEIGHT,
            ExerciseField.REPS
        )
    }

    /** Parses the database/archive compact form, dropping unknown ids rather than crashing. */
    fun parseStored(raw: String): List<ExerciseField> {
        if (raw.isBlank()) return emptyList()
        val seen = LinkedHashSet<ExerciseField>()
        raw.split(',').forEach { token ->
            ExerciseField.fromId(token)?.let(seen::add)
        }
        return seen.toList()
    }

    /** Serializes a field list without duplicates, preserving its display order. */
    fun serialize(fields: Collection<ExerciseField>): String =
        fields.distinct().joinToString(",") { it.id }

    /**
     * The authoritative field list for an exercise.
     *
     * An empty explicit list means a legacy row: use the old type mapping so nothing disappears
     * before the migration fills it. Otherwise the explicit list wins, even when it is narrower
     * or wider than the type's suggestion.
     */
    fun effectiveFields(exercise: Exercise): List<ExerciseField> {
        val explicit = parseStored(exercise.supportedFields)
        return if (explicit.isEmpty()) defaultsForType(exercise.exerciseType) else explicit
    }

    fun primaryFields(fields: List<ExerciseField>): List<ExerciseField> = fields.take(2)

    fun detailFields(fields: List<ExerciseField>): List<ExerciseField> = fields.drop(2)

    /**
     * Validates a configuration and returns a stable, duplicate-free list.
     *
     * Hold and time share the existing duration column. An exercise cannot sensibly display both
     * controls for one stored value, so that combination is rejected rather than silently showing
     * the same number twice.
     */
    fun validate(fields: Collection<ExerciseField>): List<ExerciseField> {
        // Preserve the caller's display order: the first two are the inline fields, so
        // [weight, reps] and [reps, addedWeight] must not be re-sorted alphabetically/by enum.
        val ordered = fields.distinct()
        require(ordered.isNotEmpty()) { "An exercise must support at least one field." }
        require(
            !(ExerciseField.HOLD_SECONDS in ordered && ExerciseField.TIME_SECONDS in ordered)
        ) { "Hold and time cannot both use the same duration value." }
        require(
            !(ExerciseField.WEIGHT in ordered && ExerciseField.ADDED_WEIGHT in ordered)
        ) { "Weight and added weight are mutually exclusive load fields." }
        return ordered
    }

    /**
     * A safe explicit list for persistence (11-004). Empty input falls back to the
     * classification defaults; conflicting pairs ([WEIGHT]/[ADDED_WEIGHT],
     * [HOLD_SECONDS]/[TIME_SECONDS]) are repaired field-by-field keeping the first-selected
     * field, instead of wholesale replacement with unrelated type defaults. [validate]
     * remains the strict check for callers that must surface an error.
     */
    fun safeExplicit(fields: Collection<ExerciseField>, exerciseType: String): List<ExerciseField> {
        val ordered = fields.distinct()
        if (ordered.isEmpty()) return defaultsForType(exerciseType)
        val kept = mutableListOf<ExerciseField>()
        for (field in ordered) {
            val conflict = when (field) {
                ExerciseField.WEIGHT -> ExerciseField.ADDED_WEIGHT
                ExerciseField.ADDED_WEIGHT -> ExerciseField.WEIGHT
                ExerciseField.HOLD_SECONDS -> ExerciseField.TIME_SECONDS
                ExerciseField.TIME_SECONDS -> ExerciseField.HOLD_SECONDS
                else -> null
            }
            if (conflict == null || conflict !in kept) kept.add(field)
        }
        return kept.ifEmpty { defaultsForType(exerciseType) }
    }

    /**
     * Canonical, locale-independent label. Display code must use [label] with a [Context]
     * instead: these literals are only for callers that have no UI context (storage/tests).
     */
    fun label(field: ExerciseField, unit: WeightUnit): String = when (field) {
        ExerciseField.REPS -> "Reps"
        ExerciseField.WEIGHT -> "Weight (${unit.suffix})"
        ExerciseField.ADDED_WEIGHT -> "Added (${unit.suffix})"
        ExerciseField.HOLD_SECONDS -> "Hold (s)"
        ExerciseField.TIME_SECONDS -> "Time (min)"
        ExerciseField.DISTANCE_KM -> "Distance (${DistanceFormat.suffixFor(unit)})"
    }

    /**
     * Canonical, locale-independent unit-free label. UI callers must use the [Context] overload
     * so the resource-backed text is shown.
     */
    fun plainLabel(field: ExerciseField): String = when (field) {
        ExerciseField.REPS -> "Reps"
        ExerciseField.WEIGHT -> "Weight"
        ExerciseField.ADDED_WEIGHT -> "Added weight"
        ExerciseField.HOLD_SECONDS -> "Hold (seconds)"
        ExerciseField.TIME_SECONDS -> "Time (minutes)"
        ExerciseField.DISTANCE_KM -> "Distance"
    }

    /**
     * Canonical, locale-independent short label for column headers and expanded controls.
     * UI callers must use the [Context] overload.
     */
    fun shortLabel(field: ExerciseField, unit: WeightUnit): String = when (field) {
        ExerciseField.REPS -> "Reps"
        ExerciseField.WEIGHT -> "Weight (${unit.suffix})"
        ExerciseField.ADDED_WEIGHT -> "Added (${unit.suffix})"
        ExerciseField.HOLD_SECONDS -> "Hold (s)"
        ExerciseField.TIME_SECONDS -> "Time (min)"
        ExerciseField.DISTANCE_KM -> "Distance (${DistanceFormat.suffixFor(unit)})"
    }

    // ---- Display-only resource path -------------------------------------------------------
    // Field ids above are storage/serialization keys and are never translated. Labels are
    // resolved by enum value rather than by id string, so a translated label can never leak
    // into a stored configuration.

    /** Resource id for a field label; [withUnit] selects the compact unit-bearing form. */
    fun labelResId(field: ExerciseField, withUnit: Boolean): Int = when (field) {
        ExerciseField.REPS -> R.string.exercise_field_reps
        ExerciseField.WEIGHT ->
            if (withUnit) R.string.exercise_field_weight_unit else R.string.exercise_field_weight
        ExerciseField.ADDED_WEIGHT ->
            if (withUnit) R.string.exercise_field_added_unit else R.string.exercise_field_added_weight
        ExerciseField.HOLD_SECONDS ->
            if (withUnit) R.string.exercise_field_hold_short else R.string.exercise_field_hold_seconds
        ExerciseField.TIME_SECONDS ->
            if (withUnit) R.string.exercise_field_time_short else R.string.exercise_field_time_seconds
        ExerciseField.DISTANCE_KM ->
            if (withUnit) R.string.exercise_field_distance_unit else R.string.exercise_field_distance
    }

    /** Localized counterpart of [label]. Unit suffixes remain language-independent. */
    fun label(context: Context, field: ExerciseField, unit: WeightUnit): String = when (field) {
        ExerciseField.WEIGHT -> context.getString(R.string.exercise_field_weight_unit, unit.suffix)
        ExerciseField.ADDED_WEIGHT ->
            context.getString(R.string.exercise_field_added_unit, unit.suffix)
        ExerciseField.DISTANCE_KM ->
            context.getString(R.string.exercise_field_distance_unit, DistanceFormat.suffixFor(unit))
        else -> context.getString(labelResId(field, true))
    }

    /** Localized counterpart of [plainLabel]. */
    fun plainLabel(context: Context, field: ExerciseField): String =
        context.getString(labelResId(field, false))

    /** Localized counterpart of [shortLabel]; it uses the same compact resources as [label]. */
    fun shortLabel(context: Context, field: ExerciseField, unit: WeightUnit): String =
        label(context, field, unit)
}
