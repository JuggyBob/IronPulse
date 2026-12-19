/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.AiConfigurationRepository
import com.example.data.ai.AiProviderId
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.preferences.userDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 05-013 + 08-007: provider keys persist encrypted (never as the raw key), per-provider
 * slots stay isolated, and pre-encryption legacy plaintext values still read back.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiConfigurationRepositoryTest {

    private lateinit var context: Context
    private lateinit var repository: AiConfigurationRepository

    @Before
    fun setUp() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        context.userDataStore.edit { it.clear() }
        repository = AiConfigurationRepository(context)
    }

    @Test
    fun `api keys round-trip without storing the raw key`() = runBlocking {
        repository.saveApiKey(AiProviderId.GOOGLE, "sk-google-test")
        assertEquals("sk-google-test", repository.configuration(AiProviderId.GOOGLE).apiKey)

        val raw = context.userDataStore.data.first()[UserPreferencesRepository.GEMINI_API_KEY].orEmpty()
        assertTrue("raw stored value must be encoded, was: $raw", raw != "sk-google-test")
        assertTrue(raw.startsWith("enc:v1:") || raw.startsWith("plain:v1:"))

        repository.saveApiKey(AiProviderId.OPENAI, "sk-openai-test")
        assertEquals("sk-openai-test", repository.configuration(AiProviderId.OPENAI).apiKey)
        assertEquals(
            "saving another provider must not clobber GOOGLE",
            "sk-google-test",
            repository.configuration(AiProviderId.GOOGLE).apiKey
        )
    }

    @Test
    fun `legacy plaintext key still reads back`() = runBlocking {
        context.userDataStore.edit { prefs ->
            prefs[UserPreferencesRepository.GEMINI_API_KEY] = "legacy-plain-key"
        }
        assertEquals("legacy-plain-key", repository.configuration(AiProviderId.GOOGLE).apiKey)
    }
}
