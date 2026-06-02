package com.omni.llmdashboard

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class OmniApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        // Initialise the Android WebView cookie manager globally
        android.webkit.CookieManager.getInstance().apply {
            setAcceptCookie(true)
            flush()
        }
    }
}
