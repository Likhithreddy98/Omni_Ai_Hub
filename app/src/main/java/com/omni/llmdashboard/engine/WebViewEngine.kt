package com.omni.llmdashboard.engine

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.omni.llmdashboard.data.local.OmniCookieManager
import com.omni.llmdashboard.domain.model.LLMProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Wraps a single [WebView] instance configured for headless, authenticated scraping.
 *
 * Responsibilities:
 * - Restore saved session cookies before loading the provider's base URL
 * - Expose [injectScript] to fire JavaScript into the page
 * - Detect session-expiry redirects and report them to the bridge
 * - Provide [destroy] for explicit resource cleanup
 */
class WebViewEngine(
    context: Context,
    val provider: LLMProvider,
    private val bridgeHandler: JsBridgeHandler,
    private val cookieManager: OmniCookieManager
) {
    private val engineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    val webView: WebView = WebView(context)

    var isReady: Boolean = false
        private set

    var isSessionExpired: Boolean = false
        private set

    init {
        configureWebView()
        attachBridgeAndClient()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun configureWebView() {
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            setSupportMultipleWindows(false)
            loadsImagesAutomatically = false       // save memory — we don't need images
            blockNetworkImage = true               // further reduce bandwidth
            cacheMode = WebSettings.LOAD_DEFAULT
            userAgentString = DESKTOP_USER_AGENT   // desktop UA for full site layout
            mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        }
        // Hardware acceleration is set at the Activity level via manifest
        webView.setLayerType(WebView.LAYER_TYPE_HARDWARE, null)
    }

    private fun attachBridgeAndClient() {
        // Register the JS ↔ Kotlin interface
        webView.addJavascriptInterface(bridgeHandler, "OmniAndroidBridge")

        webView.webViewClient = object : WebViewClient() {

            override fun onPageFinished(view: WebView, url: String) {
                super.onPageFinished(view, url)
                val isLoginPage = LOGIN_PATTERNS.any { url.contains(it, ignoreCase = true) }
                if (isLoginPage) {
                    isSessionExpired = true
                    bridgeHandler.emitError(
                        provider,
                        "Session expired. Please re-link your account in settings."
                    )
                } else {
                    isReady = true
                    isSessionExpired = false
                }
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError
            ) {
                if (request.isForMainFrame) {
                    bridgeHandler.emitError(
                        provider,
                        "Network error (${error.errorCode}): ${error.description}"
                    )
                }
            }
        }
    }

    /**
     * Loads the provider home page with restored session cookies.
     * Call this once during initialisation to "warm up" the headless session.
     */
    fun loadWithSession() {
        cookieManager.restoreCookies(provider, webView)
        webView.loadUrl(provider.baseUrl)
    }

    /**
     * Injects the given JavaScript string into the live page.
     * Automatically waits up to [maxWaitMs] for [isReady] before injecting.
     */
    fun injectScript(script: String, maxWaitMs: Long = 8_000L) {
        engineScope.launch {
            val deadline = System.currentTimeMillis() + maxWaitMs
            while (!isReady && System.currentTimeMillis() < deadline) {
                delay(200)
            }
            if (!isReady) {
                bridgeHandler.emitError(provider, "Page not ready after ${maxWaitMs}ms timeout.")
                return@launch
            }
            webView.evaluateJavascript(script, null)
        }
    }

    /**
     * Releases WebView resources. Call when the app goes to background for extended period.
     */
    fun destroy() {
        isReady = false
        webView.stopLoading()
        webView.clearCache(false)
        webView.destroy()
    }

    companion object {
        private const val DESKTOP_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
            "AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/124.0.0.0 Safari/537.36"

        private val LOGIN_PATTERNS = listOf(
            "/auth/login", "/login", "accounts.google.com",
            "/ServiceLogin", "/signin", "claude.ai/login"
        )
    }
}
