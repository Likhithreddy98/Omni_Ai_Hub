# ── Hilt ──────────────────────────────────────────────────────────────────────
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keep @dagger.hilt.android.AndroidEntryPoint class * { *; }
-keep @dagger.hilt.InstallIn class * { *; }

# ── JavascriptInterface — MUST NOT be obfuscated ──────────────────────────────
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keep class com.omni.llmdashboard.engine.JsBridgeHandler { *; }

# ── Kotlin coroutines ──────────────────────────────────────────────────────────
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembernames class kotlinx.** {
    volatile <fields>;
}

# ── Gson ───────────────────────────────────────────────────────────────────────
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn sun.misc.**
-keep class com.google.gson.** { *; }
-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer

# ── Domain models — keep for Gson deserialization ─────────────────────────────
-keep class com.omni.llmdashboard.domain.model.** { *; }

# ── AndroidX Security (EncryptedSharedPreferences) ────────────────────────────
-keep class androidx.security.crypto.** { *; }

# ── WebView ────────────────────────────────────────────────────────────────────
-keep class android.webkit.** { *; }

# ── Compose — handled by kotlin.compose plugin, but keep for safety ───────────
-keep class androidx.compose.** { *; }
-dontwarn androidx.compose.**

# ── General Android ────────────────────────────────────────────────────────────
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
