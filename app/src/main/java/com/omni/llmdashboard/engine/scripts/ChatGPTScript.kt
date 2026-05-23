package com.omni.llmdashboard.engine.scripts

object ChatGPTScript {

    /**
     * Injected into the headless ChatGPT WebView.
     * Replaces {{PROMPT}} at runtime before injection.
     *
     * Strategy:
     *  1. Find the contenteditable div (#prompt-textarea or fallback selectors)
     *  2. Set its text content and fire synthetic input events
     *  3. Click the send button
     *  4. MutationObserver watches the assistant message container
     *  5. Stabilization timer fires postMessage once streaming stops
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
  const PROVIDER = 'CHATGPT';
  let startTime = Date.now();
  let observer = null;
  let stabilizationTimer = null;
  let lastText = '';
  let completionChecks = 0;

  // ── Native bridge helper ───────────────────────────────────────────────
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
    } catch(e) { console.error('[OmniLLM] Bridge error:', e); }
  }

  // ── Element selectors with fallbacks ─────────────────────────────────
  function findInput() {
    return document.getElementById('prompt-textarea')
      || document.querySelector('div[contenteditable="true"][data-virtualkeyboard-shown]')
      || document.querySelector('div[contenteditable="true"][tabindex="0"]')
      || document.querySelector('div[contenteditable="true"]');
  }

  function findSendButton() {
    return document.querySelector('[data-testid="fruitjuice-send-button"]')
      || document.querySelector('[data-testid="send-button"]')
      || document.querySelector('button[aria-label="Send message"]')
      || document.querySelector('button[aria-label*="Send"]')
      || document.querySelector('button[data-testid*="send"]');
  }

  // ── Extract latest assistant response text ────────────────────────────
  function getLatestAssistantText() {
    const messages = document.querySelectorAll('[data-message-author-role="assistant"]');
    if (!messages.length) return '';
    const last = messages[messages.length - 1];
    const prose = last.querySelector('.prose, .markdown, [class*="prose"], [class*="markdown"]');
    return (prose || last).innerText.trim();
  }

  // ── Detect if streaming has stabilized ──────────────────────────────
  function isStreamingActive() {
    return !!(
      document.querySelector('[data-testid="stop-button"]')
      || document.querySelector('button[aria-label*="Stop"]')
      || document.querySelector('.result-streaming')
      || document.querySelector('[class*="streaming"]')
    );
  }

  // ── Stabilization logic: fire complete after 1.5 s of no change ──────
  function scheduleStabilization(text) {
    if (stabilizationTimer) clearTimeout(stabilizationTimer);
    stabilizationTimer = setTimeout(function() {
      if (!isStreamingActive()) {
        const finalText = getLatestAssistantText();
        if (finalText) {
          if (observer) { observer.disconnect(); observer = null; }
          postToNative('COMPLETE', finalText);
        }
      } else {
        scheduleStabilization(text);
      }
    }, 1500);
  }

  // ── MutationObserver to watch DOM changes ────────────────────────────
  function startObserver() {
    const target = document.querySelector('main') || document.body;
    observer = new MutationObserver(function(mutations) {
      const currentText = getLatestAssistantText();
      if (currentText && currentText !== lastText) {
        lastText = currentText;
        postToNative('STREAMING', currentText);
        scheduleStabilization(currentText);
      }
    });
    observer.observe(target, { childList: true, subtree: true, characterData: true });
  }

  // ── Inject prompt and submit ──────────────────────────────────────────
  function injectAndSend() {
    const input = findInput();
    if (!input) {
      postToNative('ERROR', 'Input element not found. The DOM may have changed.');
      return;
    }

    // Clear existing content
    input.focus();
    input.innerHTML = '';

    // Insert text via execCommand (most reliable for contenteditable)
    document.execCommand('insertText', false, PROMPT);

    // Fallback: set innerText and dispatch events manually
    if (!input.innerText.trim()) {
      input.innerText = PROMPT;
      input.dispatchEvent(new Event('input', { bubbles: true }));
      input.dispatchEvent(new Event('change', { bubbles: true }));
    }

    postToNative('LOADING', 'Prompt injected, waiting for send button...');

    // Give React time to update its virtual DOM
    setTimeout(function() {
      const sendBtn = findSendButton();
      if (!sendBtn) {
        postToNative('ERROR', 'Send button not found.');
        return;
      }
      startObserver();
      sendBtn.click();
      postToNative('LOADING', 'Sent. Observing response stream...');
    }, 600);
  }

  // ── Auth check: redirect means session expired ────────────────────────
  if (window.location.href.includes('/auth/login')
      || window.location.href.includes('/login')) {
    postToNative('SESSION_EXPIRED', 'Redirected to login. Session has expired.');
    return;
  }

  // ── Wait for page to be ready ─────────────────────────────────────────
  if (document.readyState === 'complete' || document.readyState === 'interactive') {
    setTimeout(injectAndSend, 500);
  } else {
    document.addEventListener('DOMContentLoaded', function() {
      setTimeout(injectAndSend, 500);
    });
  }
})();
        """.trimIndent()
    }
}
