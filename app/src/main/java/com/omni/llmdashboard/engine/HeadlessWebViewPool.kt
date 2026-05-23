package com.omni.llmdashboard.engine

import android.content.Context
import com.omni.llmdashboard.data.local.OmniCookieManager
import com.omni.llmdashboard.domain.model.LLMProvider
import com.omni.llmdashboard.engine.scripts.ChatGPTScript
import com.omni.llmdashboard.engine.scripts.ClaudeScript
import com.omni.llmdashboard.engine.scripts.GeminiScript
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages three [WebViewEngine] instances (one per LLM provider) running
 * concurrently in the background. Provides the public API for:
 *
 *  - [initialize] — warm-up all three headless sessions
 *  - [sendPrompt]  — fire the prompt JS concurrently across all three
 *  - [reinitialize] — reload a specific engine after re-linking
 *  - [destroy]     — release all WebView resources
 *
 * The pool is a Hilt Singleton so it persists across screen rotations.
 */
@Singleton
class HeadlessWebViewPool @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val bridgeHandler: JsBridgeHandler,
    private val cookieManager: OmniCookieManager,
) {
    private val poolScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private val engines: MutableMap<LLMProvider, WebViewEngine> = mutableMapOf()

    /** Lazily-get or create an engine for a provider (must run on Main thread). */
    private fun engineFor(provider: LLMProvider): WebViewEngine {
        return engines.getOrPut(provider) {
            WebViewEngine(context, provider, bridgeHandler, cookieManager)
        }
    }

    /**
     * Warms up all three engines by loading their home pages with restored cookies.
     * Safe to call multiple times — idempotent.
     */
    fun initialize() {
        poolScope.launch {
            LLMProvider.entries.map { provider ->
                async(Dispatchers.Main) {
                    val engine = engineFor(provider)
                    if (!engine.isReady) {
                        engine.loadWithSession()
                    }
                }
            }.awaitAll()
        }
    }

    /**
     * Sends [prompt] to all three providers concurrently.
     * Each engine runs independently; one failure does not affect the others.
     */
    fun sendPrompt(prompt: String, activeProviders: Set<LLMProvider> = LLMProvider.entries.toSet()) {
        poolScope.launch {
            activeProviders.map { provider ->
                async(Dispatchers.Main) {
                    runCatching {
                        bridgeHandler.markQueryStart(provider)
                        bridgeHandler.emitLoading(provider)

                        val engine = engineFor(provider)

                        // If session is expired, don't attempt injection
                        if (engine.isSessionExpired) {
                            bridgeHandler.emitError(
                                provider,
                                "Session expired. Please re-link your account in settings."
                            )
                            return@async
                        }

                        val script = buildScript(provider, prompt)
                        engine.injectScript(script)
                    }.onFailure { e ->
                        bridgeHandler.emitError(provider, e.message ?: "Unknown engine error")
                    }
                }
            }.awaitAll()
        }
    }

    /** Rebuilds a single engine (e.g. after re-linking an account). */
    fun reinitialize(provider: LLMProvider) {
        poolScope.launch(Dispatchers.Main) {
            engines[provider]?.destroy()
            engines.remove(provider)
            val fresh = engineFor(provider)
            fresh.loadWithSession()
        }
    }

    /** Exposes WebView references so Compose can attach them to the layout hierarchy. */
    fun getWebView(provider: LLMProvider) = engineFor(provider).webView

    fun isEngineReady(provider: LLMProvider): Boolean =
        engines[provider]?.isReady == true

    fun isSessionExpired(provider: LLMProvider): Boolean =
        engines[provider]?.isSessionExpired == true

    private fun buildScript(provider: LLMProvider, prompt: String): String = when (provider) {
        LLMProvider.CHATGPT -> ChatGPTScript.buildScript(prompt)
        LLMProvider.CLAUDE  -> ClaudeScript.buildScript(prompt)
        LLMProvider.GEMINI  -> GeminiScript.buildScript(prompt)
    }

    fun destroy() {
        engines.values.forEach { it.destroy() }
        engines.clear()
    }
}
