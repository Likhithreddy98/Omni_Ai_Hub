package com.omni.llmdashboard.ui.screens.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import com.omni.llmdashboard.domain.model.LLMProvider
import com.omni.llmdashboard.domain.model.ResponseState
import com.omni.llmdashboard.engine.HeadlessWebViewPool
import com.omni.llmdashboard.ui.components.ChatInputBar
import com.omni.llmdashboard.ui.components.LLMResponseCard
import com.omni.llmdashboard.ui.theme.AccentPrimary
import com.omni.llmdashboard.ui.theme.AccentSecondary
import com.omni.llmdashboard.ui.theme.BackgroundCard
import com.omni.llmdashboard.ui.theme.BackgroundDeep
import com.omni.llmdashboard.ui.theme.BackgroundElevated
import com.omni.llmdashboard.ui.theme.BorderSubtle
import com.omni.llmdashboard.ui.theme.TextMuted
import com.omni.llmdashboard.ui.theme.TextPrimary
import com.omni.llmdashboard.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import kotlin.OptIn

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel(),
    webViewPool: HeadlessWebViewPool,
    onNavigateToSettings: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsState()
    val sessions by viewModel.sessions.collectAsState()
    val pagerState = rememberPagerState(pageCount = { LLMProvider.values().size + 1 })
    val scope = rememberCoroutineScope()

    // Tab labels: "All" + each provider name
    val tabs = listOf("All") + LLMProvider.values().map { it.displayName }

    Box(modifier = Modifier.fillMaxSize().background(BackgroundDeep)) {

        Column(modifier = Modifier.fillMaxSize()) {

            // ── App header ───────────────────────────────────────────────────
            HomeTopBar(
                linkedCount = sessions.count { (_, s) -> s.isLinked },
                onClear = viewModel::clearResponses,
                onSettingsClick = onNavigateToSettings,
                hasContent = uiState.responses.values.any { it.text.isNotBlank() }
            )

            // ── Provider tabs ────────────────────────────────────────────────
            ProviderTabRow(
                tabs = tabs,
                selectedIndex = pagerState.currentPage,
                onTabClick = { i -> scope.launch { pagerState.animateScrollToPage(i) } }
            )

            HorizontalDivider(color = BorderSubtle)

            // ── Response pager ───────────────────────────────────────────────
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                if (page == 0) {
                    // "All" page — vertical stack of all three cards
                    AllResponsesView(
                        responses = uiState.responses,
                        isSubmitting = uiState.isSubmitting,
                        onRelinkClick = { provider ->
                            onNavigateToSettings()
                        }
                    )
                } else {
                    // Single provider page
                    val provider = LLMProvider.values()[page - 1]
                    val response = uiState.responses[provider]
                        ?: com.omni.llmdashboard.domain.model.LLMResponse.idle(provider)
                    SingleProviderView(
                        response = response,
                        onRelinkClick = { onNavigateToSettings() }
                    )
                }
            }

            // ── Input bar ────────────────────────────────────────────────────
            HorizontalDivider(color = BorderSubtle)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BackgroundElevated)
                    .navigationBarsPadding()
            ) {
                ChatInputBar(
                    value = uiState.promptText,
                    onValueChange = viewModel::onPromptChange,
                    onSend = viewModel::sendPrompt,
                    isSubmitting = uiState.isSubmitting
                )
            }
        }

        // ── Hidden headless WebViews attached to window ──────────────────────
        // They must be part of the layout tree to render pages.
        // Sized at 0.dp so they are invisible.
        HiddenWebViewLayer(webViewPool = webViewPool)
    }
}

// ── Sub-composables ──────────────────────────────────────────────────────────

@Composable
private fun HomeTopBar(
    linkedCount: Int,
    hasContent: Boolean,
    onClear: () -> Unit,
    onSettingsClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .background(BackgroundElevated)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.linearGradient(listOf(AccentPrimary, AccentSecondary))
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = "OmniLLM",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )
                Text(
                    text = "$linkedCount account${if (linkedCount != 1) "s" else ""} linked",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            AnimatedVisibility(visible = hasContent) {
                IconButton(onClick = onClear) {
                    Icon(Icons.Rounded.Clear, "Clear", tint = TextMuted, modifier = Modifier.size(20.dp))
                }
            }
            IconButton(onClick = onSettingsClick) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(BackgroundCard)
                        .border(1.dp, BorderSubtle, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Dashboard,
                        contentDescription = "Settings",
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ProviderTabRow(
    tabs: List<String>,
    selectedIndex: Int,
    onTabClick: (Int) -> Unit
) {
    ScrollableTabRow(
        selectedTabIndex = selectedIndex,
        containerColor = BackgroundElevated,
        contentColor = AccentPrimary,
        edgePadding = 16.dp,
        indicator = { tabPositions ->
            if (selectedIndex < tabPositions.size) {
                TabRowDefaults.SecondaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(tabPositions[selectedIndex]),
                    color = AccentPrimary,
                    height = 2.dp
                )
            }
        },
        divider = {}
    ) {
        tabs.forEachIndexed { index, label ->
            Tab(
                selected = selectedIndex == index,
                onClick = { onTabClick(index) },
                modifier = Modifier.height(44.dp)
            ) {
                val color = if (selectedIndex == index) AccentPrimary else TextMuted
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = color,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
private fun AllResponsesView(
    responses: Map<LLMProvider, com.omni.llmdashboard.domain.model.LLMResponse>,
    isSubmitting: Boolean,
    onRelinkClick: (LLMProvider) -> Unit
) {
    val scrollState = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LLMProvider.values().forEach { provider ->
            val response = responses[provider]
                ?: com.omni.llmdashboard.domain.model.LLMResponse.idle(provider)
            LLMResponseCard(
                response = response,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(
                        when {
                            response.text.length > 500 -> 320.dp
                            response.state == ResponseState.IDLE -> 100.dp
                            else -> 200.dp
                        }
                    ),
                onRelinkClick = onRelinkClick
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun SingleProviderView(
    response: com.omni.llmdashboard.domain.model.LLMResponse,
    onRelinkClick: (LLMProvider) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(12.dp)
    ) {
        LLMResponseCard(
            response = response,
            modifier = Modifier.fillMaxSize(),
            onRelinkClick = onRelinkClick
        )
    }
}

/**
 * Attaches all three headless WebViews to the Compose layout at 0×0 size.
 * Required so Android can render their pages (WebViews need a window attachment).
 */
@Composable
private fun HiddenWebViewLayer(webViewPool: HeadlessWebViewPool) {
    Box(modifier = Modifier.size(0.dp)) {
        LLMProvider.values().forEach { provider ->
            AndroidView(
                factory = { webViewPool.getWebView(provider) },
                modifier = Modifier.size(0.dp),
                update = { /* no-op — pool manages its own state */ }
            )
        }
    }
}
