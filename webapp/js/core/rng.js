/**
 * PRNG déterministe mulberry32.
 *
 * L'état du générateur n'est pas sérialisé : il est reconstruit à partir de
 * `seed` et du nombre de tirages déjà effectués (`draws`). Comme mulberry32
 * n'incrémente son état interne que par une addition modulo 2^32, on peut
 * calculer directement l'état au tirage n sans boucler :
 *
 *   a(n) = seed + n × 0x6D2B79F5 (mod 2^32)
 */
const INCREMENT = 0x6D2B79F5;

/**
 * Crée un générateur positionné sur le tirage `draws`.
 * @param {number} seed graine 32 bits
 * @param {number} [draws=0] nombre de tirages déjà consommés
 * @returns {{ next: () => number, draws: number }}
 */
export function createRng(seed = 0, draws = 0) {
  let a = (Math.trunc(seed) + Math.imul(Math.trunc(draws), INCREMENT)) >>> 0;
  let count = Math.trunc(draws) || 0;

  const rng = {
    /** @returns {number} tirage uniforme dans [0, 1) */
    next() {
      a = (a + INCREMENT) >>> 0;
      let t = a;
      t = Math.imul(t ^ (t >>> 15), t | 1);
      t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
      count += 1;
      return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
    },
    get draws() {
      return count;
    },
  };

  return rng;
}

/**
 * Mulberry32 « classique » : fonction seule, sans compteur.
 * Utile pour les tests ou les usages ponctuels hors moteur.
 */
export function mulberry32(seed = 0) {
  let a = seed >>> 0;
  return function next() {
    a = (a + INCREMENT) >>> 0;
    let t = a;
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}
