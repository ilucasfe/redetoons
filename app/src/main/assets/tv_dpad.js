(function() {
  if (window.__rtDpadInitialized) return;
  window.__rtDpadInitialized = true;

  const style = document.createElement('style');
  style.id = 'rt-tv-focus-style';
  style.textContent = `
    .rt-tv-focused {
      outline: 4px solid #E50914 !important;
      outline-offset: 3px !important;
      box-shadow: 0 0 0 6px rgba(229, 9, 20, 0.35) !important;
      transform: scale(1.04) !important;
      transition: transform 0.12s ease, outline-color 0.12s ease !important;
      z-index: 999999 !important;
      position: relative;
    }
    #rt-tv-hud {
      position: fixed;
      left: 14px;
      bottom: 14px;
      background: rgba(15, 15, 15, 0.88);
      color: #ffffff;
      border: 1px solid rgba(229, 9, 20, 0.8);
      border-radius: 6px;
      padding: 6px 10px;
      font-family: sans-serif;
      font-size: 12px;
      z-index: 2147483647;
      pointer-events: none;
      max-width: 70vw;
      white-space: nowrap;
      overflow: hidden;
      text-overflow: ellipsis;
    }
  `;
  document.head.appendChild(style);

  const hud = document.createElement('div');
  hud.id = 'rt-tv-hud';
  hud.textContent = 'RT TV: use as setas para navegar e OK para abrir';
  document.body.appendChild(hud);

  let currentEl = null;

  function updateHud(el) {
    if (!el) {
      hud.textContent = 'RT TV: nenhum item focado (use ↑/↓ para rolar)';
      return;
    }
    const link = el.tagName === 'A' ? el : el.querySelector('a[href]');
    const label = (el.getAttribute('aria-label') || el.getAttribute('title') || el.innerText || (link ? link.href : '') || el.tagName)
      .replace(/\s+/g, ' ')
      .trim()
      .slice(0, 65);
    hud.textContent = 'RT [' + el.tagName.toLowerCase() + ']: ' + (label || 'item');
  }

  function isCandidateInteractive(el) {
    if (!el || el === document.body || el === document.documentElement || el.id === 'rt-tv-hud') return false;
    const tag = el.tagName;
    if (tag === 'A' || tag === 'BUTTON' || tag === 'INPUT' || tag === 'SELECT' || tag === 'TEXTAREA' || tag === 'VIDEO' || tag === 'IFRAME') {
      return true;
    }
    if (el.hasAttribute('onclick') || el.hasAttribute('role') || el.hasAttribute('data-href') || el.hasAttribute('data-url')) {
      return true;
    }
    const tabindex = el.getAttribute('tabindex');
    if (tabindex !== null && tabindex !== '-1') return true;

    const cls = (typeof el.className === 'string' ? el.className : '').toLowerCase();
    if (/(card|movie|film|serie|anime|cartoon|episode|ep|poster|thumb|item|box|slide|grid)/.test(cls)) {
      if (el.querySelector('a[href], [onclick]') || (el.offsetWidth >= 80 && el.offsetHeight >= 90 && el.offsetWidth <= 650)) {
        return true;
      }
    }

    const st = window.getComputedStyle(el);
    if (st.cursor === 'pointer' && el.offsetWidth >= 30 && el.offsetHeight >= 24) {
      return true;
    }
    return false;
  }

  function getFocusableElements() {
    const all = Array.from(document.querySelectorAll('*'));
    const raw = all.filter(el => {
      if (!isCandidateInteractive(el)) return false;
      const rect = el.getBoundingClientRect();
      const st = window.getComputedStyle(el);
      if (rect.width < 16 || rect.height < 16) return false;
      if (rect.width > window.innerWidth * 0.96 && rect.height > window.innerHeight * 0.9) return false;
      if (st.visibility === 'hidden' || st.display === 'none' || parseFloat(st.opacity) === 0) return false;
      return true;
    });

    // Evita selecionar tanto um container pai quanto um filho muito pequeno dentro dele quando ambos têm o mesmo destino
    return raw.filter(el => {
      const parent = el.parentElement;
      if (!parent) return true;
      if (raw.includes(parent)) {
        const pRect = parent.getBoundingClientRect();
        const cRect = el.getBoundingClientRect();
        const sameSize = Math.abs(pRect.width - cRect.width) < 12 && Math.abs(pRect.height - cRect.height) < 12;
        if (sameSize && el.tagName !== 'A' && el.tagName !== 'BUTTON') return false;
      }
      return true;
    });
  }

  function resolveClickableTarget(el) {
    if (!el) return null;
    if (el.tagName === 'A' || el.tagName === 'BUTTON' || el.tagName === 'INPUT') return el;
    if (el.hasAttribute('onclick')) return el;
    const innerLink = el.querySelector('a[href], button, [onclick]');
    if (innerLink) return innerLink;
    const parentLink = el.closest('a[href], button, [onclick]');
    if (parentLink) return parentLink;
    return el;
  }

  function setFocus(el) {
    if (!el) return;
    if (currentEl) currentEl.classList.remove('rt-tv-focused');
    currentEl = el;
    currentEl.classList.add('rt-tv-focused');
    currentEl.scrollIntoView({ behavior: 'smooth', block: 'center', inline: 'nearest' });
    updateHud(currentEl);
  }

  function moveFocus(dir) {
    const items = getFocusableElements();
    if (!items.length) {
      updateHud(null);
      return false;
    }

    if (!currentEl || !document.body.contains(currentEl) || !items.includes(currentEl)) {
      const inView = items.find(el => {
        const r = el.getBoundingClientRect();
        return r.top >= 20 && r.top < window.innerHeight * 0.75 && r.left >= 0 && r.left < window.innerWidth;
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

      if (dir === 'right' && dx <= 6) continue;
      if (dir === 'left' && dx >= -6) continue;
      if (dir === 'down' && dy <= 6) continue;
      if (dir === 'up' && dy >= -6) continue;

      const primary = (dir === 'left' || dir === 'right') ? Math.abs(dx) : Math.abs(dy);
      const secondary = (dir === 'left' || dir === 'right') ? Math.abs(dy) : Math.abs(dx);
      const score = primary + secondary * 2.4;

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

  function triggerRealClick(target) {
    if (!target) return false;
    const r = target.getBoundingClientRect();
    const clientX = r.left + r.width / 2;
    const clientY = r.top + r.height / 2;

    const opts = {
      bubbles: true,
      cancelable: true,
      view: window,
      clientX: clientX,
      clientY: clientY
    };

    target.dispatchEvent(new PointerEvent('pointerover', opts));
    target.dispatchEvent(new MouseEvent('mouseover', opts));
    target.dispatchEvent(new PointerEvent('pointerdown', opts));
    target.dispatchEvent(new MouseEvent('mousedown', opts));
    target.dispatchEvent(new PointerEvent('pointerup', opts));
    target.dispatchEvent(new MouseEvent('mouseup', opts));

    if (typeof target.click === 'function') {
      target.click();
    } else {
      target.dispatchEvent(new MouseEvent('click', opts));
    }

    const dataUrl = target.getAttribute('data-href') || target.getAttribute('data-url');
    if (dataUrl && (!target.href || target.href === '#')) {
      window.location.href = dataUrl;
    }
    return true;
  }

  window.__rtMove = function(dir) {
    const moved = moveFocus(dir);
    if (!moved) {
      if (dir === 'down') window.scrollBy({ top: 380, behavior: 'smooth' });
      if (dir === 'up') window.scrollBy({ top: -380, behavior: 'smooth' });
      if (dir === 'right') window.scrollBy({ left: 320, behavior: 'smooth' });
      if (dir === 'left') window.scrollBy({ left: -320, behavior: 'smooth' });
      setTimeout(() => {
        const items = getFocusableElements();
        const inView = items.find(el => {
          const r = el.getBoundingClientRect();
          return r.top >= 40 && r.top < window.innerHeight * 0.75;
        });
        if (inView) setFocus(inView);
      }, 250);
    }
  };

  window.__rtClick = function() {
    if (!currentEl || !document.body.contains(currentEl)) return false;
    const target = resolveClickableTarget(currentEl);
    hud.textContent = 'RT: abrindo ' + (target.innerText || target.getAttribute('href') || target.tagName).trim().slice(0, 45);
    return triggerRealClick(target);
  };

  setTimeout(() => {
    if (!currentEl) moveFocus('down');
  }, 700);
})();
