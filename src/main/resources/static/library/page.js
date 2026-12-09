(function () {
  const grid = document.getElementById('investment-grid');
  const resultCount = document.getElementById('result-count');
  const libraryStatus = document.getElementById('library-status');
  const emptyState = document.getElementById('empty-state');
  const errorState = document.getElementById('error-state');
  const errorMessage = errorState.querySelector('[data-error-message]');
  const dialog = document.getElementById('detail-dialog');
  const detailBody = document.getElementById('detail-body');
  const search = document.getElementById('search');
  const category = document.getElementById('category');
  const shariahOnly = document.getElementById('shariah-only');
  const savedOnly = document.getElementById('saved-only');
  const resetFilters = document.getElementById('reset-filters');
  const retryLoad = document.getElementById('retry-load');

  let all = [];
  let visible = [];
  let saved = new Set();
  let query = '';

  function riskLabel(investment) {
    if (investment.riskMin === investment.riskMax) {
      return investment.riskMin + '/5';
    }
    return investment.riskMin + '-' + investment.riskMax + '/5';
  }

  function shariahMark(investment) {
    if (investment.shariahStatus === 'Shariah') {
      return '<span class="cluster" title="Shariah-compliant">'
        + icon('shield-check', 'icon--teal')
        + '<span class="sr-only">Shariah-compliant</span>'
        + '</span>';
    }
    return '<span class="cluster" title="Conventional">'
      + icon('circle', 'icon--muted')
      + '<span class="sr-only">Conventional</span>'
      + '</span>';
  }

  function skeleton() {
    let cards = '';
    for (let i = 0; i < 6; i++) {
      cards += '<div class="card library-card">'
        + '<div class="skeleton" style="height:20px;width:96px"></div>'
        + '<div class="skeleton" style="height:26px;width:75%;margin-top:12px"></div>'
        + '<div class="skeleton" style="height:16px;width:50%;margin-top:6px"></div>'
        + '<div class="skeleton" style="height:64px;width:100%;margin-top:16px"></div>'
        + '</div>';
    }
    return cards;
  }

  function compactReturns(investment) {
    const low = Number(investment.returnLow);
    const high = Number(investment.returnHigh);
    if (!Number.isFinite(low) || !Number.isFinite(high)) {
      return investment.returns.join(' / ');
    }
    function trim(value) {
      return Number.isInteger(value) ? String(value) : value.toFixed(1);
    }
    if (investment.returnType === 'FIXED_UNIT' || investment.returnType === 'RATE_BASED') {
      return trim(low) + '\u2013' + trim(high) + '% p.a.';
    }
    return trim(low) + ' to ' + trim(high) + '%';
  }

  function card(investment) {
    const isSaved = saved.has(investment.id);
    const saveLabel = (isSaved ? 'Saved ' : 'Save ') + investment.name;
    return '<article class="card library-card hoverable">'
      + '<div class="library-card__head">'
      + '<span class="pill pill--tint">' + escapeHtml(investment.group) + '</span>'
      + shariahMark(investment)
      + '</div>'
      + '<h3 class="library-card__title">' + escapeHtml(investment.name) + '</h3>'
      + '<p class="library-card__platform">' + escapeHtml(investment.platform) + '</p>'
      + '<dl class="library-card__fields">'
      + '<div><dt class="field-label">Returns</dt><dd class="field-value mono-num">' + escapeHtml(compactReturns(investment)) + '</dd></div>'
      + '<div><dt class="field-label">Risk</dt><dd class="field-value" style="display:flex;align-items:center;gap:6px">' + riskMeter(investment.riskMin, investment.riskMax) + '<span class="small">' + riskLabel(investment) + '</span></dd></div>'
      + '<div><dt class="field-label">Started from</dt><dd class="field-value mono-num">' + escapeHtml(investment.startFrom) + '</dd></div>'
      + '</dl>'
      + '<div class="library-card__actions">'
      + '<button type="button" data-detail="' + escapeHtml(investment.id) + '" class="btn btn-primary">View details<span class="sr-only"> for ' + escapeHtml(investment.name) + '</span></button>'
      + '<button type="button" data-save="' + escapeHtml(investment.id) + '" aria-pressed="' + isSaved + '" class="icon-button" title="' + escapeHtml(saveLabel) + '">' + icon(isSaved ? 'bookmark-check' : 'bookmark') + '<span class="sr-only">' + escapeHtml(saveLabel) + '</span></button>'
      + '</div>'
      + '</article>';
  }

  function filtered() {
    const text = query.trim().toLowerCase();
    return visible.filter(function (investment) {
      if (savedOnly.checked && !saved.has(investment.id)) {
        return false;
      }
      if (shariahOnly.checked && investment.shariahStatus !== 'Shariah') {
        return false;
      }
      if (!text) {
        return true;
      }
      const haystack = (investment.name + ' ' + investment.platform + ' ' + investment.group + ' ' + investment.returns.join(' ')).toLowerCase();
      return haystack.indexOf(text) !== -1;
    });
  }

  function render() {
    const list = filtered();
    errorState.hidden = true;
    grid.hidden = list.length === 0;
    emptyState.hidden = list.length !== 0;
    resultCount.textContent = list.length + ' of ' + all.length + ' investments shown.';
    grid.innerHTML = list.map(card).join('');
  }

  function showError(error) {
    grid.hidden = true;
    emptyState.hidden = true;
    errorState.hidden = false;
    errorMessage.textContent = error && error.message ? error.message : 'Check that the server is running, then try again.';
    resultCount.textContent = 'The library could not load.';
  }

  async function loadByCategory() {
    grid.setAttribute('aria-busy', 'true');
    errorState.hidden = true;
    emptyState.hidden = true;
    grid.hidden = false;
    grid.innerHTML = skeleton();
    resultCount.textContent = 'Loading investments...';
    try {
      visible = category.value === 'all'
        ? all.slice()
        : await api('/api/investments?filter=' + encodeURIComponent(category.value));
      if (!Array.isArray(visible)) {
        visible = [];
      }
      render();
    } catch (error) {
      showError(error);
    } finally {
      grid.setAttribute('aria-busy', 'false');
    }
  }

  async function load() {
    grid.setAttribute('aria-busy', 'true');
    grid.hidden = false;
    errorState.hidden = true;
    emptyState.hidden = true;
    grid.innerHTML = skeleton();
    resultCount.textContent = 'Loading investments...';
    try {
      const results = await Promise.all([
        api('/api/investments?filter=all'),
        api('/api/saved')
      ]);
      all = Array.isArray(results[0]) ? results[0] : [];
      saved = new Set(Array.isArray(results[1]) ? results[1] : []);
      await loadByCategory();
    } catch (error) {
      showError(error);
    } finally {
      grid.setAttribute('aria-busy', 'false');
    }
  }

  function popSaveButton(id) {
    const button = grid.querySelector('[data-save="' + id + '"]');
    if (!button || window.prefersReducedMotion.matches) {
      return;
    }
    button.classList.add('pop');
    window.setTimeout(function () {
      button.classList.remove('pop');
    }, 220);
  }

  async function toggleSave(id) {
    const wasSaved = saved.has(id);
    const investment = all.find(function (item) {
      return item.id === id;
    });
    const name = investment ? investment.name : id;
    try {
      const result = await api('/api/investments/' + encodeURIComponent(id) + '/save', {
        method: wasSaved ? 'DELETE' : 'POST'
      });
      if (result.saved) {
        saved.add(result.id);
      } else {
        saved.delete(result.id);
      }
      libraryStatus.textContent = result.saved ? 'Saved ' + name : 'Removed ' + name + ' from saved investments';
      render();
      popSaveButton(id);
      return result.saved;
    } catch (error) {
      libraryStatus.textContent = 'Could not update saved investments: ' + error.message;
      return wasSaved;
    }
  }

  function eligibilityList(investment) {
    if (!investment.eligibility || investment.eligibility.length === 0) {
      return '<li>No special eligibility listed.</li>';
    }
    return investment.eligibility.map(function (item) {
      return '<li>' + escapeHtml(item) + '</li>';
    }).join('');
  }

  function entryOptions(investment) {
    if (!investment.minimumEntry || investment.minimumEntry.length === 0) {
      return escapeHtml(investment.startFrom);
    }
    return investment.minimumEntry.map(escapeHtml).join(' · ');
  }

  function openDetail(id) {
    const investment = all.find(function (item) {
      return item.id === id;
    });
    if (!investment) {
      return;
    }
    const isSaved = saved.has(id);
    const defaultAmount = Math.max(10, Math.ceil(Number(investment.minAmount) || 10));

    detailBody.innerHTML = '<div class="dialog-body">'
      + '<div class="dialog-header">'
      + '<div>'
      + '<p class="eyebrow">' + escapeHtml(investment.group) + '</p>'
      + '<h2 id="detail-title" class="text-h2" style="margin-top:4px">' + escapeHtml(investment.name) + '</h2>'
      + '<p class="small" style="margin-top:2px">' + escapeHtml(investment.platform) + '</p>'
      + '</div>'
      + '<form method="dialog"><button type="submit" class="btn btn-secondary btn-sm">Close</button></form>'
      + '</div>'
      + '<div class="detail-grid" style="margin-top:20px">'
      + '<div class="detail-tile"><h3>Risk</h3><p style="margin-top:4px;display:flex;align-items:center;gap:8px;font-weight:600">' + riskMeter(investment.riskMin, investment.riskMax) + riskLabel(investment) + '</p><p class="small" style="margin-top:4px">' + escapeHtml(investment.riskSummary) + '</p></div>'
      + '<div class="detail-tile"><h3>Expected returns</h3><p class="mono-num" style="margin-top:4px;font-weight:600">' + escapeHtml(investment.returns.join(' / ')) + '</p><p class="small" style="margin-top:4px">' + escapeHtml(investment.shariahStatus) + ' · ' + escapeHtml(investment.shariahType) + '</p></div>'
      + '<div class="detail-tile"><h3>Started from</h3><p class="mono-num" style="margin-top:4px;font-weight:600">' + escapeHtml(investment.startFrom) + '</p><p class="small" style="margin-top:4px">Minimum entry: ' + entryOptions(investment) + '</p></div>'
      + '<div class="detail-tile"><h3>Liquidity</h3><p class="small" style="margin-top:4px;color:var(--ink)">' + escapeHtml(investment.liquidity) + '</p></div>'
      + '</div>'
      + '<h3 class="text-h3" style="margin-top:20px">Who can join</h3>'
      + '<p class="small" style="margin-top:4px">' + escapeHtml(investment.whoCanJoin) + '</p>'
      + '<h3 class="text-h3" style="margin-top:16px">Eligibility</h3>'
      + '<ul style="margin:4px 0 0;padding-left:20px" class="small">' + eligibilityList(investment) + '</ul>'
      + '<form id="estimate-form" class="card card--tight" style="margin-top:20px;box-shadow:none">'
      + '<h3 class="text-h3">One-year estimate</h3>'
      + '<label for="estimate-amount" class="label" style="display:block;margin-top:8px">Amount to invest (RM)</label>'
      + '<div style="display:flex;gap:8px;margin-top:4px;flex-wrap:wrap">'
      + '<input id="estimate-amount" name="amount" type="number" min="1" step="any" value="' + defaultAmount + '" inputmode="decimal" required class="input" style="max-width:12rem">'
      + '<button type="submit" class="btn btn-primary">Calculate</button>'
      + '</div>'
      + '<div id="estimate-result" role="status" aria-live="polite" style="margin-top:12px"></div>'
      + '</form>'
      + '<div style="margin-top:20px">'
      + '<button type="button" data-detail-save="' + escapeHtml(investment.id) + '" aria-pressed="' + isSaved + '" class="btn btn-secondary">'
      + icon(isSaved ? 'bookmark-check' : 'bookmark')
      + (isSaved ? 'Saved this investment' : 'Save this investment')
      + '<span class="sr-only"> ' + escapeHtml(investment.name) + '</span>'
      + '</button>'
      + '</div>'
      + '<p class="footnote">Estimates are illustrations, not guarantees. Market-linked products can lose value.</p>'
      + '</div>';

    detailBody.querySelector('#estimate-form').addEventListener('submit', async function (event) {
      event.preventDefault();
      const input = detailBody.querySelector('#estimate-amount');
      const result = detailBody.querySelector('#estimate-result');
      const amount = Number(input.value);
      if (!Number.isFinite(amount) || amount <= 0) {
        result.innerHTML = '<p class="text-small error-text">Enter an amount greater than zero.</p>';
        input.focus();
        return;
      }
      result.innerHTML = '<p class="small">Calculating...</p>';
      try {
        const estimate = await api('/api/investments/' + encodeURIComponent(investment.id) + '/estimate?amount=' + encodeURIComponent(amount));
        if (estimate.canEstimate) {
          result.innerHTML = '<p style="font-size:0.875rem;color:var(--ink)">After one year: <strong class="mono-num">' + formatRM(estimate.low, 2) + '</strong> to <strong class="mono-num">' + formatRM(estimate.high, 2) + '</strong>.</p><p class="footnote">' + escapeHtml(estimate.message) + '</p>';
        } else {
          result.innerHTML = '<p style="font-size:0.875rem;color:var(--ink)">' + escapeHtml(estimate.message) + '</p>';
        }
      } catch (error) {
        result.innerHTML = '<p class="text-small error-text">' + escapeHtml(error.message) + '</p>';
      }
    });

    detailBody.querySelector('[data-detail-save]').addEventListener('click', async function (event) {
      const button = event.currentTarget;
      const nowSaved = await toggleSave(button.dataset.detailSave);
      button.setAttribute('aria-pressed', String(nowSaved));
      button.innerHTML = icon(nowSaved ? 'bookmark-check' : 'bookmark')
        + (nowSaved ? 'Saved this investment' : 'Save this investment')
        + '<span class="sr-only"> ' + escapeHtml(investment.name) + '</span>';
      if (nowSaved && !window.prefersReducedMotion.matches) {
        button.classList.add('pop');
        window.setTimeout(function () {
          button.classList.remove('pop');
        }, 220);
      }
    });

    if (!dialog.open) {
      dialog.showModal();
    }
  }

  grid.addEventListener('click', function (event) {
    const detailButton = event.target.closest('[data-detail]');
    if (detailButton) {
      openDetail(detailButton.dataset.detail);
      return;
    }
    const saveButton = event.target.closest('[data-save]');
    if (saveButton) {
      toggleSave(saveButton.dataset.save);
    }
  });

  dialog.addEventListener('click', function (event) {
    if (event.target === dialog) {
      dialog.close();
    }
  });

  dialog.addEventListener('close', function () {
    detailBody.innerHTML = '';
  });

  const runSearch = debounce(function () {
    query = search.value;
    render();
  }, 120);
  search.addEventListener('input', runSearch);

  category.addEventListener('change', loadByCategory);
  shariahOnly.addEventListener('change', render);
  savedOnly.addEventListener('change', render);

  resetFilters.addEventListener('click', function () {
    search.value = '';
    query = '';
    category.value = 'all';
    shariahOnly.checked = false;
    savedOnly.checked = false;
    loadByCategory();
  });

  retryLoad.addEventListener('click', load);

  load();
})();
