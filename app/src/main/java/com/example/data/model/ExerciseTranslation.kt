package com.example.data.model

import androidx.room.Entity
import androidx.room.Index

/**
 * A translated set of display text for one built-in exercise in one locale.
 *
 * This table is purely additive: the canonical English row in `exercises` keeps every
 * stable identifier, matching key and history snapshot byte for byte. A translation
 * never rewrites it, and a missing or partial translation simply falls back to the
 * English column field by field at read time.
 *
 * The composite primary key is the dataset record id plus the locale, never the
 * auto-generated [Exercise.id]: that id changes across installs and restores, while
 * [Exercise.sourceId] is the durable join key back to the bundled dataset. Keeping the
 * locale in the key also means every language can be imported, versioned and deleted
 * independently without evicting another language's text.
 *
 * [translationVersion] is deliberately separate from `DatasetSeeder.DATASET_VERSION`.
 * Reseeding the English catalog must not erase translated display text, and refreshing
 * translations must not rewrite the English dataset.
 */
@Entity(
    tableName = "exercise_translations",
    primaryKeys = ["sourceId", "locale"],
    // The composite key already indexes sourceId first. Queries for one locale (the
    // only read path at runtime) filter on locale alone, so it needs its own index.
    indices = [Index(value = ["locale"])]
)
data class ExerciseTranslation(
    /** The dataset record id ("0001"), matching [Exercise.sourceId]. */
    val sourceId: String,
    /**
     * BCP-47 / Android resource qualifier form: `de`, `fr`, `it`, `zh-CN`, `ja`,
     * `pt-BR`, `es`. Stored as the exact qualifier so it can be used directly when
     * resolving a locale-specific asset or display value.
     */
    val locale: String,
    /** Translated exercise name, used for display only; the English name stays canonical. */
    val name: String,
    /** Translated muscle-group chip label; the stored key stays canonical English. */
    val category: String,
    /** Translated equipment label. */
    val equipment: String,
    /** Translated primary muscle label; the stored canonical vocabulary is unchanged. */
    val target: String,
    /**
     * Translated synergist muscles as a JSON array string, stored in exactly the same
     * shape as [Exercise.secondaryMuscles] so the same parser reads both.
     */
    val secondaryMuscles: String = "[]",
    /** Translated coaching paragraph, split into steps at display time. */
    val instructions: String = "",
    /** Import version for this translation set, independent of the English dataset version. */
    val translationVersion: Int = 0
)
