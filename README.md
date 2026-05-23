# OmniLLM Dashboard — Native Android

> A unified, single-input AI benchmarking workspace that sends your prompt to **ChatGPT**, **Claude**, and **Gemini** simultaneously — with **zero API keys**, **zero backend**, and **zero paid subscriptions** required.

---

## Architecture Overview

```
┌─────────────────────────────────────────────────────────────────┐
│                        MainActivity (Hilt)                      │
│                              │                                  │
│                    AppNavigation (Compose Nav)                  │
│                   ┌──────────┴──────────┐                       │
│               HomeScreen          SettingsScreen                │
│                   │                     │                       │
│          HomeViewModel          SettingsViewModel               │
│                   │                                             │
│      ┌────────────▼──────────────────────┐                      │
│      │        HeadlessWebViewPool        │  ◄── Singleton       │
│      │  ┌──────────┬──────────┬───────┐  │                      │
│      │  │ ChatGPT  │  Claude  │Gemini │  │  (0dp, invisible)    │
│      │  │ WebView  │ WebView  │WebView│  │                      │
│      │  └────┬─────┴────┬─────┴───┬───┘  │                      │
│      └───────┼──────────┼─────────┼──────┘                      │
│              │          │         │                             │
│     JS Injection (evaluateJavascript)                           │
│     ChatGPTScript / ClaudeScript / GeminiScript                 │
│              │          │         │                             │
│     window.OmniAndroidBridge.onMessage(json)                    │
│              │          │         │                             │
│      ┌───────▼──────────▼─────────▼──────┐                      │
│      │         JsBridgeHandler           │  ◄── @JavascriptIF   │
│      │      SharedFlow<LLMResponse>      │                      │
│      └──────────────────┬────────────────┘                      │
│                         │ collect                               │
│                  HomeViewModel.uiState                          │
│                         │                                       │
│           LLMResponseCard × 3 (Compose UI)                      │
└─────────────────────────────────────────────────────────────────┘
```

---

## Project Structure

```
Omni_AI/
├── settings.gradle.kts
├── build.gradle.kts
├── gradle.properties
├── gradle/wrapper/gradle-wrapper.properties
└── app/
    ├── build.gradle.kts
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml
        ├── res/
        │   ├── values/strings.xml
        │   ├── values/themes.xml
        │   ├── values/colors.xml
        │   └── xml/network_security_config.xml
        └── java/com/omni/llmdashboard/
            ├── OmniApplication.kt          ← Hilt @HiltAndroidApp
            ├── MainActivity.kt             ← Hilt @AndroidEntryPoint
            │
            ├── data/
            │   ├── local/
            │   │   ├── SecureSessionStorage.kt   ← EncryptedSharedPreferences
            │   │   └── OmniCookieManager.kt      ← Cookie bridge
            │   └── repository/
            │       └── SessionRepository.kt      ← StateFlow of sessions
            │
            ├── domain/model/
            │   ├── LLMProvider.kt           ← Enum: CHATGPT, CLAUDE, GEMINI
            │   ├── LLMResponse.kt           ← Data + ResponseState machine
            │   └── SessionState.kt
            │
            ├── engine/
            │   ├── JsBridgeHandler.kt       ← @JavascriptInterface bridge
            │   ├── WebViewEngine.kt         ← Single headless WebView wrapper
            │   ├── HeadlessWebViewPool.kt   ← 3-engine pool (Singleton)
            │   └── scripts/
            │       ├── ChatGPTScript.kt     ← JS for chatgpt.com
            │       ├── ClaudeScript.kt      ← JS for claude.ai
            │       └── GeminiScript.kt      ← JS for gemini.google.com
            │
            ├── ui/
            │   ├── theme/{Color,Type,Theme}.kt
            │   ├── navigation/AppNavigation.kt
            │   ├── screens/
            │   │   ├── home/{HomeScreen,HomeViewModel}.kt
            │   │   ├── settings/{SettingsScreen,SettingsViewModel}.kt
            │   │   └── auth/AuthOverlayScreen.kt
            │   └── components/
            │       ├── LLMResponseCard.kt
            │       ├── ChatInputBar.kt
            │       └── AccountLinkPanel.kt
            │
            └── di/AppModule.kt              ← Hilt SingletonComponent
```

---

## How the "API-Free Loophole" Works

### Step 1 — Account Linking
1. User taps **"Link ChatGPT"** in Settings
2. `AuthOverlayScreen` opens a **visible, full-screen WebView** at `chatgpt.com/auth/login`
3. User completes their normal login (Google OAuth, OTP, email/password)
4. `WebViewClient.onPageFinished` monitors URLs for the success pattern (e.g. `chatgpt.com/?`)
5. On match → `OmniCookieManager.captureCookies()` reads from `android.webkit.CookieManager`
6. Raw cookie string is encrypted via **AES-256-GCM** and stored in `EncryptedSharedPreferences`

### Step 2 — Headless Session Warm-Up
1. `HeadlessWebViewPool.initialize()` creates 3 `WebViewEngine` instances
2. Each engine calls `OmniCookieManager.restoreCookies()` which injects saved cookies back into Android's native cookie store
3. Each `WebView` loads its provider's home URL — arriving **already authenticated**
4. All 3 WebViews are attached to the Compose layout at **0dp × 0dp** (invisible but window-attached)

### Step 3 — Prompt Dispatch
```
User types → Send button →
  HomeViewModel.sendPrompt() →
    HeadlessWebViewPool.sendPrompt() →
      coroutines.async × 3 (concurrent) →
        WebViewEngine.injectScript(ChatGPTScript / ClaudeScript / GeminiScript) →
          evaluateJavascript(script, null)
```

