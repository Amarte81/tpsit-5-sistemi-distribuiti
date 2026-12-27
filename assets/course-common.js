/* ==========================================================================
   COURSE COMMON SCRIPT — Architettura Corsi Didattici Multi-Pagina
   Gestisce in modo uniforme su index.html e su ogni <ID>_LIM.html:
   - Toggle Tema Chiaro (default) / Scuro persistito in localStorage
   - Zoom Tipografico A- / A+ / Reset (--font-scale) persistito in localStorage
   - Menu mobile collassabile + auto-hide header su scroll verso il basso (9:16)
   - Navigazione slide LIM (tastiera, contatori, barra progresso, stampa)
   - Helper widget: copyTextRobust, initInteractivePrompts (blocchi copiabili)
   NOTA: il motore del generatore di esercizi NON è incluso qui. Lo stile visivo
   del widget resta in course-common.css; la logica JS va inserita nella pagina
   del nodo (vedi references/interactive-widgets.md).
   ========================================================================== */

(function () {
  const THEME_KEY = 'course_ui_theme';
  const SCALE_KEY = 'course_ui_font_scale';
  const SCALE_MIN = 0.85;
  const SCALE_MAX = 1.35;
  const SCALE_STEP = 0.08;

  /* ----------------------------------------------------------------------
     1. TEMA CHIARO (DEFAULT) / SCURO
     ---------------------------------------------------------------------- */
  function applyTheme(theme) {
    const isDark = theme === 'dark';
    document.documentElement.setAttribute('data-theme', isDark ? 'dark' : 'light');
    try { localStorage.setItem(THEME_KEY, isDark ? 'dark' : 'light'); } catch (_) {}
    document.querySelectorAll('[data-action="toggle-theme"]').forEach((btn) => {
      btn.textContent = isDark ? '☀️ Chiaro' : '🌙 Scuro';
      btn.setAttribute('aria-pressed', String(isDark));
    });
  }

  function initTheme() {
    let saved = 'light';
    try { saved = localStorage.getItem(THEME_KEY) || 'light'; } catch (_) {}
    applyTheme(saved);
    document.querySelectorAll('[data-action="toggle-theme"]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const cur = document.documentElement.getAttribute('data-theme');
        applyTheme(cur === 'dark' ? 'light' : 'dark');
      });
    });
  }

  /* ----------------------------------------------------------------------
     2. ZOOM TIPOGRAFICO (A- / A+ / Reset) PER LIM E ACCESSIBILITÀ
     ---------------------------------------------------------------------- */
  let currentScale = 1;

  function applyScale(val) {
    currentScale = Math.round(Math.max(SCALE_MIN, Math.min(SCALE_MAX, val)) * 100) / 100;
    document.documentElement.style.setProperty('--font-scale', String(currentScale));
    try { localStorage.setItem(SCALE_KEY, String(currentScale)); } catch (_) {}
    document.querySelectorAll('[data-role="font-scale-label"]').forEach((el) => {
      el.textContent = Math.round(currentScale * 100) + '%';
    });
  }

  function initFontZoom() {
    try {
      const saved = parseFloat(localStorage.getItem(SCALE_KEY));
      if (!Number.isNaN(saved)) currentScale = saved;
    } catch (_) {}
    applyScale(currentScale);

    document.querySelectorAll('[data-action="font-dec"]').forEach((b) => {
      b.addEventListener('click', () => applyScale(currentScale - SCALE_STEP));
    });
    document.querySelectorAll('[data-action="font-inc"]').forEach((b) => {
      b.addEventListener('click', () => applyScale(currentScale + SCALE_STEP));
    });
    document.querySelectorAll('[data-action="font-reset"]').forEach((b) => {
      b.addEventListener('click', () => applyScale(1));
    });
  }

  /* ----------------------------------------------------------------------
     3. HEADER MOBILE COLLASSABILE & AUTO-HIDE SU SCROLL (9:16)
     ---------------------------------------------------------------------- */
  function initMobileNav() {
    const toggleBtn = document.querySelector('[data-action="toggle-mobile-nav"]');
    const restoreBtn = document.querySelector('[data-action="restore-nav"]');

    function setOpen(open) {
      document.body.classList.toggle('mobile-nav-open', open);
      if (open) document.body.classList.remove('nav-scroll-hidden');
      if (toggleBtn) {
        toggleBtn.setAttribute('aria-expanded', String(open));
        toggleBtn.textContent = open ? '✕ Chiudi' : '☰ Menù';
      }
    }

    if (toggleBtn) {
      toggleBtn.addEventListener('click', () => {
        setOpen(!document.body.classList.contains('mobile-nav-open'));
      });
    }

    if (restoreBtn) {
      restoreBtn.addEventListener('click', () => {
        document.body.classList.remove('nav-scroll-hidden');
        setOpen(true);
      });
    }

    let lastY = window.scrollY;
    window.addEventListener('scroll', () => {
      const y = window.scrollY;
      if (y < 48 || y < lastY - 8) {
        document.body.classList.remove('nav-scroll-hidden');
      } else if (y > lastY + 14 && y > 90 && !document.body.classList.contains('mobile-nav-open')) {
        document.body.classList.add('nav-scroll-hidden');
      }
      lastY = y;
    }, { passive: true });
  }

  /* ----------------------------------------------------------------------
     4. MOTORE SLIDE LIM (attivo solo se presenti .slide)
     ---------------------------------------------------------------------- */
  let slides = [];
  let curSlide = 0;

  function showSlide(i) {
    if (!slides.length) return;
    curSlide = Math.max(0, Math.min(slides.length - 1, i));
    slides.forEach((s, idx) => s.classList.toggle('active', idx === curSlide));

    const label = (curSlide + 1) + ' / ' + slides.length;
    document.querySelectorAll('#slideStepCounter, #counter, [data-role="slide-counter"]').forEach((el) => {
      el.textContent = label;
    });

    const isFirst = curSlide === 0;
    const isLast = curSlide === slides.length - 1;
    ['btnSlidePrev', 'btnPrev'].forEach((id) => {
      const el = document.getElementById(id);
      if (el) el.disabled = isFirst;
    });
    ['btnSlideNext', 'btnNext'].forEach((id) => {
      const el = document.getElementById(id);
      if (el) el.disabled = isLast;
    });

    const prog = document.getElementById('progress');
    if (prog) prog.style.width = (((curSlide + 1) / slides.length) * 100) + '%';

    const isCompactMobile = window.matchMedia('(max-width: 920px), (max-aspect-ratio: 1/1)').matches;
    if (isCompactMobile && slides[curSlide]) {
      slides[curSlide].scrollIntoView({ behavior: 'smooth', block: 'start' });
    } else {
      window.scrollTo({ top: 0, behavior: 'instant' });
    }
  }

  function goSlide(delta) {
    showSlide(curSlide + delta);
  }

  function toggleAllSlides() {
    document.body.classList.toggle('print-all');
    const isAll = document.body.classList.contains('print-all');
    document.querySelectorAll('#btnAll, [data-action="toggle-print-all"]').forEach((btn) => {
      btn.textContent = isAll ? '🖥️ Vista Slide LIM' : '🖨️ Vista completa / Stampa';
    });
  }

  function initDeck() {
    slides = Array.from(document.querySelectorAll('.slide'));
    if (!slides.length) return;

    document.querySelectorAll('[data-action="toggle-print-all"]').forEach((btn) => {
      btn.addEventListener('click', toggleAllSlides);
    });

    document.addEventListener('keydown', (e) => {
      const tag = document.activeElement?.tagName;
      if (tag === 'INPUT' || tag === 'TEXTAREA' || tag === 'SELECT') {
        if (e.key === 'Escape') document.activeElement.blur();
        return;
      }
      if (document.body.classList.contains('print-all')) return;
      if (tag === 'BUTTON' && e.key === ' ') return;
      if (e.key === 'ArrowRight' || e.key === 'PageDown' || e.key === ' ') { e.preventDefault(); goSlide(1); }
      if (e.key === 'ArrowLeft' || e.key === 'PageUp') { e.preventDefault(); goSlide(-1); }
      if (e.key === 'Home') showSlide(0);
      if (e.key === 'End') showSlide(slides.length - 1);
    });

    showSlide(0);
  }

  /* ----------------------------------------------------------------------
     5. HELPER WIDGET: COPIA E PROMPT CUSTOMIZER
     ---------------------------------------------------------------------- */
  function copyTextRobust(text, btn) {
    const done = () => {
      if (!btn) return;
      const old = btn.dataset.origLabel || btn.textContent;
      btn.dataset.origLabel = old;
      btn.textContent = '✓ Copiato!';
      setTimeout(() => { btn.textContent = old; }, 1800);
    };
    if (navigator.clipboard?.writeText) {
      navigator.clipboard.writeText(text).then(done).catch(done);
    } else {
      done();
    }
  }

  function initInteractivePrompts() {
    const STRUCTURAL = new Set(['[R]', '[C]', '[O]', '[V]']);
    document.querySelectorAll('pre.prompt-box').forEach((pre, idx) => {
      const template = pre.textContent.trim();
      const origId = pre.id || ('promptEd_' + idx);
      const placeholders = [...new Set((template.match(/\[[^\]]+\]/g) || []).filter((t) => !STRUCTURAL.has(t)))];
      const wrap = document.createElement('div');
      wrap.className = 'prompt-customizer';
      wrap.innerHTML =
        '<div class="prompt-customizer-bar">' +
        '<span class="prompt-hint">✏️ Personalizza i campi o il testo qui</span>' +
        '<button type="button" class="prompt-reset-btn">↺ Ripristina</button>' +
        '</div>';

      const inputs = [];
      if (placeholders.length) {
        const grid = document.createElement('div');
        grid.className = 'prompt-fields';
        placeholders.forEach((tok, fIdx) => {
          const clean = tok.slice(1, -1);
          const [lblTxt, ...rest] = clean.split(':');
          const f = document.createElement('div');
          f.className = 'prompt-field';
          f.innerHTML = `<label for="${origId}_${fIdx}">${lblTxt.trim()}</label>` +
            `<input id="${origId}_${fIdx}" type="text" placeholder="${(rest.join(':') || clean).trim()}">`;
          const inp = f.querySelector('input');
          inp.dataset.token = tok;
          inputs.push(inp);
          grid.appendChild(f);
        });
        wrap.appendChild(grid);
      }

      const ta = document.createElement('textarea');
      ta.className = 'prompt-editor';
      ta.value = template;
      wrap.appendChild(ta);

      const rebuild = () => {
        let out = template;
        inputs.forEach((inp) => {
          if (inp.value.trim()) out = out.split(inp.dataset.token).join(inp.value.trim());
        });
        ta.value = out;
      };
      inputs.forEach((inp) => inp.addEventListener('input', rebuild));
      wrap.querySelector('.prompt-reset-btn').addEventListener('click', () => {
        inputs.forEach((i) => { i.value = ''; });
        ta.value = template;
      });

      const nextEl = pre.nextElementSibling;
      const btn = (nextEl && nextEl.classList.contains('copy-btn'))
        ? nextEl
        : Object.assign(document.createElement('button'), { type: 'button', className: 'copy-btn', textContent: '📋 Copia testo' });
      btn.addEventListener('click', () => copyTextRobust(ta.value, btn));

      const act = document.createElement('div');
      act.className = 'prompt-actions';
      act.appendChild(btn);
      wrap.appendChild(act);
      pre.parentNode.replaceChild(wrap, pre);
    });
  }

  /* Espone le funzioni globali usate dagli HTML dei corsi */
  window.show = showSlide;
  window.go = goSlide;
  window.toggleAll = toggleAllSlides;
  window.copyTextRobust = copyTextRobust;
  window.initInteractivePrompts = initInteractivePrompts;

  document.addEventListener('DOMContentLoaded', () => {
    initTheme();
    initFontZoom();
    initMobileNav();
    initDeck();
    initInteractivePrompts();
  });
})();
