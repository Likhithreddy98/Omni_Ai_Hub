package com.example.webview

import kotlinx.coroutines.launch
import android.annotation.SuppressLint
import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient

data class BrowserLog(
    val timestamp: Long = System.currentTimeMillis(),
    val platform: String,
    val message: String,
    val level: String,
    val sourceId: String,
    val lineNumber: Int
)

@SuppressLint("SetJavaScriptEnabled", "StaticFieldLeak")
object WebViewManager {

    val browserLogs = java.util.Collections.synchronizedList(mutableListOf<BrowserLog>())

    private val webViews = mutableMapOf<AiPlatform, WebView>()
    private val adapters = mapOf(
        AiPlatform.CHATGPT to ChatGptAdapter(),
        AiPlatform.GEMINI to GeminiAdapter(),
        AiPlatform.CLAUDE to ClaudeAdapter(),
        AiPlatform.PERPLEXITY to PerplexityAdapter(),
        AiPlatform.DEEPSEEK to DeepSeekAdapter()
    )

    var onResponseUpdate: ((AiPlatform, String) -> Unit)? = null
    var currentActivityContext: Context? = null
    private val activeDialogs = mutableListOf<android.app.AlertDialog>()
    var fileChooserCallback: android.webkit.ValueCallback<Array<android.net.Uri>>? = null

    init {
        // We will initialize CookieManager when getWebView is called for the first time
    }

