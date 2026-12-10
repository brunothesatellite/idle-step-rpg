import { TUNING } from '../data/balance.js';
import { createRng } from '../core/rng.js';
import { createState } from './state.js';
import { deserialize } from './save.js';
import {
  metersPerClick,
  passiveMetersPerSecond,
  refreshHero,
} from './stats.js';
import * as walk from './walk.js';
import * as combat from './combat.js';
import { buyUpgrade } from './camp.js';

/**
 * Moteur de la phase P1 : logique pure, sans DOM.
 * L'état est toujours passé explicitement ; `emit(type, payload)` est fourni
 * par la coquille.
 */

const EPS = 1e-9;

function emitSafe(emit, type, payload) {
  if (typeof emit === 'function') emit(type, payload);
}

/**
 * Crée une partie neuve.
 * @param {{ data?: object, seed?: number, now?: number }} [options]
 */
export function createGame({ data, seed = 0x5eed1e, now = 0 } = {}) {
  const state = createState({ seed, now });
  refreshHero(state);
  state.hero.hp = state.hero.maxHp;
  return state;
}

/**
 * Recharge une sauvegarde (migrations incluses).
 * @returns {object|null} état prêt à jouer, ou null si invalide
 */
export function loadSave({ data, save } = {}) {
  // On ne recalcule pas les stats dérivées ici : l'état sauvegardé doit être
  // restitué à l'identique. Les valeurs sont rafraîchies aux transitions
  // (nouvelle rencontre, palier suivant) comme pendant une partie normale.
  const state = deserialize(save);
  if (!state) return null;
  if (state.hero.hp <= 0 && state.mode !== 'recover') state.hero.hp = state.hero.maxHp;
  return state;
}

/** Exécute `fn` avec un PRNG reconstruit, puis mémorise le nombre de tirages. */
function withRng(state, fn) {
  const rng = createRng(state.seed, state.rngDraws);
  try {
    return fn(rng);
  } finally {
    state.rngDraws = rng.draws;
  }
}

/**
 * Avance la distance et déclenche la première borne rencontrée.
 * Une rencontre ou le portail interrompt la marche.
 */
function moveBy(state, amount, data, rng, emit) {
  let moved = 0;
  let guard = 0;

  while (state.mode === 'walk' && guard < 8) {
    if (amount > EPS) {
      const step = walk.advanceDistance(state, amount);
      moved += step;
      amount -= step;
    }

    const kind = walk.atBoundary(state);
    if (!kind) break;

    if (kind === 'portal') {
      walk.openGate(state, emit);
      break;
    }

    // Rencontre normale ou gardien : la marche s'arrête ici.
    combat.startEncounter(state, data, kind, rng, emit);
    break;
  }

  return moved;
}

/**
 * Ferveur : gain avec bonus/malus de régularité, plafonné à 100.
 * La régularité se mesure sur l'horloge murale fournie par l'UI ; l'état
 * logique (`lastClickAt`) reste dans le domaine `elapsedMs` pour que la
 * décroissance et la sauvegarde soient cohérentes.
 */
function addFerveur(state, base, wallNowMs) {
  const now = state.elapsedMs;
  const wallNow = Number.isFinite(wallNowMs) ? wallNowMs : now;
  let gain = base;

  const logicalDelta = state.lastClickAt !== null ? now - state.lastClickAt : null;
  const wallDelta = Number.isFinite(state.lastClickWallMs) ? wallNow - state.lastClickWallMs : null;

  let delta = null;
  if (wallDelta !== null && logicalDelta !== null) {
    // Les deux horloges doivent concorder (à la quantification du tick près) ;
    // sinon on privilégie l'horloge logique (tests, rechargement, onglet caché).
    // Un delta logique nul sans tick signifie simplement que plusieurs clics
    // sont arrivés entre deux ticks : l'horloge murale est alors la bonne.
    delta = (logicalDelta === 0 && wallDelta > 0)
      || Math.abs(wallDelta - logicalDelta) <= 120
      ? wallDelta
      : logicalDelta;
  } else if (logicalDelta !== null) {
    delta = logicalDelta;
  } else if (wallDelta !== null) {
    delta = wallDelta;
  }

  if (delta !== null) {
    if (delta >= TUNING.REGULARITY_MIN_MS && delta <= TUNING.REGULARITY_MAX_MS) {
      gain *= TUNING.REGULARITY_MULT;
    } else if (delta < TUNING.SPAM_MS || delta > TUNING.ISOLATED_MS) {
      gain *= TUNING.OUT_OF_RHYTHM_MULT;
    }
  }

  state.ferveur = Math.min(TUNING.FERVEUR_MAX, state.ferveur + gain);
  state.lastClickAt = now;
  state.lastClickWallMs = wallNow;
  return gain;
}

function startFrenzy(state, emit) {
  state.frenzy.active = true;
  state.frenzy.remaining = TUNING.FRENZY_DURATION_MS;
  state.frenzyCount += 1;
  state.fullSince = null;

  emitSafe(emit, 'frenzy', {});
  emitSafe(emit, 'log', {
    text: 'Frénésie ! Distance ×2 et attaques accélérées.',
    tone: 'gold',
  });
}

function endFrenzy(state, emit) {
  state.frenzy.active = false;
  state.frenzy.remaining = 0;
  state.ferveur = TUNING.FRENZY_RETURN_FERVEUR;
  state.frenzyCooldown = TUNING.FRENZY_COOLDOWN_MS;
  state.fullSince = null;

  emitSafe(emit, 'frenzyEnd', {});
  emitSafe(emit, 'log', { text: 'La frénésie retombe. Ferveur ramenée à 50.', tone: 'neutral' });
}

