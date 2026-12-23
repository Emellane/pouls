(function () {
  'use strict';

  var doc = document;
  var header = doc.getElementById('siteHeader');
  var navToggle = doc.getElementById('navToggle');
  var navLinks = doc.getElementById('navLinks');
  var isFrench = (doc.documentElement.lang || 'en').toLowerCase().indexOf('fr') === 0;
  var TEXT = isFrench ? {
    openMenu: 'Ouvrir le menu',
    closeMenu: 'Fermer le menu',
    copied: 'Copié',
    copyFailed: 'Échec de la copie',
    pressCtrlC: 'Appuyez sur Ctrl+C'
  } : {
    openMenu: 'Open menu',
    closeMenu: 'Close menu',
    copied: 'Copied',
    copyFailed: 'Copy failed',
    pressCtrlC: 'Press Ctrl+C'
  };

  /* Language switch: keep the current section when crossing pages */
  var langSwitch = doc.querySelector('[data-lang-switch]');
  function syncLangSwitch() {
    if (!langSwitch) return;
    var base = langSwitch.getAttribute('data-base-href') ||
      (langSwitch.getAttribute('href') || '').split('#')[0];
    langSwitch.setAttribute('href', base + (window.location.hash || ''));
  }
  syncLangSwitch();
  window.addEventListener('hashchange', syncLangSwitch);

  /* Sticky header shadow */
  function onScroll() {
    if (header) header.classList.toggle('is-scrolled', window.scrollY > 8);
  }
  onScroll();
  window.addEventListener('scroll', onScroll, { passive: true });

  /* Mobile navigation */
  if (navToggle && navLinks) {
    var setNav = function (open) {
      navToggle.setAttribute('aria-expanded', open ? 'true' : 'false');
      navToggle.setAttribute('aria-label', open ? TEXT.closeMenu : TEXT.openMenu);
      navLinks.classList.toggle('is-open', open);
    };

    navToggle.addEventListener('click', function () {
      setNav(navToggle.getAttribute('aria-expanded') !== 'true');
    });

    navLinks.addEventListener('click', function (e) {
      if (e.target.closest('a')) setNav(false);
    });

    doc.addEventListener('keydown', function (e) {
      if (e.key === 'Escape' && navToggle.getAttribute('aria-expanded') === 'true') {
        setNav(false);
        navToggle.focus();
      }
    });

    window.addEventListener('resize', function () {
      if (window.getComputedStyle(navToggle).display === 'none') setNav(false);
    });
  }

  /* Copy-to-clipboard buttons */
  function copyText(text) {
    if (navigator.clipboard && window.isSecureContext) {
      return navigator.clipboard.writeText(text);
    }
    return new Promise(function (resolve, reject) {
      var ta = doc.createElement('textarea');
      ta.value = text;
      ta.setAttribute('readonly', '');
      ta.style.position = 'fixed';
      ta.style.top = '-1000px';
      ta.style.opacity = '0';
      doc.body.appendChild(ta);
      ta.select();
      try {
        if (doc.execCommand('copy')) resolve();
        else reject(new Error('copy failed'));
      } catch (err) {
        reject(err);
      }
      doc.body.removeChild(ta);
    });
  }

  doc.addEventListener('click', function (e) {
    var btn = e.target.closest('[data-copy]');
    if (!btn) return;
    var text = btn.getAttribute('data-copy');
    var label = btn.querySelector('span');
    var original = label ? label.textContent : '';

    function reset(delay) {
      if (btn._copyTimer) window.clearTimeout(btn._copyTimer);
      btn._copyTimer = window.setTimeout(function () {
        btn.classList.remove('is-copied');
        if (label) label.textContent = original;
      }, delay);
    }

    copyText(text).then(function () {
      btn.classList.add('is-copied');
      if (label) label.textContent = TEXT.copied;
      reset(1600);
    }).catch(function () {
      /* Fallback: select the copyable text so a manual Ctrl+C works. */
      var selected = false;
      var scope = btn.closest('.code-block, .hash, .dl-hash');
      var code = scope ? scope.querySelector('code') : null;
      if (code && code.textContent.replace(/\s+/g, ' ').indexOf(text) === 0 && window.getSelection) {
        var range = doc.createRange();
        var walker = doc.createTreeWalker(code, NodeFilter.SHOW_TEXT, null, false);
        var remaining = text.replace(/\s+/g, ' ').length;
        var node;
        var started = false;
        while ((node = walker.nextNode())) {
          var value = node.nodeValue.replace(/\s+/g, ' ');
          if (!started) {
            range.setStart(node, 0);
            started = true;
          }
          if (remaining <= value.length) {
            range.setEnd(node, remaining);
            break;
          }
          remaining -= value.length;
        }
        if (started) {
          var sel = window.getSelection();
          sel.removeAllRanges();
          sel.addRange(range);
          selected = true;
        }
      }
      if (label) label.textContent = selected ? TEXT.pressCtrlC : TEXT.copyFailed;
      reset(2600);
    });
  });

  /* Screenshot lightbox */
  var dialog = doc.getElementById('lightbox');
  var lbImg = doc.getElementById('lightboxImg');
  var lbCap = doc.getElementById('lightboxCaption');
  if (dialog && lbImg && lbCap && typeof dialog.showModal === 'function') {
    doc.addEventListener('click', function (e) {
      var trigger = e.target.closest('[data-lightbox]');
      if (!trigger) return;
      e.preventDefault();
      var src = trigger.getAttribute('href');
      var img = trigger.querySelector('img');
      lbImg.src = src;
      lbImg.alt = img ? img.alt : '';
      lbCap.textContent = trigger.getAttribute('data-caption') || '';
      if (!dialog.open) dialog.showModal();
    });
    dialog.addEventListener('click', function (e) {
      if (e.target === dialog) dialog.close();
    });
  }

  /* Scroll reveal (progressive enhancement) */
  var reveals = Array.prototype.slice.call(doc.querySelectorAll('.reveal'));
  var reduce = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
  if (!('IntersectionObserver' in window) || reduce) {
    reveals.forEach(function (el) { el.classList.add('is-visible'); });
  } else {
    var io = new IntersectionObserver(function (entries, observer) {
      entries.forEach(function (entry) {
        if (entry.isIntersecting) {
          entry.target.classList.add('is-visible');
          observer.unobserve(entry.target);
        }
      });
    }, { rootMargin: '0px 0px -8% 0px', threshold: 0.08 });
    reveals.forEach(function (el) { io.observe(el); });
  }
})();
