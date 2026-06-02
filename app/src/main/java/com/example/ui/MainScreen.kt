package com.example.ui

import android.app.Activity
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import android.content.Intent
import androidx.compose.ui.platform.LocalContext
import android.view.View
import android.widget.FrameLayout
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.viewmodel.MainViewModel
import com.example.viewmodel.UiState
import com.example.webview.AiPlatform
import com.example.webview.WebViewManager
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AiLogo(platform: AiPlatform, modifier: Modifier = Modifier, iconSize: Dp = 16.dp, isInactive: Boolean = false) {
    val alphaFactor = if (isInactive) 0.5f else 1.0f
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (isInactive) MaterialTheme.colorScheme.surfaceVariant else platform.brandColor.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center
    ) {
        var logoError by remember { mutableStateOf(false) }
        val fallbackText = platform.title.take(2).uppercase()
        if (!logoError) {
            val colorMatrix = androidx.compose.ui.graphics.ColorMatrix()
            if (isInactive) colorMatrix.setToSaturation(0f)
            
            AsyncImage(
                model = platform.logoUrl,
                contentDescription = platform.title,
                modifier = Modifier.size(iconSize).alpha(alphaFactor),
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                colorFilter = if (isInactive) androidx.compose.ui.graphics.ColorFilter.colorMatrix(colorMatrix) else null,
                onError = { logoError = true }
            )
        } else {
            Text(
                text = fallbackText,
                color = if (isInactive) MaterialTheme.colorScheme.onSurfaceVariant else platform.brandColor,
                fontWeight = FontWeight.Bold,
                fontSize = (iconSize.value * 0.45).toFloat().sp
            )
        }
    }
}

@Composable
fun MainScreen(viewModel: MainViewModel) {
    var showSplash by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        delay(3000)
        showSplash = false
    }

    val state by viewModel.uiState.collectAsState()

    Box(modifier = Modifier.fillMaxSize()) {
        if (!showSplash) {
            if (state.showWelcomeScreen) {
                WelcomeScreen(viewModel)
            } else if (state.showInstructionScreen) {
                InstructionScreen(viewModel)
            } else {
                AppContent(viewModel)
            }
        }

        AnimatedVisibility(
            visible = showSplash,
            enter = fadeIn(),
            exit = fadeOut(animationSpec = tween(800))
        ) {
            SplashUI()
        }
    }
}

