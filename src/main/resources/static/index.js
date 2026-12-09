(function () {
  function animateSteps() {
    const strip = document.getElementById('step-strip');
    if (!strip) {
      return;
    }
    if (window.prefersReducedMotion.matches || !('IntersectionObserver' in window)) {
      strip.classList.add('is-visible');
      return;
    }
    const observer = new IntersectionObserver(function (entries) {
      entries.forEach(function (entry) {
        if (entry.isIntersecting) {
          strip.classList.add('is-visible');
          observer.unobserve(entry.target);
        }
      });
    }, { threshold: 0.35 });
    observer.observe(strip);
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', animateSteps);
  } else {
    animateSteps();
  }
})();
