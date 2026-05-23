package com.omni.llmdashboard.domain.model

import androidx.compose.ui.graphics.Color

enum class LLMProvider(
    val displayName: String,
    val loginUrl: String,
    val baseUrl: String,
    val successUrlPattern: String,
    val brandColor: Long,
    val iconChar: String
) {
    CHATGPT(
        displayName = "ChatGPT",
        loginUrl = "https://chatgpt.com/auth/login",
        baseUrl = "https://chatgpt.com",
        successUrlPattern = "chatgpt.com/?",
        brandColor = 0xFF10A37F,
        iconChar = "G"
    ),
    CLAUDE(
        displayName = "Claude",
        loginUrl = "https://claude.ai/login",
        baseUrl = "https://claude.ai",
        successUrlPattern = "claude.ai/new",
        brandColor = 0xFFCC785C,
        iconChar = "C"
    ),
    GEMINI(
        displayName = "Gemini",
        loginUrl = "https://accounts.google.com/ServiceLogin?service=gemini",
        baseUrl = "https://gemini.google.com",
        successUrlPattern = "gemini.google.com/app",
        brandColor = 0xFF4285F4,
        iconChar = "✦"
    );

    fun brandColorCompose() = Color(brandColor)
}
