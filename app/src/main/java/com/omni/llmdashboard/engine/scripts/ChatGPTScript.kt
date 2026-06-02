package com.omni.llmdashboard.engine.scripts

object ChatGPTScript {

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
  let stabilizationTimer = null;
  let lastText = '';

  // Clean up previous observer if it exists
  if (window.omniChatGptObserver) {
    window.omniChatGptObserver.disconnect();
    window.omniChatGptObserver = null;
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
    return document.getElementById('prompt-textarea')
      || document.querySelector('div[contenteditable="true"][data-virtualkeyboard-shown]')
      || document.querySelector('div[contenteditable="true"][tabindex="0"]')
      || document.querySelector('div[contenteditable="true"]');
  }

  function findSendButton() {
    return document.querySelector('[data-testid="send-button"]')
      || document.querySelector('[data-testid="fruitjuice-send-button"]')
      || document.querySelector('button[aria-label="Send message"]')
      || document.querySelector('button[aria-label*="Send"]')
      || document.querySelector('button[data-testid*="send"]');
  }

  function getLatestAssistantText() {
    const messages = document.querySelectorAll('[data-message-author-role="assistant"]');
    if (!messages.length) return '';
    const last = messages[messages.length - 1];
    const prose = last.querySelector('.prose, .markdown, [class*="prose"], [class*="markdown"]');
    return (prose || last).innerText.trim();
  }

  function isStreamingActive() {
    return !!(
      document.querySelector('[data-testid="stop-button"]')
      || document.querySelector('button[aria-label*="Stop"]')
      || document.querySelector('.result-streaming')
      || document.querySelector('[class*="streaming"]')
    );
  }

  function scheduleStabilization(text) {
    if (stabilizationTimer) clearTimeout(stabilizationTimer);
    stabilizationTimer = setTimeout(function() {
      if (!isStreamingActive()) {
        const finalText = getLatestAssistantText();
        if (finalText) {
          if (window.omniChatGptObserver) { 
            window.omniChatGptObserver.disconnect(); 
            window.omniChatGptObserver = null; 
          }
          postToNative('COMPLETE', finalText);
        }
      } else {
        scheduleStabilization(text);
      }
    }, 1500);
  }

  function startObserver() {
    const target = document.querySelector('main') || document.body;
    window.omniChatGptObserver = new MutationObserver(function(mutations) {
      const currentText = getLatestAssistantText();
      if (currentText && currentText !== lastText) {
        lastText = currentText;
        postToNative('STREAMING', currentText);
        scheduleStabilization(currentText);
      }
    });
    window.omniChatGptObserver.observe(target, { childList: true, subtree: true, characterData: true });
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
        
        // This command effectively triggers React synthetic events for contenteditable
        document.execCommand('insertText', false, PROMPT);
        
        if (!input.innerText.trim()) {
          input.innerText = PROMPT;
          input.dispatchEvent(new Event('input', { bubbles: true }));
          input.dispatchEvent(new Event('change', { bubbles: true }));
        }

        postToNative('LOADING', 'Waiting for ChatGPT send button...');

        // Poll for send button in case React is slow to enable it
        let btnAttempts = 0;
        const btnInterval = setInterval(function() {
          btnAttempts++;
          const sendBtn = findSendButton();
          
          if (sendBtn && !sendBtn.disabled) {
            clearInterval(btnInterval);
            startObserver();
            sendBtn.click();
            postToNative('LOADING', 'Sent. Observing response...');
          } else if (btnAttempts >= 10) {
            clearInterval(btnInterval);
            postToNative('ERROR', 'ChatGPT Send button disabled or not found.');
          }
        }, 500);
      } else if (attempts >= 15) {
        clearInterval(interval);
        postToNative('ERROR', 'ChatGPT input element not found. Please refresh or relink.');
      }
    }, 1000);
  }

  if (window.location.href.includes('/auth/login') || window.location.href.includes('/login')) {
    postToNative('SESSION_EXPIRED', 'Redirected to login.');
    return;
  }

  injectAndSend();
})();
        """.trimIndent()
    }
}
