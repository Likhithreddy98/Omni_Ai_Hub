package com.omni.llmdashboard.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.omni.llmdashboard.data.local.OmniCookieManager
import com.omni.llmdashboard.domain.model.LLMProvider
import com.omni.llmdashboard.domain.model.SessionState
import com.omni.llmdashboard.ui.screens.auth.AuthOverlayScreen
import com.omni.llmdashboard.ui.theme.Canvas
import com.omni.llmdashboard.ui.theme.Ink
import com.omni.llmdashboard.ui.theme.Ink2
import com.omni.llmdashboard.ui.theme.Ink3
import com.omni.llmdashboard.ui.theme.Ink4
import com.omni.llmdashboard.ui.theme.Ink5
import com.omni.llmdashboard.ui.theme.Paper
import com.omni.llmdashboard.ui.theme.Paper2
import com.omni.llmdashboard.ui.theme.Rule
import com.omni.llmdashboard.ui.theme.Rule2
import com.omni.llmdashboard.ui.theme.StatusAmber
import com.omni.llmdashboard.ui.theme.StatusGreen
import com.omni.llmdashboard.ui.theme.StatusGreenGlow
import com.omni.llmdashboard.ui.theme.StatusRed
import com.omni.llmdashboard.ui.theme.SurfaceWhite

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
    cookieManager: OmniCookieManager
) {
    val uiState by viewModel.uiState.collectAsState()
    val sessions by viewModel.sessions.collectAsState()

    Box(modifier = Modifier.fillMaxSize().background(Paper)) {

        // ── Main content ─────────────────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
        ) {
            // ── Header ─────────────────────────────────────────────────────────
            SettingsHeader()
            HorizontalDivider(color = Rule, thickness = 1.dp)

            // ── Section: Connected accounts ────────────────────────────────────
            SectionLabel(text = "Connected Accounts")

            Column(
                modifier = Modifier.padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LLMProvider.values().forEach { provider ->
                    val session = sessions[provider] ?: SessionState(provider)
                    AccountCard(
                        provider = provider,
                        session = session,
                        onLinkClick = { viewModel.startLinking(provider) },
                        onUnlinkClick = { viewModel.requestUnlink(provider) }
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(
                color = Rule,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
            )

            // ── Section: Security ──────────────────────────────────────────────
            SectionLabel(text = "Security & Privacy")

            Column(
                modifier = Modifier.padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                SettingRow(
                    icon = { Icon(Icons.Rounded.Shield, null, tint = Ink3, modifier = Modifier.size(15.dp)) },
                    label = "Cookie Encryption",
                    sublabel = "AES-256-GCM via Android Keystore",
                    badge = "ON"
                )
                SettingRow(
                    icon = { Icon(Icons.Rounded.Lock, null, tint = Ink3, modifier = Modifier.size(15.dp)) },
                    label = "HTTPS Enforcement",
                    sublabel = "Cleartext traffic blocked for all providers",
                    badge = "ON"
                )
                SettingRow(
                    icon = { Icon(Icons.Rounded.Info, null, tint = Ink3, modifier = Modifier.size(15.dp)) },
                    label = "How It Works",
                    sublabel = "Learn about the session-based approach",
                    badge = null,
                    showChevron = true
                )
            }

            // ── How-it-works mini section ──────────────────────────────────────
            Spacer(Modifier.height(16.dp))
            HowItWorksCard()

            Spacer(Modifier.height(40.dp))
        }

        // ── Auth overlay ────────────────────────────────────────────────────────
        AnimatedVisibility(
            visible = uiState.pendingAuthProvider != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            uiState.pendingAuthProvider?.let { provider ->
                AuthOverlayScreen(
                    provider = provider,
                    cookieManager = cookieManager,
                    onAuthSuccess = { viewModel.onAuthSuccess(provider) },
                    onDismiss = { viewModel.onAuthCancelled() }
                )
            }
        }

        // ── Unlink dialog ───────────────────────────────────────────────────────
        if (uiState.unlinkConfirmProvider != null) {
            val prov = uiState.unlinkConfirmProvider!!
            AlertDialog(
                onDismissRequest = { viewModel.dismissUnlinkDialog() },
                icon = { Icon(Icons.Rounded.Warning, null, tint = StatusRed) },
                title = {
                    Text("Unlink ${prov.displayName}?", color = Ink, fontWeight = FontWeight.W600)
                },
                text = {
                    Text(
                        "Your saved session for ${prov.displayName} will be deleted. " +
                        "You'll need to sign in again to use it.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Ink3
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.confirmUnlink() },
                        colors = ButtonDefaults.buttonColors(containerColor = StatusRed)
                    ) { Text("Unlink", color = SurfaceWhite) }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissUnlinkDialog() }) {
                        Text("Cancel", color = Ink3)
                    }
                },
                containerColor = SurfaceWhite,
                shape = RoundedCornerShape(22.dp)
            )
        }
    }
}

// ── Header ────────────────────────────────────────────────────────────────────

@Composable
private fun SettingsHeader() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Paper)
            .padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "PROFILE",
                    style = MaterialTheme.typography.labelSmall,
                    color = Ink4,
                    letterSpacing = 1.4.sp
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = "Your ",
                        style = MaterialTheme.typography.displayLarge,
                        color = Ink,
                        fontWeight = FontWeight.W700
                    )
                    Text(
                        text = "Accounts",
                        style = MaterialTheme.typography.displayLarge,
                        color = Ink3,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.W400
                    )
                }
            }
        }
        
        Spacer(Modifier.height(24.dp))
        
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(SurfaceWhite)
                .border(1.dp, Rule, RoundedCornerShape(16.dp))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(Ink),
                contentAlignment = Alignment.Center
            ) {
                Text("O", color = SurfaceWhite, style = MaterialTheme.typography.headlineMedium)
            }
            Column {
                Text("Omni User", style = MaterialTheme.typography.titleLarge, color = Ink)
                Text("user@omni.ai", style = MaterialTheme.typography.bodyMedium, color = Ink4)
            }
        }
    }
}

