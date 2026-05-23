package com.omni.llmdashboard.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omni.llmdashboard.domain.model.LLMProvider
import com.omni.llmdashboard.domain.model.SessionState
import com.omni.llmdashboard.ui.theme.BackgroundCard
import com.omni.llmdashboard.ui.theme.BackgroundElevated
import com.omni.llmdashboard.ui.theme.BorderSubtle
import com.omni.llmdashboard.ui.theme.StatusError
import com.omni.llmdashboard.ui.theme.StatusSuccess
import com.omni.llmdashboard.ui.theme.TextMuted
import com.omni.llmdashboard.ui.theme.TextPrimary
import com.omni.llmdashboard.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AccountLinkPanel(
    provider: LLMProvider,
    sessionState: SessionState,
    onLinkClick: () -> Unit,
    onUnlinkClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val brandColor = provider.brandColorCompose()
    val isLinked = sessionState.isLinked

    val containerBorder by animateColorAsState(
        targetValue = if (isLinked) brandColor.copy(alpha = 0.45f) else BorderSubtle,
        animationSpec = tween(400),
        label = "border"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(BackgroundCard)
            .border(1.dp, containerBorder, RoundedCornerShape(16.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // ── Brand badge ─────────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(brandColor.copy(alpha = 0.15f))
                    .border(1.5.dp, brandColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = provider.iconChar,
                    fontSize = 20.sp,
                    color = brandColor,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(Modifier.width(14.dp))

            // ── Info column ─────────────────────────────────────────────────
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = provider.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                if (isLinked) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = StatusSuccess,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = sessionState.linkedAt?.let {
                                "Linked ${SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(it))}"
                            } ?: "Session active",
                            style = MaterialTheme.typography.bodySmall,
                            color = StatusSuccess
                        )
                    }
                } else {
                    Text(
                        text = "Not linked — tap to authenticate",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }
            }

            Spacer(Modifier.width(10.dp))

            // ── Action button ───────────────────────────────────────────────
            if (isLinked) {
                OutlinedButton(
                    onClick = onUnlinkClick,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusError),
                    border = androidx.compose.foundation.BorderStroke(1.dp, StatusError.copy(alpha = 0.5f))
                ) {
                    Icon(Icons.Rounded.LinkOff, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Unlink", fontSize = 13.sp)
                }
            } else {
                Button(
                    onClick = onLinkClick,
                    colors = ButtonDefaults.buttonColors(containerColor = brandColor)
                ) {
                    Icon(Icons.Rounded.Link, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Link", fontSize = 13.sp)
                }
            }
        }

        // ── Linked glow strip at top ─────────────────────────────────────────
        if (isLinked) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .size(2.dp)
                    .background(brandColor.copy(alpha = 0.7f))
                    .align(Alignment.TopCenter)
            )
        }
    }
}
