package com.omni.llmdashboard.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omni.llmdashboard.domain.model.LLMProvider
import com.omni.llmdashboard.domain.model.LLMResponse
import com.omni.llmdashboard.domain.model.ResponseState
import com.omni.llmdashboard.ui.theme.Ink
import com.omni.llmdashboard.ui.theme.Ink2
import com.omni.llmdashboard.ui.theme.Ink3
import com.omni.llmdashboard.ui.theme.Ink4
import com.omni.llmdashboard.ui.theme.Ink5
import com.omni.llmdashboard.ui.theme.Rule
import com.omni.llmdashboard.ui.theme.Rule2
import com.omni.llmdashboard.ui.theme.StatusRed
import com.omni.llmdashboard.ui.theme.StatusRedLight
import com.omni.llmdashboard.ui.theme.SurfaceWhite

/**
 * NexusAI-styled response card.
 * White card with subtle border, provider logo badge, model name,
 * response body, and action footer.
 */
@Composable
fun LLMResponseCard(
    response: LLMResponse,
    modifier: Modifier = Modifier,
    onRelinkClick: (LLMProvider) -> Unit
) {
    val provider = response.provider
    val brandColor = provider.brandColorCompose()
    val brandLight = provider.brandLightCompose()
    val clipboardManager = LocalClipboardManager.current

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(SurfaceWhite)
            .border(
                width = 1.dp,
                color = if (response.state == ResponseState.STREAMING) brandColor.copy(alpha = 0.4f) else Rule,
                shape = RoundedCornerShape(22.dp)
            )
    ) {
        Column {

            // ── Card header ──────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Provider logo
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(brandLight),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = provider.iconChar,
                        style = MaterialTheme.typography.labelSmall,
                        color = brandColor,
                        fontWeight = FontWeight.W700,
                        fontSize = 10.sp
                    )
                }

                // Name + sub-model
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = provider.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        color = Ink
                    )
                    Text(
                        text = provider.modelSubtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = Ink4,
                        fontSize = 10.sp
                    )
                }

                // Timing badge (shown when complete)
                if (response.state == ResponseState.COMPLETE && response.latencyMs > 0) {
                    Text(
                        text = "${response.latencyMs / 1000.0}s",
                        style = MaterialTheme.typography.labelMedium,
                        color = Ink4,
                        fontSize = 11.sp
                    )
                }

                // Mini action buttons (copy / refresh) when complete
                if (response.state == ResponseState.COMPLETE) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        MiniBtn(onClick = {
                            clipboardManager.setText(AnnotatedString(response.text))
                        }) {
                            Icon(Icons.Rounded.ContentCopy, "Copy", tint = Ink4, modifier = Modifier.size(12.dp))
                        }
                    }
                }
            }

            // Divider
            Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Rule2))

            // ── Card body ────────────────────────────────────────────────────
            AnimatedContent(
                targetState = response.state,
                transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(100)) },
                label = "body"
            ) { state ->
                when (state) {
                    ResponseState.IDLE -> {
                        // Nothing shown — card won't be visible
                    }

                    ResponseState.LOADING -> {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TypingDots(color = Ink5)
                            Text(
                                text = "Thinking…",
                                style = MaterialTheme.typography.bodySmall,
                                color = Ink4
                            )
                        }
                    }

                    ResponseState.STREAMING -> {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                            Text(
                                text = response.text.ifBlank { "…" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Ink2,
                                lineHeight = 22.sp
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TypingDots(color = brandColor)
                                Text(
                                    text = "Streaming",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = brandColor,
                                    fontSize = 10.sp
                                )
                            }
                        }
                    }

                    ResponseState.COMPLETE -> {
                        Text(
                            text = response.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Ink2,
                            lineHeight = 22.sp,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        )
                    }

                    ResponseState.ERROR -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(StatusRedLight)
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(StatusRed))
                            Text(
                                text = response.error ?: "An error occurred",
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusRed,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    ResponseState.SESSION_EXPIRED -> {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Session expired for ${provider.displayName}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Ink4
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Rule)
                                    .clickable { onRelinkClick(provider) }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Link, "Relink", tint = Ink3, modifier = Modifier.size(12.dp))
                                Text(
                                    text = "Re-link account",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Ink3
                                )
                            }
                        }
                    }
                }
            }

            // ── Footer (complete state) ───────────────────────────────────────
            if (response.state == ResponseState.COMPLETE) {
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Rule2))
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FooterChip(label = "Copy", onClick = {
                        clipboardManager.setText(AnnotatedString(response.text))
                    })
                    FooterChip(label = "${response.wordCount} words", onClick = {})
                }
            }
        }
    }
}

@Composable
private fun MiniBtn(onClick: () -> Unit, content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .size(27.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Rule)
            .border(1.dp, Rule, RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
private fun FooterChip(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = Ink4,
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(Rule2)
            .border(1.dp, Rule, RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        fontSize = 11.sp
    )
}

@Composable
private fun TypingDots(color: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "dots")
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(3) { idx ->
            val alpha by infiniteTransition.animateFloat(
                initialValue = 0.3f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    tween(400, delayMillis = idx * 133),
                    RepeatMode.Reverse
                ),
                label = "dot$idx"
            )
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = alpha))
            )
        }
    }
}
