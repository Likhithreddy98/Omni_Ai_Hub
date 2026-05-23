package com.omni.llmdashboard.data.local

import android.webkit.CookieManager
import android.webkit.WebView
import com.omni.llmdashboard.domain.model.LLMProvider
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Bridges Android's native CookieManager with our EncryptedSharedPreferences store.
 *
 * Key fixes vs original:
 * - captureCookies() now tries ALL domains for the provider (multi-domain capture)
 * - captureWithDelay() should be called after auth to allow cookies to settle
 * - restoreCookies() now injects cookies for ALL provider domains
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
     * Tries multiple domains so we don't miss cross-domain auth cookies.
     * Returns true if at least one domain yielded cookies.
     */
    fun captureCookies(provider: LLMProvider): Boolean {
        val allDomains = provider.cookieDomains()
        val allCookies = allDomains
            .mapNotNull { domain ->
                val raw = nativeCookieManager.getCookie(domain)
                if (!raw.isNullOrBlank()) raw else null
            }
            .joinToString("; ")
            .trim()

        val hasAuthCookie = when (provider) {
            LLMProvider.CHATGPT -> allCookies.contains("next-auth.session-token")
            LLMProvider.CLAUDE -> allCookies.contains("sessionKey")
            LLMProvider.GEMINI -> allCookies.contains("__Secure-1PSID")
        }

        return if (allCookies.isNotBlank() && hasAuthCookie) {
            secureStorage.saveCookies(provider, allCookies)
            nativeCookieManager.flush()
            true
        } else {
            false
        }
    }

    /**
     * Restores persisted cookies into Android's native cookie store so that
     * a headless WebView loading the provider URL is already authenticated.
     * Injects cookies across ALL relevant domains for this provider.
     */
    fun restoreCookies(provider: LLMProvider, webView: WebView) {
        val stored = secureStorage.getCookies(provider) ?: return

        // Enable 3rd party cookies before injection
        nativeCookieManager.setAcceptThirdPartyCookies(webView, true)

        // Inject into every relevant domain
        provider.cookieDomains().forEach { domain ->
            stored.split(";").forEach { segment ->
                val cookie = segment.trim()
                if (cookie.isNotEmpty()) {
                    nativeCookieManager.setCookie(domain, cookie)
                }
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
            provider.cookieDomains().forEach { domain ->
                stored.split(";").forEach { segment ->
                    val name = segment.trim().substringBefore("=")
                    if (name.isNotEmpty()) {
                        nativeCookieManager.setCookie(
                            domain,
                            "$name=; expires=Thu, 01 Jan 1970 00:00:00 GMT; path=/"
                        )
                    }
                }
            }
        }
        secureStorage.clearCookies(provider)
        nativeCookieManager.flush()
    }

    fun isLinked(provider: LLMProvider): Boolean = secureStorage.isLinked(provider)
}
