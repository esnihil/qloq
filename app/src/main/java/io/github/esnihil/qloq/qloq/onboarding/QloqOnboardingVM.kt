package io.github.esnihil.qloq.qloq.onboarding

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.esnihil.qloq.ai.provider.Model
import io.github.esnihil.qloq.ai.provider.ProviderManager
import io.github.esnihil.qloq.ai.provider.ProviderSetting
import io.github.esnihil.qloq.ai.registry.ModelRegistry
import io.github.esnihil.qloq.data.ai.account.AccountLoginStatus
import io.github.esnihil.qloq.data.ai.account.ProviderAccountManager
import io.github.esnihil.qloq.data.ai.account.preserveCredential
import io.github.esnihil.qloq.data.ai.tools.local.LocalToolOption
import io.github.esnihil.qloq.data.datastore.Settings
import io.github.esnihil.qloq.data.datastore.SettingsStore
import io.github.esnihil.qloq.data.datastore.findModelById
import io.github.esnihil.qloq.data.datastore.getCurrentAssistant
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.uuid.Uuid

private const val TAG = "QloqOnboardingVM"

enum class AccountProviderType {
    CHATGPT,
    GROK,
}

data class OnboardingUiState(
    val isConnecting: Boolean = false,
    val connectingProviderId: Uuid? = null,
    val errorMessage: String? = null,
    val connectedProviderId: Uuid? = null,
    val fetchedModels: List<Model> = emptyList(),
    val selectedModel: Model? = null,
)

