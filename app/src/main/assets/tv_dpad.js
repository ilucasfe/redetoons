(function() {
  if (window.__rtDpadInitialized) return;
  window.__rtDpadInitialized = true;

  const style = document.createElement('style');
  style.id = 'rt-tv-focus-style';
  style.textContent = `
    .rt-tv-focused {
      outline: 4px solid #E50914 !important;
      outline-offset: 3px !important;
      transform: scale(1.04) !important;
      transition: transform 0.12s ease, outline-color 0.12s ease !important;
      z-index: 999999 !important;
      position: relative;
    }
  `;
  document.head.appendChild(style);

  let currentEl = null;

  function getFocusableElements() {
    const selectors = 'a[href], button, [role="button"], input, select, textarea, video, [tabindex]:not([tabindex="-1"])';
    return Array.from(document.querySelectorAll(selectors)).filter(el => {
      const rect = el.getBoundingClientRect();
      const st = window.getComputedStyle(el);
      return rect.width > 12 && rect.height > 12 && st.visibility !== 'hidden' && st.display !== 'none';
    });
  }

  function setFocus(el) {
    if (!el) return;
    if (currentEl) currentEl.classList.remove('rt-tv-focused');
    currentEl = el;
    currentEl.classList.add('rt-tv-focused');
    currentEl.scrollIntoView({ behavior: 'smooth', block: 'center', inline: 'nearest' });
  }

  function moveFocus(dir) {
    const items = getFocusableElements();
    if (!items.length) return false;

    if (!currentEl || !document.body.contains(currentEl)) {
      const inView = items.find(el => {
        const r = el.getBoundingClientRect();
        return r.top >= 0 && r.top < window.innerHeight * 0.7;
      });
      setFocus(inView || items[0]);
      return true;
    }

    const curRect = currentEl.getBoundingClientRect();
    const cx = curRect.left + curRect.width / 2;
    const cy = curRect.top + curRect.height / 2;

    let best = null;
    let bestScore = Infinity;

    for (const el of items) {
      if (el === currentEl) continue;
      const r = el.getBoundingClientRect();
      const tx = r.left + r.width / 2;
      const ty = r.top + r.height / 2;
      const dx = tx - cx;
      const dy = ty - cy;

      if (dir === 'right' && dx <= 4) continue;
      if (dir === 'left' && dx >= -4) continue;
      if (dir === 'down' && dy <= 4) continue;
      if (dir === 'up' && dy >= -4) continue;

      const primary = (dir === 'left' || dir === 'right') ? Math.abs(dx) : Math.abs(dy);
      const secondary = (dir === 'left' || dir === 'right') ? Math.abs(dy) : Math.abs(dx);
      const score = primary + secondary * 2.2;

      if (score < bestScore) {
        bestScore = score;
        best = el;
      }
    }

    if (best) {
      setFocus(best);
      return true;
    }
    return false;
  }

  window.__rtMove = function(dir) {
    const moved = moveFocus(dir);
    if (!moved) {
      if (dir === 'down') window.scrollBy({ top: 360, behavior: 'smooth' });
      if (dir === 'up') window.scrollBy({ top: -360, behavior: 'smooth' });
    }
  };

  window.__rtClick = function() {
    if (currentEl && document.body.contains(currentEl)) {
      currentEl.click();
      return true;
    }
    return false;
  };

  setTimeout(() => {
    if (!currentEl) moveFocus('down');
  }, 600);
})();
