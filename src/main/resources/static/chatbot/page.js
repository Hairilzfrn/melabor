(function () {
  const intro = document.getElementById('chat-intro');
  const log = document.getElementById('chat-log');
  const form = document.getElementById('chat-form');
  const message = document.getElementById('chat-message');
  const send = document.getElementById('chat-send');
  const status = document.getElementById('chat-status');
  const errorBox = document.getElementById('chat-error');
  const charCount = document.getElementById('char-count');
  const chipsWrap = document.getElementById('suggested-prompts');
  const promptButtons = document.querySelectorAll('[data-prompt]');

  let sending = false;

  function updateCount() {
    charCount.textContent = message.value.length + ' / 1000';
  }

  function autoGrow() {
    message.style.height = 'auto';
    const max = 152;
    const next = Math.min(message.scrollHeight, max);
    message.style.height = next + 'px';
    message.style.overflowY = message.scrollHeight > max ? 'auto' : 'hidden';
  }

  function syncChatLayout() {
    const fits = log.scrollHeight <= log.clientHeight + 2;
    log.classList.toggle('is-welcome', fits);
    log.scrollTop = fits ? 0 : log.scrollHeight;
  }

  function appendMessage(author, text, warning) {
    const isUser = author === 'You';
    const article = document.createElement('article');
    article.className = 'chat-message ' + (isUser ? 'chat-user' : 'chat-assistant')
      + (warning ? ' chat-warning' : '');

    if (!isUser) {
      const avatar = document.createElement('span');
      avatar.className = 'chat-avatar';
      avatar.setAttribute('aria-hidden', 'true');
      avatar.innerHTML = '<svg class="icon icon--sm"><use href="/icons.svg#sparkles"></use></svg>';
      article.appendChild(avatar);
    }

    const heading = document.createElement('h2');
    heading.className = 'sr-only';
    heading.textContent = author;

    const bubble = document.createElement('div');
    bubble.className = 'chat-bubble';
    bubble.textContent = text;

    article.appendChild(heading);
    article.appendChild(bubble);
    log.appendChild(article);
    syncChatLayout();
  }

  function appendTyping() {
    removeTyping();
    const article = document.createElement('article');
    article.id = 'typing-indicator';
    article.setAttribute('data-typing', 'true');
    article.className = 'chat-message chat-assistant';
    article.innerHTML = '<span class="chat-avatar" aria-hidden="true"><svg class="icon icon--sm"><use href="/icons.svg#sparkles"></use></svg></span>'
      + '<div class="chat-bubble"><span class="typing" aria-hidden="true"><span></span><span></span><span></span></span></div>';
    log.appendChild(article);
    syncChatLayout();
  }

  function removeTyping() {
    log.querySelectorAll('[data-typing="true"]').forEach(function (element) {
      element.remove();
    });
    syncChatLayout();
  }

  function markStarted() {
    intro.classList.add('is-compact');
    if (chipsWrap) {
      chipsWrap.hidden = true;
    }
  }

  form.addEventListener('submit', async function (event) {
    event.preventDefault();
    if (sending) {
      return;
    }
    if (!form.reportValidity()) {
      return;
    }
    const text = message.value.trim();
    if (!text) {
      setInlineStatus(errorBox, 'Type a question first.', 'error');
      message.focus();
      return;
    }

    sending = true;
    setInlineStatus(errorBox, '', 'error');
    markStarted();
    appendMessage('You', text, false);
    message.value = '';
    autoGrow();
    updateCount();

    send.disabled = true;
    log.setAttribute('aria-busy', 'true');
    status.textContent = 'Melaboss is thinking...';
    appendTyping();

    try {
      const data = await api('/api/chat', {
        method: 'POST',
        body: JSON.stringify({ message: text }),
      });
      removeTyping();
      appendMessage('Melaboss', data.reply, Boolean(data.fallback));
      status.textContent = data.fallback
        ? 'The AI is offline. A fallback reply was shown and logged.'
        : 'Reply received.';
    } catch (error) {
      removeTyping();
      appendMessage('Melaboss', 'I could not send that question. ' + error.message, true);
      status.textContent = 'The question could not be sent.';
      setInlineStatus(errorBox, error.message, 'error');
    } finally {
      sending = false;
      send.disabled = false;
      log.setAttribute('aria-busy', 'false');
      message.focus();
    }
  });

  message.addEventListener('input', function () {
    updateCount();
    autoGrow();
    errorBox.hidden = true;
  });

  message.addEventListener('keydown', function (event) {
    if (event.key !== 'Enter' || event.shiftKey) {
      return;
    }
    if (event.isComposing || event.keyCode === 229) {
      return;
    }
    event.preventDefault();
    form.requestSubmit();
  });

  promptButtons.forEach(function (button) {
    button.addEventListener('click', function () {
      message.value = button.dataset.prompt;
      updateCount();
      errorBox.hidden = true;
      form.requestSubmit();
    });
  });

  autoGrow();
  updateCount();
  syncChatLayout();
  window.addEventListener('resize', syncChatLayout);
})();
