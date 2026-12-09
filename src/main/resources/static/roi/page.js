(function () {
  const form = document.getElementById('roi-form');
  const select = document.getElementById('roi-investment');
  const monthlyInput = document.getElementById('roi-monthly');
  const monthsInput = document.getElementById('roi-months');
  const errorBox = document.getElementById('roi-error');
  const summary = document.getElementById('roi-summary');
  const chartWrap = document.getElementById('roi-chart-wrap');
  const chartDesc = document.getElementById('roi-chart-desc');
  const tableWrap = document.getElementById('roi-table');
  const results = document.getElementById('roi-results');
  const status = document.getElementById('roi-status');
  const quickButtons = document.querySelectorAll('[data-months]');
  const equalPanel = document.getElementById('equal-panel');
  const customPanel = document.getElementById('custom-panel');
  const monthInputs = ['jan', 'feb', 'mar', 'apr', 'may', 'jun', 'jul', 'aug', 'sep', 'oct', 'nov', 'dec']
    .map(function (name) { return document.getElementById('roi-' + name); });

  const series = [
    { key: 'invested', css: 'chart-invested', label: 'Invested' },
    { key: 'conservative', css: 'chart-conservative', label: 'Conservative' },
    { key: 'average', css: 'chart-average', label: 'Average' },
    { key: 'best', css: 'chart-best', label: 'Best case' },
  ];

  function currentMode() {
    const checked = form.querySelector('input[name="mode"]:checked');
    return checked ? checked.value : 'equal';
  }

  function monthValues() {
    return monthInputs.map(function (input) {
      return Number(input.value) || 0;
    });
  }

  function loadingState() {
    results.setAttribute('aria-busy', 'true');
    errorBox.hidden = true;
    let cards = '';
    for (let i = 0; i < 4; i++) {
      cards += '<div class="stat"><div class="skeleton" style="height:14px;width:96px"></div><div class="skeleton" style="height:28px;width:128px;margin-top:8px"></div></div>';
    }
    summary.innerHTML = cards;
    chartWrap.innerHTML = '<p class="small">Loading projection...</p>';
    tableWrap.innerHTML = '';
    status.textContent = 'Loading projection.';
  }

  async function loadInvestments() {
    try {
      const investments = await api('/api/investments?filter=all');
      select.innerHTML = '';
      if (!Array.isArray(investments) || investments.length === 0) {
        select.innerHTML = '<option value="">No investments available</option>';
        return false;
      }
      investments.forEach(function (investment) {
        const option = document.createElement('option');
        option.value = investment.id;
        option.textContent = investment.name + ' · ' + investment.group;
        select.appendChild(option);
      });
      const preferred = investments.find(function (investment) {
        return investment.id === 'asb';
      });
      select.value = preferred ? preferred.id : investments[0].id;
      return true;
    } catch (error) {
      select.innerHTML = '<option value="">Could not load investments</option>';
      showError(error);
      return false;
    }
  }

  function summaryCard(label, value, note, gain) {
    let gainHtml = '';
    if (typeof gain === 'number') {
      const positive = gain >= 0;
      gainHtml = '<p class="text-small ' + (positive ? 'gain-text' : 'loss-text') + '" style="margin-top:4px;font-weight:700">'
        + (positive ? '+' : '') + formatRM(gain) + ' vs invested</p>';
    }
    return '<div class="stat">'
      + '<p class="stat__label">' + escapeHtml(label) + '</p>'
      + '<p class="stat__value">' + formatRM(value) + '</p>'
      + '<p class="small" style="margin-top:4px">' + escapeHtml(note) + '</p>'
      + gainHtml
      + '</div>';
  }

  function renderSummary(data, custom) {
    const last = data.months;
    const invested = data.invested[last];
    summary.innerHTML = [
      summaryCard('Total invested', invested, custom ? 'Your month-by-month contributions' : 'Your contributions only'),
      summaryCard('Conservative', data.conservative[last], data.returnLow + '% p.a.', data.conservative[last] - invested),
      summaryCard('Average', data.average[last], 'Midpoint of the range', data.average[last] - invested),
      summaryCard('Best case', data.best[last], data.returnHigh + '% p.a.', data.best[last] - invested),
    ].join('');
  }

  function renderChart(data) {
    const width = 760;
    const height = 340;
    const pad = { top: 18, right: 18, bottom: 38, left: 64 };
    const count = data.months + 1;
    const allValues = data.conservative.concat(data.invested, data.best, data.average);
    const minValue = Math.min(0, Math.min.apply(null, allValues));
    const maxValue = Math.max(1, Math.max.apply(null, allValues));
    const span = maxValue - minValue || 1;
    const innerWidth = width - pad.left - pad.right;
    const innerHeight = height - pad.top - pad.bottom;

    function x(index) {
      return pad.left + innerWidth * (index / (count - 1 || 1));
    }

    function y(value) {
      return pad.top + innerHeight * (1 - (value - minValue) / span);
    }

    function path(values) {
      let points = '';
      for (let i = 0; i < values.length; i++) {
        points += (i === 0 ? 'M' : 'L') + x(i).toFixed(1) + ' ' + y(values[i]).toFixed(1);
      }
      return points;
    }

    let grid = '';
    for (let step = 0; step <= 4; step++) {
      const value = minValue + span * step / 4;
      const gridY = y(value);
      grid += '<line x1="' + pad.left + '" y1="' + gridY.toFixed(1) + '" x2="' + (width - pad.right) + '" y2="' + gridY.toFixed(1) + '" stroke="var(--line)" stroke-width="1"></line>';
      grid += '<text class="chart-label" x="' + (pad.left - 10) + '" y="' + (gridY + 4).toFixed(1) + '" text-anchor="end">' + formatCompactRM(value) + '</text>';
    }

    const zeroY = y(0);
    if (zeroY >= pad.top && zeroY <= height - pad.bottom) {
      grid += '<line x1="' + pad.left + '" y1="' + zeroY.toFixed(1) + '" x2="' + (width - pad.right) + '" y2="' + zeroY.toFixed(1) + '" stroke="var(--muted)" stroke-width="1" stroke-dasharray="2 4"></line>';
    }

    let xLabels = '';
    const tickStep = Math.max(1, Math.ceil(data.months / 6));
    for (let month = 0; month <= data.months; month += tickStep) {
      xLabels += '<text class="chart-label" x="' + x(month).toFixed(1) + '" y="' + (height - pad.bottom + 20) + '" text-anchor="middle">' + month + '</text>';
    }
    if (data.months % tickStep !== 0) {
      xLabels += '<text class="chart-label" x="' + x(data.months).toFixed(1) + '" y="' + (height - pad.bottom + 20) + '" text-anchor="middle">' + data.months + '</text>';
    }
    xLabels += '<text class="chart-label" x="' + (pad.left + innerWidth / 2).toFixed(1) + '" y="' + (height - 4) + '" text-anchor="middle">Months</text>';

    let lines = '';
    series.forEach(function (item) {
      lines += '<path class="' + item.css + '" fill="none" stroke-width="2" vector-effect="non-scaling-stroke" d="' + path(data[item.key]) + '"></path>';
    });

    return '<svg viewBox="0 0 ' + width + ' ' + height + '" role="img" aria-labelledby="roi-chart-title roi-chart-desc" class="chart-fade-in" style="height:auto;width:100%">'
      + grid
      + lines
      + xLabels
      + '</svg>';
  }

  function renderTable(data) {
    const step = Math.max(1, Math.ceil((data.months + 1) / 12));
    const indices = [];
    for (let month = 0; month <= data.months; month += step) {
      indices.push(month);
    }
    if (indices[indices.length - 1] !== data.months) {
      indices.push(data.months);
    }

    let rows = '';
    indices.forEach(function (month) {
      rows += '<tr>'
        + '<td class="mono-num">' + month + '</td>'
        + '<td class="mono-num" style="text-align:right">' + formatRM(data.invested[month]) + '</td>'
        + '<td class="mono-num" style="text-align:right">' + formatRM(data.conservative[month]) + '</td>'
        + '<td class="mono-num" style="text-align:right">' + formatRM(data.average[month]) + '</td>'
        + '<td class="mono-num" style="text-align:right">' + formatRM(data.best[month]) + '</td>'
        + '</tr>';
    });

    tableWrap.innerHTML = '<div style="overflow-x:auto">'
      + '<table class="data-table">'
      + '<caption class="sr-only">Projected values by month for ' + escapeHtml(data.name) + '</caption>'
      + '<thead><tr>'
      + '<th scope="col">Month</th>'
      + '<th scope="col" style="text-align:right">Invested</th>'
      + '<th scope="col" style="text-align:right">Conservative</th>'
      + '<th scope="col" style="text-align:right">Average</th>'
      + '<th scope="col" style="text-align:right">Best case</th>'
      + '</tr></thead>'
      + '<tbody>' + rows + '</tbody>'
      + '</table></div>';
  }

  function render(data, custom) {
    const last = data.months;
    renderSummary(data, custom);
    chartWrap.innerHTML = renderChart(data);
    renderTable(data);
    const planText = custom
      ? 'your custom month-by-month plan'
      : formatRM(Number(monthlyInput.value)) + ' per month';
    chartDesc.textContent = 'Projected value for ' + data.name + ' over ' + data.months
      + ' months with ' + planText + '. Conservative '
      + formatRM(data.conservative[last]) + ', average ' + formatRM(data.average[last])
      + ', best case ' + formatRM(data.best[last]) + '.';
    status.textContent = 'Projection updated for ' + data.name + '.';
    results.setAttribute('aria-busy', 'false');
  }

  function showError(error) {
    results.setAttribute('aria-busy', 'false');
    errorBox.textContent = error && error.message ? error.message : 'The projection could not be calculated.';
    errorBox.hidden = false;
    summary.innerHTML = '';
    chartWrap.innerHTML = '<p class="text-small error-text">' + escapeHtml(errorBox.textContent) + '</p>';
    chartDesc.textContent = 'The projection could not be calculated.';
    tableWrap.innerHTML = '';
    status.textContent = 'Projection failed.';
  }

  function validInputs() {
    const months = Number(monthsInput.value);
    if (!select.value) {
      return 'Choose an investment first.';
    }
    if (!Number.isFinite(months) || months < 1 || months > 600) {
      return 'Months must be between 1 and 600.';
    }
    if (currentMode() === 'equal') {
      const monthly = Number(monthlyInput.value);
      if (!Number.isFinite(monthly) || monthly < 0) {
        return 'Monthly contribution must be zero or greater.';
      }
    } else {
      const values = monthValues();
      for (let i = 0; i < values.length; i++) {
        if (!Number.isFinite(values[i]) || values[i] < 0) {
          return 'Each month must be zero or greater.';
        }
      }
    }
    return null;
  }

  function buildQuery() {
    const id = select.value;
    const months = Number(monthsInput.value);
    if (currentMode() === 'custom') {
      return '?id=' + encodeURIComponent(id)
        + '&months=' + encodeURIComponent(months)
        + '&contributions=' + encodeURIComponent(monthValues().join(','));
    }
    return '?id=' + encodeURIComponent(id)
      + '&monthly=' + encodeURIComponent(Number(monthlyInput.value))
      + '&months=' + encodeURIComponent(months);
  }

  async function project(options) {
    const settings = options || {};
    const problem = validInputs();
    if (problem) {
      if (settings.initial) {
        showError(new Error(problem));
      }
      return;
    }
    if (settings.loading) {
      loadingState();
    } else {
      results.setAttribute('aria-busy', 'true');
      errorBox.hidden = true;
      status.textContent = 'Updating projection.';
    }
    try {
      const data = await api('/api/roi' + buildQuery());
      render(data, currentMode() === 'custom');
    } catch (error) {
      showError(error);
    }
  }

  const debouncedProject = debounce(function () {
    project({});
  }, 200);

  form.addEventListener('submit', function (event) {
    event.preventDefault();
    if (!form.reportValidity()) {
      return;
    }
    project({ loading: true });
  });

  form.addEventListener('input', function () {
    errorBox.hidden = true;
    debouncedProject();
  });

  form.addEventListener('change', function () {
    debouncedProject();
  });

  form.querySelectorAll('input[name="mode"]').forEach(function (radio) {
    radio.addEventListener('change', function () {
      const custom = currentMode() === 'custom';
      equalPanel.hidden = custom;
      customPanel.hidden = !custom;
      debouncedProject();
    });
  });

  quickButtons.forEach(function (button) {
    button.addEventListener('click', function () {
      monthsInput.value = button.dataset.months;
      project({});
    });
  });

  (async function start() {
    loadingState();
    const ready = await loadInvestments();
    if (ready) {
      project({ loading: true });
    } else {
      results.setAttribute('aria-busy', 'false');
    }
  })();
})();
