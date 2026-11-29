/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import com.example.data.locale.AppLanguage
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.preferences.userDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Persistence, default and independence of the language preference. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LanguagePreferencesTest {

    private lateinit var context: Context
    private lateinit var repo: UserPreferencesRepository

    @Before
    fun setUp() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        repo = UserPreferencesRepository(context)
        // DataStore is process-wide under Robolectric; start every test from a clean install.
        repo.clearAllPreferences()
    }

    @Test
    fun `a fresh install uses English`() = runBlocking {
        assertEquals(AppLanguage.DEFAULT_TAG, repo.languageTagFlow.first())
        assertEquals(AppLanguage.DEFAULT_TAG, repo.appSettingsFlow.first().languageTag)
    }

    @Test
    fun `all eight tags round trip through a fresh repository`() = runBlocking {
        AppLanguage.entries.forEach { language ->
            repo.setLanguageTag(language.tag)
            assertEquals(language.tag, repo.languageTagFlow.first())
            assertEquals(language.tag, repo.appSettingsFlow.first().languageTag)
            assertEquals(language.tag, UserPreferencesRepository(context).languageTagFlow.first())
        }
    }

    @Test
    fun `changing language does not touch weight unit week start or effort display`() = runBlocking {
        repo.setWeightUnit("lb")
        repo.setWeekStartsOnMonday(false)
        repo.setEffortDisplay(com.example.data.model.EffortDisplay.RPE)

        repo.setLanguageTag(AppLanguage.JAPANESE.tag)

        assertEquals(AppLanguage.JAPANESE.tag, repo.languageTagFlow.first())
        assertEquals("lb", repo.appSettingsFlow.first().unit)
        assertFalse(repo.appSettingsFlow.first().weekStartsOnMonday)
        assertEquals(com.example.data.model.EffortDisplay.RPE, repo.appSettingsFlow.first().effortDisplay)
        assertTrue(repo.preferredUnitFlow.first().isNotBlank())
    }

    @Test
    fun `an invalid stored tag falls back to English rather than crashing`() = runBlocking {
        context.userDataStore.edit { it[UserPreferencesRepository.LANGUAGE_TAG] = "klingon" }
        assertEquals(AppLanguage.DEFAULT_TAG, repo.languageTagFlow.first())
        assertEquals(AppLanguage.DEFAULT_TAG, repo.appSettingsFlow.first().languageTag)
    }

    @Test
    fun `delete app data resets the language`() = runBlocking {
        repo.setLanguageTag(AppLanguage.GERMAN.tag)
        assertEquals(AppLanguage.GERMAN.tag, repo.languageTagFlow.first())

        repo.clearAllPreferences()

        assertEquals(AppLanguage.DEFAULT_TAG, repo.languageTagFlow.first())
        assertEquals(AppLanguage.DEFAULT_TAG, repo.appSettingsFlow.first().languageTag)
        assertEquals("kg", repo.appSettingsFlow.first().unit)
    }
}
