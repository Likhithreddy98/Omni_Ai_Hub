package com.omni.llmdashboard.engine.scripts

object GeminiScript {

    /**
     * Injected into the headless Gemini WebView.
     *
     * Strategy:
     *  1. Find the rich text editor (.ql-editor or rich-textarea contenteditable)
     *  2. Populate using execCommand / innerText hybrid
     *  3. Click the send button (mat-icon-button or aria-label="Send message")
     *  4. MutationObserver watches model-response or .response-container
     *  5. postMessage on stabilization
     */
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
  let observer = null;
  let stabilizationTimer = null;
  let lastText = '';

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

  // ── Selectors ──────────────────────────────────────────────────────────
  function findInput() {
    return document.querySelector('.ql-editor[contenteditable="true"]')
      || document.querySelector('rich-textarea div[contenteditable="true"]')
      || document.querySelector('div[contenteditable="true"][role="textbox"]')
      || document.querySelector('[data-placeholder][contenteditable="true"]')
      || document.querySelector('div[contenteditable="true"]');
  }

  function findSendButton() {
    // Gemini uses a mat-icon-button with aria-label
    return document.querySelector('button[aria-label="Send message"]')
      || document.querySelector('button[mattooltip*="Send"]')
      || document.querySelector('.send-button button')
      || document.querySelector('[data-testid="send-button"]')
      || document.querySelector('button.mat-icon-button:last-of-type');
  }

  // ── Extract Gemini model response text ────────────────────────────────
  function getLatestResponseText() {
    // Gemini uses model-response custom element or .response-container
    const responses = document.querySelectorAll(
      'model-response, ' +
      '.response-container, ' +
      '[class*="model-response"], ' +
      'div[data-response-index]'
    );
    if (!responses.length) return '';
    const last = responses[responses.length - 1];
    // Get text content of the message-content area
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
          if (observer) { observer.disconnect(); observer = null; }
          postToNative('COMPLETE', text);
        }
      } else {
        scheduleStabilization();
      }
    }, 2000); // Gemini is slightly slower, give it 2 s
  }

  function startObserver() {
    // Gemini renders inside a shadow DOM or specific containers
    const target = document.querySelector('chat-window')
      || document.querySelector('bard-mode-zero-state')
      || document.querySelector('main')
      || document.body;

    observer = new MutationObserver(function() {
      const text = getLatestResponseText();
      if (text && text !== lastText) {
        lastText = text;
        postToNative('STREAMING', text);
        scheduleStabilization();
      }
    });
    observer.observe(target, { childList: true, subtree: true, characterData: true });
  }

  function injectAndSend() {
    const input = findInput();
    if (!input) {
      postToNative('ERROR', 'Gemini text editor not found.');
      return;
    }

    input.focus();
    input.innerHTML = '';

    // For Quill editor: set innerText and dispatch the full event chain
    document.execCommand('insertText', false, PROMPT);

    if (!input.innerText.trim()) {
      input.innerText = PROMPT;
      ['input', 'keydown', 'keyup', 'change'].forEach(function(ev) {
        input.dispatchEvent(new Event(ev, { bubbles: true }));
      });
    }

    postToNative('LOADING', 'Prompt injected into Gemini editor...');

    setTimeout(function() {
      const btn = findSendButton();
      if (!btn) {
        postToNative('ERROR', 'Gemini send button not found.');
        return;
      }
      startObserver();
      btn.click();
      postToNative('LOADING', 'Sent to Gemini. Observing response...');
    }, 800);
  }

  // ── Session / auth check ───────────────────────────────────────────────
  if (window.location.href.includes('accounts.google.com')
      || window.location.href.includes('/ServiceLogin')
      || window.location.href.includes('signin')) {
    postToNative('SESSION_EXPIRED', 'Gemini session expired. Please re-link your account.');
    return;
  }

  if (document.readyState === 'complete' || document.readyState === 'interactive') {
    setTimeout(injectAndSend, 800);
  } else {
    document.addEventListener('DOMContentLoaded', function() {
      setTimeout(injectAndSend, 800);
    });
  }
})();
        """.trimIndent()
    }
}