class QloqOnboardingVM(
    private val settingsStore: SettingsStore,
    private val providerManager: ProviderManager,
    private val accountManager: ProviderAccountManager,
) : ViewModel() {

    val settings: StateFlow<Settings> = settingsStore.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = settingsStore.settingsFlow.value.takeUnless { it.init }
                ?: Settings.dummy(),
        )

    val loginStatus: StateFlow<Map<Uuid, AccountLoginStatus>> = accountManager.loginStatus

    private val _uiState = MutableStateFlow(OnboardingUiState())
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun connectApiKeyProvider(
        providerId: Uuid,
        apiKey: String,
        customBaseUrl: String? = null,
    ) {
        if (_uiState.value.isConnecting) return
        val trimmedKey = apiKey.trim()
        val trimmedBaseUrl = customBaseUrl?.trim()?.takeIf { it.isNotEmpty() }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isConnecting = true,
                    connectingProviderId = providerId,
                    errorMessage = null,
                )
            }
            try {
                var targetProvider: ProviderSetting? = null
                settingsStore.update { latest ->
                    val updatedProviders = latest.providers.map { provider ->
                        if (provider.id != providerId) return@map provider
                        val edited = when (provider) {
                            is ProviderSetting.OpenAI -> provider.copy(
                                apiKey = trimmedKey,
                                baseUrl = trimmedBaseUrl ?: provider.baseUrl,
                                enabled = true,
                            )
                            is ProviderSetting.Claude -> provider.copy(
                                apiKey = trimmedKey,
                                baseUrl = trimmedBaseUrl ?: provider.baseUrl,
                                enabled = true,
                            )
                            is ProviderSetting.Google -> provider.copy(
                                apiKey = trimmedKey,
                                baseUrl = trimmedBaseUrl ?: provider.baseUrl,
                                enabled = true,
                            )
                            is ProviderSetting.Account -> provider.copyProvider(enabled = true)
                        }.preserveCredential(provider)
                        targetProvider = edited
                        edited
                    }
                    latest.copy(providers = updatedProviders)
                }

                val provider = targetProvider
                    ?: error("Provider not found")

                val remoteModels = withContext(Dispatchers.IO) {
                    providerManager.getProviderByType(provider)
                        .listModels(provider.copyProvider(models = emptyList()))
                }

                if (remoteModels.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isConnecting = false,
                            connectingProviderId = null,
                            errorMessage = "Connected, but no models were returned by this provider.",
                        )
                    }
                    return@launch
                }

                val enriched = enrichAndPersistModels(providerId, remoteModels)
                val chosenDefault = pickSensibleDefaultModel(enriched)
                if (chosenDefault != null) {
                    applyDefaultChatModel(chosenDefault)
                }

                _uiState.update {
                    it.copy(
                        isConnecting = false,
                        connectingProviderId = null,
                        errorMessage = null,
                        connectedProviderId = providerId,
                        fetchedModels = enriched,
                        selectedModel = chosenDefault,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "connectApiKeyProvider failed", e)
                _uiState.update {
                    it.copy(
                        isConnecting = false,
                        connectingProviderId = null,
                        errorMessage = e.message ?: e.javaClass.simpleName,
                    )
                }
            }
        }
    }

    fun startAccountSignIn(type: AccountProviderType, context: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(errorMessage = null) }
            val providerId = ensureAccountProvider(type)
            accountManager.startLogin(providerId, context)
        }
    }

    fun cancelAccountSignIn(providerId: Uuid) {
        accountManager.cancelLogin(providerId)
    }

    fun fetchAccountModels(providerId: Uuid) {
        if (_uiState.value.isConnecting) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isConnecting = true,
                    connectingProviderId = providerId,
                    errorMessage = null,
                )
            }
            try {
                val provider = settingsStore.awaitLoaded().providers
                    .find { it.id == providerId } as? ProviderSetting.Account
                    ?: error("Account provider not found")
                if (provider.credential == null) {
                    error("Please sign in first.")
                }

                val remoteModels = withContext(Dispatchers.IO) {
                    val accountQuery = provider.copyProvider(models = emptyList()) as ProviderSetting.Account
                    providerManager.getProviderByType(accountQuery)
                        .listModels(accountQuery)
                }
                if (remoteModels.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            isConnecting = false,
                            connectingProviderId = null,
                            errorMessage = "Signed in, but no models were returned.",
                        )
                    }
                    return@launch
                }

                val enriched = enrichAndPersistModels(providerId, remoteModels)
                val chosenDefault = pickSensibleDefaultModel(enriched)
                if (chosenDefault != null) {
                    applyDefaultChatModel(chosenDefault)
                }

                _uiState.update {
                    it.copy(
                        isConnecting = false,
                        connectingProviderId = null,
                        errorMessage = null,
                        connectedProviderId = providerId,
                        fetchedModels = enriched,
                        selectedModel = chosenDefault,
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "fetchAccountModels failed", e)
                _uiState.update {
                    it.copy(
                        isConnecting = false,
                        connectingProviderId = null,
                        errorMessage = e.message ?: e.javaClass.simpleName,
                    )
                }
            }
        }
    }

    fun selectDefaultModel(model: Model) {
        viewModelScope.launch {
            applyDefaultChatModel(model)
            _uiState.update { it.copy(selectedModel = model) }
        }
    }

    fun toggleLocalTool(option: LocalToolOption, enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.update { latest ->
                val currentAssistant = latest.getCurrentAssistant()
                val updatedTools = if (enabled) {
                    (currentAssistant.localTools + option).distinct()
                } else {
                    currentAssistant.localTools - option
                }
                latest.copy(
                    assistants = latest.assistants.map { assistant ->
                        if (assistant.id == currentAssistant.id) {
                            assistant.copy(localTools = updatedTools)
                        } else {
                            assistant
                        }
                    }
                )
            }
        }
    }

    fun setShowHomeActionCards(show: Boolean) {
        viewModelScope.launch {
            settingsStore.update { latest ->
                latest.copy(
                    displaySetting = latest.displaySetting.copy(showHomeActionCards = show)
                )
            }
        }
    }

    fun completeOnboarding(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            settingsStore.update { latest ->
                latest.copy(hasCompletedOnboarding = true)
            }
            onDone()
        }
    }

    fun skipOnboarding(onDone: () -> Unit = {}) {
        completeOnboarding(onDone)
    }

    private suspend fun ensureAccountProvider(type: AccountProviderType): Uuid {
        var resolvedId: Uuid? = null
        settingsStore.update { latest ->
            val existing = when (type) {
                AccountProviderType.CHATGPT -> latest.providers.filterIsInstance<ProviderSetting.ChatGPT>().firstOrNull()
                AccountProviderType.GROK -> latest.providers.filterIsInstance<ProviderSetting.Grok>().firstOrNull()
            }
            if (existing != null) {
                resolvedId = existing.id
                latest
            } else {
                val created = when (type) {
                    AccountProviderType.CHATGPT -> ProviderSetting.ChatGPT()
                    AccountProviderType.GROK -> ProviderSetting.Grok()
                }
                resolvedId = created.id
                latest.copy(providers = latest.providers + created)
            }
        }
        return checkNotNull(resolvedId)
    }

    private suspend fun enrichAndPersistModels(
        providerId: Uuid,
        remoteModels: List<Model>,
    ): List<Model> {
        var finalModels: List<Model> = emptyList()
        settingsStore.update { latest ->
            latest.copy(
                providers = latest.providers.map { provider ->
                    if (provider.id != providerId) return@map provider
                    val existingByModelId = provider.models.associateBy { it.modelId }
                    val merged = remoteModels
                        .distinctBy { it.modelId }
                        .sortedBy { it.modelId }
                        .map { model ->
                            existingByModelId[model.modelId] ?: model.copy(
                                inputModalities = ModelRegistry.MODEL_INPUT_MODALITIES.getData(model.modelId),
                                outputModalities = ModelRegistry.MODEL_OUTPUT_MODALITIES.getData(model.modelId),
                                abilities = ModelRegistry.MODEL_ABILITIES.getData(model.modelId),
                            )
                        }
                    finalModels = merged
                    provider.copyProvider(
                        enabled = true,
                        models = merged,
                    ).preserveCredential(provider)
                }
            )
        }
        return finalModels
    }

    private suspend fun applyDefaultChatModel(model: Model) {
        settingsStore.update { latest ->
            latest.copy(
                chatModelId = model.id,
                fastModelId = latest.fastModelId.takeIf { latest.findModelById(it) != null } ?: model.id,
                translateModeId = latest.translateModeId.takeIf { latest.findModelById(it) != null } ?: model.id,
            )
        }
    }

    private fun pickSensibleDefaultModel(models: List<Model>): Model? {
        if (models.isEmpty()) return null
        val preferredPatterns = listOf(
            "gpt-4o",
            "gpt-4.1",
            "gpt-5",
            "claude-sonnet",
            "claude-3-7-sonnet",
            "claude-3-5-sonnet",
            "gemini-2.5-flash",
            "gemini-2.0-flash",
            "gemini-2.5-pro",
            "deepseek-chat",
            "grok-3",
            "llama",
            "qwen",
        )
        for (pattern in preferredPatterns) {
            val match = models.firstOrNull { it.modelId.contains(pattern, ignoreCase = true) }
            if (match != null) return match
        }
        return models.first()
    }
}
