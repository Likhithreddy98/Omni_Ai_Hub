package com.omni.llmdashboard.domain.model

import java.util.UUID

data class HistoryItem(
    val id: String = UUID.randomUUID().toString(),
    val timestamp: Long = System.currentTimeMillis(),
    val prompt: String,
    val responses: Map<String, String> // LLMProvider.name to text
)
