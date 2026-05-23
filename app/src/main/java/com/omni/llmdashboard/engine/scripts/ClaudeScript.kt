package com.omni.llmdashboard.engine.scripts

object ClaudeScript {

    /**
     * Injected into the headless Claude WebView.
     *
     * Strategy:
     *  1. Find contenteditable div (ProseMirror editor used by Claude)
     *  2. Set text via execCommand / innerText fallback
     *  3. Click the send button (identified by aria-label or SVG path)
     *  4. MutationObserver watches .font-claude-message or [data-is-streaming]
     *  5. postMessage when streaming stops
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
  const PROVIDER = 'CLAUDE';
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
    // Claude uses a ProseMirror contenteditable div
    return document.querySelector('[contenteditable="true"][data-lexical-editor]')
      || document.querySelector('.ProseMirror[contenteditable="true"]')
      || document.querySelector('[contenteditable="true"].is-editor-empty')
      || document.querySelector('div[contenteditable="true"]');
  }

  function findSendButton() {
    return document.querySelector('button[aria-label="Send Message"]')
      || document.querySelector('button[aria-label*="Send"]')
      || document.querySelector('button[data-testid="send-button"]')
      || document.querySelector('button:has(svg)[type="button"]:last-of-type');
  }

  // ── Extract latest Claude response ─────────────────────────────────────
  function getLatestResponseText() {
    // Claude's assistant messages
    const blocks = document.querySelectorAll(
      '[data-testid*="message"][data-is-human="false"], ' +
      '.font-claude-message, ' +
      '[class*="claude-message"], ' +
      '[data-message-author-role="assistant"]'
    );
    if (!blocks.length) return '';
    const last = blocks[blocks.length - 1];
    return last.innerText.trim();
  }

  function isStreaming() {
    return !!(
      document.querySelector('[data-is-streaming="true"]')
      || document.querySelector('.streaming-indicator')
      || document.querySelector('[class*="streaming"]')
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
    }, 1500);
  }

  function startObserver() {
    const target = document.querySelector('main')
      || document.querySelector('[class*="chat"]')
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
      postToNative('ERROR', 'Claude editor not found. The DOM may have changed.');
      return;
    }

    input.focus();

    // Clear existing content safely
    input.innerHTML = '';
    document.execCommand('insertText', false, PROMPT);

    // Fallback for Lexical/ProseMirror
    if (!input.innerText.trim()) {
      input.innerText = PROMPT;
      input.dispatchEvent(new InputEvent('input', { bubbles: true, cancelable: true }));
      input.dispatchEvent(new KeyboardEvent('keydown', { bubbles: true }));
      input.dispatchEvent(new KeyboardEvent('keyup', { bubbles: true }));
    }

    postToNative('LOADING', 'Prompt injected into Claude editor...');

    setTimeout(function() {
      const btn = findSendButton();
      if (!btn) {
        postToNative('ERROR', 'Claude send button not found.');
        return;
      }
      startObserver();
      btn.click();
      postToNative('LOADING', 'Sent to Claude. Observing response...');
    }, 700);
  }

  // ── Session check ───────────────────────────────────────────────────────
  if (window.location.href.includes('/login')
      || window.location.href.includes('claude.ai/login')) {
    postToNative('SESSION_EXPIRED', 'Claude session expired. Please re-link your account.');
    return;
  }

  if (document.readyState === 'complete' || document.readyState === 'interactive') {
    setTimeout(injectAndSend, 600);
  } else {
    document.addEventListener('DOMContentLoaded', function() {
      setTimeout(injectAndSend, 600);
    });
  }
})();
        """.trimIndent()
    }
}
