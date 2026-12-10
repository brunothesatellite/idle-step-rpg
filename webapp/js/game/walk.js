import { TUNING } from '../data/balance.js';
import { refreshHero } from './stats.js';

/**
 * Marche : distance, bornes (rencontres / portail / gardien) et transition de
 * palier. Ce module ne déclenche pas les combats : le moteur orchestre via
 * `atBoundary()` et `advanceDistance()`.
 */

const EPS = 1e-9;

/** Prochaine borne : rencontre, portail (une fois) ou fin de palier. */
export function nextBoundaryM(state) {
  let limit = Math.min(state.nextEncounterM, TUNING.PALIER_LENGTH_M);
  // Le portail prime sur une rencontre qui tomberait au même endroit.
  if (!state.portalPassed && TUNING.PORTAL_AT_M <= limit) limit = TUNING.PORTAL_AT_M;
  return limit;
}

/**
 * Avance la distance sans dépasser la prochaine borne. Met à jour les compteurs
 * globaux. Retourne la distance réellement parcourue.
 *
 * `countSteps` distingue les pas du joueur (clics) de la marche passive des
 * âmes errantes : ces dernières produisent des mètres, pas des pas.
 */
export function advanceDistance(state, amount, countSteps = true) {
  if (state.mode !== 'walk' || !(amount > 0)) return 0;

  const limit = nextBoundaryM(state);
  const room = limit - state.distance;
  if (room <= EPS) return 0;

  const step = Math.min(room, amount);
  state.distance += step;
  state.totalDistanceM += step;
  if (countSteps) state.totalSteps += step * TUNING.STEPS_PER_METER;
  return step;
}

/**
 * Type de borne atteinte, ou `null` si la marche peut continuer.
 * @returns {'portal'|'boss'|'normal'|null}
 */
export function atBoundary(state) {
  if (!state.portalPassed && state.distance >= TUNING.PORTAL_AT_M - EPS) return 'portal';
  if (state.distance >= TUNING.PALIER_LENGTH_M - EPS) return 'boss';
  if (state.distance >= state.nextEncounterM - EPS) return 'normal';
  return null;
}

export function openGate(state, emit) {
  state.mode = 'gate';
  emit?.('portal', {});
  emit?.('log', {
    text: `Le portail se dresse à ${TUNING.PORTAL_AT_M} m. Choisissez.`,
    tone: 'gold',
  });
}

/** Farmer depuis le portail : retour au début du palier, portail non franchi. */
export function resetForFarm(state, emit) {
  state.portalPassed = false;
  state.distance = 0;
  state.nextEncounterM = TUNING.ENCOUNTER_EVERY_M;
  state.mode = 'walk';
  state.enemy = null;
  state.pendingKind = null;
  emit?.('log', { text: 'Vous rebroussez chemin pour farmer le palier.', tone: 'neutral' });
}

/**
 * Palier terminé (gardien vaincu) : bonus, palier suivant ou fin de P1.
 * @returns {boolean} true si la partie est terminée
 */
export function finishPalier(state, emit) {
  const bonus = 100 + 50 * state.palier;
  state.gold += bonus;
  state.goldEarned += bonus;

  state.palierLog.push({
    palier: state.palier,
    ms: state.palierTime,
    clicks: 0,
  });

  emit?.('log', { text: `Palier ${state.palier} franchi — +${bonus} or.`, tone: 'gold' });

  if (state.palier >= TUNING.PALIERS) {
    state.mode = 'end';
    state.enemy = null;
    state.pendingKind = null;
    emit?.('end', {});
    emit?.('log', { text: 'Les dix paliers sont franchis. La marche s’achève.', tone: 'gold' });
    return true;
  }

  state.palier += 1;
  state.distance = 0;
  state.nextEncounterM = TUNING.ENCOUNTER_EVERY_M;
  state.portalPassed = false;
  state.palierTime = 0;
  state.enemy = null;
  state.pendingKind = null;
  state.mode = 'walk';

  refreshHero(state);
  state.hero.hp = state.hero.maxHp;

  emit?.('floor', { palier: state.palier });
  emit?.('log', { text: `Palier ${state.palier} — la marche reprend.`, tone: 'good' });
  return false;
}
