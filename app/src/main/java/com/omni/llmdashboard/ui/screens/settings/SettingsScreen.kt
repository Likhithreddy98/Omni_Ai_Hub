package com.omni.llmdashboard.ui.screens.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.omni.llmdashboard.data.local.OmniCookieManager
import com.omni.llmdashboard.domain.model.LLMProvider
import com.omni.llmdashboard.domain.model.SessionState
import com.omni.llmdashboard.ui.components.AccountLinkPanel
import com.omni.llmdashboard.ui.screens.auth.AuthOverlayScreen
import com.omni.llmdashboard.ui.theme.BackgroundCard
import com.omni.llmdashboard.ui.theme.BackgroundDeep
import com.omni.llmdashboard.ui.theme.BackgroundElevated
import com.omni.llmdashboard.ui.theme.BorderSubtle
import com.omni.llmdashboard.ui.theme.StatusError
import com.omni.llmdashboard.ui.theme.StatusWarning
import com.omni.llmdashboard.ui.theme.TextMuted
import com.omni.llmdashboard.ui.theme.TextPrimary
import com.omni.llmdashboard.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel = hiltViewModel(),
    cookieManager: OmniCookieManager
) {
    val uiState by viewModel.uiState.collectAsState()
    val sessions by viewModel.sessions.collectAsState()

    Box(modifier = Modifier.fillMaxSize().background(BackgroundDeep)) {

        // ── Main settings content ──────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(Modifier.height(16.dp))

            // Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(24.dp)
                )
                Text(
                    text = "  Account Setup",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = "Link your existing AI accounts. No API keys required.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            Spacer(Modifier.height(20.dp))

            // ── Info banner ────────────────────────────────────────────────
            InfoBanner()

            Spacer(Modifier.height(20.dp))

            Text(
                text = "LINKED ACCOUNTS",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                letterSpacing = 1.2.sp
            )

            Spacer(Modifier.height(10.dp))

            // ── Account panels ─────────────────────────────────────────────
            LLMProvider.values().forEach { provider ->
                val session = sessions[provider] ?: SessionState(provider)
                AccountLinkPanel(
                    provider = provider,
                    sessionState = session,
                    onLinkClick = { viewModel.startLinking(provider) },
                    onUnlinkClick = { viewModel.requestUnlink(provider) },
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }

            Spacer(Modifier.height(24.dp))
            HorizontalDivider(color = BorderSubtle)
            Spacer(Modifier.height(20.dp))

            // ── How it works section ───────────────────────────────────────
            HowItWorksSection()

            Spacer(Modifier.height(40.dp))
        }

        // ── Auth overlay — shown on top of settings ────────────────────────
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

        // ── Unlink confirmation dialog ─────────────────────────────────────
        if (uiState.unlinkConfirmProvider != null) {
            val prov = uiState.unlinkConfirmProvider!!
            AlertDialog(
                onDismissRequest = { viewModel.dismissUnlinkDialog() },
                icon = {
                    Icon(Icons.Rounded.Warning, null, tint = StatusError)
                },
                title = {
                    Text("Unlink ${prov.displayName}?", color = TextPrimary)
                },
                text = {
                    Text(
                        "Your saved session cookies for ${prov.displayName} will be deleted. " +
                        "You will need to sign in again to use it.",
                        color = TextSecondary
                    )
                },
                confirmButton = {
                    Button(
                        onClick = { viewModel.confirmUnlink() },
                        colors = ButtonDefaults.buttonColors(containerColor = StatusError)
                    ) {
                        Text("Unlink")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { viewModel.dismissUnlinkDialog() }) {
                        Text("Cancel")
                    }
                },
                containerColor = BackgroundCard
            )
        }
    }
}

@Composable
private fun InfoBanner() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = StatusWarning.copy(alpha = 0.08f)),
        border = androidx.compose.foundation.BorderStroke(1.dp, StatusWarning.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.Rounded.Info, null, tint = StatusWarning, modifier = Modifier.size(18.dp))
            Column {
                Text(
                    text = "Session-based Authentication",
                    style = MaterialTheme.typography.labelLarge,
                    color = StatusWarning,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "OmniLLM uses your browser session cookies stored securely in device storage. " +
                           "No passwords are stored. Sessions expire when you log out of the provider website.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun HowItWorksSection() {
    Text(
        text = "HOW IT WORKS",
        style = MaterialTheme.typography.labelSmall,
        color = TextMuted,
        letterSpacing = 1.2.sp
    )
    Spacer(Modifier.height(12.dp))

    val steps = listOf(
        "1" to "Tap 'Link' on any provider above",
        "2" to "Sign in using your existing account (Google, Email, or OTP)",
        "3" to "Session cookies are captured and stored in Android's encrypted storage",
        "4" to "The app injects your prompt into hidden browser sessions for each provider",
        "5" to "Responses stream back simultaneously into the dashboard"
    )

    steps.forEach { (num, text) ->
        Row(
            modifier = Modifier.padding(vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(BackgroundElevated),
                contentAlignment = Alignment.Center
            ) {
                Text(num, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
