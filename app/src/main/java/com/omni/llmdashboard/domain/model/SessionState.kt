package com.omni.llmdashboard.domain.model

data class SessionState(
    val provider: LLMProvider,
    val isLinked: Boolean = false,
    val cookieSnapshot: String? = null,
    val linkedAt: Long? = null
)
