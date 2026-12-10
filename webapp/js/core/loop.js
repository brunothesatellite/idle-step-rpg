/**
 * Boucle à pas fixe (20 Hz) + rendu rAF.
 *
 * - `dt` plafonné à `maxFrameMs` : un onglet en arrière-plan ne déclenche pas
 *   des milliers de ticks d'un coup.
 * - Au plus `maxSteps` ticks par frame ; au-delà l'accumulateur est purgé.
 * - Le module ne touche jamais au DOM ; l'appelant fournit `onTick`/`onRender`.
 */

function defaultNow() {
  return typeof performance !== 'undefined' ? performance.now() : Date.now();
}

function defaultRaf(callback) {
  if (typeof requestAnimationFrame === 'function') return requestAnimationFrame(callback);
  return setTimeout(() => callback(defaultNow()), 16);
}

function defaultCaf(handle) {
  if (typeof cancelAnimationFrame === 'function') cancelAnimationFrame(handle);
  else clearTimeout(handle);
}

export function createLoop({
  stepMs = 50,
  maxFrameMs = 250,
  maxSteps = 20,
  onTick,
  onRender,
  now = defaultNow,
  raf = defaultRaf,
  caf = defaultCaf,
} = {}) {
  let accumulator = 0;
  let last = null;
  let running = false;
  let handle = null;

  if (typeof onTick !== 'function') {
    throw new TypeError('createLoop : onTick est requis');
  }

  function frame(timestamp) {
    if (!running) return;

    const current = Number.isFinite(timestamp) ? timestamp : now();
    const dt = Math.min(maxFrameMs, Math.max(0, current - last));
    last = current;
    accumulator += dt;

    let steps = 0;
    while (accumulator >= stepMs && steps < maxSteps) {
      onTick(stepMs);
      accumulator -= stepMs;
      steps += 1;
    }
    if (steps >= maxSteps) accumulator = 0;

    if (typeof onRender === 'function') onRender(accumulator / stepMs, current);
    handle = raf(frame);
  }

  function start() {
    if (running) return;
    running = true;
    last = now();
    accumulator = 0;
    handle = raf(frame);
  }

  function stop() {
    if (!running) return;
    running = false;
    if (handle !== null) caf(handle);
    handle = null;
  }

  /** Réinitialise le temps au retour de visibilité (évite un gros rattrapage). */
  function reset() {
    last = now();
    accumulator = 0;
  }

  return {
    start,
    stop,
    reset,
    isRunning: () => running,
    /** Pour les tests ou une intégration manuelle. */
    get accumulator() {
      return accumulator;
    },
  };
}

export default createLoop;
