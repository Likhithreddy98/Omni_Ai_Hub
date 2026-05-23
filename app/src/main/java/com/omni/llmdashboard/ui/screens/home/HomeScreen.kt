package com.omni.llmdashboard.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.omni.llmdashboard.domain.model.LLMProvider
import com.omni.llmdashboard.domain.model.ResponseState
import com.omni.llmdashboard.engine.HeadlessWebViewPool
import com.omni.llmdashboard.ui.components.ChatInputBar
import com.omni.llmdashboard.ui.components.LLMResponseCard
import com.omni.llmdashboard.ui.theme.Canvas
import com.omni.llmdashboard.ui.theme.GeminiHigh
import com.omni.llmdashboard.ui.theme.GptHigh
import com.omni.llmdashboard.ui.theme.Ink
import com.omni.llmdashboard.ui.theme.Ink2
import com.omni.llmdashboard.ui.theme.Ink3
import com.omni.llmdashboard.ui.theme.Ink4
import com.omni.llmdashboard.ui.theme.Ink5
import com.omni.llmdashboard.ui.theme.Paper
import com.omni.llmdashboard.ui.theme.Paper2
import com.omni.llmdashboard.ui.theme.Rule
import com.omni.llmdashboard.ui.theme.Rule2
import com.omni.llmdashboard.ui.theme.StatusGreen
import com.omni.llmdashboard.ui.theme.StatusGreenGlow
import com.omni.llmdashboard.ui.theme.SurfaceWhite

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel(),
    webViewPool: HeadlessWebViewPool,
    onNavigateToSettings: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val scrollState = rememberScrollState()

    val linkedCount = sessions.count { (_, s) -> s.isLinked }
    val hasResponses = uiState.responses.values.any { it.text.isNotBlank() }

    Box(modifier = Modifier.fillMaxSize().background(Paper)) {

        // ── Hidden WebViews (0dp, invisible but window-attached) ─────────────
        HiddenWebViewLayer(webViewPool = webViewPool)

        Column(modifier = Modifier.fillMaxSize()) {

            // ── App Header ───────────────────────────────────────────────────
            NexusHeader(
                linkedCount = linkedCount,
                hasResponses = hasResponses,
                onClear = viewModel::clearResponses,
                onSettings = onNavigateToSettings
            )

            HorizontalDivider(color = Rule, thickness = 1.dp)

            // ── Scrollable Content ───────────────────────────────────────────
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
            ) {
                // ── Active Models Section ─────────────────────────────────────
                SectionHeader(title = "Active Models", action = "Manage", onAction = onNavigateToSettings)
                ModelStatusList(sessions = sessions)

                HorizontalDivider(
                    color = Rule,
                    thickness = 1.dp,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                )

                // ── Responses Section ─────────────────────────────────────────
                AnimatedVisibility(
                    visible = hasResponses || uiState.isSubmitting,
                    enter = fadeIn() + slideInVertically { it / 2 }
                ) {
                    Column {
                        SectionHeader(title = "Responses", action = null, onAction = null)
                        ResponsesList(
                            responses = uiState.responses,
                            isSubmitting = uiState.isSubmitting,
                            onRelinkClick = { onNavigateToSettings() }
                        )
                    }
                }

                // ── Empty state ───────────────────────────────────────────────
                AnimatedVisibility(
                    visible = !hasResponses && !uiState.isSubmitting,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    EmptyResponsesHint()
                }

                Spacer(Modifier.height(16.dp))
            }

            HorizontalDivider(color = Rule, thickness = 1.dp)

            // ── Prompt Input ─────────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Paper2)
                    .navigationBarsPadding()
            ) {
                ChatInputBar(
                    value = uiState.promptText,
                    onValueChange = viewModel::onPromptChange,
                    onSend = viewModel::sendPrompt,
                    isSubmitting = uiState.isSubmitting,
                    sessions = sessions
                )
            }
        }
    }
}

// ── Header ───────────────────────────────────────────────────────────────────

