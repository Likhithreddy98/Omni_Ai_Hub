package com.omni.llmdashboard.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.omni.llmdashboard.data.local.HistoryRepository
import com.omni.llmdashboard.data.repository.SessionRepository
import com.omni.llmdashboard.domain.model.HistoryItem
import com.omni.llmdashboard.domain.model.LLMProvider
import com.omni.llmdashboard.domain.model.LLMResponse
import com.omni.llmdashboard.domain.model.ResponseState
import com.omni.llmdashboard.engine.HeadlessWebViewPool
import com.omni.llmdashboard.engine.JsBridgeHandler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val promptText: String = "",
    val responses: Map<LLMProvider, LLMResponse> = LLMProvider.values()
        .associateWith { LLMResponse.idle(it) },
    val isSubmitting: Boolean = false,
    val promptHistory: List<String> = emptyList(),
    val selectedTab: Int = 0         // 0=All, 1=ChatGPT, 2=Claude, 3=Gemini
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val webViewPool: HeadlessWebViewPool,
    private val bridgeHandler: JsBridgeHandler,
    private val sessionRepository: SessionRepository,
    private val historyRepository: HistoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    // Observe sessions so we know which providers are linked
    val sessions = sessionRepository.sessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    init {
        collectBridgeResponses()
        webViewPool.initialize()
    }

    // ── Prompt input ──────────────────────────────────────────────────────
    fun onPromptChange(text: String) {
        _uiState.update { it.copy(promptText = text) }
    }

    // ── Send prompt ───────────────────────────────────────────────────────
    fun sendPrompt() {
        val prompt = _uiState.value.promptText.trim()
        if (prompt.isBlank()) return

        val linkedProviders = LLMProvider.values()
            .filter { sessionRepository.getSession(it).isLinked }
            .toSet()

        if (linkedProviders.isEmpty()) {
            // Notify user — no accounts linked
            _uiState.update {
                it.copy(
                    responses = LLMProvider.values().associateWith { p ->
                        LLMResponse.error(p, "No accounts linked. Go to Settings to link your accounts.")
                    }
                )
            }
            return
        }

        // Reset responses to LOADING state for linked providers
        _uiState.update { state ->
            state.copy(
                isSubmitting = true,
                promptHistory = (state.promptHistory + prompt).takeLast(50),
                responses = LLMProvider.values().associateWith { p ->
                    if (p in linkedProviders) LLMResponse.loading(p)
                    else LLMResponse.error(p, "Account not linked.")
                }
            )
        }

        webViewPool.sendPrompt(prompt, linkedProviders)
    }

    // ── Tab selection ─────────────────────────────────────────────────────
    fun onTabSelected(index: Int) {
        _uiState.update { it.copy(selectedTab = index) }
    }

    // ── Collect JS bridge stream ──────────────────────────────────────────
    private fun collectBridgeResponses() {
        viewModelScope.launch {
            bridgeHandler.responseFlow.collect { response ->
                _uiState.update { state ->
                    val updated = state.responses.toMutableMap()
                    updated[response.provider] = response

                    // Mark submitting false once all active providers complete or error
                    val allDone = updated.values.all { r ->
                        r.state in listOf(
                            ResponseState.COMPLETE,
                            ResponseState.ERROR,
                            ResponseState.SESSION_EXPIRED,
                            ResponseState.IDLE
                        )
                    }

                    if (state.isSubmitting && allDone) {
                        // Persist to history
                        val responsesMap = updated.mapValues { it.value.text }
                        val historyItem = HistoryItem(
                            prompt = state.promptText,
                            responses = responsesMap.mapKeys { it.key.name }
                        )
                        historyRepository.saveHistoryItem(historyItem)
                    }

                    state.copy(
                        responses = updated,
                        isSubmitting = if (allDone) false else state.isSubmitting
                    )
                }
            }
        }
    }

    // ── Clear all responses ───────────────────────────────────────────────
    fun clearResponses() {
        _uiState.update { state ->
            state.copy(
                promptText = "",
                responses = LLMProvider.values().associateWith { LLMResponse.idle(it) },
                isSubmitting = false
            )
        }
    }

    // ── Re-init a specific engine after re-linking ───────────────────────
    fun reinitializeProvider(provider: LLMProvider) {
        webViewPool.reinitialize(provider)
    }

    override fun onCleared() {
        super.onCleared()
        // Pool is a Singleton — do NOT destroy it here; it outlives this ViewModel
    }
}
