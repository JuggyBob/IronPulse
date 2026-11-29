/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.backup.BackupPreferencesStore
import com.example.data.backup.DashboardSectionV1
import com.example.data.backup.PreferencesSectionV1
import com.example.data.locale.AppLanguage
import com.example.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The language tag is in the backup allowlist, and old archives without it still import. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BackupLanguageRoundTripTest {

    private lateinit var context: Context
    private lateinit var repo: UserPreferencesRepository
    private lateinit var store: BackupPreferencesStore

    @Before
    fun setUp() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        repo = UserPreferencesRepository(context)
        store = BackupPreferencesStore(context)
        repo.clearAllPreferences()
    }

    @Test
    fun `the selected language is included in a backup snapshot`() = runBlocking {
        repo.setLanguageTag(AppLanguage.JAPANESE.tag)
        assertEquals(AppLanguage.JAPANESE.tag, store.readSnapshot().preferences.languageTag)
    }

    @Test
    fun `a backup restores the canonical language tag`() = runBlocking {
        store.apply(
            profile = null,
            preferences = PreferencesSectionV1(languageTag = "de"),
            dashboard = DashboardSectionV1(),
            widgetPhotoPath = null
        )
        assertEquals(AppLanguage.GERMAN.tag, repo.languageTagFlow.first())
        assertEquals(AppLanguage.GERMAN.tag, repo.appSettingsFlow.first().languageTag)
        assertEquals(AppLanguage.GERMAN.tag, store.readSnapshot().preferences.languageTag)
    }

    @Test
    fun `an old archive without a language keeps the default`() = runBlocking {
        repo.setLanguageTag(AppLanguage.SPANISH.tag)
        store.apply(
            profile = null,
            preferences = PreferencesSectionV1(),
            dashboard = DashboardSectionV1(),
            widgetPhotoPath = null
        )
        assertNull(store.readSnapshot().preferences.languageTag)
        assertEquals(AppLanguage.DEFAULT_TAG, repo.languageTagFlow.first())
    }
}
