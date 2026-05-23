package com.omni.llmdashboard.ui.screens.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.omni.llmdashboard.domain.model.HistoryItem
import com.omni.llmdashboard.domain.model.LLMProvider
import com.omni.llmdashboard.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val historyItems by viewModel.historyItems.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
            .statusBarsPadding()
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "History",
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Ink
            )

            if (historyItems.isNotEmpty()) {
                IconButton(onClick = { viewModel.clearHistory() }) {
                    Icon(imageVector = Icons.Rounded.Delete, contentDescription = "Clear History", tint = Ink4)
                }
            }
        }

        if (historyItems.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = Rule
                    )
                    Spacer(Modifier.height(16.dp))
                    Text("No prompt history yet", color = Ink4, style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(historyItems, key = { it.id }) { item ->
                    HistoryItemCard(item)
                }
            }
        }
    }
}

@Composable
fun HistoryItemCard(item: HistoryItem) {
    val dateFormat = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }
    val dateString = dateFormat.format(Date(item.timestamp))

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Paper2)
            .padding(16.dp)
    ) {
        // Date
        Text(
            text = dateString,
            style = MaterialTheme.typography.labelSmall,
            color = Ink4
        )
        Spacer(Modifier.height(8.dp))
        
        // Prompt
        Text(
            text = item.prompt,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = Ink
        )
        Spacer(Modifier.height(12.dp))
        
        Divider(color = Rule, thickness = 1.dp)
        Spacer(Modifier.height(12.dp))

        // Responses preview
        item.responses.forEach { (providerName, responseText) ->
            if (responseText.isNotBlank() && responseText != "null") {
                val provider = LLMProvider.values().find { it.name == providerName }
                if (provider != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(provider.brandColorCompose().copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = provider.iconChar,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = provider.brandColorCompose()
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = responseText.take(150) + if (responseText.length > 150) "..." else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = Ink3,
                            lineHeight = androidx.compose.ui.unit.TextUnit.Unspecified
                        )
                    }
                }
            }
        }
    }
}