@Composable
fun SplashUI() {
    val spin = remember { Animatable(0f) }
    val mergePhase = remember { Animatable(0f) }
    val iconScale = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            spin.animateTo(
                targetValue = 1080f,
                animationSpec = tween(1500, easing = EaseInOutCubic)
            )
        }
        launch {
            delay(1100)
            mergePhase.animateTo(
                targetValue = 1f,
                animationSpec = tween(400, easing = EaseInCubic)
            )
            iconScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
            textAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(400, easing = LinearEasing)
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F5F0)), // Light theme background
        contentAlignment = Alignment.Center
    ) {
        val centerOffset = 60.dp
        val colors = listOf(
            Color(0xFF00E5FF), // Cyan
            Color(0xFFFF1744), // Red
            Color(0xFFFFC107), // Yellow
            Color(0xFF00E676)  // Green
        )
        
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Box(modifier = Modifier.size(120.dp), contentAlignment = Alignment.Center) {
                // The emerging icon
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .scale(iconScale.value)
                        .alpha(iconScale.value.coerceIn(0f, 1f))
                        .clip(RoundedCornerShape(22.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = com.example.R.drawable.ic_launcher_background),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize()
                    )
                    Image(
                        painter = painterResource(id = com.example.R.drawable.ic_launcher_foreground),
                        contentDescription = "App Icon",
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // The spinning dots
                if (iconScale.value < 0.2f) {
                    for (i in 0 until 4) {
                        val angle = Math.toRadians((spin.value + i * 90 - 90).toDouble())
                        val distance = (1f - mergePhase.value) * centerOffset.value
                        
                        val offsetX = distance * kotlin.math.cos(angle).toFloat()
                        val offsetY = distance * kotlin.math.sin(angle).toFloat()
                        
                        Box(
                            modifier = Modifier
                                .offset(offsetX.dp, offsetY.dp)
                                .size(24.dp)
                                .alpha((1f - iconScale.value * 5f).coerceIn(0f, 1f))
                                .clip(androidx.compose.foundation.shape.CircleShape)
                                .background(colors[i])
                        )
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(24.dp))
            
            Text(
                "Omni AI Hub",
                fontSize = 32.sp,
                color = Color(0xFF0F0E0C),
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                modifier = Modifier.alpha(textAlpha.value.coerceIn(0f, 1f))
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppContent(
    viewModel: MainViewModel
) {
    val state by viewModel.uiState.collectAsState()
    var currentNavTab by remember { mutableStateOf(0) }
    
    val loadedPlatforms = remember { mutableStateListOf<AiPlatform>() }
    LaunchedEffect(state.activePlatforms) {
        state.activePlatforms.forEach { platform ->
            if (!loadedPlatforms.contains(platform)) {
                delay(1000)
                loadedPlatforms.add(platform)
            }
        }
    }

    Scaffold(
        bottomBar = {
            BottomNavBar(if (currentNavTab == 5) -1 else currentNavTab) { currentNavTab = it }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (currentNavTab != 5) {
                Box(modifier = Modifier.size(1.dp).alpha(0.01f)) {
                    loadedPlatforms.forEach { platform ->
                        if (state.activePlatforms.contains(platform)) {
                            androidx.compose.ui.viewinterop.AndroidView(
                                factory = { context ->
                                    android.widget.FrameLayout(context).apply {
                                        val wv = com.example.webview.WebViewManager.getWebView(context, platform)
                                        (wv.parent as? android.view.ViewGroup)?.removeView(wv)
                                        addView(wv)
                                    }
                                },
                                update = { frame ->
                                    val wv = com.example.webview.WebViewManager.getWebView(frame.context, platform)
                                    if (wv.parent != frame) {
                                        (wv.parent as? android.view.ViewGroup)?.removeView(wv)
                                        frame.addView(wv)
                                    }
                                },
                                modifier = Modifier.size(1.dp)
                            )
                        }
                    }
                }
            }

            AnimatedContent(targetState = currentNavTab, label = "tabAnim", transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(300)) }) { tab ->
                when (tab) {
                    0 -> HomeTab(viewModel)
                    1 -> CompareTab(state.streamingResponses, state.activePlatforms)
                    2 -> HistoryTab(viewModel)
                    3 -> SettingsTab(
                        userName = state.userName,
                        onUserNameChange = { viewModel.updateUserName(it) },
                        userEmail = state.userEmail,
                        onUserEmailChange = { viewModel.updateUserEmail(it) },
                        activePlatforms = state.activePlatforms,
                        onTogglePlatform = { viewModel.togglePlatformActive(it) },
                        onNavigateToBrowser = { 
                            viewModel.onTabSelected(it.title)
                            currentNavTab = 5 
                        }
                    )
                    4 -> ProfileTab(viewModel)
                    5 -> EnginesTab(
                        viewModel = viewModel,
                        selectedTab = state.selectedTab,
                        isVisible = currentNavTab == 5,
                        onBack = { currentNavTab = 3 }
                    )
                }
            }
        }
    }
}

@Composable
fun BottomNavBar(currentIndex: Int, onSelect: (Int) -> Unit) {
    val items = listOf(
        Pair("Home", Icons.Default.Home),
        Pair("Compare", Icons.Default.Layers),
        Pair("History", Icons.Default.History),
        Pair("Settings", Icons.Default.Settings),
        Pair("Profile", Icons.Default.Person)
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(16.dp, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp), clip = true)
            .background(Color(0xFFF7F5F0))
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { index, pair ->
            val isSelected = currentIndex == index
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onSelect(index) }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = pair.second,
                    contentDescription = pair.first,
                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = pair.first,
                    fontSize = 10.sp,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun HomeTab(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsState()
    
    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spokenText = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.get(0)
            if (!spokenText.isNullOrEmpty()) {
                viewModel.onPromptChange(state.promptInput + (if (state.promptInput.isEmpty()) "" else " ") + spokenText)
            }
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris ->
        viewModel.addImageUris(uris)
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F5F0))
            .imePadding()
    ) {
        val scrollState = rememberScrollState()
        
        // Scrollable content area
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(scrollState)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp)
                    .systemBarsPadding(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "AI AGGREGATOR",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        letterSpacing = 1.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                    
                    var helloText by remember { mutableStateOf("") }
                    val targetText = "Omni AI"
                    LaunchedEffect(targetText) {
                        helloText = ""
                        for (i in targetText.indices) {
                            delay(65)
                            helloText = targetText.take(i + 1)
                        }
                    }
                    val infiniteTransition = rememberInfiniteTransition()
                    val cursorAlpha by infiniteTransition.animateFloat(
                        initialValue = 0f, targetValue = 1f,
                        animationSpec = infiniteRepeatable(animation = tween(500), repeatMode = RepeatMode.Reverse)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(helloText, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                        Text("|", fontSize = 28.sp, fontWeight = FontWeight.Light, modifier = Modifier.alpha(cursorAlpha))
                    }
                }
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = state.userName.take(2).uppercase(),
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }

            // Active Models
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ACTIVE MODELS",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Beautiful vertical card list of all platforms (exactly as requested from Reference Image)
            Column(
                modifier = Modifier.padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AiPlatform.values().forEach { platform ->
                    val isActive = state.activePlatforms.contains(platform)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { viewModel.togglePlatformActive(platform) },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isActive) Color.White else Color.White.copy(alpha = 0.5f)
                        ),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isActive) platform.brandColor.copy(alpha = 0.2f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.1f)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (isActive) 2.dp else 0.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // High Quality AI brand icon with fallback
                            AiLogo(platform = platform, modifier = Modifier.size(36.dp), iconSize = 22.dp)

                            Spacer(Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = platform.title,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = platform.subTitle,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                                )
                            }

                            // Active / Connected status dot indicator matching image
                            Row(
                                modifier = Modifier.padding(start = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.End
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (isActive) Color(0xFF22C55E) else Color(0xFF9CA3AF))
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isActive) "Active" else "Not linked",
                                    fontSize = 11.sp,
                                    color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Dynamic content placeholder / Responses list
            val hasResponses = state.streamingResponses.isNotEmpty() && state.streamingResponses.values.any { it.isNotBlank() }

            if (!hasResponses) {
                // Image reference style: Show chips list + centered instruction placeholders
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        state.activePlatforms.forEach { platform ->
                            AiLogo(platform, modifier = Modifier.size(28.dp), iconSize = 16.dp)
                        }
                    }
                    
                    Spacer(Modifier.height(24.dp))
                    
                    Text(
                        text = "Type a prompt below",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Responses from all linked models will appear here simultaneously in real-time.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp, start = 12.dp, end = 12.dp)
                    )
                }
            } else {
                // Responses Stream with Clear All normal option & gradual size extension!
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "RESPONSES",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = { viewModel.clearResponses() },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Clear Chat", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .padding(horizontal = 24.dp)
                        .padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    state.activePlatforms.forEach { platform ->
                        val response = state.streamingResponses[platform]
                        if (!response.isNullOrEmpty()) {
                            // Card with gradual scale/sizing extension animation (animateContentSize)
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateContentSize(
                                        animationSpec = spring(
                                            dampingRatio = Spring.DampingRatioNoBouncy,
                                            stiffness = Spring.StiffnessMediumLow
                                        )
                                    ),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        AiLogo(platform, modifier = Modifier.size(24.dp), iconSize = 14.dp)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = platform.title,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = platform.brandColor
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = response,
                                        fontSize = 14.sp,
                                        lineHeight = 22.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Pinned Bottom Chat Input Box Area (Exactly matching reference layout style & warm elements)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFFF7F5F0))
        ) {
            Column {
                // Attached Images Row above input
                if (state.selectedImages.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFFF7F5F0).copy(alpha = 0.9f))
                            .padding(horizontal = 24.dp, vertical = 8.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        state.selectedImages.forEach { uri ->
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                AsyncImage(
                                    model = uri,
                                    contentDescription = "Selected Image",
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.6f))
                                        .clickable { viewModel.removeImageUri(uri) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove Image",
                                        tint = Color.White,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // INJECT PROMPT Header Row for visual structure (As in screenshot)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFF7F5F0).copy(alpha = 0.9f))
                        .padding(horizontal = 24.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "INJECT PROMPT",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                    
                    var showTemplatesMenu by remember { mutableStateOf(false) }
                    Box {
                        Text(
                            text = "Templates",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { showTemplatesMenu = true }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                        DropdownMenu(
                            expanded = showTemplatesMenu,
                            onDismissRequest = { showTemplatesMenu = false }
                        ) {
                            val templatesList = listOf(
                                "Summarize the key points in simple bullets.",
                                "Analyze this query step by step.",
                                "Write a professional, friendly email response.",
                                "Brainstorm 5 creative ideas or alternatives."
                            )
                            templatesList.forEach { template ->
                                DropdownMenuItem(
                                    text = { Text(template, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    onClick = {
                                        viewModel.onPromptChange(template)
                                        showTemplatesMenu = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Warm input box card
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp, top = 4.dp)
                        .shadow(4.dp, RoundedCornerShape(26.dp)),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF1EDE4)), // warm background as shown in image
                    shape = RoundedCornerShape(26.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.08f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        // Prompt text area
                        OutlinedTextField(
                            value = state.promptInput,
                            onValueChange = { viewModel.onPromptChange(it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp, max = 110.dp),
                            placeholder = { 
                                Text(
                                    text = "Send a prompt simultaneously...",
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                ) 
                            },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
                            singleLine = false,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                disabledBorderColor = Color.Transparent,
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent
                            )
                        )

                        // Bottom accessories row
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Image attachment shortcut (Paperclip style layout)
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .clickable {
                                            try {
                                                imagePickerLauncher.launch("image/*")
                                            } catch (e: Exception) {}
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AddPhotoAlternate,
                                        contentDescription = "Attach image",
                                        tint = Color(0xFF4A4947),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                // Voice Recording Button
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .clickable {
                                            try {
                                                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                                }
                                                speechLauncher.launch(intent)
                                            } catch (e: Exception) {}
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Mic,
                                        contentDescription = "Mic",
                                        tint = Color(0xFF4A4947),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                // Active Connected Target Pills (As in bottom part of original image)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    state.activePlatforms.forEach { platform ->
                                        AiLogo(platform, modifier = Modifier.size(22.dp), iconSize = 12.dp)
                                    }
                                }
                            }

                            // Circular Send Button
                            IconButton(
                                onClick = { if (!state.isGenerating && state.promptInput.any()) viewModel.sendPrompt() },
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (state.isGenerating || state.promptInput.isBlank()) Color.Gray.copy(alpha = 0.25f)
                                        else MaterialTheme.colorScheme.primary
                                    ),
                                enabled = !state.isGenerating && state.promptInput.isNotBlank()
                            ) {
                                if (state.isGenerating) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Send",
                                        tint = if (state.promptInput.isBlank()) Color.Gray else Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CompareTab(streamingResponses: Map<AiPlatform, String>, activePlatforms: Set<AiPlatform>) {
    val context = LocalContext.current
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 24.dp).systemBarsPadding(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("SIDE-BY-SIDE", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Compare", fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
            IconButton(onClick = {
                val shareText = streamingResponses.entries.joinToString("\n\n") { "${it.key.title}:\n${it.value}" }
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "Omni AI Hub Responses:\n\n$shareText")
                }
                context.startActivity(Intent.createChooser(intent, "Share Responses"))
            }) {
                Icon(androidx.compose.material.icons.Icons.Default.Share, contentDescription = "Share")
            }
        }

        if (activePlatforms.isEmpty()) {
            Text("No active platforms selected.", modifier = Modifier.padding(24.dp))
            return
        }

        Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp).padding(bottom = 80.dp)) {
            activePlatforms.forEach { platform ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .animateContentSize(
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        ),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AiLogo(platform, modifier = Modifier.size(28.dp), iconSize = 16.dp)
                            Spacer(Modifier.width(8.dp))
                            Text(platform.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(
                            streamingResponses[platform] ?: "Waiting for response...", 
                            fontSize = 13.sp, lineHeight = 20.sp, color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.width(8.dp).height(8.dp).clip(CircleShape).background(platform.brandColor))
                            Spacer(Modifier.width(8.dp))
                            Text("Engine Responded", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = platform.brandColor)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EnginesTab(viewModel: MainViewModel, selectedTab: String, isVisible: Boolean, onBack: () -> Unit) {
    val tabs = AiPlatform.values().map { it.title }
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.systemBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp)) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back")
            }
            ScrollableTabRow(
                selectedTabIndex = tabs.indexOf(selectedTab).takeIf { it >= 0 } ?: 0,
                edgePadding = 8.dp,
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.weight(1f)
            ) {
                tabs.forEach { tab ->
                    Tab(
                        selected = selectedTab == tab,
                        onClick = { viewModel.onTabSelected(tab) },
                        text = { Text(tab, fontSize = 14.sp) }
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f).padding(top = 8.dp)) {
            val loadedPlatforms = remember { mutableStateListOf<AiPlatform>() }
            
            LaunchedEffect(Unit) {
                AiPlatform.values().forEach { platform ->
                    if (!loadedPlatforms.contains(platform)) {
                        delay(1500)
                        loadedPlatforms.add(platform)
                    }
                }
            }
            
            AiPlatform.values().forEach { platform ->
                key(platform.name) {
                    val isPlatformSelected = selectedTab == platform.title
                    if (loadedPlatforms.contains(platform)) {
                        AndroidView(
                        factory = { context ->
                            FrameLayout(context).apply {
                                val wv = WebViewManager.getWebView(context, platform)
                                (wv.parent as? android.view.ViewGroup)?.removeView(wv)
                                addView(wv)
                            }
                        },
                        update = { view ->
                            view.visibility = if (isPlatformSelected && isVisible) android.view.View.VISIBLE else android.view.View.GONE
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp))
                    )
                }
                }
            }
        }
    }
}

@Composable
fun ProfileTab(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsState()
    val stats by viewModel.stats.collectAsState(initial = Triple(0, 0, "0s"))
    val (prompts, models, avgSpeed) = stats
    
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 80.dp)) {
        Box(
            modifier = Modifier.fillMaxWidth()
                .background(Color(0xFFE8E5DF)) // Light gradient substitute
                .padding(top = 48.dp, bottom = 24.dp)
                .systemBarsPadding(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier.size(76.dp).clip(RoundedCornerShape(24.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .border(4.dp, Color.White, RoundedCornerShape(24.dp))
                        .shadow(8.dp, RoundedCornerShape(24.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(state.userName.take(2).uppercase(), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
                }
                Spacer(Modifier.height(16.dp))
                Text(state.userName, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                Text(state.userEmail, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        
        Spacer(Modifier.height(24.dp))
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("Prompts" to prompts.toString(), "Models" to models.toString()).forEach { (label, value) ->
                Card(modifier = Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                        Text(label.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Text("ACTIVE ENGINES", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 24.dp))
        Spacer(Modifier.height(8.dp))
        Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val favs = AiPlatform.values().toList()
            favs.forEach { platform ->
                Card(modifier = Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = Color.White), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        AiLogo(platform, modifier = Modifier.size(36.dp), iconSize = 22.dp)
                        Spacer(Modifier.height(8.dp))
                        Text(platform.title, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        
        Button(
            onClick = { viewModel.showInstructionsAgain() },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
        ) {
            Text("How to setup ?", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }

        Spacer(Modifier.height(32.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryTab(viewModel: MainViewModel) {
    val sessions by viewModel.chatSessions.collectAsState(initial = emptyList())
    val state by viewModel.uiState.collectAsState()
    val messages by viewModel.selectedHistoryMessages.collectAsState(initial = emptyList())
    
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp).padding(top = 24.dp).systemBarsPadding()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("ARCHIVE", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("History", fontSize = 28.sp, fontWeight = FontWeight.Bold)
            }
            if (sessions.isNotEmpty()) {
                TextButton(onClick = { viewModel.clearHistory() }) {
                    Text("Clear All", color = MaterialTheme.colorScheme.error)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(sessions, key = { it.id }) { session ->
                val dismissState = rememberSwipeToDismissBoxState(
                    confirmValueChange = {
                        if (it == SwipeToDismissBoxValue.EndToStart || it == SwipeToDismissBoxValue.StartToEnd) {
                            viewModel.deleteHistorySession(session.id)
                            true
                        } else false
                    }
                )
                SwipeToDismissBox(
                    state = dismissState,
                    backgroundContent = {
                        Box(Modifier.fillMaxSize().padding(bottom = 8.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.error).padding(horizontal = 20.dp), contentAlignment = Alignment.CenterEnd) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.White)
                        }
                    },
                    content = {
                        val isExpanded = state.selectedHistorySessionId == session.id
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { viewModel.selectHistorySession(if (isExpanded) null else session.id) },
                            colors = CardDefaults.cardColors(containerColor = if (isExpanded) Color(0xFFF1EDE4) else Color.White),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(session.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = if (isExpanded) 10 else 1, overflow = TextOverflow.Ellipsis)
                                Text(android.text.format.DateFormat.format("MMM dd, yyyy - HH:mm", session.timestamp).toString(), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                
                                if (isExpanded) {
                                    Spacer(Modifier.height(12.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                    Spacer(Modifier.height(12.dp))
                                    
                                    messages.forEach { msg ->
                                        val platform = AiPlatform.fromString(msg.platform)
                                        if (platform != null) {
                                            Row(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                                                AiLogo(platform, modifier = Modifier.size(24.dp), iconSize = 14.dp)
                                                Spacer(Modifier.width(8.dp))
                                                Column {
                                                    Text(platform.title, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                    Spacer(Modifier.height(4.dp))
                                                    Text(if (msg.response.isBlank()) "No response recorded" else msg.response, fontSize = 13.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurface)
                                                }
                                            }
                                        }
                                    }
                                    if (messages.isEmpty()) {
                                        Text("Loading details...", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                )
            }
            if (sessions.isEmpty()) {
                item {
                    Text("No history yet.", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 32.dp))
                }
            }
        }
    }
}

@Composable
fun SettingsTab(
    userName: String,
    onUserNameChange: (String) -> Unit,
    userEmail: String,
    onUserEmailChange: (String) -> Unit,
    activePlatforms: Set<AiPlatform>,
    onTogglePlatform: (AiPlatform) -> Unit,
    onNavigateToBrowser: (AiPlatform) -> Unit
) {
    var showLogsDialog by remember { mutableStateOf(false) }

    if (showLogsDialog) {
        BrowserLogsDialog(onDismissRequest = { showLogsDialog = false })
    }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp).padding(top = 24.dp, bottom = 80.dp).systemBarsPadding()) {
        Text("ACCOUNT", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Profile Setup", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        
        OutlinedTextField(
            value = userName,
            onValueChange = onUserNameChange,
            label = { Text("Your Name") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )
        
        Spacer(Modifier.height(16.dp))
        
        OutlinedTextField(
            value = userEmail,
            onValueChange = onUserEmailChange,
            label = { Text("Your Email") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )
        
        Spacer(Modifier.height(32.dp))
        
        Text("ENGINES", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text("Linked Engines", fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(24.dp))
        
        AiPlatform.values().forEach { platform ->
            val isActive = activePlatforms.contains(platform)
            Card(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AiLogo(platform, modifier = Modifier.size(44.dp), iconSize = 26.dp, isInactive = !isActive)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(platform.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            Text(if (isActive) "Enabled · ${platform.title} Web" else "Not enabled", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = isActive,
                            onCheckedChange = { onTogglePlatform(platform) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = MaterialTheme.colorScheme.outline
                            )
                        )
                    }
                    Divider(color = MaterialTheme.colorScheme.outline)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(if (isActive) Color(0xFF22C55E) else MaterialTheme.colorScheme.onSurfaceVariant.copy(0.5f)))
                            Spacer(Modifier.width(8.dp))
                            Text(if (isActive) "Session active for use" else "Enable to use in Compare", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        OutlinedButton(
                            onClick = { onNavigateToBrowser(platform) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Text(if (isActive) "Open Web" else "Link Now", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
        
        Spacer(Modifier.height(16.dp))
        Text("DIAGNOSTICS & SYSTEM", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showLogsDialog = true }
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Code,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Browser Console Logs", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    Text("Track & inspect background JS engines", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Icon(
                    imageVector = Icons.Default.ArrowForward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun ActiveModelBox(platform: AiPlatform, state: UiState, viewModel: MainViewModel) {
    val isActive = state.activePlatforms.contains(platform)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (isActive) Color.White else Color.Transparent)
            .clickable { viewModel.togglePlatformActive(platform) }
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AiLogo(platform, modifier = Modifier.size(48.dp), iconSize = 28.dp, isInactive = !isActive)
        Spacer(Modifier.height(8.dp))
        Text(platform.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(if (isActive) "Ready" else "Disabled", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(if (isActive) Color(0xFF22C55E) else Color(0xFF9B9890)))
    }
}

@Composable
fun SetupModelBox(platform: AiPlatform, state: UiState, viewModel: MainViewModel) {
    val isActive = state.activePlatforms.contains(platform)
    Card(
        modifier = Modifier.fillMaxWidth().clickable { viewModel.togglePlatformActive(platform) },
        colors = CardDefaults.cardColors(containerColor = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(0.3f) else Color.White),
        border = BorderStroke(1.dp, if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            AiLogo(platform, modifier = Modifier.size(36.dp), iconSize = 22.dp, isInactive = !isActive)
            Spacer(Modifier.height(8.dp))
            Text(platform.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
    }
}

@Composable
fun WelcomeScreen(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsState()
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F5F0))
            .systemBarsPadding()
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("Welcome to Omni AI", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Spacer(Modifier.height(8.dp))
        Text("Please set up your profile", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        
        Spacer(Modifier.height(48.dp))
        
        OutlinedTextField(
            value = state.userName,
            onValueChange = { viewModel.updateUserName(it) },
            label = { Text("Your Name") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )
        
        Spacer(Modifier.height(16.dp))
        
        OutlinedTextField(
            value = state.userAge,
            onValueChange = { viewModel.updateUserAge(it) },
            label = { Text("Your Age") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )
        
        Spacer(Modifier.height(16.dp))
        
        OutlinedTextField(
            value = state.userEmail,
            onValueChange = { viewModel.updateUserEmail(it) },
            label = { Text("Your Email") },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )
        
        Spacer(Modifier.height(32.dp))
        
        Text("Select Preferred AIs", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.Start))
        Spacer(Modifier.height(16.dp))
        
        val platforms = AiPlatform.values().toList()
        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            for (i in platforms.indices step 2) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val p1 = platforms[i]
                    Box(modifier = Modifier.weight(1f)) { SetupModelBox(p1, state, viewModel) }
                    if (i + 1 < platforms.size) {
                        val p2 = platforms[i + 1]
                        Box(modifier = Modifier.weight(1f)) { SetupModelBox(p2, state, viewModel) }
                    } else {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        
        Spacer(Modifier.height(16.dp))
        
        Button(
            onClick = { viewModel.completeOnboarding() },
            enabled = state.userName.isNotBlank() && state.activePlatforms.isNotEmpty(),
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("Get Started", fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun InstructionScreen(viewModel: MainViewModel) {
    val scrollState = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F5F0))
            .systemBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 24.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = "Setup Directions",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = "Follow these simple steps to link your AI assistants.",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            modifier = Modifier.padding(top = 4.dp, bottom = 24.dp),
            style = MaterialTheme.typography.bodyMedium
        )

        // General Setup Card
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = "1. LINK YOUR ACCOUNTS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                
                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp).padding(top = 2.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Open the Engines Tab", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            "Navigate to the Engines tab on your home navigation bar to view and manage each individual AI platform.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.1f))

                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp).padding(top = 2.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Accept All Cookies", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            "Please remember to accept the cookie banner choices presented by ChatGPT, Claude, and Gemini websites. This is critical for keeping you logged in permanently and allowing our assistant scripts to interact with the input fields.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Google Login Issues Alternative Card
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = "2. TROUBLE WITH GOOGLE SIGN-IN?",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = Color(0xFFD97706) // Warning/Amber color
                )

                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp).padding(top = 2.dp),
                        tint = Color(0xFFD97706)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Use Alternative Authentication", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            "To keep your accounts strictly secure, Google blocks some embedded browsers (such as embedded WebViews) from accessing 'Sign In with Google' buttons.\n\nTo log in easily, simply choose Email/Password sign-in, request a temporary Magic Link via email, or log in using your Phone Number/OTP. These are supported 100% reliably inside the app.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        // Beta/Development Card
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f))
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = "3. DEVELOPMENT DISCLAIMER",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(verticalAlignment = Alignment.Top) {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp).padding(top = 2.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Experimental Client", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            "Omni AI is an experimental client utility. Because AI models actively refresh and change their layout interfaces, pasting animations or submit triggers may occasionally require optimization. If an engine stops pasting as expected or appears frozen, tap the refresh trigger inside the Engines view to reload.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(32.dp))

        Button(
            onClick = { viewModel.dismissInstructions() },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
        ) {
            Text("I Understand, Let's Connect!", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimary)
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
fun BrowserLogsDialog(
    onDismissRequest: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedPlatformFilter by remember { mutableStateOf<String?>(null) }
    var selectedLevelFilter by remember { mutableStateOf<String?>(null) }
    
    val allLogs = remember { com.example.webview.WebViewManager.browserLogs }
    var refreshKey by remember { mutableStateOf(0) }
    
    val filteredLogs = remember(allLogs, searchQuery, selectedPlatformFilter, selectedLevelFilter, refreshKey) {
        synchronized(allLogs) {
            allLogs.toList()
        }.filter { log ->
            val matchSearch = searchQuery.isEmpty() || 
                    log.message.contains(searchQuery, ignoreCase = true) ||
                    log.sourceId.contains(searchQuery, ignoreCase = true)
            val matchPlatform = selectedPlatformFilter == null || log.platform == selectedPlatformFilter
            val matchLevel = selectedLevelFilter == null || log.level == selectedLevelFilter
            matchSearch && matchPlatform && matchLevel
        }.reversed()
    }
    
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismissRequest,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = Color(0xFFF7F5F0)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .systemBarsPadding()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = onDismissRequest) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                    Text(
                        text = "Browser Debug Logs",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                    )
                    
                    Row {
                        IconButton(onClick = { refreshKey++ }) {
                            Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                        }
                        IconButton(onClick = {
                            synchronized(allLogs) {
                                allLogs.clear()
                            }
                            refreshKey++
                        }) {
                            Icon(Icons.Default.Delete, contentDescription = "Clear logs")
                        }
                    }
                }
                
                Spacer(Modifier.height(8.dp))
                
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    label = { Text("Search logs...") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search")
                            }
                        }
                    }
                )
                
                Spacer(Modifier.height(12.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val platforms = listOf("ChatGPT", "Gemini", "Claude", "Perplexity")
                    Box(modifier = Modifier.weight(1f)) {
                        var expanded by remember { mutableStateOf(false) }
                        OutlinedButton(
                            onClick = { expanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = selectedPlatformFilter ?: "All Engines",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 12.sp
                            )
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            DropdownMenuItem(
                                text = { Text("All Engines") },
                                onClick = {
                                    selectedPlatformFilter = null
                                    expanded = false
                                }
                            )
                            platforms.forEach { p ->
                                DropdownMenuItem(
                                    text = { Text(p) },
                                    onClick = {
                                        selectedPlatformFilter = p
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                    
                    val levels = listOf("LOG", "WARNING", "ERROR", "DEBUG")
                    Box(modifier = Modifier.weight(1f)) {
                        var expanded by remember { mutableStateOf(false) }
                        OutlinedButton(
                            onClick = { expanded = true },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = selectedLevelFilter ?: "All Levels",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 12.sp
                            )
                        }
                        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            DropdownMenuItem(
                                text = { Text("All Levels") },
                                onClick = {
                                    selectedLevelFilter = null
                                    expanded = false
                                }
                            )
                            levels.forEach { lvl ->
                                DropdownMenuItem(
                                    text = { Text(lvl) },
                                    onClick = {
                                        selectedLevelFilter = lvl
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }
                
                Spacer(Modifier.height(12.dp))
                
                Text(
                    text = "Showing ${filteredLogs.size} logs (Newest first)",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                if (filteredLogs.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize().weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No logs captured matching filters.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.6f)
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredLogs) { log ->
                            LogItemRow(log)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LogItemRow(log: com.example.webview.BrowserLog) {
    val levelColor = when (log.level.uppercase()) {
        "ERROR" -> Color(0xFFEF4444)
        "WARNING" -> Color(0xFFF59E0B)
        "DEBUG" -> Color(0xFF3B82F6)
        else -> Color(0xFF6B7280)
    }
    
    val timeStr = remember(log.timestamp) {
        val sdf = java.text.SimpleDateFormat("HH:mm:ss.SSS", java.util.Locale.getDefault())
        sdf.format(java.util.Date(log.timestamp))
    }
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(levelColor.copy(alpha = 0.1f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = log.level,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = levelColor
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = log.platform,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = timeStr,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            
            Spacer(Modifier.height(6.dp))
            
            Text(
                text = log.message,
                fontSize = 13.sp,
                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurface
            )
            
            if (log.sourceId.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "at ${log.sourceId}:${log.lineNumber}",
                    fontSize = 10.sp,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
