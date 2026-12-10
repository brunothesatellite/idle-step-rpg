/* =========================================================================
   ui/input.js — clic scène, glissement > 8 px non compté, clavier Espace/Entrée
   Les éléments interactifs listés par le contrat sont exclus du clic.
   ========================================================================= */

/** Classes et sélecteurs d'exclusion du clic de marche (contrat § 5). */
export const EXCLUDED_SELECTOR = [
  'button',
  'a',
  'input',
  'select',
  'textarea',
  'label',
  '[role="button"]',
  '[data-ui]',
  '[data-no-step]',
  '.panel',
  '.gate-panel',
  '.modal',
  '.tooltip',
  '.camp',
].join(',');

const FORM_SELECTOR = [
  'input',
  'textarea',
  'select',
  'button',
  'a',
  'label',
  '[role="button"]',
  '[contenteditable="true"]',
].join(',');

function isExcluded(target) {
  return target instanceof Element && Boolean(target.closest(EXCLUDED_SELECTOR));
}

function isInteractiveFocus(active) {
  if (!active) return false;
  if (active.isContentEditable) return true;
  return Boolean(active.closest && active.closest(FORM_SELECTOR));
}

export function createInput({ scene, onStep, isEnabled = () => true, onGesture = () => {} }) {
  if (!scene) {
    return { destroy() {} };
  }

  let pointerStart = null;

  function handlePointerDown(event) {
    if (event.button !== 0) return;
    if (isExcluded(event.target)) return;
    onGesture();
    pointerStart = {
      x: event.clientX,
      y: event.clientY,
      id: event.pointerId,
    };
  }

  function handlePointerUp(event) {
    if (!pointerStart || event.pointerId !== pointerStart.id) return;

    const start = pointerStart;
    pointerStart = null;

    // Glissement de plus de 8 px : ce n'est pas un clic.
    const dx = event.clientX - start.x;
    const dy = event.clientY - start.y;
    if (Math.hypot(dx, dy) > 8) return;

    if (!scene.contains(event.target)) return;
    if (isExcluded(event.target)) return;
    if (!isEnabled()) return;

    onStep(event.clientX, event.clientY);
  }

  function handlePointerCancel() {
    pointerStart = null;
  }

  function handleKeyDown(event) {
    if (event.key !== ' ' && event.key !== 'Enter' && event.key !== 'Spacebar') return;
    if (event.repeat) return;
    if (isInteractiveFocus(document.activeElement)) return;
    if (!isEnabled()) return;

    event.preventDefault();
    onGesture();

    const rect = scene.getBoundingClientRect();
    onStep(
      rect.left + rect.width * 0.5,
      rect.top + rect.height * 0.42,
    );
  }

  function handleContextMenu(event) {
    event.preventDefault();
  }

  scene.addEventListener('pointerdown', handlePointerDown);
  window.addEventListener('pointerup', handlePointerUp);
  window.addEventListener('pointercancel', handlePointerCancel);
  scene.addEventListener('contextmenu', handleContextMenu);
  window.addEventListener('keydown', handleKeyDown);

  return {
    destroy() {
      scene.removeEventListener('pointerdown', handlePointerDown);
      window.removeEventListener('pointerup', handlePointerUp);
      window.removeEventListener('pointercancel', handlePointerCancel);
      scene.removeEventListener('contextmenu', handleContextMenu);
      window.removeEventListener('keydown', handleKeyDown);
    },
  };
}
