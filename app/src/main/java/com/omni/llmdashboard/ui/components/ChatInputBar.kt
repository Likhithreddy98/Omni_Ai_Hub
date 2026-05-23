package com.omni.llmdashboard.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omni.llmdashboard.ui.theme.AccentPrimary
import com.omni.llmdashboard.ui.theme.BackgroundElevated
import com.omni.llmdashboard.ui.theme.BorderAccent
import com.omni.llmdashboard.ui.theme.BorderSubtle
import com.omni.llmdashboard.ui.theme.TextMuted
import com.omni.llmdashboard.ui.theme.TextPrimary

@Composable
fun ChatInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    isSubmitting: Boolean,
    modifier: Modifier = Modifier,
    onAttachClick: (() -> Unit)? = null
) {
    var isFocused by remember { mutableStateOf(false) }

    val borderColor by androidx.compose.runtime.derivedStateOf {
        if (isFocused) BorderAccent else BorderSubtle
    }

    val cornerRadius by animateDpAsState(
        targetValue = if (value.length > 80) 16.dp else 28.dp,
        animationSpec = tween(200),
        label = "corner"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        // ── Text Field Container ────────────────────────────────────────────
        Box(
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(cornerRadius))
                .background(BackgroundElevated)
                .border(
                    width = 1.5.dp,
                    color = borderColor,
                    shape = RoundedCornerShape(cornerRadius)
                )
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            if (value.isEmpty()) {
                Text(
                    text = "Ask all three AIs anything…",
                    style = LocalTextStyle.current.copy(
                        fontSize = 15.sp,
                        color = TextMuted
                    )
                )
            }

            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = LocalTextStyle.current.copy(
                    fontSize = 15.sp,
                    color = TextPrimary,
                    lineHeight = 22.sp
                ),
                cursorBrush = SolidColor(AccentPrimary),
                maxLines = 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 20.dp, max = 140.dp)
                    .onFocusChanged { isFocused = it.isFocused }
            )
        }

        Spacer(Modifier.width(10.dp))

        // ── Send / Loading button ──────────────────────────────────────────
        FilledIconButton(
            onClick = { if (!isSubmitting) onSend() },
            modifier = Modifier.size(48.dp),
            colors = IconButtonDefaults.filledIconButtonColors(
                containerColor = AccentPrimary,
                contentColor = androidx.compose.ui.graphics.Color.White
            ),
            shape = CircleShape
        ) {
            AnimatedVisibility(visible = isSubmitting, enter = fadeIn(), exit = fadeOut()) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = androidx.compose.ui.graphics.Color.White,
                    strokeWidth = 2.dp
                )
            }
            AnimatedVisibility(visible = !isSubmitting, enter = fadeIn(), exit = fadeOut()) {
                Icon(
                    imageVector = Icons.Rounded.Send,
                    contentDescription = "Send prompt",
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
