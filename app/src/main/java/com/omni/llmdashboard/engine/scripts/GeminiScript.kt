package com.omni.llmdashboard.engine.scripts

object GeminiScript {

    fun buildScript(prompt: String): String {
        val escaped = prompt
            .replace("\\", "\\\\")
            .replace("`", "\\`")
            .replace("$", "\\$")

        return """
(function() {
  'use strict';

  const PROMPT = `$escaped`;
  const PROVIDER = 'GEMINI';
  let stabilizationTimer = null;
  let lastText = '';

  if (window.omniGeminiObserver) {
    window.omniGeminiObserver.disconnect();
    window.omniGeminiObserver = null;
  }

  function postToNative(type, payload) {
    try {
      if (window.OmniAndroidBridge) {
        window.OmniAndroidBridge.onMessage(JSON.stringify({
          provider: PROVIDER,
          type: type,
          data: payload,
          timestamp: Date.now()
        }));
      }
    } catch(e) {}
  }

  function findInput() {
    return document.querySelector('.ql-editor[contenteditable="true"]')
      || document.querySelector('rich-textarea div[contenteditable="true"]')
      || document.querySelector('div[contenteditable="true"][role="textbox"]')
      || document.querySelector('[data-placeholder][contenteditable="true"]')
      || document.querySelector('div[contenteditable="true"]');
  }

  function findSendButton() {
    return document.querySelector('button[aria-label="Send message"]')
      || document.querySelector('button[mattooltip*="Send"]')
      || document.querySelector('.send-button button')
      || document.querySelector('.send-button')
      || document.querySelector('button[class*="send"]')
      || document.querySelector('[data-testid="send-button"]')
      || document.querySelector('button.mat-icon-button:last-of-type');
  }

  function getLatestResponseText() {
    const responses = document.querySelectorAll(
      'model-response, ' +
      '.response-container, ' +
      '[class*="model-response"], ' +
      'div[data-response-index]'
    );
    if (!responses.length) return '';
    const last = responses[responses.length - 1];
    const content = last.querySelector('.markdown, [class*="markdown"], p, .message-text');
    return (content || last).innerText.trim();
  }

  function isStreaming() {
    return !!(
      document.querySelector('.loading-indicator')
      || document.querySelector('[class*="pending"]')
      || document.querySelector('loading-animation')
      || document.querySelector('[data-is-loading="true"]')
    );
  }

  function scheduleStabilization() {
    if (stabilizationTimer) clearTimeout(stabilizationTimer);
    stabilizationTimer = setTimeout(function() {
      if (!isStreaming()) {
        const text = getLatestResponseText();
        if (text) {
          if (window.omniGeminiObserver) { 
            window.omniGeminiObserver.disconnect(); 
            window.omniGeminiObserver = null; 
          }
          postToNative('COMPLETE', text);
        }
      } else {
        scheduleStabilization();
      }
    }, 2000);
  }

  function startObserver() {
    const target = document.querySelector('chat-window')
      || document.querySelector('bard-mode-zero-state')
      || document.querySelector('main')
      || document.body;

    window.omniGeminiObserver = new MutationObserver(function() {
      const text = getLatestResponseText();
      if (text && text !== lastText) {
        lastText = text;
        postToNative('STREAMING', text);
        scheduleStabilization();
      }
    });
    window.omniGeminiObserver.observe(target, { childList: true, subtree: true, characterData: true });
  }

  function injectAndSend() {
    let attempts = 0;
    const interval = setInterval(function() {
      attempts++;
      const input = findInput();
      
      if (input) {
        clearInterval(interval);
        input.focus();
        
        // Gemini's rich text editor might be a <p> inside a contenteditable
        const pTag = input.querySelector('p');
        const target = pTag || input;
        
        target.innerHTML = '';
        target.textContent = PROMPT;

        // Try execCommand as primary input simulation
        document.execCommand('insertText', false, PROMPT);

        ['input', 'keydown', 'keyup', 'change'].forEach(function(ev) {
          target.dispatchEvent(new Event(ev, { bubbles: true }));
          input.dispatchEvent(new Event(ev, { bubbles: true }));
        });

        postToNative('LOADING', 'Waiting for Gemini send button...');

        let btnAttempts = 0;
        const btnInterval = setInterval(function() {
          btnAttempts++;
          const btn = findSendButton();
          
          if (btn && !btn.disabled) {
            clearInterval(btnInterval);
            startObserver();
            btn.click();
            postToNative('LOADING', 'Sent to Gemini. Observing response...');
          } else if (btnAttempts >= 10) {
            clearInterval(btnInterval);
            postToNative('ERROR', 'Gemini send button disabled or not found.');
          }
        }, 500);
      } else if (attempts >= 15) {
        clearInterval(interval);
        postToNative('ERROR', 'Gemini text editor not found. Please refresh or relink.');
      }
    }, 1000);
  }

  if (window.location.href.includes('accounts.google.com')
      || window.location.href.includes('/ServiceLogin')
      || window.location.href.includes('signin')) {
    postToNative('SESSION_EXPIRED', 'Gemini session expired. Please re-link your account.');
    return;
  }

  injectAndSend();
})();
        """.trimIndent()
    }
}
