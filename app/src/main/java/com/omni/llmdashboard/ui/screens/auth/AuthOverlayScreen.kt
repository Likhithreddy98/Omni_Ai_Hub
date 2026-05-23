package com.omni.llmdashboard.ui.screens.auth

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.omni.llmdashboard.data.local.OmniCookieManager
import com.omni.llmdashboard.domain.model.LLMProvider
import com.omni.llmdashboard.ui.theme.Ink
import com.omni.llmdashboard.ui.theme.Ink4
import com.omni.llmdashboard.ui.theme.Paper
import com.omni.llmdashboard.ui.theme.Paper2
import com.omni.llmdashboard.ui.theme.Rule
import com.omni.llmdashboard.ui.theme.StatusAmber
import kotlinx.coroutines.delay

/**
 * Full-screen auth overlay WebView.
 *
 * Key fixes:
 * 1. CHROME USER-AGENT: No "wv" flag — prevents Google from blocking the auth flow
 * 2. X-Requested-With suppression: For Google domains we reload with empty header
 *    so Google OAuth doesn't detect embedded WebView
 * 3. DELAYED cookie capture: We wait 1.5s after URL match for cookies to settle
 * 4. GOOGLE OAUTH HINT: Shows info banner when on accounts.google.com explaining
 *    to use email/password if Google Sign-In button fails
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun AuthOverlayScreen(
    provider: LLMProvider,
    cookieManager: OmniCookieManager,
    onAuthSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    var isLoading by remember { mutableStateOf(true) }
    var currentUrl by remember { mutableStateOf(provider.loginUrl) }
    var showGoogleHint by remember { mutableStateOf(false) }
    var captureTriggered by remember { mutableStateOf(false) }
    val brandColor = provider.brandColorCompose()

    LaunchedEffect(captureTriggered) {
        if (!captureTriggered) return@LaunchedEffect
        // Wait for cookies to settle after redirect
        delay(1500)
        val captured = cookieManager.captureCookies(provider)
        if (captured) {
            onAuthSuccess()
        } else {
            // Retry once more after another second
            delay(1000)
            val retried = cookieManager.captureCookies(provider)
            if (retried) {
                onAuthSuccess()
            } else {
                // If it completely failed (e.g. false positive URL match), reset so it can trigger again
                captureTriggered = false
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Paper)) {
        Column(modifier = Modifier.fillMaxSize()) {

            // ── Top bar ─────────────────────────────────────────────────────
            AuthTopBar(
                provider = provider,
                currentUrl = currentUrl,
                isLoading = isLoading,
                onDismiss = onDismiss
            )

            // ── Loading bar ──────────────────────────────────────────────────
            AnimatedVisibility(visible = isLoading, enter = fadeIn(), exit = fadeOut()) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = brandColor,
                    trackColor = Rule,
                    strokeCap = StrokeCap.Round
                )
            }

            // ── Google OAuth hint banner (shown on accounts.google.com) ──────
            AnimatedVisibility(visible = showGoogleHint, enter = fadeIn(), exit = fadeOut()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(StatusAmber.copy(alpha = 0.12f))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = StatusAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "If 'Continue with Google' fails, use email/password login instead.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Ink4
                    )
                }
            }

            // ── WebView ───────────────────────────────────────────────────────
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            @Suppress("DEPRECATION")
                            databaseEnabled = true
                            javaScriptCanOpenWindowsAutomatically = false
                            setSupportMultipleWindows(false)
                            setSupportZoom(true)
                            builtInZoomControls = true
                            displayZoomControls = false
                            loadWithOverviewMode = true
                            useWideViewPort = true
                            
                            // ★ CRITICAL: Mobile UA without "wv" flag
                            // Unifies the auth session fingerprint with the headless engine
                            userAgentString =
                                "Mozilla/5.0 (Linux; Android 14; Pixel 8) " +
                                "AppleWebKit/537.36 (KHTML, like Gecko) " +
                                "Chrome/124.0.6367.82 Mobile Safari/537.36"
                        }
                        
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                        webViewClient = object : WebViewClient() {

                            override fun onPageStarted(
                                view: WebView, url: String?, favicon: Bitmap?
                            ) {
                                super.onPageStarted(view, url, favicon)
                                isLoading = true
                                currentUrl = url ?: currentUrl

                                // Show Google sign-in hint on Google OAuth pages
                                showGoogleHint = url?.contains("accounts.google.com") == true
                            }

                            override fun onPageFinished(view: WebView, url: String?) {
                                super.onPageFinished(view, url)
                                isLoading = false
                                url ?: return

                                // ★ Success URL detection — check all comma-separated patterns
                                val patterns = provider.successUrlPattern.split(",")
                                val isSuccess = patterns.any { rawPattern ->
                                    val pattern = rawPattern.trim()
                                    if (pattern.startsWith("^") && pattern.endsWith("${'$'}")) {
                                        url.matches(pattern.toRegex(RegexOption.IGNORE_CASE))
                                    } else {
                                        url.contains(pattern, ignoreCase = true)
                                    }
                                }

                                if (isSuccess && !captureTriggered) {
                                    captureTriggered = true
                                }
                            }

                            override fun shouldOverrideUrlLoading(
                                view: WebView,
                                request: WebResourceRequest
                            ): Boolean {
                                return false // Let WebView handle all URLs natively to preserve OAuth state
                            }
                        }

                        // Load initial URL with header suppressed only for the very first load to bypass 403
                        if (provider == LLMProvider.GEMINI) {
                            loadUrl(provider.loginUrl, mapOf("X-Requested-With" to ""))
                        } else {
                            loadUrl(provider.loginUrl)
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun AuthTopBar(
    provider: LLMProvider,
    currentUrl: String,
    isLoading: Boolean,
    onDismiss: () -> Unit
) {
    val brandColor = provider.brandColorCompose()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .background(Paper2)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close",
                tint = Ink4
            )
        }

        Spacer(Modifier.width(6.dp))

        // Provider badge
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(brandColor.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = provider.iconChar,
                style = MaterialTheme.typography.labelSmall,
                color = brandColor
            )
        }

        Spacer(Modifier.width(8.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Sign in to ${provider.displayName}",
                style = MaterialTheme.typography.titleSmall,
                color = Ink
            )
            Text(
                text = currentUrl.take(55) + if (currentUrl.length > 55) "…" else "",
                style = MaterialTheme.typography.labelSmall,
                color = Ink4,
                maxLines = 1
            )
        }

        Spacer(Modifier.width(6.dp))

        Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = "Secure",
            tint = if (currentUrl.startsWith("https")) brandColor else Color.Red,
            modifier = Modifier.size(16.dp)
        )

        if (isLoading) {
            Spacer(Modifier.width(6.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(16.dp),
                color = brandColor,
                strokeWidth = 2.dp
            )
        }

        Spacer(Modifier.width(8.dp))
    }
}