    fun getWebView(context: Context, platform: AiPlatform): WebView {
        currentActivityContext = context
        
        // Enable third party cookies for logins (some sites need this if they use OAuth)
        CookieManager.getInstance().setAcceptCookie(true)

        val appContext = context.applicationContext
        return webViews.getOrPut(platform) {
            WebView(appContext).apply {
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    setSupportZoom(true)
                    builtInZoomControls = true
                    displayZoomControls = false
                    useWideViewPort = true
                    loadWithOverviewMode = true
                    mediaPlaybackRequiresUserGesture = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    javaScriptCanOpenWindowsAutomatically = true
                    setSupportMultipleWindows(true)
                    cacheMode = WebSettings.LOAD_DEFAULT
                    allowFileAccess = false
                    allowContentAccess = false
                    userAgentString = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
                }

                CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                val jsInterface = WebAppInterface { platName, text, _ ->
                    AiPlatform.fromString(platName)?.let { p ->
                        onResponseUpdate?.invoke(p, text)
                    }
                }
                addJavascriptInterface(jsInterface, "AndroidBridge")

                webViewClient = object : WebViewClient() {
                    override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                        super.onPageStarted(view, url, favicon)
                        if (url != null && view != null) {
                            if (url.contains("accounts.google.com") || url.contains("google.com/accounts")) {
                                view.settings.userAgentString = "Mozilla/5.0 (iPad; CPU OS 17_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.0 Mobile/15E148 Safari/604.1"
                            } else {
                                view.settings.userAgentString = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
                            }
                        }
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        // Inject observer script when page finishes loading
                        adapters[platform]?.getObserverScript()?.let { script ->
                            evaluateJavascript(script, null)
                        }
                        pendingPrompts[platform]?.let { prompt ->
                            adapters[platform]?.getInjectPromptScript(prompt)?.let { script ->
                                evaluateJavascript(script, null)
                            }
                            pendingPrompts.remove(platform)
                        }
                    }
                    
                    override fun onRenderProcessGone(view: WebView?, detail: android.webkit.RenderProcessGoneDetail?): Boolean {
                        // Recover from renderer crashes safely
                        try {
                            if (view != null) {
                                (view.parent as? android.view.ViewGroup)?.removeView(view)
                                view.destroy()
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                        webViews.remove(platform)
                        return true
                    }
                    
                    override fun onReceivedSslError(view: WebView?, handler: android.webkit.SslErrorHandler?, error: android.net.http.SslError?) {
                        handler?.proceed() // Proceed to make it resilient against SSL issues (though slightly less secure, users often want it to 'just work' for AI tools)
                    }
                }
                
                webChromeClient = object : WebChromeClient() {
                    override fun onConsoleMessage(consoleMessage: android.webkit.ConsoleMessage?): Boolean {
                        if (consoleMessage != null) {
                            val log = BrowserLog(
                                platform = platform.title,
                                message = consoleMessage.message() ?: "",
                                level = consoleMessage.messageLevel()?.name ?: "LOG",
                                sourceId = consoleMessage.sourceId() ?: "",
                                lineNumber = consoleMessage.lineNumber()
                            )
                            browserLogs.add(log)
                            if (browserLogs.size > 500) {
                                browserLogs.removeAt(0)
                            }
                        }
                        return super.onConsoleMessage(consoleMessage)
                    }

                    override fun onPermissionRequest(request: android.webkit.PermissionRequest?) {
                        request?.grant(request.resources) // Automatically grant all permissions (microphone, etc.)
                    }

                    override fun onShowFileChooser(
                        webView: WebView?,
                        filePathCallback: android.webkit.ValueCallback<Array<android.net.Uri>>?,
                        fileChooserParams: FileChooserParams?
                    ): Boolean {
                        fileChooserCallback?.onReceiveValue(null)
                        fileChooserCallback = filePathCallback
                        val intent = fileChooserParams?.createIntent() ?: android.content.Intent(android.content.Intent.ACTION_GET_CONTENT).apply {
                            type = "*/*"
                            addCategory(android.content.Intent.CATEGORY_OPENABLE)
                            putExtra(android.content.Intent.EXTRA_ALLOW_MULTIPLE, true)
                        }
                        try {
                            (currentActivityContext as? com.example.MainActivity)?.launchFileChooser(intent)
                        } catch (e: Exception) {
                            fileChooserCallback?.onReceiveValue(null)
                            fileChooserCallback = null
                            return false
                        }
                        return true
                    }
                    
                    override fun onCreateWindow(
                        view: WebView?,
                        isDialog: Boolean,
                        isUserGesture: Boolean,
                        resultMsg: android.os.Message?
                    ): Boolean {
                        val activeContext = currentActivityContext ?: return false
                        val appContext = activeContext.applicationContext
                        val newWebView = WebView(appContext).apply {
                            settings.apply {
                                javaScriptEnabled = true
                                domStorageEnabled = true
                                setSupportZoom(true)
                                javaScriptCanOpenWindowsAutomatically = true
                                setSupportMultipleWindows(true)
                                userAgentString = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
                            }
                            
                            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                            
                            webViewClient = object : WebViewClient() {
                                override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
                                    super.onPageStarted(view, url, favicon)
                                    if (url != null && view != null) {
                                        if (url.contains("accounts.google.com") || url.contains("google.com/accounts")) {
                                            view.settings.userAgentString = "Mozilla/5.0 (iPad; CPU OS 17_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.0 Mobile/15E148 Safari/604.1"
                                        } else {
                                            view.settings.userAgentString = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"
                                        }
                                    }
                                }
                                
                                override fun shouldOverrideUrlLoading(view: WebView?, request: android.webkit.WebResourceRequest?): Boolean {
                                    return false // Load redirected sub-URLs inside the dialog/popup WebView itself
                                }
                            }
                            
                            val container = android.widget.FrameLayout(activeContext)
                            container.addView(this)
                            
                            var dialog: android.app.AlertDialog? = null
                            
                            webChromeClient = object : WebChromeClient() {
                                override fun onPermissionRequest(request: android.webkit.PermissionRequest?) {
                                    request?.grant(request.resources)
                                }
                                override fun onShowFileChooser(
                                    webView: WebView?,
                                    filePathCallback: android.webkit.ValueCallback<Array<android.net.Uri>>?,
                                    fileChooserParams: FileChooserParams?
                                ): Boolean {
                                    fileChooserCallback?.onReceiveValue(null)
                                    fileChooserCallback = filePathCallback
                                    val intent = fileChooserParams?.createIntent() ?: android.content.Intent(android.content.Intent.ACTION_GET_CONTENT).apply {
                                        type = "*/*"
                                        addCategory(android.content.Intent.CATEGORY_OPENABLE)
                                        putExtra(android.content.Intent.EXTRA_ALLOW_MULTIPLE, true)
                                    }
                                    try {
                                        (currentActivityContext as? com.example.MainActivity)?.launchFileChooser(intent)
                                    } catch (e: Exception) {
                                        fileChooserCallback?.onReceiveValue(null)
                                        fileChooserCallback = null
                                        return false
                                    }
                                    return true
                                }
                                override fun onCloseWindow(window: WebView?) {
                                    dialog?.dismiss()
                                }
                            }
                            
                            val adBuilder = android.app.AlertDialog.Builder(activeContext, android.R.style.Theme_DeviceDefault_NoActionBar_Fullscreen)
                            adBuilder.setView(container)
                            adBuilder.setOnDismissListener {
                                activeDialogs.remove(dialog)
                                container.removeAllViews()
                                destroy()
                            }
                            dialog = adBuilder.create()
                            dialog?.let { activeDialogs.add(it) }
                            dialog?.show()
                        }
                        
                        val transport = resultMsg?.obj as? WebView.WebViewTransport
                        transport?.webView = newWebView
                        resultMsg?.sendToTarget()
                        return true
                    }
                }
                loadUrl(platform.homeUrl)
            }
        }
    }

    private val pendingPrompts = mutableMapOf<AiPlatform, String>()

    fun sendPrompt(context: Context, platform: AiPlatform, prompt: String, images: List<Pair<String, String>> = emptyList()) {
        val adapter = adapters[platform] ?: return
        val webView = getWebView(context, platform)
        
        if (webView.progress < 100 || webView.url.isNullOrBlank()) {
            pendingPrompts[platform] = prompt
            return
        }

        val script = if (images.isNotEmpty()) {
            getInjectPromptWithImagesScript(prompt, images)
        } else {
            adapter.getInjectPromptScript(prompt)
        }
        webView.evaluateJavascript(script, null)
        
        // Re-inject observer just in case it was lost
        adapter.getObserverScript()?.let { observerScript ->
            webView.evaluateJavascript(observerScript, null)
        }
    }

    private fun getInjectPromptWithImagesScript(prompt: String, images: List<Pair<String, String>>): String {
        val safePrompt = prompt.replace("\\", "\\\\").replace("`", "\\`").replace("$", "\\$")
        
        val jsonParts = images.map { (base64, mimeType) ->
            """{"base64":"$base64", "mimeType":"$mimeType", "name":"image.png"}"""
        }
        val imagesJson = jsonParts.joinToString(prefix = "[", postfix = "]", separator = ",")
        
        return """
            (function(promptText, imagesJson) {
                try {
                    let images = JSON.parse(imagesJson);
                    
                    let host = window.location.host;
                    let target = null;
                    if (host.includes('chatgpt.com')) {
                        target = document.querySelector('#prompt-textarea');
                    } else if (host.includes('gemini.google.com')) {
                        target = document.querySelector('rich-textarea div[role="textbox"]') || document.querySelector('.ql-editor') || document.querySelector('div[contenteditable="true"]');
                    } else if (host.includes('claude.ai')) {
                        target = document.querySelector('.ProseMirror') || document.querySelector('div[contenteditable="true"]');
                    } else if (host.includes('perplexity.ai')) {
                        target = document.querySelector('textarea') || document.querySelector('[contenteditable="true"]');
                    }
                    if (!target) {
                        target = document.querySelector('#prompt-textarea') || 
                                 document.querySelector('rich-textarea div[role="textbox"]') ||
                                 document.querySelector('.ql-editor') ||
                                 document.querySelector('.ProseMirror') ||
                                 document.querySelector('div[contenteditable="true"]') || 
                                 document.querySelector('textarea') ||
                                 document.querySelector('input[type="text"]');
                    }
                                 
                    if (target) {
                        target.focus();
                        
                        let combinedFileDt = new DataTransfer();
                        
                        images.forEach((img, idx) => {
                            try {
                                let byteCharacters = atob(img.base64);
                                let byteNumbers = new Array(byteCharacters.length);
                                for (let i = 0; i < byteCharacters.length; i++) {
                                    byteNumbers[i] = byteCharacters.charCodeAt(i);
                                }
                                let byteArray = new Uint8Array(byteNumbers);
                                let blob = new Blob([byteArray], {type: img.mimeType});
                                let file = new File([blob], img.name || ('image_' + idx + '.png'), {type: img.mimeType});
                                
                                combinedFileDt.items.add(file);
                                
                                // Create a generic DataTransfer and avoid dictionary constructors to prevent Chromium native crashes
                                let dt = new DataTransfer();
                                dt.items.add(file);
                                
                                let createSafePasteEvent = () => {
                                    let ev = new ClipboardEvent('paste', { bubbles: true, cancelable: true });
                                    try { Object.defineProperty(ev, 'clipboardData', { value: dt, writable: false, configurable: true }); } catch (e) {}
                                    return ev;
                                };
                                
                                let createSafeDropEvent = () => {
                                    let ev = new DragEvent('drop', { bubbles: true, cancelable: true });
                                    try { Object.defineProperty(ev, 'dataTransfer', { value: dt, writable: false, configurable: true }); } catch (e) {}
                                    return ev;
                                };
                                
                                // Dispatch Paste and Drop events to target, parents, and document
                                [createSafePasteEvent, createSafeDropEvent].forEach(eventCreator => {
                                    target.dispatchEvent(eventCreator());
                                    let p = target.parentElement;
                                    for(let i=0; i<5 && p; i++) {
                                        p.dispatchEvent(eventCreator());
                                        p = p.parentElement;
                                    }
                                    document.dispatchEvent(eventCreator());
                                    document.body.dispatchEvent(eventCreator());
                                });
                            } catch (innerErr) {
                                console.error("Paste image error:", innerErr);
                            }
                        });
                        
                        // Direct file input fallback
                        try {
                            let fileInputs = document.querySelectorAll('input[type="file"]');
                            if (fileInputs && fileInputs.length > 0) {
                                fileInputs.forEach(input => {
                                    try {
                                        input.files = combinedFileDt.files;
                                        input.dispatchEvent(new Event('change', { bubbles: true }));
                                    } catch (errInp) {}
                                });
                            }
                        } catch (eFiles) {}
                        
                        setTimeout(() => {
                            try {
                                if (target.tagName === 'TEXTAREA' || target.tagName === 'INPUT') {
                                    let nativeSetter = Object.getOwnPropertyDescriptor(window.HTMLTextAreaElement?.prototype || window.HTMLInputElement?.prototype, "value")?.set;
                                    if (nativeSetter) {
                                        nativeSetter.call(target, promptText);
                                    } else {
                                        target.value = promptText;
                                    }
                                } else {
                                    document.execCommand('selectAll', false, null);
                                    document.execCommand('insertText', false, promptText);

                                    let textDt = new DataTransfer();
                                    textDt.setData('text/plain', promptText);
                                    
                                    let textPasteEvent = new ClipboardEvent('paste', { bubbles: true, cancelable: true });
                                    try { Object.defineProperty(textPasteEvent, 'clipboardData', { value: textDt, writable: false, configurable: true }); } catch (e) {}
                                    target.dispatchEvent(textPasteEvent);
                                }
                                target.dispatchEvent(new Event('input', { bubbles: true }));
                                target.dispatchEvent(new Event('change', { bubbles: true }));
                                
                                // Poll to click the appropriate submit/send button
                                let attempts = 0;
                                let maxWaitInterval = setInterval(() => {
                                    attempts++;
                                    let sendBtn = null;
                                    
                                    if (host.includes('chatgpt.com')) {
                                        sendBtn = document.querySelector('button[data-testid="send-button"]') ||
                                                  document.querySelector('button[aria-label="Send prompt"]');
                                    } else if (host.includes('gemini.google.com')) {
                                        sendBtn = document.querySelector('.send-button') || 
                                                  document.querySelector('button[aria-label*="Send"]');
                                    } else if (host.includes('claude.ai')) {
                                        sendBtn = document.querySelector('button[aria-label="Send Message"]') || 
                                                  document.querySelector('button[aria-label*="Send"]') ||
                                                  document.querySelector('button[data-testid*="send"]');
                                    } else {
                                        sendBtn = document.querySelector('button[data-testid*="send"]') ||
                                                  document.querySelector('button[data-testid*="Submit"]') ||
                                                  document.querySelector('button[data-testid*="Send"]') ||
                                                  document.querySelector('button[aria-label*="send" i]') || 
                                                  document.querySelector('button[aria-label*="Send" i]') ||
                                                  document.querySelector('button[type="submit"]') ||
                                                  document.querySelector('.send-button');
                                    }
                                                  
                                    if (sendBtn) {
                                        if (!sendBtn.disabled && !sendBtn.hasAttribute('disabled')) {
                                            sendBtn.click();
                                            clearInterval(maxWaitInterval);
                                        } else if (attempts > 15) { 
                                            // Force click after 7.5 seconds of upload
                                            sendBtn.removeAttribute('disabled');
                                            sendBtn.disabled = false;
                                            sendBtn.click();
                                            clearInterval(maxWaitInterval);
                                        }
                                    } else if (attempts > 30) {
                                        clearInterval(maxWaitInterval);
                                        target.dispatchEvent(new KeyboardEvent('keydown', { key: 'Enter', code: 'Enter', keyCode: 13, which: 13, bubbles: true }));
                                    }
                                }, 500);
                            } catch (e2) {
                                console.error(e2);
                            }
                        }, 1000);
                    }
                } catch (e) {
                    console.error("AIHub Image Injection Error:", e);
                }
            })(`$safePrompt`, `$imagesJson`);
        """.trimIndent()
    }

    fun dismissAllDialogs() {
        activeDialogs.forEach { it.dismiss() }
        activeDialogs.clear()
    }

    fun destroy() {
        // We no longer destroy WebViews on activity destruction to support configuration changes.
        // If we want to fully shut down, we can call this.
    }
}