### Step 4 — JS Scraping + Bridge
Each injected script:
1. Finds the input element (multiple fallback selectors)
2. Injects text via `execCommand('insertText')` + fallback `innerText`
3. Clicks the send button programmatically
4. Attaches a `MutationObserver` to the response container
5. On text change → `window.OmniAndroidBridge.onMessage(JSON.stringify({...}))`
6. After 1.5–2 s of DOM stability → fires `COMPLETE` message

### Step 5 — UI Update
```
JsBridgeHandler.onMessage() (on JS thread) →
  _responseFlow.tryEmit(LLMResponse) →
    HomeViewModel.collectBridgeResponses() →
      _uiState.update { responses[provider] = response } →
        LLMResponseCard recomposed (Jetpack Compose)
```

---

## Security Model

| Layer | Mechanism |
|-------|-----------|
| Cookie storage | AES-256-GCM via `EncryptedSharedPreferences` on Android Keystore |
| Network | HTTPS-only enforced via `network_security_config.xml` |
| JS Bridge | `@JavascriptInterface` — only `window.OmniAndroidBridge` is exposed |
| Session expiry | URL pattern detection → `SESSION_EXPIRED` state → UI overlay message |
| Crash isolation | Each engine wrapped in `runCatching {}` inside `async {}` — one failure doesn't affect others |
| Memory | `blockNetworkImage = true` and `loadsImagesAutomatically = false` reduce WebView memory footprint |

---

## Build & Run (Latest Achievements)

The application has been successfully configured, bootstrapped, and compiled directly from the command line!

### Latest Accomplishments & Fixes Applied:
1. **Automated Android SDK Bootstrap**: Downloaded Android SDK Command Line Tools, accepted all licenses, and successfully set up:
   * **Android Platform-35** SDK
   * **Build-Tools 34.0.0 & 35.0.0**
   * **Platform-Tools**
2. **Kotlin 1.9 & Compose Compatibility**:
   * Removed Kotlin 2.0-specific `kotlin.plugin.compose` to retain full compatibility with Kotlin 1.9.23.
   * Leveraged `composeOptions.kotlinCompilerExtensionVersion = "1.5.12"` to run seamlessly with standard compiler extensions.
3. **Opt-In Annotation Fix**: Resolved compilation errors caused by the Compose `HorizontalPager` experimental status by opting in globally in `HomeScreen.kt`.
4. **Adaptive Vector Icon Suite**: Designed and created native vector adaptive XML icons (`ic_launcher_background` and `ic_launcher_foreground` matching the deep-space brand palette) to guarantee error-free resource merging.
5. **Universal Parent Theme**: Fixed core resource linking by migrating application themes to generic `android:Theme.Material.Light.NoActionBar` as the base framework parent.

---

### How to Install and Run the App

#### Option A: Quick Install (Direct APK)
The fully compiled debug APK is pre-packaged and ready to go.
1. Connect your Android device or start an emulator (API Level 26 or above).
2. Install the APK via `adb`:
   ```powershell
   adb install "e:\web development\Omni_AI\app\build.gradle.kts\..\build\outputs\apk\debug\app-debug.apk"
   ```

#### Option B: Compile from Command Line (CLI)
If you wish to re-compile or perform a clean build:
1. Open PowerShell / Command Prompt in the root directory (`e:\web development\Omni_AI`).
2. Run the build command using the local SDK and JDK 23 toolchain:
   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Java\jdk-23"
   $env:ANDROID_SDK_ROOT = "E:\AndroidSdk"
   $env:Path = "$env:JAVA_HOME\bin;" + $env:Path
   .\gradlew.bat assembleDebug
   ```
3. Locate your compiled APK in `app/build/outputs/apk/debug/app-debug.apk`.

#### Option C: Open in Android Studio
1. Launch **Android Studio**.
2. Select **File ➔ Open** and choose the `e:\web development\Omni_AI` directory.
3. Let the Gradle project sync complete automatically.
4. Press the green **Run (Shift+F10)** button to install and debug directly on your active device.

> **Important Setup Note:** WebViews require a real device or a modern emulator containing **Google Play Services** (for full OAuth login compatibility). Ensure your Android system's "Android System WebView" component is fully up to date.

## Known Limitations & Mitigations

| Limitation | Mitigation |
|------------|-----------|
| Provider DOM changes break selectors | Multiple fallback CSS selectors per provider; update `*Script.kt` objects when needed |
| Session cookies expire (~30 days) | `SESSION_EXPIRED` state triggers a re-link prompt without crashing the app |
| WebView warm-up takes 3–8 s | Pool initialised in `HomeViewModel.init {}` at app launch |
| Gemini requires Google login (OAuth) | AuthOverlay uses mobile UA; works with standard Google Account flow |
| Memory: 3 live WebViews | Images blocked, hardware layer used, cache cleared on `onStop` |
| Rate limiting by providers | Prompts are sent as real user interactions — indistinguishable from browser use |

---

## Dependencies

| Library | Version | Purpose |
|---------|---------|---------|
| Jetpack Compose BOM | 2024.05.00 | UI framework |
| Hilt | 2.51.1 | Dependency injection |
| Navigation Compose | 2.7.7 | Screen navigation |
| Security Crypto | 1.1.0-alpha06 | EncryptedSharedPreferences |
| Coroutines Android | 1.8.1 | Async/concurrent operations |
| Gson | 2.11.0 | JS bridge JSON parsing |
| Accompanist SystemUI | 0.34.0 | Status/nav bar tinting |
| Core SplashScreen | 1.0.1 | Android 12+ splash API |

---

*Built with native Android (Kotlin + Jetpack Compose). No React Native. No Flutter. No API keys.*
