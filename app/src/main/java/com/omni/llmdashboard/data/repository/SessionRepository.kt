package com.omni.llmdashboard.data.repository

import com.omni.llmdashboard.data.local.OmniCookieManager
import com.omni.llmdashboard.data.local.SecureSessionStorage
import com.omni.llmdashboard.domain.model.LLMProvider
import com.omni.llmdashboard.domain.model.SessionState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SessionRepository @Inject constructor(
    private val secureStorage: SecureSessionStorage,
    private val cookieManager: OmniCookieManager
) {
    // Observable session state for each provider
    private val _sessions = MutableStateFlow(
        LLMProvider.values().associate { provider ->
            provider to SessionState(
                provider = provider,
                isLinked = secureStorage.isLinked(provider),
                cookieSnapshot = secureStorage.getCookies(provider),
                linkedAt = secureStorage.getLinkedAt(provider)
            )
        }
    )
    val sessions: Flow<Map<LLMProvider, SessionState>> = _sessions.asStateFlow()

    fun getSession(provider: LLMProvider): SessionState =
        _sessions.value[provider] ?: SessionState(provider = provider)

    fun refreshSession(provider: LLMProvider) {
        val current = _sessions.value.toMutableMap()
        current[provider] = SessionState(
            provider = provider,
            isLinked = secureStorage.isLinked(provider),
            cookieSnapshot = secureStorage.getCookies(provider),
            linkedAt = secureStorage.getLinkedAt(provider)
        )
        _sessions.value = current
    }

    fun unlinkSession(provider: LLMProvider) {
        cookieManager.clearSession(provider)
        val current = _sessions.value.toMutableMap()
        current[provider] = SessionState(provider = provider, isLinked = false)
        _sessions.value = current
    }

    fun isAnyProviderLinked(): Boolean =
        LLMProvider.values().any { secureStorage.isLinked(it) }
}
