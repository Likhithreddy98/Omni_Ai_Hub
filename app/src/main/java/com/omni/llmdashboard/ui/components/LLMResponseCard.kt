package com.omni.llmdashboard.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omni.llmdashboard.domain.model.LLMProvider
import com.omni.llmdashboard.domain.model.LLMResponse
import com.omni.llmdashboard.domain.model.ResponseState
import com.omni.llmdashboard.ui.theme.BackgroundCard
import com.omni.llmdashboard.ui.theme.BackgroundElevated
import com.omni.llmdashboard.ui.theme.BorderSubtle
import com.omni.llmdashboard.ui.theme.StatusError
import com.omni.llmdashboard.ui.theme.StatusStreaming
import com.omni.llmdashboard.ui.theme.TextMuted
import com.omni.llmdashboard.ui.theme.TextPrimary
import com.omni.llmdashboard.ui.theme.TextSecondary

@Composable
fun LLMResponseCard(
    response: LLMResponse,
    modifier: Modifier = Modifier,
    onRelinkClick: ((LLMProvider) -> Unit)? = null
) {
    val brandColor = response.provider.brandColorCompose()
    val clipboardManager = LocalClipboardManager.current

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(BackgroundCard)
            .border(
                width = 1.dp,
                color = when (response.state) {
                    ResponseState.STREAMING -> StatusStreaming.copy(alpha = 0.6f)
                    ResponseState.COMPLETE  -> brandColor.copy(alpha = 0.4f)
                    ResponseState.ERROR,
                    ResponseState.SESSION_EXPIRED -> StatusError.copy(alpha = 0.5f)
                    else -> BorderSubtle
                },
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // ── Header ──────────────────────────────────────────────────────
            CardHeader(
                provider = response.provider,
                state = response.state,
                brandColor = brandColor,
                latencyMs = response.latencyMs,
                wordCount = response.wordCount,
                onCopy = {
                    if (response.text.isNotBlank()) {
                        clipboardManager.setText(AnnotatedString(response.text))
                    }
                }
            )

            // ── Loading progress bar ────────────────────────────────────────
            if (response.state == ResponseState.LOADING || response.state == ResponseState.STREAMING) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = if (response.state == ResponseState.STREAMING) StatusStreaming else brandColor,
                    trackColor = BackgroundElevated,
                    strokeCap = StrokeCap.Round
                )
            } else {
                Spacer(Modifier.height(2.dp))
            }

            // ── Body ────────────────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                when (response.state) {
                    ResponseState.IDLE -> IdlePlaceholder(provider = response.provider)
                    ResponseState.LOADING -> LoadingDots(brandColor)
                    ResponseState.STREAMING,
                    ResponseState.COMPLETE -> ResponseTextBody(text = response.text)
                    ResponseState.SESSION_EXPIRED -> SessionExpiredBody(
                        provider = response.provider,
                        onRelinkClick = onRelinkClick
                    )
                    ResponseState.ERROR -> ErrorBody(message = response.error ?: "Unknown error")
                }
            }
        }
    }
}

// ── Sub-composables ──────────────────────────────────────────────────────────

@Composable
private fun CardHeader(
    provider: LLMProvider,
    state: ResponseState,
    brandColor: Color,
    latencyMs: Long,
    wordCount: Int,
    onCopy: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(BackgroundElevated)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Brand icon badge
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(brandColor.copy(alpha = 0.18f))
                    .border(1.dp, brandColor.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = provider.iconChar,
                    fontSize = 13.sp,
                    color = brandColor
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = provider.displayName,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Spacer(Modifier.width(8.dp))
            // State chip
            StateChip(state = state, brandColor = brandColor)
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (state == ResponseState.COMPLETE && latencyMs > 0) {
                Text(
                    text = "${latencyMs / 1000.0}s · $wordCount w",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
                Spacer(Modifier.width(4.dp))
            }
            IconButton(onClick = onCopy, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy",
                    tint = TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun StateChip(state: ResponseState, brandColor: Color) {
    val (label, color) = when (state) {
        ResponseState.IDLE           -> "Idle" to TextMuted
        ResponseState.LOADING        -> "Connecting…" to brandColor
        ResponseState.STREAMING      -> "Streaming" to StatusStreaming
        ResponseState.COMPLETE       -> "Done" to Color(0xFF22C55E)
        ResponseState.ERROR          -> "Error" to StatusError
        ResponseState.SESSION_EXPIRED -> "Expired" to StatusError
    }
    // Streaming pulse
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.5f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700, easing = LinearEasing), RepeatMode.Reverse),
        label = "alpha"
    )
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = if (state == ResponseState.STREAMING) color.copy(alpha = alpha) else color
    )
}

@Composable
private fun ResponseTextBody(text: String) {
    val scrollState = rememberScrollState()
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium.copy(
            fontFamily = FontFamily.Default,
            lineHeight = 22.sp,
            color = TextPrimary
        ),
        modifier = Modifier.verticalScroll(scrollState)
    )
}

@Composable
private fun IdlePlaceholder(provider: LLMProvider) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Waiting for prompt…",
            style = MaterialTheme.typography.bodySmall,
            color = TextMuted
        )
    }
}

@Composable
private fun LoadingDots(color: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "dots")
    val offset by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "dotPos"
    )
    val dotIndex = offset.toInt()
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(3) { i ->
            Box(
                modifier = Modifier
                    .size(if (i == dotIndex) 8.dp else 6.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = if (i == dotIndex) 1f else 0.35f))
            )
        }
    }
}

@Composable
private fun ErrorBody(message: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Error,
            contentDescription = null,
            tint = StatusError,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = StatusError,
            overflow = TextOverflow.Visible
        )
    }
}

@Composable
private fun SessionExpiredBody(
    provider: LLMProvider,
    onRelinkClick: ((LLMProvider) -> Unit)?
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Rounded.LockOpen, null, tint = StatusError, modifier = Modifier.size(18.dp))
            Text(
                text = "Session expired. Please re-link your account in Settings.",
                style = MaterialTheme.typography.bodySmall,
                color = StatusError
            )
        }
        if (onRelinkClick != null) {
            androidx.compose.material3.TextButton(onClick = { onRelinkClick(provider) }) {
                Text("Re-link ${provider.displayName}", color = provider.brandColorCompose())
            }
        }
    }
}
