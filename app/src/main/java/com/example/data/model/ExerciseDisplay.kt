/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.data.model

/**
 * The localized text of one exercise, resolved with field-level English fallback.
 *
 * This is the only component that turns a canonical [Exercise] row plus an optional
 * [ExerciseTranslation] into what the athlete sees. It is pure: neither the exercise nor the
 * translation is rewritten, so `exercises.name`, history snapshots, routine templates, AI name
 * matching and the library ownership check all keep their canonical English values.
 *
 * Every display field is decided on its own. A record that translates only `instructions` still
 * gets the English name, category, equipment, target and synergists, and vice versa. A missing,
 * blank, malformed or explicitly untranslated value falls back to the corresponding English
 * column. There is no chain through another locale.
 */
data class ExerciseDisplay(
    /** Localized name, for display only. Never write this back to the database. */
    val name: String,
    val category: String,
    val equipment: String,
    val target: String,
    /** Localized synergist labels, parsed and validated; English list when unusable. */
    val secondaryMuscles: List<String>,
    val instructions: String,
    /**
     * The canonical English name, kept separately for matching, search aliases, predefined
     * routine adoption, history and `DatasetSeeder.libraryNames()`.
     */
    val canonicalName: String,
    /** The locale actually applied, useful for logging and export metadata. */
    val locale: String,
    /** True when at least one display field came from the translation. */
    val isTranslated: Boolean
) {
    /** The `equipment • category` subtitle used by the cards and detail sheet. */
    val subtitle: String get() = listOf(equipment, category)
        .filter { it.isNotBlank() }
        .joinToString(" • ")

    companion object {
        /**
         * @param locale When supplied, a translation carrying a different locale is ignored;
         *   when omitted, the translation's own locale is used, defaulting to English.
         */
        fun from(
            exercise: Exercise,
            translation: ExerciseTranslation?,
            locale: String? = null
        ): ExerciseDisplay {
            val resolvedLocale = locale?.takeIf { it.isNotBlank() }
                ?: translation?.locale?.takeIf { it.isNotBlank() }
                ?: "en"
            val usable = translation?.takeIf {
                it.locale.equals(resolvedLocale, ignoreCase = true)
            }

            fun localized(candidate: String?, english: String): String =
                candidate?.takeIf { it.isNotBlank() } ?: english

            val name = localized(usable?.name, exercise.name)
            val category = localized(usable?.category, exercise.category)
            val equipment = localized(usable?.equipment, exercise.equipment)
            val target = localized(usable?.target, exercise.target)
            val instructions = localized(usable?.instructions, exercise.instructions)
            val muscles = localizedMuscles(usable?.secondaryMuscles, exercise.secondaryMuscleList)

            val translated = usable != null && (
                name != exercise.name ||
                    category != exercise.category ||
                    equipment != exercise.equipment ||
                    target != exercise.target ||
                    instructions != exercise.instructions ||
                    muscles != exercise.secondaryMuscleList
                )

            return ExerciseDisplay(
                name = name,
                category = category,
                equipment = equipment,
                target = target,
                secondaryMuscles = muscles,
                instructions = instructions,
                canonicalName = exercise.name,
                locale = resolvedLocale,
                isTranslated = translated
            )
        }

        /**
         * [Exercise.parseMuscleList] already tolerates malformed JSON without throwing. Empty,
         * whitespace-only and literal `null` elements are additionally discarded so a partially
         * translated array can never render a blank or "null" muscle chip. When nothing usable
         * remains the whole English list is used, not an empty display.
         */
        private fun localizedMuscles(raw: String?, english: List<String>): List<String> {
            if (raw.isNullOrBlank()) return english
            val parsed = Exercise.parseMuscleList(raw)
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.equals("null", ignoreCase = true) }
            return parsed.ifEmpty { english }
        }
    }
}

/** Convenience for callers that hold an exercise and its optional translation. */
fun Exercise.display(translation: ExerciseTranslation?, locale: String? = null): ExerciseDisplay =
    ExerciseDisplay.from(this, translation, locale)
