package com.example.webview

class DeepSeekAdapter : AiAdapter {
    override val platform = AiPlatform.DEEPSEEK

    override fun getInjectPromptScript(prompt: String): String {
        val safePrompt = prompt.replace("\\", "\\\\").replace("`", "\\`").replace("$", "\\$")
        return """
            (function(promptText) {
                let attempts = 0;
                const maxAttempts = 20;

                function findInput() {
                    return document.querySelector('textarea#chat-input') ||
                           document.querySelector('textarea[placeholder*="DeepSeek"]') ||
                           document.querySelector('textarea[placeholder*="Ask"]') ||
                           document.querySelector('textarea[placeholder*="Message"]') ||
                           document.querySelector('textarea[placeholder*="Send"]') ||
                           document.querySelector('div[contenteditable="true"]') ||
                           document.querySelector('textarea');
                }

                function tryInject() {
                    attempts++;
                    let el = findInput();
                    if (el) {
                        el.focus();
                        el.click();

                        if (el.tagName === 'TEXTAREA' || el.tagName === 'INPUT') {
                            let nativeSetter = Object.getOwnPropertyDescriptor(window.HTMLTextAreaElement.prototype, "value")?.set ||
                                               Object.getOwnPropertyDescriptor(Object.getPrototypeOf(el), "value")?.set;
                            if (nativeSetter) {
                                nativeSetter.call(el, promptText);
                            } else {
                                el.value = promptText;
                            }
                        } else {
                            document.execCommand('selectAll', false, null);
                            document.execCommand('insertText', false, promptText);
                        }

                        el.dispatchEvent(new Event('input', { bubbles: true }));
                        el.dispatchEvent(new Event('change', { bubbles: true }));

                        try {
                            let dt = new DataTransfer();
                            dt.setData('text/plain', promptText);
                            el.dispatchEvent(new ClipboardEvent('paste', {
                                clipboardData: dt,
                                bubbles: true,
                                cancelable: true
                            }));
                        } catch (pe) {}

                        setTimeout(() => {
                            let sendBtn =
                                document.querySelector('button[aria-label*="Send" i]') ||
                                document.querySelector('button[aria-label*="send" i]') ||
                                document.querySelector('div[role="button"][aria-label*="send" i]') ||
                                document.querySelector('button[type="submit"]') ||
                                document.querySelector('.btn-send');

                            if (!sendBtn) {
                                let allBtns = Array.from(document.querySelectorAll('button'));
                                sendBtn = allBtns.find(b => {
                                    let label = (b.getAttribute('aria-label') || '').toLowerCase();
                                    let cls = (b.className || '').toLowerCase();
                                    return (label.includes('send') || cls.includes('send')) && !b.disabled;
                                });
                            }

                            if (sendBtn && !sendBtn.disabled) {
                                sendBtn.removeAttribute('disabled');
                                sendBtn.click();
                            } else {
                                el.dispatchEvent(new KeyboardEvent('keydown',  { key: 'Enter', code: 'Enter', keyCode: 13, which: 13, bubbles: true }));
                                el.dispatchEvent(new KeyboardEvent('keypress', { key: 'Enter', code: 'Enter', keyCode: 13, which: 13, bubbles: true }));
                                el.dispatchEvent(new KeyboardEvent('keyup',    { key: 'Enter', code: 'Enter', keyCode: 13, which: 13, bubbles: true }));
                            }
                        }, 500);
                    } else if (attempts < maxAttempts) {
                        setTimeout(tryInject, 100);
                    }
                }

                tryInject();
            })(`$safePrompt`);
        """.trimIndent()
    }

    override fun getObserverScript(): String {
        return """
            (function() {
                if (window.aiHubPollerId) clearInterval(window.aiHubPollerId);
                let lastResponseText = "";
                window.aiHubPollerId = setInterval(() => {
                    // Primary: DeepSeek renders markdown in .ds-markdown containers
                    let responses = document.querySelectorAll('.ds-markdown, .ds-markdown--block');
                    if (!responses || responses.length === 0) {
                        responses = document.querySelectorAll('[class*="markdown"], [class*="prose"], [class*="message-content"]');
                    }
                    if (!responses || responses.length === 0) {
                        responses = document.querySelectorAll('div[class*="response"], div[class*="assistant"]');
                    }
                    if (responses && responses.length > 0) {
                        let latestMsg = responses[responses.length - 1];
                        let newText = latestMsg.innerText;
                        if (newText && newText !== lastResponseText && newText.trim() !== '') {
                            lastResponseText = newText;
                            AndroidBridge.onResponseUpdate("DEEPSEEK", newText, false);
                        }
                    }
                }, 1000);
            })();
        """.trimIndent()
    }
}
