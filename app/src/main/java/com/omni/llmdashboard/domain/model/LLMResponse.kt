package com.omni.llmdashboard.domain.model

enum class ResponseState {
    IDLE,
    LOADING,
    STREAMING,
    COMPLETE,
    ERROR,
    SESSION_EXPIRED
}

data class LLMResponse(
    val provider: LLMProvider,
    val text: String = "",
    val state: ResponseState = ResponseState.IDLE,
    val error: String? = null,
    val latencyMs: Long = 0L,
    val wordCount: Int = 0
) {
    companion object {
        fun idle(provider: LLMProvider) = LLMResponse(provider = provider)
        fun loading(provider: LLMProvider) = LLMResponse(provider = provider, state = ResponseState.LOADING)
        fun streaming(provider: LLMProvider, text: String, startTime: Long) = LLMResponse(
            provider = provider,
            text = text,
            state = ResponseState.STREAMING,
            latencyMs = System.currentTimeMillis() - startTime,
            wordCount = text.split("\\s+".toRegex()).filter { it.isNotBlank() }.size
        )
        fun complete(provider: LLMProvider, text: String, startTime: Long) = LLMResponse(
            provider = provider,
            text = text,
            state = ResponseState.COMPLETE,
            latencyMs = System.currentTimeMillis() - startTime,
            wordCount = text.split("\\s+".toRegex()).filter { it.isNotBlank() }.size
        )
        fun error(provider: LLMProvider, message: String) = LLMResponse(
            provider = provider,
            state = ResponseState.ERROR,
            error = message
        )
        fun sessionExpired(provider: LLMProvider) = LLMResponse(
            provider = provider,
            state = ResponseState.SESSION_EXPIRED,
            error = "Session expired. Please re-link your account in settings."
        )
    }
}
