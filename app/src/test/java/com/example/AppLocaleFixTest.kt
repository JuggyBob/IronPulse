package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.locale.AppLanguage
import com.example.data.locale.AppLocale
import com.example.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

/**
 * F6a additions for 22-018 (java-side paths): persisted-tag reading, corrupt
 * tag reconciliation, and the wrapPersisted background-entry seam on SDK 36.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppLocaleFixTest {

    private lateinit var context: Context
    private lateinit var repo: UserPreferencesRepository
    private lateinit var originalLocale: Locale

    @Before
    fun setUp() = runBlocking {
        originalLocale = Locale.getDefault()
        context = ApplicationProvider.getApplicationContext()
        repo = UserPreferencesRepository(context)
        repo.clearAllPreferences()
    }

    @After
    fun tearDown() {
        Locale.setDefault(originalLocale)
    }

    @Test
    fun wrapPersistedAppliesThePersistedGermanLanguage() = runBlocking {
        repo.setLanguageTag(AppLanguage.GERMAN.tag)
        val wrapped = AppLocale.wrapPersisted(context)
        assertEquals(AppLanguage.GERMAN, AppLocale.languageFromConfig(wrapped))
    }

    @Test
    fun persistedTagBlockingReturnsTheStoredTag() = runBlocking {
        repo.setLanguageTag(AppLanguage.FRENCH.tag)
        assertEquals(AppLanguage.FRENCH.tag, AppLocale.persistedTagBlocking(context))
    }

    @Test
    fun corruptPersistedTagReconcilesToEnglishDefault() = runBlocking {
        repo.setLanguageTag("xx-not-a-real-language")
        val resolved = AppLocale.reconcileOnStartup(context)
        assertEquals(AppLanguage.DEFAULT, resolved)
        assertEquals(AppLanguage.DEFAULT_TAG, repo.languageTagFlow.first())
    }

    @Test
    fun wrapPersistedWithCorruptTagFallsBackToDefaultLanguage() = runBlocking {
        repo.setLanguageTag("bogus-tag")
        val wrapped = AppLocale.wrapPersisted(context)
        assertEquals(AppLanguage.DEFAULT, AppLocale.languageFromConfig(wrapped))
    }

    @Test
    fun wrapCarriesSimplifiedChineseTagExactly() {
        val wrapped = AppLocale.wrap(context, AppLanguage.SIMPLIFIED_CHINESE)
        val locale = wrapped.resources.configuration.locales[0]
        assertEquals("zh-CN", locale.toLanguageTag())
        assertEquals(
            AppLanguage.SIMPLIFIED_CHINESE,
            AppLocale.languageFromConfig(wrapped)
        )
    }
}