// ── Section label ─────────────────────────────────────────────────────────────

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = Ink4,
        letterSpacing = 1.0.sp,
        modifier = Modifier.padding(start = 24.dp, end = 24.dp, top = 20.dp, bottom = 12.dp)
    )
}

// ── Account card ──────────────────────────────────────────────────────────────

@Composable
private fun AccountCard(
    provider: LLMProvider,
    session: SessionState,
    onLinkClick: () -> Unit,
    onUnlinkClick: () -> Unit
) {
    val brandColor = provider.brandColorCompose()
    val brandLight = provider.brandLightCompose()
    val isLinked = session.isLinked

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(SurfaceWhite)
            .border(1.dp, Rule, RoundedCornerShape(22.dp))
    ) {
        // Card head
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            // Logo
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
                    fontWeight = FontWeight.W700,
                    fontSize = 14.sp
                )
            }

            // Name + subtitle
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = provider.displayName,
                    style = MaterialTheme.typography.titleLarge,
                    color = Ink
                )
                Text(
                    text = provider.modelSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = Ink4
                )
            }

            // Toggle pill
            TogglePill(isOn = isLinked, onClick = if (isLinked) onUnlinkClick else onLinkClick)
        }

        // Status bar
        HorizontalDivider(color = Rule2, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Status dot
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (isLinked) StatusGreen else Ink5)
                    .then(if (isLinked) Modifier.border(3.dp, StatusGreenGlow, CircleShape) else Modifier)
            )

            Text(
                text = if (isLinked) {
                    session.linkedAt?.let { "Linked ${java.text.SimpleDateFormat("MMM d", java.util.Locale.US).format(java.util.Date(it))}" }
                        ?: "Linked — session active"
                } else {
                    "Not linked — tap to connect"
                },
                style = MaterialTheme.typography.bodySmall,
                color = Ink4,
                modifier = Modifier.weight(1f)
            )

            if (!isLinked) {
                // Relink chip
                Text(
                    text = "Link →",
                    style = MaterialTheme.typography.labelMedium,
                    color = Ink3,
                    fontWeight = FontWeight.W600,
                    modifier = Modifier
                        .clip(RoundedCornerShape(7.dp))
                        .background(Rule2)
                        .border(1.dp, Rule, RoundedCornerShape(7.dp))
                        .clickable(onClick = onLinkClick)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    fontSize = 11.sp
                )
            }
        }
    }
}

// ── Toggle pill ────────────────────────────────────────────────────────────────

@Composable
private fun TogglePill(isOn: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(width = 48.dp, height = 28.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (isOn) Ink else Rule)
            .clickable(onClick = onClick),
        contentAlignment = if (isOn) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .padding(3.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(SurfaceWhite)
        )
    }
}

// ── Setting row ───────────────────────────────────────────────────────────────

@Composable
private fun SettingRow(
    icon: @Composable () -> Unit,
    label: String,
    sublabel: String,
    badge: String?,
    showChevron: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = showChevron) { }
            .padding(horizontal = 14.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        // Icon box
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Rule2)
                .border(1.dp, Rule, RoundedCornerShape(10.dp)),
            contentAlignment = Alignment.Center
        ) { icon() }

        // Text
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge, color = Ink)
            Text(text = sublabel, style = MaterialTheme.typography.bodySmall, color = Ink4)
        }

        // Badge or chevron
        if (badge != null) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                color = Ink3,
                fontWeight = FontWeight.W700,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(Rule2)
                    .border(1.dp, Rule, RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                letterSpacing = 0.5.sp,
                fontSize = 9.5.sp
            )
        }
        if (showChevron) {
            Icon(Icons.Rounded.ChevronRight, null, tint = Ink5, modifier = Modifier.size(16.dp))
        }
    }
}

// ── How It Works card ─────────────────────────────────────────────────────────

@Composable
private fun HowItWorksCard() {
    Column(
        modifier = Modifier
            .padding(horizontal = 24.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Ink)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "HOW IT WORKS",
            style = MaterialTheme.typography.labelSmall,
            color = Paper.copy(alpha = 0.4f),
            letterSpacing = 1.0.sp
        )
        Text(
            text = "\"No API keys. No subscriptions. Just your own accounts.\"",
            style = MaterialTheme.typography.bodyMedium,
            color = Paper,
            fontStyle = FontStyle.Italic,
            lineHeight = 22.sp
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("1. Link Account" to "Sign into your existing AI account via secure browser.",
                   "2. Inject Prompt" to "Your prompt is sent to all active sessions at once.",
                   "3. Get Responses" to "Responses stream back side-by-side for easy comparison.").forEach { (title, desc) ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(Paper.copy(alpha = 0.07f))
                        .padding(10.dp)
                ) {
                    Text(text = title, style = MaterialTheme.typography.labelSmall, color = Paper, fontWeight = FontWeight.W600, fontSize = 9.sp, letterSpacing = 0.sp)
                    Spacer(Modifier.height(3.dp))
                    Text(text = desc, style = MaterialTheme.typography.labelSmall, color = Paper.copy(alpha = 0.5f), fontSize = 9.sp, lineHeight = 13.sp, letterSpacing = 0.sp)
                }
            }
        }
    }
}
