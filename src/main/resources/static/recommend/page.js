(function () {
  const QUESTIONS = [
    {
      id: 1,
      title: 'How long can you keep this money invested?',
      options: [
        { label: 'Less than 1 year', points: 1 },
        { label: '1 to 3 years', points: 2 },
        { label: 'More than 3 years', points: 3 },
      ],
    },
    {
      id: 2,
      title: 'If your investment fell 15% in a month, what would you do?',
      options: [
        { label: 'Sell everything', points: 1 },
        { label: 'Hold and wait', points: 2 },
        { label: 'Buy more', points: 3 },
      ],
    },
    {
      id: 3,
      title: 'What is your main goal?',
      options: [
        { label: 'Protect my savings', points: 1 },
        { label: 'Grow steadily', points: 2 },
        { label: 'Maximise long-term growth', points: 3 },
      ],
    },
    {
      id: 4,
      title: 'How much investing experience do you have?',
      options: [
        { label: 'This is my first time', points: 1 },
        { label: 'I have invested a little', points: 2 },
        { label: 'I invest regularly', points: 3 },
      ],
    },
    {
      id: 5,
      title: 'When might you need this money?',
      options: [
        { label: 'Within 1 year', points: 1 },
        { label: 'In 1 to 3 years', points: 2 },
        { label: 'After 3 years', points: 3 },
      ],
    },
    {
      id: 6,
      title: 'Which statement fits you?',
      options: [
        { label: 'I cannot afford to lose any money', points: 1 },
        { label: 'I can accept a small loss', points: 2 },
        { label: 'I can accept large swings for higher growth', points: 3 },
      ],
    },
  ];

  const BUCKET_NAMES = ['Risk-free cash', 'ASB', 'Gold'];

  const form = document.getElementById('quiz-form');
  const amountInput = document.getElementById('amount');
  const questions = document.getElementById('questions');
  const submitButton = document.getElementById('quiz-submit');
  const quizError = document.getElementById('quiz-error');
  const resultEmpty = document.getElementById('result-empty');
  const resultContent = document.getElementById('result-content');
  const profileBadge = document.getElementById('profile-badge');
  const resultMeta = document.getElementById('result-meta');
  const resultAmount = document.getElementById('result-amount');
  const resultBar = document.getElementById('result-bar');
  const resultBuckets = document.getElementById('result-buckets');
  const resultStatus = document.getElementById('result-status');
  const historyStatus = document.getElementById('history-status');
  const historyList = document.getElementById('history-list');
  const historyEmpty = document.getElementById('history-empty');
  const historyError = document.getElementById('history-error');
  const clearButton = document.getElementById('clear-history');
  const clearDialog = document.getElementById('clear-dialog');
  const clearCount = document.getElementById('clear-count');
  const confirmClear = document.getElementById('confirm-clear');
  const configTable = document.getElementById('config-table');

  let historyRecords = [];

  function formatTimestamp(value) {
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) {
      return value;
    }
    return date.toLocaleString('en-MY', { dateStyle: 'medium', timeStyle: 'short' });
  }

  function renderQuestions() {
    questions.innerHTML = QUESTIONS.map(function (question) {
      const options = question.options.map(function (option, index) {
        return '<label class="option-card">'
          + '<input type="radio" name="q' + question.id + '" value="' + option.points + '"'
          + (index === 0 ? ' required' : '')
          + ' class="checkbox" style="width:20px;height:20px">'
          + '<span class="small" style="color:var(--ink)">' + escapeHtml(option.label) + '</span>'
          + '</label>';
      }).join('');
      return '<fieldset class="quiz-question">'
        + '<legend>' + question.id + '. ' + escapeHtml(question.title) + '</legend>'
        + '<div class="quiz-options">' + options + '</div>'
        + '</fieldset>';
    }).join('');
  }

  function collectAnswers() {
    const answers = [];
    for (let i = 0; i < QUESTIONS.length; i++) {
      const chosen = form.querySelector('input[name="q' + QUESTIONS[i].id + '"]:checked');
      if (!chosen) {
        return null;
      }
      answers.push(Number(chosen.value));
    }
    return answers;
  }

  function updateSubmitState() {
    const answers = collectAnswers();
    submitButton.disabled = !answers;
    if (answers) {
      setInlineStatus(quizError, '', 'error');
    }
  }

  function renderResult(result) {
    resultEmpty.hidden = true;
    resultContent.hidden = false;

    profileBadge.className = 'pill profile-' + result.profile.toLowerCase();
    profileBadge.textContent = titleCase(result.profile);
    resultMeta.textContent = 'Score ' + result.score + ' of 18 · ' + formatTimestamp(result.timestamp);
    resultAmount.textContent = formatRM(result.amount) + ' split';

    resultBar.innerHTML = result.buckets.map(function (bucket, index) {
      return '<span class="bucket-' + index + '" style="height:100%;width:' + bucket.pct + '%"></span>';
    }).join('');
    resultBar.setAttribute('aria-label', result.buckets.map(function (bucket) {
      return bucket.name + ' ' + bucket.pct + ' percent, ' + formatRM(bucket.amount);
    }).join('; '));

    resultBuckets.innerHTML = result.buckets.map(function (bucket, index) {
      return '<div class="result-bucket">'
        + '<div class="result-bucket__top">'
        + '<p class="small" style="font-weight:600;color:var(--ink)">' + escapeHtml(bucket.name) + '</p>'
        + '<span class="small" style="font-weight:600">' + bucket.pct + '%</span>'
        + '</div>'
        + '<p class="result-bucket__amount">' + formatRM(bucket.amount) + '</p>'
        + '<div class="mini-track"><span class="bucket-' + index + '" style="width:' + bucket.pct + '%"></span></div>'
        + '</div>';
    }).join('');

    resultStatus.textContent = 'Suggestion ready: ' + titleCase(result.profile) + ' profile, score ' + result.score + ' of 18.';
  }

  function renderHistory() {
    historyList.innerHTML = historyRecords.map(function (record) {
      const amounts = [record.riskFreeAmt, record.asbAmt, record.goldAmt];
      const buckets = BUCKET_NAMES.map(function (name, index) {
        return '<div><dt class="field-label">' + escapeHtml(name) + '</dt>'
          + '<dd class="mono-num" style="margin:2px 0 0;font-weight:600">' + formatRM(amounts[index]) + '</dd></div>';
      }).join('');

      return '<article class="card card--tight history-card">'
        + '<div class="history-card__head">'
        + '<div>'
        + '<p class="text-h3 mono-num">' + formatRM(record.amount) + ' · ' + escapeHtml(titleCase(record.profile)) + '</p>'
        + '<p class="small">' + escapeHtml(formatTimestamp(record.timestamp)) + ' · score ' + record.score + '/18</p>'
        + '</div>'
        + '<span class="pill profile-' + record.profile.toLowerCase() + '">' + escapeHtml(record.profile) + '</span>'
        + '</div>'
        + '<dl class="history-card__buckets">' + buckets + '</dl>'
        + '</article>';
    }).join('');
    historyEmpty.hidden = historyRecords.length !== 0;
  }

  async function loadHistory() {
    historyStatus.textContent = 'Loading history...';
    historyError.hidden = true;
    try {
      const records = await api('/api/suggestions/history');
      historyRecords = Array.isArray(records) ? records : [];
      renderHistory();
      historyStatus.textContent = historyRecords.length === 0
        ? ''
        : historyRecords.length + ' saved suggestion' + (historyRecords.length === 1 ? '' : 's') + '.';
    } catch (error) {
      historyStatus.textContent = '';
      historyEmpty.hidden = true;
      setInlineStatus(historyError, error.message, 'error');
    }
  }

  function anchorCard(title, range, percentages, names) {
    const bar = percentages.map(function (pct, index) {
      return '<span class="bucket-' + index + '" style="width:' + pct + '%"></span>';
    }).join('');
    const list = percentages.map(function (pct, index) {
      return '<li style="display:flex;justify-content:space-between;gap:8px;padding:2px 0"><span class="small">' + escapeHtml(names[index] || BUCKET_NAMES[index]) + '</span><span class="mono-num small">' + pct + '%</span></li>';
    }).join('');
    return '<div class="anchor-card">'
      + '<p class="field-label">' + escapeHtml(title) + '</p>'
      + '<p class="small" style="margin-top:2px">Score ' + escapeHtml(range) + '</p>'
      + '<div class="anchor-bar">' + bar + '</div>'
      + '<ul style="list-style:none;margin:8px 0 0;padding:0">' + list + '</ul>'
      + '</div>';
  }

  async function loadConfig() {
    try {
      const formula = await api('/api/suggestions/config');
      const names = Array.isArray(formula.bucketNames) ? formula.bucketNames : BUCKET_NAMES;
      configTable.innerHTML = anchorCard('Fully conservative anchor', formula.minScore, formula.conservativePct, names)
        + anchorCard('Fully aggressive anchor', formula.maxScore, formula.aggressivePct, names);
    } catch (error) {
      configTable.innerHTML = '<p class="text-small error-text">' + escapeHtml(error.message) + '</p>';
    }
  }

  form.addEventListener('submit', async function (event) {
    event.preventDefault();
    if (!form.reportValidity()) {
      return;
    }
    const answers = collectAnswers();
    if (!answers) {
      setInlineStatus(quizError, 'Answer all six questions before continuing.', 'error');
      return;
    }
    const amount = Number(amountInput.value);
    if (!Number.isFinite(amount) || amount < 10) {
      setInlineStatus(quizError, 'Enter an amount of at least RM10.', 'error');
      amountInput.focus();
      return;
    }

    setInlineStatus(quizError, '', 'error');
    submitButton.disabled = true;
    submitButton.textContent = 'Calculating...';
    resultStatus.textContent = 'Calculating your suggestion.';

    try {
      const result = await api('/api/suggestions', {
        method: 'POST',
        body: JSON.stringify({ amount: amount, answers: answers }),
      });
      renderResult(result);
      await loadHistory();
    } catch (error) {
      setInlineStatus(quizError, error.message, 'error');
      resultStatus.textContent = 'Suggestion failed.';
    } finally {
      submitButton.textContent = 'Get my suggestion';
      updateSubmitState();
    }
  });

  form.addEventListener('change', updateSubmitState);
  form.addEventListener('input', function () {
    quizError.hidden = true;
  });

  clearButton.addEventListener('click', function () {
    clearCount.textContent = historyRecords.length === 0
      ? 'every saved suggestion'
      : historyRecords.length + ' saved suggestion' + (historyRecords.length === 1 ? '' : 's');
    if (!clearDialog.open) {
      clearDialog.showModal();
    }
  });

  clearDialog.addEventListener('click', function (event) {
    if (event.target === clearDialog) {
      clearDialog.close();
    }
  });

  confirmClear.addEventListener('click', async function () {
    confirmClear.disabled = true;
    try {
      await api('/api/suggestions/history', { method: 'DELETE' });
      clearDialog.close();
      historyRecords = [];
      renderHistory();
      historyStatus.textContent = 'History cleared.';
      setInlineStatus(historyError, '', 'error');
    } catch (error) {
      clearDialog.close();
      setInlineStatus(historyError, error.message, 'error');
    } finally {
      confirmClear.disabled = false;
    }
  });

  renderQuestions();
  updateSubmitState();
  loadHistory();
  loadConfig();
})();
