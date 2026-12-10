/**
 * Bus pub/sub minimal, optionnel.
 * Le moteur n'en dépend pas : il reçoit toujours `emit` en argument.
 */
export function createBus() {
  const listeners = new Map();

  function on(type, handler) {
    if (typeof handler !== 'function') return () => {};
    let set = listeners.get(type);
    if (!set) {
      set = new Set();
      listeners.set(type, set);
    }
    set.add(handler);
    return () => off(type, handler);
  }

  function off(type, handler) {
    const set = listeners.get(type);
    if (!set) return;
    set.delete(handler);
    if (set.size === 0) listeners.delete(type);
  }

  function emit(type, payload) {
    const set = listeners.get(type);
    if (!set) return;
    // Copie : un handler peut se désabonner pendant l'émission.
    for (const handler of [...set]) {
      try {
        handler(payload, type);
      } catch (error) {
        console.error(`[events] erreur dans un écouteur « ${type} »`, error);
      }
    }
  }

  function clear() {
    listeners.clear();
  }

  return { on, off, emit, clear };
}