@Composable
private fun NexusHeader(
    linkedCount: Int,
    hasResponses: Boolean,
    onClear: () -> Unit,
    onSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .background(Paper)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Wordmark
        Column {
            Text(
                text = "AI AGGREGATOR",
                style = MaterialTheme.typography.labelSmall,
                color = Ink4,
                letterSpacing = 1.4.sp
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "Omni",
                    style = MaterialTheme.typography.displayLarge,
                    color = Ink,
                    fontWeight = FontWeight.W700
                )
                Text(
                    text = "LLM",
                    style = MaterialTheme.typography.displayLarge,
                    color = Ink3,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.W400
                )
            }
        }

        // Actions
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AnimatedVisibility(visible = hasResponses) {
                IconPillBtn(
                    onClick = onClear,
                    content = {
                        Icon(Icons.Rounded.Clear, "Clear", tint = Ink3, modifier = Modifier.size(16.dp))
                    }
                )
            }
            IconPillBtn(onClick = onSettings) {
                Icon(Icons.Rounded.Settings, "Settings", tint = Ink3, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun IconPillBtn(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(SurfaceWhite)
            .border(1.dp, Rule, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { content() }
}

// ── Section header ────────────────────────────────────────────────────────────

@Composable
private fun SectionHeader(title: String, action: String?, onAction: (() -> Unit)?) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = Ink4,
            letterSpacing = 1.0.sp
        )
        if (action != null && onAction != null) {
            Text(
                text = action,
                style = MaterialTheme.typography.labelMedium,
                color = Ink3,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable(onClick = onAction)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

// ── Active Models List ────────────────────────────────────────────────────────

@Composable
private fun ModelStatusList(
    sessions: Map<com.omni.llmdashboard.domain.model.LLMProvider,
            com.omni.llmdashboard.domain.model.SessionState>
) {
    Column(modifier = Modifier.padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        LLMProvider.values().forEach { provider ->
            val session = sessions[provider]
            val isLinked = session?.isLinked == true
            ModelItem(provider = provider, isLinked = isLinked)
        }
    }
}

@Composable
private fun ModelItem(provider: LLMProvider, isLinked: Boolean) {
    val brandColor = provider.brandColorCompose()
    val brandLight = provider.brandLightCompose()
    val pipAlpha by animateFloatAsState(if (isLinked) 1f else 0.4f, label = "pip")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isLinked) SurfaceWhite else Color.Transparent)
            .then(
                if (isLinked) Modifier.border(1.dp, Rule, RoundedCornerShape(16.dp)) else Modifier
            )
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Provider logo pill
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(brandLight),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = provider.iconChar,
                style = MaterialTheme.typography.labelMedium,
                color = brandColor,
                fontWeight = FontWeight.W700
            )
        }

        // Info
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = provider.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = Ink
            )
            Text(
                text = provider.modelSubtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Ink4
            )
        }

        // Status pip + label
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (isLinked) StatusGreen else Ink5)
                    .then(if (isLinked) Modifier.border(3.dp, StatusGreenGlow, CircleShape) else Modifier)
                    .alpha(pipAlpha)
            )
            Text(
                text = if (isLinked) "Active" else "Not linked",
                style = MaterialTheme.typography.labelSmall,
                color = Ink4,
                fontSize = 9.sp,
                letterSpacing = 0.5.sp
            )
        }
    }
}

// ── Responses ─────────────────────────────────────────────────────────────────

@Composable
private fun ResponsesList(
    responses: Map<LLMProvider, com.omni.llmdashboard.domain.model.LLMResponse>,
    isSubmitting: Boolean,
    onRelinkClick: (LLMProvider) -> Unit
) {
    Column(
        modifier = Modifier.padding(horizontal = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        LLMProvider.values().forEach { provider ->
            val response = responses[provider]
                ?: com.omni.llmdashboard.domain.model.LLMResponse.idle(provider)
            if (response.state != ResponseState.IDLE || isSubmitting) {
                LLMResponseCard(
                    response = response,
                    modifier = Modifier.fillMaxWidth(),
                    onRelinkClick = onRelinkClick
                )
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

// ── Empty state ───────────────────────────────────────────────────────────────

@Composable
private fun EmptyResponsesHint() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Mini provider badge row
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(GptHigh to "GP", com.omni.llmdashboard.ui.theme.ClaudeHigh to "Cl", GeminiHigh to "Gm").forEach { (color, label) ->
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(color.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = label, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.W700)
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Type a prompt below",
            style = MaterialTheme.typography.titleMedium,
            color = Ink2
        )
        Text(
            text = "Responses from all linked models will appear here simultaneously.",
            style = MaterialTheme.typography.bodySmall,
            color = Ink4,
            modifier = Modifier.padding(horizontal = 24.dp)
        )
    }
}

// ── Hidden WebViews ───────────────────────────────────────────────────────────

@Composable
private fun HiddenWebViewLayer(webViewPool: HeadlessWebViewPool) {
    Box(modifier = Modifier.size(1.dp).alpha(0f)) {
        LLMProvider.values().forEach { provider ->
            AndroidView(
                factory = { webViewPool.getWebView(provider) },
                modifier = Modifier.size(1.dp),
                update = { /* no-op — pool manages state */ }
            )
        }
    }
}
