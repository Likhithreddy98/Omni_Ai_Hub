package com.omni.llmdashboard.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.omni.llmdashboard.data.repository.SessionRepository
import com.omni.llmdashboard.domain.model.LLMProvider
import com.omni.llmdashboard.domain.model.SessionState
import com.omni.llmdashboard.engine.HeadlessWebViewPool
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val pendingAuthProvider: LLMProvider? = null,  // provider whose auth overlay is open
    val unlinkConfirmProvider: LLMProvider? = null // provider pending unlink confirmation
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val sessionRepository: SessionRepository,
    private val webViewPool: HeadlessWebViewPool
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    val sessions: StateFlow<Map<LLMProvider, SessionState>> = sessionRepository.sessions
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            LLMProvider.values().associateWith { SessionState(it) }
        )

    // ── Open auth overlay for the given provider ──────────────────────────
    fun startLinking(provider: LLMProvider) {
        _uiState.update { it.copy(pendingAuthProvider = provider) }
    }

    // ── Called by AuthOverlayScreen when login is detected ───────────────
    fun onAuthSuccess(provider: LLMProvider) {
        sessionRepository.refreshSession(provider)
        webViewPool.reinitialize(provider)
        _uiState.update { it.copy(pendingAuthProvider = null) }
    }

    // ── Called if the user closes the overlay without completing auth ─────
    fun onAuthCancelled() {
        _uiState.update { it.copy(pendingAuthProvider = null) }
    }

    // ── Unlink confirmation flow ──────────────────────────────────────────
    fun requestUnlink(provider: LLMProvider) {
        _uiState.update { it.copy(unlinkConfirmProvider = provider) }
    }

    fun confirmUnlink() {
        val provider = _uiState.value.unlinkConfirmProvider ?: return
        viewModelScope.launch {
            sessionRepository.unlinkSession(provider)
            webViewPool.reinitialize(provider)
        }
        _uiState.update { it.copy(unlinkConfirmProvider = null) }
    }

    fun dismissUnlinkDialog() {
        _uiState.update { it.copy(unlinkConfirmProvider = null) }
    }
}