/** Ferveur à 100 maintenue 5 s → frénésie ; cooldown de 60 s ensuite. */
function tickFrenzy(state, dt, emit) {
  if (state.frenzy.active) {
    state.frenzy.remaining -= dt;
    if (state.frenzy.remaining <= 0) endFrenzy(state, emit);
    return;
  }

  if (state.frenzyCooldown > 0) {
    state.frenzyCooldown = Math.max(0, state.frenzyCooldown - dt);
    state.fullSince = null;
    return;
  }

  if (state.ferveur >= TUNING.FERVEUR_MAX - 0.001) {
    if (state.fullSince === null) state.fullSince = state.elapsedMs;
    else if (state.elapsedMs - state.fullSince >= TUNING.FRENZY_HOLD_MS) startFrenzy(state, emit);
  } else {
    state.fullSince = null;
  }
}

function applyVictory(state, emit) {
  if (state.mode === 'boss') {
    walk.finishPalier(state, emit);
    return;
  }

  state.mode = 'walk';
  state.enemy = null;
  state.pendingKind = null;
  state.hero.hp = Math.min(state.hero.maxHp, state.hero.hp + state.hero.maxHp * 0.3);
  state.nextEncounterM += TUNING.ENCOUNTER_EVERY_M;
}

/** Tick logique (20 Hz côté appelant, dt plafonné ici aussi). */
export function tick(state, dtMs, data, emit) {
  if (!state || state.mode === 'end') return;

  const dt = Math.min(
    TUNING.MAX_FRAME_MS,
    Math.max(0, Number.isFinite(dtMs) ? dtMs : 0),
  );
  if (dt <= 0) return;

  state.elapsedMs += dt;
  state.palierTime += dt;

  if (state.mode === 'walk' || state.mode === 'gate') {
    state.walkTime += dt;
  } else if (state.mode === 'fight' || state.mode === 'boss' || state.mode === 'recover') {
    state.fightTime += dt;
  }

  withRng(state, (rng) => {
    // Marche passive des âmes errantes (hors combat et hors portail).
    if (state.mode === 'walk') {
      const passive = passiveMetersPerSecond(state);
      if (passive > 0) moveBy(state, passive * (dt / 1000), data, rng, emit);
    }

    // Décroissance de la ferveur après 2 s sans clic (jamais en frénésie).
    if (!state.frenzy.active && state.lastClickAt !== null) {
      const since = state.elapsedMs - state.lastClickAt;
      if (since > TUNING.FERVEUR_DECAY_DELAY_MS) {
        state.ferveur = Math.max(
          0,
          state.ferveur - TUNING.FERVEUR_DECAY_PER_SEC * (dt / 1000),
        );
      }
    }

    tickFrenzy(state, dt, emit);

    if (state.mode === 'fight' || state.mode === 'boss') {
      const outcome = combat.tickCombat(state, dt, rng, emit);
      if (outcome === 'victory') applyVictory(state, emit);
    } else if (state.mode === 'recover') {
      combat.tickRecover(state, dt, data, rng, emit);
    }
  });
}

/**
 * Un clic de marche.
 * - walk : distance + ferveur ;
 * - fight/boss : ferveur seulement ;
 * - gate : ferveur seulement (0,5) ;
 * - recover/end : ignoré.
 */
export function clickStep(state, data, nowMs, emit) {
  if (!state || state.mode === 'end' || state.mode === 'recover') return;

  // `nowMs` ne sert qu'à la fenêtre de régularité (horloge murale). L'état
  // logique et la décroissance restent dans le domaine `elapsedMs`, seul
  // horodatage sauvegardé : un rechargement ne fausse donc pas le combo.
  state.totalClicks += 1;

  if (state.mode === 'fight' || state.mode === 'boss') {
    addFerveur(state, TUNING.FERVEUR_GAIN, nowMs);
    return;
  }

  if (state.mode === 'gate') {
    addFerveur(state, 0.5, nowMs);
    return;
  }

  if (state.mode !== 'walk') return;

  const wanted = metersPerClick(state);
  withRng(state, (rng) => {
    moveBy(state, wanted, data, rng, emit);
  });
  addFerveur(state, TUNING.FERVEUR_GAIN, nowMs);
}

/** Achète une amélioration ('staff' | 'soul'). */
export function buyUpgradeAction(state, item, emit) {
  return buyUpgrade(state, item, emit);
}

/**
 * Franchit le portail : engage immédiatement le gardien, sans marche.
 * @returns {boolean} false si l'état n'est pas « gate »
 */
export function engageBoss(state, data, emit) {
  if (!state || state.mode !== 'gate') return false;

  state.portalPassed = true;
  state.nextEncounterM = TUNING.PALIER_LENGTH_M;

  emitSafe(emit, 'log', {
    text: 'Vous franchissez le portail — le gardien se dresse devant vous.',
    tone: 'danger',
  });

  withRng(state, (rng) => {
    combat.startEncounter(state, data, 'boss', rng, emit);
  });
  return true;
}

/** Alias explicite du contrat : passer le portail = engager le gardien. */
export const passGateAlias = engageBoss;

/** Farmer depuis le portail : retour à 0 m, portail non franchi. */
export function farmFromGate(state, emit) {
  if (!state || state.mode !== 'gate') return false;
  walk.resetForFarm(state, emit);
  return true;
}

export {
  buyUpgrade,
  metersPerClick,
  passiveMetersPerSecond,
};

export default {
  createGame,
  loadSave,
  tick,
  clickStep,
  buyUpgrade: buyUpgradeAction,
  engageBoss,
  passGateAlias,
  farmFromGate,
  metersPerClick,
  passiveMetersPerSecond,
};
