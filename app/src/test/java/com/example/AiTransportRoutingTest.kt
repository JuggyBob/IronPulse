package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.AiConfigurationRepository
import com.example.data.ai.AiConversationEngine
import com.example.data.ai.AiDataAccess
import com.example.data.ai.AiErrorKind
import com.example.data.ai.AiException
import com.example.data.ai.AiMessage
import com.example.data.ai.AiProvider
import com.example.data.ai.AiProviderConfiguration
import com.example.data.ai.AiProviderId
import com.example.data.ai.AiProviderRegistry
import com.example.data.ai.AiRequest
import com.example.data.ai.AiResponse
import com.example.data.ai.AiRole
import com.example.data.ai.AiRoutineSchedule
import com.example.data.ai.AiService
import com.example.data.ai.AiToolDispatcher
import com.example.data.ai.AiToolRegistry
import com.example.data.ai.AiWorkoutSearchPage
import com.example.data.ai.ExerciseListPage
import com.example.data.model.Exercise
import com.example.data.model.SavedRoutine
import com.example.data.model.SessionWithSets
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Credential routing (14-010): fixed providers must never send a key or prompt to a stale
 * custom endpoint left in configuration, and a custom endpoint may be used only after the
 * athlete acknowledged that exact normalized endpoint.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiTransportRoutingTest {

    private lateinit var configurationRepository: AiConfigurationRepository

    private class ScriptedProvider : AiProvider {
        override val id: AiProviderId = AiProviderId.CUSTOM_OPENAI

        override fun resolveBaseUrl(config: AiProviderConfiguration): Result<String> =
            Result.success("https://example.test/v1")

        override suspend fun listModels(
            config: AiProviderConfiguration
        ): Result<List<com.example.data.ai.AiModelDescriptor>> = Result.success(emptyList())

        override suspend fun testConnection(config: AiProviderConfiguration): Result<Unit> =
            Result.success(Unit)

        override suspend fun generate(request: AiRequest): Result<AiResponse> =
            Result.success(AiResponse(text = "Consent ok."))
    }

    private object EmptyDataAccess : AiDataAccess {
        override suspend fun searchExercises(query: String, limit: Int): List<Exercise> = emptyList()
        override suspend fun getExerciseById(id: Long): Exercise? = null
        override suspend fun getExerciseByName(name: String): Exercise? = null
        override suspend fun listExercises(
            category: String?,
            equipment: String?,
            limit: Int,
            offset: Int
        ): ExerciseListPage = ExerciseListPage(emptyList(), 0)
        override suspend fun allExercises(): List<Exercise> = emptyList()
        override suspend fun getRoutineById(id: Long): SavedRoutine? = null
        override suspend fun listRoutines(): List<SavedRoutine> = emptyList()
        override suspend fun recentWorkouts(
            fromMillis: Long?,
            toMillis: Long?,
            exerciseName: String?,
            limit: Int,
            offset: Int
        ): AiWorkoutSearchPage = AiWorkoutSearchPage(emptyList(), 0)
        override suspend fun exerciseHistory(
            exerciseName: String,
            fromMillis: Long?,
            toMillis: Long?,
            limit: Int
        ): List<SessionWithSets> = emptyList()
        override suspend fun currentRoutineSchedule(): AiRoutineSchedule? = null
    }

    @Before
    fun setUp() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        configurationRepository = AiConfigurationRepository(context)
        configurationRepository.clearAll()
    }

    @Test
    fun `fixed providers ignore a stale custom base URL`() {
        val stale = AiProviderConfiguration(
            provider = AiProviderId.OPENAI,
            apiKey = "test-key",
            model = "test-model",
            baseUrl = "https://stale.example.test/v1"
        )
        assertEquals(
            "https://api.openai.com/v1",
            AiProviderRegistry.provider(AiProviderId.OPENAI).resolveBaseUrl(stale).getOrThrow()
        )
        assertEquals(
            "https://openrouter.ai/api/v1",
            AiProviderRegistry.provider(AiProviderId.OPENROUTER)
                .resolveBaseUrl(stale.copy(provider = AiProviderId.OPENROUTER)).getOrThrow()
        )
        assertEquals(
            "https://api.x.ai/v1",
            AiProviderRegistry.provider(AiProviderId.XAI)
                .resolveBaseUrl(stale.copy(provider = AiProviderId.XAI)).getOrThrow()
        )
        assertEquals(
            "https://api.anthropic.com/v1",
            AiProviderRegistry.provider(AiProviderId.ANTHROPIC)
                .resolveBaseUrl(stale.copy(provider = AiProviderId.ANTHROPIC)).getOrThrow()
        )
    }

    @Test
    fun `the custom provider resolves only its own validated endpoint`() {
        val custom = AiProviderRegistry.provider(AiProviderId.CUSTOM_OPENAI)
        val resolved = custom.resolveBaseUrl(
            AiProviderConfiguration(
                provider = AiProviderId.CUSTOM_OPENAI,
                baseUrl = "https://example.test"
            )
        ).getOrThrow()
        assertEquals("https://example.test/v1", resolved)

        val rejected = custom.resolveBaseUrl(
            AiProviderConfiguration(
                provider = AiProviderId.CUSTOM_OPENAI,
                baseUrl = "http://example.test/v1"
            )
        )
        assertTrue("plain HTTP to a remote custom host must be rejected", rejected.isFailure)
    }

    @Test
    fun `an unacknowledged custom endpoint is refused until the athlete confirms it`() = runBlocking {
        configurationRepository.setActiveProvider(AiProviderId.CUSTOM_OPENAI)
        configurationRepository.saveModel(AiProviderId.CUSTOM_OPENAI, "test-model")
        configurationRepository.saveApiKey(AiProviderId.CUSTOM_OPENAI, "test-key")
        configurationRepository.saveBaseUrl("https://example.test/v1")

        val provider = ScriptedProvider()
        val service = AiService(
            configurationRepository = configurationRepository,
            dataAccess = EmptyDataAccess,
            engine = AiConversationEngine(
                dispatcher = AiToolDispatcher(AiToolRegistry(EmptyDataAccess)),
                providerResolver = { provider }
            ),
            providerResolver = { provider }
        )

        suspend fun completeOrError(): Result<String> = runCatching {
            service.complete(
                systemInstruction = "coach",
                messages = listOf(AiMessage(AiRole.USER, "hello")),
                enableTools = false,
                provider = AiProviderId.CUSTOM_OPENAI
            ).text
        }

        // No acknowledgement yet: the consent gate must stop the request before the provider.
        val refused = completeOrError()
        assertTrue(refused.isFailure)
        val refusal = refused.exceptionOrNull() as? AiException
        assertEquals(AiErrorKind.CONSENT_REQUIRED, refusal?.kind)

        // Acknowledging the exact endpoint lets the same request through.
        configurationRepository.acknowledgeCustomEndpoint("https://example.test/v1")
        assertEquals("Consent ok.", completeOrError().getOrThrow())

        // Pointing the same stored acknowledgement at a different endpoint revokes it again.
        configurationRepository.saveBaseUrl("https://other.example.test/v1")
        val refusedAgain = completeOrError()
        assertTrue(refusedAgain.isFailure)
        assertEquals(
            AiErrorKind.CONSENT_REQUIRED,
            (refusedAgain.exceptionOrNull() as? AiException)?.kind
        )
        Unit
    }
}