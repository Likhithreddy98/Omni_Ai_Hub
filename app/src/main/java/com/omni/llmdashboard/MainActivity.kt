package com.omni.llmdashboard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.omni.llmdashboard.data.local.OmniCookieManager
import com.omni.llmdashboard.engine.HeadlessWebViewPool
import com.omni.llmdashboard.ui.navigation.AppNavigation
import com.omni.llmdashboard.ui.theme.OmniLLMTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var webViewPool: HeadlessWebViewPool
    @Inject lateinit var cookieManager: OmniCookieManager

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            OmniLLMTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AppNavigation(
                        webViewPool = webViewPool,
                        cookieManager = cookieManager
                    )
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // Flush cookie changes to disk when app backgrounds
        android.webkit.CookieManager.getInstance().flush()
    }
}
