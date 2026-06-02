package com.omni.llmdashboard.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omni.llmdashboard.domain.model.LLMProvider
import com.omni.llmdashboard.domain.model.SessionState
import com.omni.llmdashboard.ui.theme.GeminiHigh
import com.omni.llmdashboard.ui.theme.GeminiLight
import com.omni.llmdashboard.ui.theme.GptHigh
import com.omni.llmdashboard.ui.theme.GptLight
import com.omni.llmdashboard.ui.theme.Ink
import com.omni.llmdashboard.ui.theme.Ink3
import com.omni.llmdashboard.ui.theme.Ink4
import com.omni.llmdashboard.ui.theme.Ink5
import com.omni.llmdashboard.ui.theme.Rule
import com.omni.llmdashboard.ui.theme.Rule2
import com.omni.llmdashboard.ui.theme.SurfaceWhite
import com.omni.llmdashboard.ui.theme.ClaudeHigh
import com.omni.llmdashboard.ui.theme.ClaudeLight

/**
 * NexusAI-styled prompt input.
 *
 * White rounded card with:
 * - Multi-line text area
 * - Model selector chips (GPT-4o / Claude / Gemini / All)
 * - Attach button
 * - Ink-black send button with spring animation
 */
@Composable
fun ChatInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    isSubmitting: Boolean,
    sessions: Map<LLMProvider, SessionState> = emptyMap()
) {
    val sendScale by animateFloatAsState(
        targetValue = if (isSubmitting) 0.88f else 1f,
        animationSpec = spring(stiffness = 400f, dampingRatio = 0.6f),
        label = "sendScale"
    )
    val canSend = value.isNotBlank() && !isSubmitting

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 14.dp)
    ) {
        // Section label
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "INJECT PROMPT",
                style = MaterialTheme.typography.labelSmall,
                color = Ink4,
                letterSpacing = 1.0.sp
            )
            Text(
                text = "Templates",
                style = MaterialTheme.typography.labelSmall,
                color = Ink3,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { /* future: templates */ }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }

        // Outer prompt card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .background(SurfaceWhite)
                .border(1.dp, Rule, RoundedCornerShape(32.dp))
        ) {
            Column {
                // Text input area
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 10.dp),
                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                        color = Ink,
                        lineHeight = 22.sp
                    ),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (canSend) onSend()
                    }),
                    cursorBrush = SolidColor(Ink),
                    minLines = 3,
                    maxLines = 6,
                    decorationBox = { inner ->
                        if (value.isEmpty()) {
                            Text(
                                text = "Type a prompt — sent to all active models simultaneously…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Ink5,
                                lineHeight = 22.sp
                            )
                        }
                        inner()
                    }
                )

                // Divider
                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Rule2))

                // Toolbar: chips + send
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left: attach + model chips
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        // Attach icon
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(Rule2)
                                .border(1.dp, Rule, RoundedCornerShape(9.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.AttachFile,
                                "Attach",
                                tint = Ink4,
                                modifier = Modifier.size(14.dp).rotate(-45f)
                            )
                        }

                        // Model chips
                        ModelChip(
                            label = "GPT-4o",
                            color = GptHigh,
                            bgColor = GptLight,
                            isLinked = sessions[LLMProvider.CHATGPT]?.isLinked == true
                        )
                        ModelChip(
                            label = "Claude",
                            color = ClaudeHigh,
                            bgColor = ClaudeLight,
                            isLinked = sessions[LLMProvider.CLAUDE]?.isLinked == true
                        )
                        ModelChip(
                            label = "Gemini",
                            color = GeminiHigh,
                            bgColor = GeminiLight,
                            isLinked = sessions[LLMProvider.GEMINI]?.isLinked == true
                        )
                    }

                    // Send button
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .scale(sendScale)
                            .clip(RoundedCornerShape(13.dp))
                            .background(if (canSend) Ink else Ink5)
                            .clickable(enabled = canSend, onClick = onSend),
                        contentAlignment = Alignment.Center
                    ) {
                        // Send arrow SVG-style from Material Icons or custom
                        Text(
                            text = "↑",
                            color = SurfaceWhite,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.W700
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModelChip(
    label: String,
    color: androidx.compose.ui.graphics.Color,
    bgColor: androidx.compose.ui.graphics.Color,
    isLinked: Boolean
) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = if (isLinked) color else Ink4,
        fontWeight = FontWeight.W600,
        fontSize = 10.5.sp,
        letterSpacing = 0.2.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(if (isLinked) bgColor else Rule2)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}
