package com.omni.llmdashboard.data.local

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.omni.llmdashboard.domain.model.HistoryItem
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HistoryRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("omni_history_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    private val _historyFlow = MutableStateFlow<List<HistoryItem>>(emptyList())
    val historyFlow: StateFlow<List<HistoryItem>> = _historyFlow.asStateFlow()

    init {
        loadHistory()
    }

    private fun loadHistory() {
        val json = prefs.getString("history_items", "[]")
        val type = object : TypeToken<List<HistoryItem>>() {}.type
        val items: List<HistoryItem> = gson.fromJson(json, type) ?: emptyList()
        _historyFlow.value = items.sortedByDescending { it.timestamp }
    }

    fun saveHistoryItem(item: HistoryItem) {
        val current = _historyFlow.value.toMutableList()
        current.add(0, item) // Add to top
        
        // Keep only last 100 items to prevent pref bloat
        val trimmed = current.take(100)
        
        val json = gson.toJson(trimmed)
        prefs.edit().putString("history_items", json).apply()
        _historyFlow.value = trimmed
    }

    fun clearHistory() {
        prefs.edit().remove("history_items").apply()
        _historyFlow.value = emptyList()
    }
}
