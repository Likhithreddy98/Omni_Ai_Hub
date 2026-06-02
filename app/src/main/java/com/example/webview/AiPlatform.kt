package com.example.webview

import androidx.compose.ui.graphics.Color

enum class AiPlatform(val title: String, val brandColor: Color, val homeUrl: String, val logoUrl: String, val subTitle: String) {
    CHATGPT("ChatGPT", Color(0xFF10A37F), "https://chatgpt.com/", "https://s2.googleusercontent.com/s2/favicons?domain=chatgpt.com&sz=128", "OpenAI"),
    GEMINI("Gemini", Color(0xFF4285F4), "https://gemini.google.com/app", "https://s2.googleusercontent.com/s2/favicons?domain=gemini.google.com&sz=128", "Google"),
    CLAUDE("Claude", Color(0xFFD97757), "https://claude.ai/new", "https://s2.googleusercontent.com/s2/favicons?domain=claude.ai&sz=128", "Anthropic"),
    PERPLEXITY("Perplexity", Color(0xFF20B8CD), "https://www.perplexity.ai/", "https://s2.googleusercontent.com/s2/favicons?domain=perplexity.ai&sz=128", "Perplexity"),
    DEEPSEEK("DeepSeek", Color(0xFF4B6CF7), "https://chat.deepseek.com/", "https://s2.googleusercontent.com/s2/favicons?domain=deepseek.com&sz=128", "DeepSeek AI");


    companion object {
        fun fromString(title: String): AiPlatform? {
            return values().find { it.title.equals(title, ignoreCase = true) || it.name.equals(title, ignoreCase = true) }
        }
    }
}
