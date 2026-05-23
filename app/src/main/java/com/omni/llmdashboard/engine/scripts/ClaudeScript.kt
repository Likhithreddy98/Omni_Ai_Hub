package com.omni.llmdashboard.engine.scripts

object ClaudeScript {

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
  let stabilizationTimer = null;
  let lastText = '';

  if (window.omniClaudeObserver) {
    window.omniClaudeObserver.disconnect();
    window.omniClaudeObserver = null;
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

  function getLatestResponseText() {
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
          if (window.omniClaudeObserver) { 
            window.omniClaudeObserver.disconnect(); 
            window.omniClaudeObserver = null; 
          }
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

    window.omniClaudeObserver = new MutationObserver(function() {
      const text = getLatestResponseText();
      if (text && text !== lastText) {
        lastText = text;
        postToNative('STREAMING', text);
        scheduleStabilization();
      }
    });
    window.omniClaudeObserver.observe(target, { childList: true, subtree: true, characterData: true });
  }

  function injectAndSend() {
    let attempts = 0;
    const interval = setInterval(function() {
      attempts++;
      const input = findInput();
      
      if (input) {
        clearInterval(interval);
        input.focus();
        input.innerHTML = '';
        
        document.execCommand('insertText', false, PROMPT);

        if (!input.innerText.trim()) {
          input.innerText = PROMPT;
          input.dispatchEvent(new InputEvent('input', { bubbles: true, cancelable: true }));
          input.dispatchEvent(new KeyboardEvent('keydown', { bubbles: true }));
          input.dispatchEvent(new KeyboardEvent('keyup', { bubbles: true }));
        }

        postToNative('LOADING', 'Waiting for Claude send button...');

        let btnAttempts = 0;
        const btnInterval = setInterval(function() {
          btnAttempts++;
          const btn = findSendButton();
          
          if (btn && !btn.disabled) {
            clearInterval(btnInterval);
            startObserver();
            btn.click();
            postToNative('LOADING', 'Sent to Claude. Observing response...');
          } else if (btnAttempts >= 10) {
            clearInterval(btnInterval);
            postToNative('ERROR', 'Claude send button disabled or not found.');
          }
        }, 500);
      } else if (attempts >= 15) {
        clearInterval(interval);
        postToNative('ERROR', 'Claude editor not found. Please refresh or relink.');
      }
    }, 1000);
  }

  if (window.location.href.includes('/login') || window.location.href.includes('claude.ai/login')) {
    postToNative('SESSION_EXPIRED', 'Claude session expired. Please re-link your account.');
    return;
  }

  injectAndSend();
})();
        """.trimIndent()
    }
}
