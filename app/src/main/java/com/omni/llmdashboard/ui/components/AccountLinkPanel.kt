package com.omni.llmdashboard.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omni.llmdashboard.domain.model.LLMProvider
import com.omni.llmdashboard.domain.model.SessionState
import com.omni.llmdashboard.ui.theme.Ink
import com.omni.llmdashboard.ui.theme.Ink3
import com.omni.llmdashboard.ui.theme.Ink4
import com.omni.llmdashboard.ui.theme.Ink5
import com.omni.llmdashboard.ui.theme.Rule
import com.omni.llmdashboard.ui.theme.Rule2
import com.omni.llmdashboard.ui.theme.StatusGreen
import com.omni.llmdashboard.ui.theme.StatusGreenGlow
import com.omni.llmdashboard.ui.theme.SurfaceWhite

/**
 * Kept for compatibility — delegates to the new NexusAI card design.
 * This component is used in SettingsScreen indirectly.
 */
@Composable
fun AccountLinkPanel(
    provider: LLMProvider,
    sessionState: SessionState,
    onLinkClick: () -> Unit,
    onUnlinkClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val brandColor = provider.brandColorCompose()
    val brandLight = provider.brandLightCompose()
    val isLinked = sessionState.isLinked

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(SurfaceWhite)
            .border(1.dp, Rule, RoundedCornerShape(22.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(brandLight),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = provider.iconChar,
                    style = MaterialTheme.typography.labelLarge,
                    color = brandColor,
                    fontWeight = FontWeight.W700
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(provider.displayName, style = MaterialTheme.typography.titleLarge, color = Ink)
                Text(provider.modelSubtitle, style = MaterialTheme.typography.bodySmall, color = Ink4)
            }

            Box(
                modifier = Modifier
                    .size(width = 48.dp, height = 28.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isLinked) Ink else Rule)
                    .clickable(onClick = if (isLinked) onUnlinkClick else onLinkClick),
                contentAlignment = if (isLinked) Alignment.CenterEnd else Alignment.CenterStart
            ) {
                Box(modifier = Modifier.padding(3.dp).size(22.dp).clip(CircleShape).background(SurfaceWhite))
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Rule2)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (isLinked) StatusGreen else Ink5)
                    .then(if (isLinked) Modifier.border(3.dp, StatusGreenGlow, CircleShape) else Modifier)
            )
            Text(
                text = if (isLinked) "Session active" else "Not linked — tap toggle to connect",
                style = MaterialTheme.typography.bodySmall,
                color = Ink4,
                modifier = Modifier.weight(1f)
            )
            if (!isLinked) {
                Text(
                    text = "Link →",
                    style = MaterialTheme.typography.labelSmall,
                    color = Ink3,
                    fontWeight = FontWeight.W600,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(SurfaceWhite)
                        .border(1.dp, Rule, RoundedCornerShape(7.dp))
                        .clickable(onClick = onLinkClick)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}
