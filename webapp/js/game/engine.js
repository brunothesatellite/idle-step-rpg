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
import { buyUpgrade, restAtCamp } from './camp.js';
import {
  SLOTS,
  awardLoot,
  equippedSlotOf,
  getItemByUid,
  isValidSlot,
  removeItemFromInventory,
  saleValue,
  scaleItemToLevel,
} from './loot.js';
import { openChest as performOpenChest } from './chest.js';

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
function moveBy(state, amount, data, rng, emit, countSteps = true) {
  let moved = 0;
  let guard = 0;

  while (state.mode === 'walk' && guard < 8) {
    if (amount > EPS) {
      const step = walk.advanceDistance(state, amount, countSteps);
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

function applyVictory(state, data, rng, emit) {
  // Butin : uniquement à la victoire (jamais par tick), une fois par combat.
  const kind = state.pendingKind === 'boss' ? 'boss' : 'normal';
  awardLoot(state, data, kind, rng, emit);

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
      // Marche passive : mètres uniquement, ni pas ni ressources.
      if (passive > 0) moveBy(state, passive * (dt / 1000), data, rng, emit, false);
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
      if (outcome === 'victory') applyVictory(state, data, rng, emit);
    } else if (state.mode === 'recover') {
      combat.tickRecover(state, dt, data, rng, emit);
    }
  });
}

/**
 * Crédite les pas gagnés par les clics (jamais la marche passive) et convertit
 * les seuils en ressources : 1 ration / 200 pas (max 30), 1 éclat / 500 pas
 * (max 24). Émet `rations` uniquement quand le compteur de rations change.
 * Les compteurs restent bornés sous leur seuil quand le plafond est atteint.
 */
