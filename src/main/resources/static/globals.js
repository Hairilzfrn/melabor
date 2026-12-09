(function () {
  window.api = async function api(path, options) {
    const settings = Object.assign({}, options || {});
    settings.headers = Object.assign({ 'Content-Type': 'application/json' }, settings.headers || {});
    const response = await fetch(path, settings);
    const text = await response.text();
    let data = null;
    if (text) {
      try {
        data = JSON.parse(text);
      } catch (error) {
        data = text;
      }
    }
    if (!response.ok) {
      const message = data && data.error ? data.error : 'Request failed (' + response.status + ')';
      const error = new Error(message);
      error.status = response.status;
      throw error;
    }
    return data;
  };

  window.formatRM = function formatRM(value, decimals) {
    const places = typeof decimals === 'number' ? decimals : 0;
    return new Intl.NumberFormat('en-MY', {
      style: 'currency',
      currency: 'MYR',
      minimumFractionDigits: places,
      maximumFractionDigits: places,
    }).format(Number(value) || 0);
  };

  window.formatCompactRM = function formatCompactRM(value) {
    const amount = Number(value) || 0;
    const sign = amount < 0 ? '-' : '';
    const size = Math.abs(amount);
    if (size >= 1000000) {
      return sign + 'RM' + (size / 1000000).toFixed(1) + 'm';
    }
    if (size >= 1000) {
      return sign + 'RM' + (size / 1000).toFixed(0) + 'k';
    }
    return sign + 'RM' + Math.round(size);
  };

  window.escapeHtml = function escapeHtml(value) {
    return String(value == null ? '' : value).replace(/[&<>"']/g, function (character) {
      return {
        '&': '&amp;',
        '<': '&lt;',
        '>': '&gt;',
        '"': '&quot;',
        "'": '&#39;',
      }[character];
    });
  };

  window.icon = function icon(name, extraClass) {
    return '<svg class="icon ' + (extraClass || '') + '" aria-hidden="true" focusable="false">'
      + '<use href="/icons.svg#' + escapeHtml(name) + '"></use></svg>';
  };

  window.titleCase = function titleCase(value) {
    return String(value || '').toLowerCase().replace(/\b[a-z]/g, function (letter) {
      return letter.toUpperCase();
    });
  };

  window.riskClass = function riskClass(value) {
    return 'risk-' + Math.max(1, Math.min(5, Number(value) || 1));
  };

  window.riskTextClass = function riskTextClass(value) {
    return 'risk-ink-' + Math.max(1, Math.min(5, Number(value) || 1));
  };

  window.riskMeter = function riskMeter(min, max) {
    const low = Math.max(1, Math.min(5, Number(min) || 1));
    const high = Math.max(low, Math.min(5, Number(max) || low));
    let segments = '';
    for (let level = 1; level <= 5; level++) {
      const tone = level >= low && level <= high ? riskClass(level) : '';
      segments += '<span class="risk-segment ' + tone + '"></span>';
    }
    return '<span class="risk-meter" aria-hidden="true">' + segments + '</span>';
  };

  window.debounce = function debounce(callback, wait) {
    let timer = null;
    return function debounced() {
      const args = arguments;
      window.clearTimeout(timer);
      timer = window.setTimeout(function () {
        callback.apply(null, args);
      }, wait);
    };
  };

  window.setInlineStatus = function setInlineStatus(element, message, tone) {
    if (!element) {
      return;
    }
    element.textContent = message || '';
    element.hidden = !message;
    element.classList.toggle('error-text', tone === 'error');
  };

  window.prefersReducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)');

  window.initReveal = function initReveal() {
    const sections = document.querySelectorAll('.reveal');
    if (!sections.length) {
      return;
    }
    if (window.prefersReducedMotion.matches) {
      sections.forEach(function (section) {
        section.classList.add('is-visible');
      });
      return;
    }
    if (!('IntersectionObserver' in window)) {
      sections.forEach(function (section) {
        section.classList.add('is-visible');
      });
      return;
    }
    const observer = new IntersectionObserver(function (entries) {
      entries.forEach(function (entry) {
        if (entry.isIntersecting) {
          entry.target.classList.add('is-visible');
          observer.unobserve(entry.target);
        }
      });
    }, { threshold: 0.2, rootMargin: '0px 0px -10% 0px' });
    sections.forEach(function (section) {
      observer.observe(section);
    });
  };

  function initNavUnderline() {
    const nav = document.querySelector('.site-nav');
    const menu = document.getElementById('site-menu');
    const active = menu ? menu.querySelector('.nav-link[aria-current="page"]') : null;
    if (!nav || !menu || !active) {
      return;
    }
    const bar = document.createElement('span');
    bar.className = 'nav-underline';
    bar.setAttribute('aria-hidden', 'true');
    nav.appendChild(bar);

    function position() {
      if (window.matchMedia('(max-width: 1023px)').matches) {
        bar.style.opacity = '0';
        return;
      }
      const navRect = nav.getBoundingClientRect();
      const linkRect = active.getBoundingClientRect();
      bar.style.width = Math.max(0, linkRect.width - 24) + 'px';
      bar.style.transform = 'translateX(' + (linkRect.left - navRect.left + 12) + 'px)';
      bar.style.opacity = '1';
    }

    position();
    window.addEventListener('resize', position);
    window.addEventListener('load', position);
    if (document.fonts && document.fonts.ready) {
      document.fonts.ready.then(position);
    }
    menu.addEventListener('toggle', position);
  }

  function syncNavigationMode() {
    const menu = document.getElementById('site-menu');
    const button = document.getElementById('menu-button');
    if (!menu || !button) {
      return;
    }
    const wide = window.matchMedia('(min-width: 1024px)');
    function sync() {
      if (wide.matches) {
        menu.removeAttribute('popover');
        button.setAttribute('aria-expanded', 'false');
      } else {
        menu.setAttribute('popover', 'auto');
        button.setAttribute('aria-expanded', 'false');
      }
    }
    sync();
    wide.addEventListener('change', sync);
    const observer = new MutationObserver(function () {
      let open = false;
      try {
        open = menu.matches(':popover-open');
      } catch (error) {
        open = false;
      }
      button.setAttribute('aria-expanded', String(open));
    });
    observer.observe(menu, { attributes: true, attributeFilter: ['class', 'popover'] });
    menu.addEventListener('toggle', function (event) {
      button.setAttribute('aria-expanded', String(event.newState === 'open'));
    });
  }

  function start() {
    syncNavigationMode();
    initNavUnderline();
    initReveal();
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', start);
  } else {
    start();
  }
})();
