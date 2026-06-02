package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.room.Room
import com.example.database.AppDatabase
import com.example.repository.ChatRepository
import com.example.ui.MainScreen
import com.example.ui.theme.AIHubTheme
import com.example.viewmodel.MainViewModel
import com.example.webview.WebViewManager

class MainActivity : ComponentActivity() {

    private val fileChooserLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        val uris = if (result.resultCode == android.app.Activity.RESULT_OK && data != null) {
            val clipData = data.clipData
            if (clipData != null) {
                val list = mutableListOf<android.net.Uri>()
                for (i in 0 until clipData.itemCount) {
                    list.add(clipData.getItemAt(i).uri)
                }
                list.toTypedArray()
            } else {
                val dataUri = data.data
                if (dataUri != null) arrayOf(dataUri) else null
            }
        } else {
            null
        }
        com.example.webview.WebViewManager.fileChooserCallback?.onReceiveValue(uris)
        com.example.webview.WebViewManager.fileChooserCallback = null
    }

    fun launchFileChooser(intent: android.content.Intent) {
        try {
            fileChooserLauncher.launch(intent)
        } catch (e: Exception) {
            com.example.webview.WebViewManager.fileChooserCallback?.onReceiveValue(null)
            com.example.webview.WebViewManager.fileChooserCallback = null
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        enableEdgeToEdge()

        val db = Room.databaseBuilder(applicationContext, AppDatabase::class.java, "aihub-db")
            .fallbackToDestructiveMigration()
            .build()
        val repo = ChatRepository(db.chatDao())
        
        // Use singleton WebViewManager
        WebViewManager.currentActivityContext = this
        val prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        val viewModel = MainViewModel(repo, prefs)

        setContent {
            AIHubTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    MainScreen(viewModel)
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (WebViewManager.currentActivityContext == this) {
            WebViewManager.dismissAllDialogs()
            WebViewManager.currentActivityContext = null
        }
    }
}

