package com.omni.llmdashboard.domain.model

import androidx.compose.ui.graphics.Color

enum class LLMProvider(
    val displayName: String,
    val modelSubtitle: String,
    val loginUrl: String,
    val baseUrl: String,
    val successUrlPattern: String,
    val brandColor: Long,
    val brandLightColor: Long,
    val iconChar: String
) {
    CHATGPT(
        displayName = "ChatGPT",
        modelSubtitle = "GPT-4o · OpenAI",
        loginUrl = "https://chatgpt.com/",
        baseUrl = "https://chatgpt.com",
        // Multiple success patterns separated by comma. Match root exactly or paths.
        successUrlPattern = "chatgpt.com/?model=,chatgpt.com/c/,chatgpt.com/#,^https://chatgpt.com/?${'$'}",
        brandColor = 0xFF10A37F,
        brandLightColor = 0xFFE6F7F3,
        iconChar = "GP"
    ),
    CLAUDE(
        displayName = "Claude",
        modelSubtitle = "Sonnet · Anthropic",
        loginUrl = "https://claude.ai/login",
        baseUrl = "https://claude.ai",
        successUrlPattern = "claude.ai/new,claude.ai/chat,claude.ai/?",
        brandColor = 0xFFD97859,
        brandLightColor = 0xFFFBF0EB,
        iconChar = "Cl"
    ),
    GEMINI(
        displayName = "Gemini",
        modelSubtitle = "2.0 Flash · Google",
        // Navigate directly to Gemini — it handles its own auth redirect cleanly
        loginUrl = "https://gemini.google.com/",
        baseUrl = "https://gemini.google.com",
        successUrlPattern = "gemini.google.com/app,gemini.google.com/?,^https://gemini.google.com/?${'$'}",
        brandColor = 0xFF4A8CF7,
        brandLightColor = 0xFFEEF3FE,
        iconChar = "Gm"
    );

    fun brandColorCompose() = Color(brandColor)
    fun brandLightCompose() = Color(brandLightColor)

    /** Extra cookie domains to capture in addition to baseUrl */
    fun cookieDomains(): List<String> = when (this) {
        CHATGPT -> listOf("https://chatgpt.com", "https://auth0.com", "https://openai.com")
        CLAUDE  -> listOf("https://claude.ai", "https://anthropic.com")
        GEMINI  -> listOf("https://gemini.google.com", "https://accounts.google.com", "https://google.com")
    }
}
