package com.omni.llmdashboard.engine

import android.webkit.JavascriptInterface
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.omni.llmdashboard.domain.model.LLMProvider
import com.omni.llmdashboard.domain.model.LLMResponse
import com.omni.llmdashboard.domain.model.ResponseState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * JavaScript ↔ Kotlin bridge.
 *
 * Registered on each WebView as: window.OmniAndroidBridge
 *
 * Every JS postMessage arrives at [onMessage], is parsed from JSON,
 * and emitted on the [responseFlow] SharedFlow for the ViewModel to collect.
 */
@Singleton
class JsBridgeHandler @Inject constructor() {

    private val gson = Gson()

    private val _responseFlow = MutableSharedFlow<LLMResponse>(
        replay = 1,
        extraBufferCapacity = 64
    )
    val responseFlow: SharedFlow<LLMResponse> = _responseFlow.asSharedFlow()

    // Prompt start times keyed by provider (for latency calculation)
    private val startTimes = mutableMapOf<LLMProvider, Long>()

    fun markQueryStart(provider: LLMProvider) {
        startTimes[provider] = System.currentTimeMillis()
    }

    @JavascriptInterface
    fun onMessage(jsonString: String) {
        try {
            val obj: JsonObject = gson.fromJson(jsonString, JsonObject::class.java)
            val providerName = obj.get("provider")?.asString ?: return
            val type = obj.get("type")?.asString ?: return
            val data = obj.get("data")?.asString ?: ""

            val provider = LLMProvider.values().firstOrNull { it.name == providerName } ?: return
            val startTime = startTimes[provider] ?: System.currentTimeMillis()

            val response = when (type) {
                "LOADING" -> LLMResponse.loading(provider)
                "STREAMING" -> LLMResponse.streaming(provider, data, startTime)
                "COMPLETE" -> LLMResponse.complete(provider, data, startTime)
                "SESSION_EXPIRED" -> LLMResponse.sessionExpired(provider)
                "ERROR" -> LLMResponse.error(provider, data)
                else -> null
            }

            response?.let { _responseFlow.tryEmit(it) }

        } catch (e: Exception) {
            // Silently swallow malformed bridge messages
        }
    }

    fun emitLoading(provider: LLMProvider) {
        _responseFlow.tryEmit(LLMResponse.loading(provider))
    }

    fun emitError(provider: LLMProvider, message: String) {
        _responseFlow.tryEmit(LLMResponse.error(provider, message))
    }
}
