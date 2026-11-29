/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.locale.AppLanguage
import com.example.data.locale.AppLocale
import com.example.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/** Applying and reconciling a persisted tag into Android's locale surfaces. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LanguageLocaleApplyTest {

    private lateinit var context: Context
    private lateinit var repo: UserPreferencesRepository

    @Before
    fun setUp() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        repo = UserPreferencesRepository(context)
        repo.clearAllPreferences()
    }

    @Test
    fun `wrapped context carries the chosen locale`() {
        listOf(
            AppLanguage.GERMAN to "de",
            AppLanguage.SIMPLIFIED_CHINESE to "zh-CN",
            AppLanguage.JAPANESE to "ja",
            AppLanguage.PORTUGUESE_BRAZIL to "pt-BR"
        ).forEach { (language, expectedTag) ->
            val wrapped = AppLocale.wrap(context, language)
            val configuration = wrapped.resources.configuration
            val actualTag = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N) {
                configuration.locales[0].toLanguageTag()
            } else {
                @Suppress("DEPRECATION")
                configuration.locale.toLanguageTag()
            }
            assertEquals(expectedTag, actualTag)
        }
    }

    @Test
    fun `process display locale follows the selection`() {
        val original = Locale.getDefault()
        try {
            AppLocale.setProcessDefault(AppLanguage.JAPANESE)
            assertEquals(Locale.JAPANESE, Locale.getDefault())
            AppLocale.setProcessDefault(AppLanguage.DEFAULT)
            assertEquals(Locale.US, Locale.getDefault())
        } finally {
            Locale.setDefault(original)
        }
    }

    @Test
    fun `reconciliation on a clean install persists the English default`() = runBlocking {
        val resolved = AppLocale.reconcileOnStartup(context)
        assertEquals(AppLanguage.DEFAULT, resolved)
        assertEquals(AppLanguage.DEFAULT_TAG, repo.languageTagFlow.first())
    }

    @Test
    fun `reconciliation keeps an explicit tag and applies it`() = runBlocking {
        repo.setLanguageTag(AppLanguage.FRENCH.tag)
        val resolved = AppLocale.reconcileOnStartup(context)
        assertEquals(AppLanguage.FRENCH, resolved)
        assertEquals(AppLanguage.FRENCH.tag, repo.languageTagFlow.first())
        assertEquals(Locale.FRENCH, Locale.getDefault())
    }
}
