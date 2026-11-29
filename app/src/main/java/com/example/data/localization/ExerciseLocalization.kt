/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.data.localization

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import com.example.data.db.AppDatabase
import com.example.data.model.Exercise
import com.example.data.model.ExerciseDisplay
import com.example.data.model.ExerciseTranslation
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.seed.ExerciseTranslationSeeder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * The translated display text for the currently active language.
 *
 * The map is keyed by the dataset [Exercise.sourceId], never the auto-generated [Exercise.id],
 * because the latter changes across installs and restores. A screen that holds an [Exercise] reads
 * only the row for its own source id through [Exercise.localized]; everything else falls back to
 * the canonical English column field by field in [ExerciseDisplay].
 *
 * The default is empty / English so previews, tests and any surface not yet wrapped in the provider
 * keep rendering exactly as before this data existed.
 */
val LocalExerciseTranslations = compositionLocalOf<Map<String, ExerciseTranslation>> { emptyMap() }

/** The active language tag, used to reject a translation row from a different locale. */
val LocalExerciseLocale = compositionLocalOf<String> { "en" }

/**
 * Resolves an exercise into the text the athlete should see, using the ambient locale.
 *
 * This is the only read path screens need. It never writes back to the canonical `exercises` row,
 * so history snapshots, routine templates, AI name matching and the library ownership check keep
 * their English values.
 */
@Composable
fun Exercise.localized(): ExerciseDisplay = ExerciseDisplay.from(
    this,
    LocalExerciseTranslations.current[sourceId],
    LocalExerciseLocale.current
)

/**
 * Activity-scoped bridge between the persisted language, the bundled translation assets and
 * Compose. It owns no state of its own beyond what Room and DataStore already persist: the tag is
 * the single source of truth, the map is observed live, and seeding is an idempotent import.
 */
class ExerciseLocalizationStore(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = UserPreferencesRepository(appContext)

    /**
     * The active canonical language tag. Distinct until changed so a language change triggers
     * exactly one rebind and one seed attempt.
     */
    val activeLocaleTag: Flow<String> = preferences.languageTagFlow.distinctUntilChanged()

    /** Translations for one locale, keyed by dataset source id, observed live from Room. */
    fun translationsFor(localeTag: String): Flow<Map<String, ExerciseTranslation>> = flow {
        // AppDatabase.getInstance opens the database on first use; keep that off the main thread.
        val dao = withContext(Dispatchers.IO) {
            AppDatabase.getInstance(appContext).exerciseTranslationDao()
        }
        emitAll(dao.observeTranslations(localeTag).map { rows ->
            rows.associateBy { it.sourceId }
        })
    }

    /** The current locale's translations, switching automatically when the language changes. */
    val translations: Flow<Map<String, ExerciseTranslation>> =
        activeLocaleTag.flatMapLatest { tag -> translationsFor(tag) }

    /**
     * Imports the bundled asset for [localeTag] once, gated by its persisted translation version.
     * Safe to call on every start and on every language change: a missing asset or an already
     * current version is a normal no-op, and all file/database work runs on [Dispatchers.IO].
     */
    suspend fun ensureSeededFor(localeTag: String) {
        val dao = withContext(Dispatchers.IO) {
            AppDatabase.getInstance(appContext).exerciseTranslationDao()
        }
        ExerciseTranslationSeeder.seed(appContext, dao, localeTag)
    }
}
