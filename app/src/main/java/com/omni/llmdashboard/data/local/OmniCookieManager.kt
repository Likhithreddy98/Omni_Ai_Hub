package com.omni.llmdashboard.data.local

import android.webkit.CookieManager
import android.webkit.WebView
import com.omni.llmdashboard.domain.model.LLMProvider
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Bridges Android's native CookieManager with our EncryptedSharedPreferences store.
 *
 * Flow:
 *   Auth login completes → [captureCookies] reads native cookies → stored encrypted
 *   Headless WebView loads → [restoreCookies] injects saved cookies into native store
 */
@Singleton
class OmniCookieManager @Inject constructor(
    private val secureStorage: SecureSessionStorage,
) {
    private val nativeCookieManager: CookieManager = CookieManager.getInstance()

    init {
        nativeCookieManager.setAcceptCookie(true)
    }

    /**
     * Called after a successful login in the auth overlay WebView.
     * Reads all cookies for the provider's domain and stores them securely.
     */
    fun captureCookies(provider: LLMProvider): Boolean {
        val rawCookies = nativeCookieManager.getCookie(provider.baseUrl)
        return if (!rawCookies.isNullOrBlank()) {
            secureStorage.saveCookies(provider, rawCookies)
            nativeCookieManager.flush()
            true
        } else false
    }

    /**
     * Restores persisted cookies into Android's native cookie store so that
     * a headless WebView loading the provider URL is already authenticated.
     */
    fun restoreCookies(provider: LLMProvider, webView: WebView) {
        val stored = secureStorage.getCookies(provider) ?: return
        nativeCookieManager.setAcceptThirdPartyCookies(webView, true)

        stored.split(";").forEach { segment ->
            val cookie = segment.trim()
            if (cookie.isNotEmpty()) {
                nativeCookieManager.setCookie(provider.baseUrl, cookie)
                // Also set on the login subdomain for cross-domain auth cookies
                nativeCookieManager.setCookie("https://accounts.google.com", cookie)
            }
        }
        nativeCookieManager.flush()
    }

    /**
     * Wipes both the native cookie store and the encrypted store for a provider.
     */
    fun clearSession(provider: LLMProvider) {
        val stored = secureStorage.getCookies(provider)
        if (stored != null) {
            stored.split(";").forEach { segment ->
                val name = segment.trim().substringBefore("=")
                if (name.isNotEmpty()) {
                    // Set expiry to past to invalidate
                    nativeCookieManager.setCookie(
                        provider.baseUrl,
                        "$name=; expires=Thu, 01 Jan 1970 00:00:00 GMT; path=/"
                    )
                }
            }
        }
        secureStorage.clearCookies(provider)
        nativeCookieManager.flush()
    }

    fun isLinked(provider: LLMProvider): Boolean = secureStorage.isLinked(provider)
}
