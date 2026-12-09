(function () {
  const form = document.getElementById('compare-form');
  const options = document.getElementById('compare-options');
  const selectionCount = document.getElementById('selection-count');
  const errorBox = document.getElementById('compare-error');
  const clearButton = document.getElementById('compare-clear');
  const result = document.getElementById('compare-result');
  const tableWrap = document.getElementById('compare-table-wrap');
  const cardsWrap = document.getElementById('compare-cards');
  const empty = document.getElementById('compare-empty');
  const status = document.getElementById('compare-status');

  function getChecked() {
    return Array.from(options.querySelectorAll('input[name="ids"]:checked')).map(function (input) {
      return input.value;
    });
  }

  function syncDisabled() {
    const atCap = getChecked().length >= 3;
    options.querySelectorAll('input[name="ids"]').forEach(function (input) {
      input.disabled = atCap && !input.checked;
    });
  }

  function updateCount() {
    const selected = getChecked().length;
    selectionCount.textContent = selected + ' of 3 selected. '
      + (selected < 2 ? 'Choose at least 2.' : selected === 3 ? 'Ready to compare, or deselect one.' : 'Ready to compare.');
    syncDisabled();
  }

  function optionCard(investment) {
    return '<label class="option-card">'
      + '<input type="checkbox" name="ids" value="' + escapeHtml(investment.id) + '" class="checkbox" style="width:20px;height:20px">'
      + '<span>'
      + '<span style="display:block;font-weight:600;color:var(--ink)">' + escapeHtml(investment.name) + '</span>'
      + '<span class="small" style="display:block;margin-top:2px">' + escapeHtml(investment.group) + ' · ' + escapeHtml(investment.shariahStatus) + '</span>'
      + '</span>'
      + '</label>';
  }

  function skeleton() {
    return '<div class="card"><div class="skeleton" style="height:20px;width:40%"></div><div class="skeleton" style="height:192px;width:100%;margin-top:16px"></div></div>';
  }

  function render(data) {
    const groupRow = data.rows.find(function (row) { return row.label === 'Category'; });
    const header = '<th scope="col">Attribute</th>' + data.names.map(function (name, index) {
      const group = groupRow ? groupRow.values[index] : '';
      return '<th scope="col"><span class="compare-product">' + escapeHtml(name) + '<span>' + escapeHtml(group) + '</span></span></th>';
    }).join('');

    const rows = data.rows.map(function (row) {
      return '<tr><th scope="row">' + escapeHtml(row.label) + '</th>'
        + row.values.map(function (value, index) {
          if (index === row.winnerIndex) {
            return '<td class="cell-winner">' + icon('check', 'icon--sm icon--check') + escapeHtml(value) + '</td>';
          }
          return '<td>' + escapeHtml(value) + '</td>';
        }).join('')
        + '</tr>';
    }).join('');

    tableWrap.innerHTML = '<div class="table-scroll" role="region" tabindex="0" aria-labelledby="compare-caption">'
      + '<table class="compare-table">'
      + '<caption id="compare-caption" class="sr-only">Comparison of selected investments</caption>'
      + '<thead><tr>' + header + '</tr></thead>'
      + '<tbody>' + rows + '</tbody>'
      + '</table>'
      + '</div>';

    cardsWrap.innerHTML = data.names.map(function (name, index) {
      const details = data.rows.map(function (row) {
        const winner = index === row.winnerIndex;
        return '<div class="compare-card-row' + (winner ? ' is-winner' : '') + '">'
          + '<dt class="field-label">' + escapeHtml(row.label) + '</dt>'
          + '<dd style="margin:2px 0 0;font-size:0.875rem">' + (winner ? icon('check', 'icon--sm icon--check') : '') + escapeHtml(row.values[index]) + '</dd>'
          + '</div>';
      }).join('');
      return '<article class="card card--tight">'
        + '<h3 class="text-h3">' + escapeHtml(name) + '</h3>'
        + '<dl style="margin:8px 0 0">' + details + '</dl>'
        + '</article>';
    }).join('');

    result.hidden = false;
    empty.hidden = true;
    status.textContent = 'Comparison updated for ' + data.names.length + ' investments.';
  }

  async function runCompare() {
    const ids = getChecked();
    if (ids.length < 2 || ids.length > 3) {
      setInlineStatus(errorBox, 'Choose between 2 and 3 investments.', 'error');
      return;
    }
    setInlineStatus(errorBox, '', 'error');
    tableWrap.innerHTML = skeleton();
    cardsWrap.innerHTML = '';
    result.hidden = false;
    empty.hidden = true;
    status.textContent = 'Comparing selected investments.';

    try {
      const data = await api('/api/compare?ids=' + ids.map(encodeURIComponent).join(','));
      render(data);
    } catch (error) {
      tableWrap.innerHTML = '<p class="error-state text-small error-text">' + escapeHtml(error.message) + '</p>';
      cardsWrap.innerHTML = '';
      status.textContent = 'Comparison failed.';
    }
  }

  async function load() {
    result.hidden = true;
    empty.hidden = false;
    try {
      const investments = await api('/api/investments?filter=all');
      options.innerHTML = (Array.isArray(investments) ? investments : []).map(optionCard).join('');
      const defaults = ['asb', 'maybank-miga-i'];
      defaults.forEach(function (id) {
        const input = options.querySelector('input[value="' + id + '"]');
        if (input) {
          input.checked = true;
        }
      });
      updateCount();
      if (getChecked().length >= 2) {
        runCompare();
      }
    } catch (error) {
      selectionCount.textContent = 'Could not load investments.';
      setInlineStatus(errorBox, error.message, 'error');
    }
  }

  options.addEventListener('change', function (event) {
    if (getChecked().length > 3) {
      event.target.checked = false;
      setInlineStatus(errorBox, 'Choose at most 3 investments.', 'error');
    } else {
      setInlineStatus(errorBox, '', 'error');
    }
    updateCount();
  });

  form.addEventListener('submit', function (event) {
    event.preventDefault();
    runCompare();
  });

  clearButton.addEventListener('click', function () {
    options.querySelectorAll('input[name="ids"]').forEach(function (input) {
      input.checked = false;
    });
    setInlineStatus(errorBox, '', 'error');
    updateCount();
    result.hidden = true;
    empty.hidden = false;
    status.textContent = 'Selection cleared.';
  });

  load();
})();
