/*
 * Licensed under the PolyForm Noncommercial License 1.0.0.
 * See LICENSES/POLYFORM-NONCOMMERCIAL-1.0.0.txt.
 *
 * This is new code authored after the repository's 3.0.0 licensing boundary.
 */
package com.example.ui.viewmodel

import com.example.data.ai.AiConfigurationRepository
import com.example.data.ai.AiEndpointValidator
import com.example.data.ai.AiErrorKind
import com.example.data.ai.AiException
import com.example.data.ai.AiModelDescriptor
import com.example.data.ai.AiProviderConfiguration
import com.example.data.ai.AiProviderId
import com.example.data.ai.AiService
import com.example.data.ai.AiToolMode
import com.example.data.model.UserProfile
import com.example.data.repository.FitnessRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger

/**
 * Owns AI provider selection, credential/model persistence, model discovery and connection tests.
 *
 * Conversation and generation orchestration stay in [MainViewModel] for now; this component only
 * owns the provider-configuration surface that Settings consumes.
 */
class AiConfigurationController(
    private val aiService: AiService,
    private val configurationRepository: AiConfigurationRepository,
    private val repository: FitnessRepository,
    private val scope: CoroutineScope,
    private val geminiApiKeyProvider: () -> String,
    private val aiErrorMessageProvider: (Throwable, String) -> String
) {
    val activeAiProvider: StateFlow<AiProviderId> = aiService.activeProviderFlow
        .flowOn(Dispatchers.IO)
        .stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = AiProviderId.GOOGLE
        )

    val aiConfiguration: StateFlow<AiProviderConfiguration> =
        configurationRepository.activeConfigurationFlow
            .flowOn(Dispatchers.IO)
            .stateIn(
                scope = scope,
                started = SharingStarted.Eagerly,
                initialValue = AiProviderConfiguration(provider = AiProviderId.GOOGLE)
            )

    private val _availableModels = MutableStateFlow(
        aiService.knownModels(AiProviderId.GOOGLE)
    )
    val availableModels: StateFlow<List<AiModelDescriptor>> = _availableModels.asStateFlow()

    private val _isLoadingModels = MutableStateFlow(false)
    val isLoadingModels: StateFlow<Boolean> = _isLoadingModels.asStateFlow()

    private val _modelDiscoveryError = MutableStateFlow<String?>(null)
    val modelDiscoveryError: StateFlow<String?> = _modelDiscoveryError.asStateFlow()

    private val modelDiscoveryGeneration = AtomicInteger(0)
    private val modelDiscoveryLock = Any()
    private var modelDiscoveryJob: Job? = null

    private fun modelsFor(configuration: AiProviderConfiguration): List<AiModelDescriptor> {
        val saved = configuration.model.trim().takeIf { it.isNotBlank() }?.let {
            AiModelDescriptor(id = it, displayName = it)
        }
        return (aiService.knownModels(configuration.provider) + listOfNotNull(saved))
            .distinctBy { it.id }
    }

    fun loadAvailableModels() {
        synchronized(modelDiscoveryLock) {
            val generation = modelDiscoveryGeneration.incrementAndGet()
            modelDiscoveryJob?.cancel()
            modelDiscoveryJob = scope.launch(Dispatchers.IO) {
                try {
                    _isLoadingModels.value = true
                    _modelDiscoveryError.value = null
                    val provider = aiService.activeProviderFlow.first()
                    val stored = aiService.configuration(provider)
                    val config = stored.copy(
                        apiKey = stored.apiKey.ifBlank { fallbackApiKey(provider) }
                    )
                    if (config.apiKey.isBlank() && !provider.isCustomEndpoint) {
                        if (generation == modelDiscoveryGeneration.get()) {
                            _availableModels.value = modelsFor(config)
                            _modelDiscoveryError.value =
                                "Add and save an API key for ${provider.displayName} to load its model list."
                        }
                        return@launch
                    }

                    aiService.discoverModels(provider, config).fold(
                        onSuccess = { models ->
                            if (generation == modelDiscoveryGeneration.get()) {
                                _availableModels.value =
                                    (models + modelsFor(config)).distinctBy { it.id }
                                if (models.isEmpty()) {
                                    _modelDiscoveryError.value =
                                        "${provider.displayName} returned an empty model list. You can still " +
                                            "type a model id manually."
                                }
                            }
                        },
                        onFailure = { error ->
                            if (generation == modelDiscoveryGeneration.get()) {
                                _availableModels.value = modelsFor(config)
                                _modelDiscoveryError.value =
                                    aiErrorMessageProvider(error, "The model list")
                            }
                        }
                    )
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    if (generation == modelDiscoveryGeneration.get()) {
                        _modelDiscoveryError.value = aiErrorMessageProvider(e, "The model list")
                    }
                } finally {
                    if (generation == modelDiscoveryGeneration.get()) {
                        _isLoadingModels.value = false
                    }
                }
            }
        }
    }

    fun selectProvider(provider: AiProviderId) {
        scope.launch(Dispatchers.IO) {
            modelDiscoveryGeneration.incrementAndGet()
            modelDiscoveryJob?.cancel()
            aiService.setActiveProvider(provider)
            val config = aiService.configuration(provider)
            _availableModels.value = modelsFor(config)
            _modelDiscoveryError.value = null
            loadAvailableModels()
        }
    }

    fun saveApiKey(apiKey: String) {
        val cleanKey = apiKey.trim()
        scope.launch(Dispatchers.IO) {
            persistApiKey(aiService.activeProviderFlow.first(), cleanKey)
        }
    }

    private suspend fun persistApiKey(provider: AiProviderId, cleanKey: String) {
        // 08-007: the encrypted DataStore slot is the only copy of the credential now.
        aiService.saveApiKey(provider, cleanKey)
    }

    fun saveModel(modelName: String) {
        val cleanModel = modelName.trim().removePrefix("models/")
        scope.launch(Dispatchers.IO) {
            val provider = aiService.activeProviderFlow.first()
            aiService.saveModel(provider, cleanModel)
            if (cleanModel.isNotBlank()) {
                val saved = AiModelDescriptor(id = cleanModel, displayName = cleanModel)
                _availableModels.value = (_availableModels.value + saved).distinctBy { it.id }
            }
        }
    }

    suspend fun validateAndSaveModel(modelName: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            val provider = aiService.activeProviderFlow.first()
            val cleanModel = modelName.trim().removePrefix("models/")
            if (cleanModel.isBlank()) {
                if (provider != AiProviderId.GOOGLE) {
                    return@withContext Result.failure(
                        AiException(
                            AiErrorKind.CONFIGURATION,
                            "Choose a model for ${provider.displayName} before testing."
                        )
                    )
                }
                aiService.saveModel(provider, "")
                return@withContext Result.success(Unit)
            }

            val stored = aiService.configuration(provider)
            val config = stored.copy(
                model = cleanModel,
                apiKey = stored.apiKey.ifBlank { fallbackApiKey(provider) }
            )
            aiService.testConnection(provider, config).fold(
                onSuccess = {
                    aiService.saveModel(provider, cleanModel)
                    val saved = AiModelDescriptor(id = cleanModel, displayName = cleanModel)
                    _availableModels.value = (_availableModels.value + saved).distinctBy { it.id }
                    Result.success(Unit)
                },
                onFailure = { Result.failure(it) }
            )
        }

    suspend fun testConnection(): Result<Unit> = withContext(Dispatchers.IO) {
        val provider = aiService.activeProviderFlow.first()
        val stored = aiService.configuration(provider)
        aiService.testConnection(
            provider,
            stored.copy(apiKey = stored.apiKey.ifBlank { fallbackApiKey(provider) })
        )
    }

    suspend fun saveAndTestConnection(
        apiKey: String,
        baseUrl: String? = null,
        acknowledgeEndpoint: Boolean = false
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val provider = aiService.activeProviderFlow.first()
        var validatedBaseUrl: String? = null
        var alreadyAcknowledged = false
        if (provider.isCustomEndpoint && baseUrl != null) {
            val validated = AiEndpointValidator.validateCustomBaseUrl(baseUrl)
                .getOrElse { return@withContext Result.failure(it) }
            validatedBaseUrl = validated.baseUrl
            // The caller flag alone must never consent to a new endpoint: only an endpoint that
            // is already the acknowledged one in stored state may be re-acknowledged here.
            val storedBefore = aiService.configuration(provider)
            alreadyAcknowledged = acknowledgeEndpoint &&
                validated.baseUrl == storedBefore.acknowledgedEndpoint
        }
        persistApiKey(provider, apiKey.trim())
        if (validatedBaseUrl != null) {
            aiService.saveBaseUrl(validatedBaseUrl)
            if (alreadyAcknowledged) {
                aiService.acknowledgeCustomEndpoint(validatedBaseUrl)
            }
        }
        val stored = aiService.configuration(provider)
        aiService.testConnection(
            provider,
            stored.copy(apiKey = stored.apiKey.ifBlank { fallbackApiKey(provider) })
        )
    }

    fun saveBaseUrl(baseUrl: String, acknowledge: Boolean) {
        scope.launch(Dispatchers.IO) {
            val validated = AiEndpointValidator.validateCustomBaseUrl(baseUrl)
                .getOrElse { return@launch }
            aiService.saveBaseUrl(validated.baseUrl)
            if (acknowledge) {
                aiService.acknowledgeCustomEndpoint(validated.baseUrl)
            } else {
                aiService.clearCustomEndpointAcknowledgement()
            }
        }
    }

    fun acknowledgeCustomEndpoint(baseUrl: String) {
        scope.launch(Dispatchers.IO) {
            val validated = AiEndpointValidator.validateCustomBaseUrl(baseUrl)
                .getOrElse { return@launch }
            aiService.acknowledgeCustomEndpoint(validated.baseUrl)
        }
    }

    fun saveToolMode(mode: AiToolMode) {
        scope.launch(Dispatchers.IO) {
            aiService.saveToolMode(aiService.activeProviderFlow.first(), mode)
        }
    }

    fun resetModelDiscovery() {
        scope.launch(Dispatchers.IO) {
            _availableModels.value =
                aiService.knownModels(aiService.activeProviderFlow.first())
            _modelDiscoveryError.value = null
        }
    }

    fun fallbackApiKey(provider: AiProviderId): String {
        if (provider != AiProviderId.GOOGLE) return ""
        return geminiApiKeyProvider().trim()
    }
}
