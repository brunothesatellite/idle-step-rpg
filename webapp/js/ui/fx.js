/* =========================================================================
   ui/fx.js — nombres flottants, micro-secousse, bannière de frénésie
   prefers-reduced-motion : pas de secousse, nombres affichés sans déplacement.
   ========================================================================= */

function clamp(value, min, max) {
  return Math.min(max, Math.max(min, value));
}

export function createFx({ scene, layer, banner, reducedMotion }) {
  let shakeTimer = 0;
  let bannerTimer = 0;

  function motionReduced() {
    return Boolean(reducedMotion && reducedMotion.matches);
  }

  /** Nombre flottant au point cliqué (coordonnées client), ou au centre. */
  function floatText(text, clientX = null, clientY = null, kind = '') {
    if (!scene || !layer) return;

    const rect = scene.getBoundingClientRect();
    const x = clientX == null ? rect.width * 0.5 : clientX - rect.left;
    const y = clientY == null ? rect.height * 0.45 : clientY - rect.top;

    const span = document.createElement('span');
    span.className = `float-num${kind ? ` ${kind}` : ''}`;
    span.textContent = String(text ?? '');
    span.style.left = `${clamp(x, 40, Math.max(40, rect.width - 40)).toFixed(1)}px`;
    span.style.top = `${clamp(y, 40, Math.max(40, rect.height - 70)).toFixed(1)}px`;

    const reduced = motionReduced();
    if (reduced) span.classList.add('float-num--static');

    layer.appendChild(span);

    let removed = false;
    const remove = () => {
      if (removed) return;
      removed = true;
      span.remove();
    };

    span.addEventListener('animationend', remove, { once: true });
    // Filet de sécurité si l'animation est désactivée par le navigateur.
    window.setTimeout(remove, reduced ? 760 : 1250);
  }

  /** Micro-secousse de la scène (le décor uniquement). */
  function shake(strong = false) {
    if (!scene || motionReduced()) return;

    scene.classList.remove('is-shake', 'is-shake-strong');
    // Forcer un reflow pour rejouer l'animation sur des clics rapprochés.
    void scene.offsetWidth;
    scene.classList.add(strong ? 'is-shake-strong' : 'is-shake');

    window.clearTimeout(shakeTimer);
    shakeTimer = window.setTimeout(() => {
      scene.classList.remove('is-shake', 'is-shake-strong');
    }, strong ? 200 : 150);
  }

  /** Bannière discrète : frénésie, palier, portail. */
  function showBanner(text, durationMs = 1900) {
    if (!banner) return;
    banner.textContent = String(text ?? '');
    banner.hidden = false;

    window.clearTimeout(bannerTimer);
    bannerTimer = window.setTimeout(() => {
      banner.hidden = true;
    }, Math.max(300, Number(durationMs) || 1900));
  }

  function clear() {
    if (layer) layer.replaceChildren();
    if (banner) banner.hidden = true;
    window.clearTimeout(bannerTimer);
    if (scene) scene.classList.remove('is-shake', 'is-shake-strong');
  }

  return { floatText, shake, banner: showBanner, clear };
}
