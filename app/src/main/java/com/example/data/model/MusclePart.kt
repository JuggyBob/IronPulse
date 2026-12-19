package com.example.data.model

import android.content.Context
import com.example.R
import java.util.Locale

/**
 * The body parts the muscle map can show.
 *
 * Each one owns a set of vector regions of the anatomical illustration, so the tap target and the
 * highlight are always the exact same shape: they can never drift apart.
 */
enum class MusclePart(val label: String, val searchTerms: List<String>) {
    CHEST("Chest", listOf("chest", "pec", "pectoral", "bench", "press", "flye", "fly", "dip")),
    BACK("Back", listOf("back", "lats", "lat", "row", "pull", "pulldown", "pullover", "deadlift")),
    SHOULDERS("Shoulders", listOf("shoulder", "deltoid", "delts", "lateral raise", "overhead press")),
    ARMS("Arms", listOf("arm", "biceps", "triceps", "curl", "extension", "press-up", "pushup")),
    CORE("Core", listOf("core", "abs", "abdominal", "plank", "hollow", "leg raise", "twist", "sit-up")),
    LEGS("Legs", listOf("leg", "squat", "lunge", "calf", "thigh", "hamstring", "split squat", "romanian")),
    GLUTES("Glutes", listOf("glute", "hip thrust", "hipthrust", "glute bridge")),
    TRAPS("Traps", listOf("trap", "shrug", "upper back")),
    FOREARMS("Forearms", listOf("forearm", "wrist", "grip", "dead hang", "hang")),
    FULL_BODY("Full Body", listOf("full body", "everything", "compound", "clean and jerk", "snatch", "thruster"));

    // [label] and [searchTerms] are canonical matching tokens and deliberately stay English.
    // Only the name shown to the athlete is resolved through a resource.
    fun labelResId(): Int = when (this) {
        CHEST -> R.string.exercise_muscle_chest
        BACK -> R.string.exercise_muscle_back
        SHOULDERS -> R.string.exercise_muscle_shoulders
        ARMS -> R.string.exercise_muscle_arms
        CORE -> R.string.exercise_muscle_core
        LEGS -> R.string.exercise_muscle_legs
        GLUTES -> R.string.exercise_muscle_glutes
        TRAPS -> R.string.exercise_muscle_traps
        FOREARMS -> R.string.exercise_muscle_forearms
        FULL_BODY -> R.string.exercise_muscle_full_body
    }

    /** Localized region label for display, e.g. in the muscle map popup. */
    fun label(context: Context): String = context.getString(labelResId())

    companion object {
        val selectable: List<MusclePart> = listOf(
            CHEST, BACK, SHOULDERS, ARMS, CORE, LEGS, GLUTES, TRAPS, FOREARMS, FULL_BODY
        )
    }
}

/**
 * Maps an exercise to the body part its muscle map should highlight.
 *
 * The muscle category always wins (it is the most reliable field), then the name, then the
 * equipment and finally the description, which lets an AI generated exercise land on the right
 * region even with an unusual name.
 */
object MusclePartResolver {

    fun resolve(exercise: Exercise): MusclePart? = resolve(
        category = exercise.category,
        equipment = exercise.equipment,
        name = exercise.name,
        description = exercise.description
    )

    /** Synergist muscle strings resolved to the broad regions the body map draws. */
    fun resolveSecondary(exercise: Exercise): Set<MusclePart> {
        val primary = resolve(exercise)
        return exercise.secondaryMuscleList.mapNotNull { raw ->
            fromTerms(raw) ?: MusclePart.selectable.firstOrNull { part ->
                val lower = raw.lowercase(Locale.ROOT)
                part.searchTerms.any { term -> containsTerm(lower, term) }
            }
        }.filterNot { it == primary }.toSet()
    }

    fun resolve(category: String, equipment: String, name: String, description: String = ""): MusclePart? {
        fromTerms(category)?.let { return it }
        fromTerms(name)?.let { return it }
        fromTerms(equipment)?.let { return it }
        return fromTerms(description)
    }

    private fun fromTerms(value: String): MusclePart? {
        // 11-005: Locale.ROOT so Turkish devices do not turn "Hip" into "hıp".
        val lower = value.trim().lowercase(Locale.ROOT)
        if (lower.isBlank()) return null
        // The longest matching term wins so "hip thrust" is never read as "hip" only
        val hits = MusclePart.selectable
            .flatMap { part -> part.searchTerms.map { term -> part to term } }
            .filter { (_, term) -> containsTerm(lower, term) }
        return hits.maxByOrNull { it.second.length }?.first
    }

    // 11-006: word-boundary matching so "arm" does not fire inside "farmer" and "lat" not in
    // "plate". A trailing plural "s" still counts as a boundary ("glutes" for term "glute").
    private fun containsTerm(haystackLower: String, term: String): Boolean {
        var index = haystackLower.indexOf(term)
        while (index >= 0) {
            val end = index + term.length
            val beforeOk = index == 0 || !haystackLower[index - 1].isLetterOrDigit()
            val afterOk = end >= haystackLower.length ||
                !haystackLower[end].isLetterOrDigit() ||
                (haystackLower[end] == 's' &&
                    (end + 1 >= haystackLower.length || !haystackLower[end + 1].isLetterOrDigit()))
            if (beforeOk && afterOk) return true
            index = haystackLower.indexOf(term, index + 1)
        }
        return false
    }

    /**
     * The fields the athlete actually logs for [exercise], shown in the information popup.
     *
     * This reads the exercise's explicit configuration, never its classification: two exercises
     * with the same type can support different inputs, and a plank with added weight must list it.
     */
    fun trackedFields(exercise: Exercise): List<String> =
        listOf("Sets") + exercise.exerciseFields.map(ExerciseFieldCatalog::plainLabel)

    /** Localized counterpart of [trackedFields] for the information popup. */
    fun trackedFields(context: Context, exercise: Exercise): List<String> =
        listOf(context.getString(R.string.exercise_tracked_sets)) +
            exercise.exerciseFields.map { ExerciseFieldCatalog.plainLabel(context, it) }
}