function creditSteps(state, steps, emit) {
  if (!(steps > 0)) return;

  state.stepsTowardRation += steps;
  state.stepsTowardShard += steps;

  let rationGain = 0;
  while (state.stepsTowardRation >= TUNING.STEPS_PER_RATION - EPS
    && state.rations < TUNING.MAX_RATIONS) {
    state.rations += 1;
    state.stepsTowardRation -= TUNING.STEPS_PER_RATION;
    rationGain += 1;
  }
  if (state.rations >= TUNING.MAX_RATIONS) {
    state.stepsTowardRation = Math.min(
      state.stepsTowardRation,
      TUNING.STEPS_PER_RATION - EPS,
    );
  }

  while (state.stepsTowardShard >= TUNING.STEPS_PER_SHARD - EPS
    && state.shards < TUNING.MAX_SHARDS) {
    state.shards += 1;
    state.stepsTowardShard -= TUNING.STEPS_PER_SHARD;
  }
  if (state.shards >= TUNING.MAX_SHARDS) {
    state.stepsTowardShard = Math.min(
      state.stepsTowardShard,
      TUNING.STEPS_PER_SHARD - EPS,
    );
  }

  if (rationGain > 0) emit?.('rations', { rations: state.rations });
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
  const stepsBefore = state.totalSteps;
  withRng(state, (rng) => {
    moveBy(state, wanted, data, rng, emit);
  });
  // Clics multi-mètres (combo, frénésie, bâton jusqu'à 5 m) : tous les pas
  // réellement gagnés sont crédités. La marche passive n'entre pas ici.
  creditSteps(state, state.totalSteps - stepsBefore, emit);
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

/* ------------------------------------------------------------------ */
/* P2 — inventaire, équipement, forge, coffre, repos                   */
/* ------------------------------------------------------------------ */

/**
 * Équipe un objet possédé. L'ancien objet du même emplacement est déséquipé
 * (il reste dans l'inventaire). Recalcule les stats du héros.
 * @returns {boolean}
 */
export function equipItem(state, uid, emit) {
  if (!state || !state.equipment) return false;

  const item = getItemByUid(state, uid);
  if (!item || !isValidSlot(item.slot)) return false;

  const slot = item.slot;
  const previousUid = state.equipment[slot];
  if (previousUid !== uid) state.equipment[slot] = uid;

  refreshHero(state);
  emit?.('equip', { item, slot });
  emit?.('log', {
    text: `${item.name} équipé (${slot}).`,
    tone: 'good',
  });
  return true;
}

/**
 * Déséquipe l'objet d'un emplacement (l'objet reste dans l'inventaire).
 * @param {'weapon'|'body'|'head'|'hands'|'feet'|'talisman'} slot
 * @returns {boolean}
 */
export function unequipItem(state, slot, emit) {
  if (!state || !state.equipment || !SLOTS.includes(slot)) return false;

  const uid = state.equipment[slot];
  if (!Number.isInteger(uid)) {
    emit?.('log', { text: 'Aucun objet équipé à cet emplacement.', tone: 'neutral' });
    return false;
  }

  state.equipment[slot] = null;
  refreshHero(state);
  emit?.('unequip', { slot });
  emit?.('log', { text: `${slot} déséquipé.`, tone: 'neutral' });
  return true;
}

/**
 * Vend un objet au prix de vente (50 % de sa valeur). Refusé si équipé ou
 * verrouillé. L'or est crédité et ne peut jamais devenir négatif.
 * @returns {boolean}
 */
export function sellItem(state, uid, emit) {
  if (!state) return false;

  const item = getItemByUid(state, uid);
  if (!item) return false;

  if (item.locked) {
    emit?.('log', { text: `${item.name} est verrouillé.`, tone: 'neutral' });
    return false;
  }

  const slot = equippedSlotOf(state, uid);
  if (slot) {
    emit?.('log', { text: `${item.name} est équipé — déséquipez-le d’abord.`, tone: 'neutral' });
    return false;
  }

  const gold = saleValue(item);
  if (!removeItemFromInventory(state, uid)) return false;

  state.gold += gold;
  emit?.('sell', { item, gold });
  emit?.('log', { text: `${item.name} vendu pour ${gold} or.`, tone: 'gold' });
  return true;
}

/**
 * Forge : fusion de deux objets du même emplacement.
 * Coût = `60 + 40 × niveau max des deux` ; 90 % de réussite.
 * Succès : A gagne +1 niveau (plafond 20), B est consommé.
 * Échec : B est consommé, A inchangé. Le coût est payé dans les deux cas.
 * @returns {boolean} true si la fusion a été tentée (succès ou échec)
 */
/**
 * Verrouille / déverrouille un objet (un objet verrouillé ne peut pas être vendu).
 * @returns {boolean} true si l'opération a eu lieu
 */
export function toggleItemLock(state, uid, emit) {
  if (!state) return false;
  const item = getItemByUid(state, uid);
  if (!item) return false;

  item.locked = !item.locked;
  emit?.('log', {
    text: item.locked ? `${item.name} verrouillé.` : `${item.name} déverrouillé.`,
    tone: 'neutral',
  });
  return true;
}

export function fuseItems(state, uidA, uidB, emit) {
  if (!state || uidA === uidB) return false;

  const a = getItemByUid(state, uidA);
  const b = getItemByUid(state, uidB);
  if (!a || !b) return false;

  if (a.slot !== b.slot) {
    emit?.('log', { text: 'La forge exige deux objets du même emplacement.', tone: 'neutral' });
    return false;
  }

  if (equippedSlotOf(state, uidA) || equippedSlotOf(state, uidB)) {
    emit?.('log', { text: 'Déséquipez les objets avant de les forger.', tone: 'neutral' });
    return false;
  }

  if (a.level >= TUNING.ITEM_MAX_LEVEL) {
    emit?.('log', { text: `${a.name} est au niveau maximum.`, tone: 'neutral' });
    return false;
  }

  const cost = TUNING.FUSION_BASE_COST
    + TUNING.FUSION_COST_PER_LEVEL * Math.max(a.level, b.level);
  if (state.gold < cost) {
    emit?.('log', { text: `Fusion impossible — ${cost} or requis.`, tone: 'danger' });
    return false;
  }

  state.gold -= cost;

  const success = withRng(state, (rng) => rng.next() < TUNING.FUSION_SUCCESS_CHANCE);
  if (success) scaleItemToLevel(a, a.level + 1);
  removeItemFromInventory(state, uidB);

  emit?.('fuse', { success, itemUid: uidA, cost });
  emit?.('log', {
    text: success
      ? `Fusion réussie — ${a.name} atteint le niveau ${a.level} (−${cost} or).`
      : `Fusion ratée — ${b.name} est consumé (−${cost} or).`,
    tone: success ? 'good' : 'danger',
  });
  return true;
}

/** Ouvre le coffre (or + objet garanti, cooldown 2 h). @returns {boolean} */
export function openChest(state, data, nowMs, emit) {
  return performOpenChest(state, data, nowMs, emit);
}

export {
  buyUpgrade,
  metersPerClick,
  passiveMetersPerSecond,
  restAtCamp,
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
  equipItem,
  unequipItem,
  sellItem,
  fuseItems,
  openChest,
  restAtCamp,
  toggleItemLock,
};
