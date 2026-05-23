package com.omni.llmdashboard.ui.screens.auth

import android.annotation.SuppressLint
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.omni.llmdashboard.data.local.OmniCookieManager
import com.omni.llmdashboard.domain.model.LLMProvider
import com.omni.llmdashboard.ui.theme.BackgroundDeep
import com.omni.llmdashboard.ui.theme.BackgroundElevated
import com.omni.llmdashboard.ui.theme.BorderSubtle
import com.omni.llmdashboard.ui.theme.TextMuted
import com.omni.llmdashboard.ui.theme.TextPrimary

/**
 * Full-screen auth overlay WebView.
 *
 * Displayed when the user taps "Link" on a provider panel.
 * Loads the provider's login URL in a visible, interactive WebView.
 * Monitors URL changes — when the URL matches the provider's [LLMProvider.successUrlPattern],
 * it captures cookies via [OmniCookieManager] and calls [onAuthSuccess].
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
    val brandColor = provider.brandColorCompose()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDeep)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {

            // ── Top chrome bar ───────────────────────────────────────────────
            AuthTopBar(
                provider = provider,
                currentUrl = currentUrl,
                isLoading = isLoading,
                onDismiss = onDismiss
            )

            // ── Progress bar ──────────────────────────────────────────────────
            AnimatedVisibility(visible = isLoading, enter = fadeIn(), exit = fadeOut()) {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth(),
                    color = brandColor,
                    trackColor = BackgroundElevated,
                    strokeCap = StrokeCap.Round
                )
            }

            // ── WebView ───────────────────────────────────────────────────────
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        settings.apply {
                            javaScriptEnabled = true
                            domStorageEnabled = true
                            databaseEnabled = true
                            setSupportMultipleWindows(true)
                            userAgentString =
                                "Mozilla/5.0 (Linux; Android 14; Pixel 8) " +
                                "AppleWebKit/537.36 (KHTML, like Gecko) " +
                                "Chrome/124.0.0.0 Mobile Safari/537.36"
                        }

                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView, url: String?, favicon: android.graphics.Bitmap?) {
                                super.onPageStarted(view, url, favicon)
                                isLoading = true
                                currentUrl = url ?: currentUrl
                            }

                            override fun onPageFinished(view: WebView, url: String?) {
                                super.onPageFinished(view, url)
                                isLoading = false
                                url ?: return

                                // Check if login succeeded
                                if (provider.successUrlPattern.split(",").any { pattern ->
                                        url.contains(pattern.trim(), ignoreCase = true)
                                    }) {
                                    // Capture cookies immediately after successful redirect
                                    val captured = cookieManager.captureCookies(provider)
                                    if (captured) {
                                        onAuthSuccess()
                                    }
                                }
                            }

                            override fun shouldOverrideUrlLoading(
                                view: WebView,
                                request: WebResourceRequest
                            ): Boolean {
                                // Allow all navigations — needed for OAuth redirects
                                return false
                            }
                        }

                        loadUrl(provider.loginUrl)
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
            .background(BackgroundElevated)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close auth",
                tint = TextMuted
            )
        }

        Spacer(Modifier.width(8.dp))

        // Provider badge
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(brandColor.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Text(text = provider.iconChar, color = brandColor)
        }

        Spacer(Modifier.width(8.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Sign in to ${provider.displayName}",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Text(
                text = currentUrl.take(60) + if (currentUrl.length > 60) "…" else "",
                style = MaterialTheme.typography.bodySmall,
                color = TextMuted,
                maxLines = 1
            )
        }

        Spacer(Modifier.width(8.dp))

        // Secure padlock
        Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = "Secure",
            tint = if (currentUrl.startsWith("https")) provider.brandColorCompose()
                   else MaterialTheme.colorScheme.error,
            modifier = Modifier
                .size(18.dp)
                .padding(end = 8.dp)
        )

        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = brandColor,
                strokeWidth = 2.dp
            )
            Spacer(Modifier.width(8.dp))
        }
    }
}
