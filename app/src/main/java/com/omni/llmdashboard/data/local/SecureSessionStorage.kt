package com.omni.llmdashboard.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.omni.llmdashboard.domain.model.LLMProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SecureSessionStorage @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val masterKey: MasterKey by lazy {
        MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
    }

    private val prefs: SharedPreferences by lazy {
        EncryptedSharedPreferences.create(
            context,
            "omni_llm_secure_sessions",
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }

    // ── Cookie persistence ───────────────────────────────────────────────────
    fun saveCookies(provider: LLMProvider, cookies: String) {
        prefs.edit()
            .putString(cookieKey(provider), cookies)
            .putLong(linkedAtKey(provider), System.currentTimeMillis())
            .putBoolean(linkedKey(provider), true)
            .apply()
    }

    fun getCookies(provider: LLMProvider): String? =
        prefs.getString(cookieKey(provider), null)

    fun clearCookies(provider: LLMProvider) {
        prefs.edit()
            .remove(cookieKey(provider))
            .remove(linkedAtKey(provider))
            .putBoolean(linkedKey(provider), false)
            .apply()
    }

    // ── Link status ──────────────────────────────────────────────────────────
    fun isLinked(provider: LLMProvider): Boolean =
        prefs.getBoolean(linkedKey(provider), false)

    fun getLinkedAt(provider: LLMProvider): Long? =
        prefs.getLong(linkedAtKey(provider), -1L).takeIf { it != -1L }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private fun cookieKey(p: LLMProvider) = "cookies_${p.name}"
    private fun linkedKey(p: LLMProvider) = "linked_${p.name}"
    private fun linkedAtKey(p: LLMProvider) = "linked_at_${p.name}"
}
