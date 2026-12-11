import { TUNING } from '../data/balance.js';
import { createRng } from '../core/rng.js';
import { addItemToInventory, rollItem } from './loot.js';
import { awardConsumables } from './consumables.js';

/**
 * Coffre (P2) : un butin garanti + de l'or, toutes les 2 h (horloge murale).
 * Le tirage consomme le PRNG seedé du moteur (jamais `Math.random`).
 */

/** Coffre disponible si jamais ouvert, ou si le cooldown de 2 h est écoulé. */
export function chestAvailable(state, nowMs) {
  const last = Number.isFinite(state?.chest?.lastOpenedAt) ? state.chest.lastOpenedAt : 0;
  if (last <= 0) return true; // jamais ouvert (valeur de départ : disponible)
  const now = Number.isFinite(nowMs) ? nowMs : Date.now();
  return now - last >= TUNING.CHEST_COOLDOWN_MS;
}

/** Temps restant avant la prochaine ouverture (ms, 0 si prêt). */
export function chestRemainingMs(state, nowMs) {
  if (chestAvailable(state, nowMs)) return 0;
  const now = Number.isFinite(nowMs) ? nowMs : Date.now();
  return Math.max(0, TUNING.CHEST_COOLDOWN_MS - (now - state.chest.lastOpenedAt));
}

/**
 * Ouvre le coffre : or `50 + 25 × palier`, +1 objet garanti, puis cooldown.
 * @returns {boolean} true si le coffre a été ouvert
 */
export function openChest(state, data, nowMs, emit) {
  if (!state) return false;

  const now = Number.isFinite(nowMs) ? nowMs : Date.now();
  if (!chestAvailable(state, now)) {
    emit?.('log', { text: 'Le coffre n’est pas encore prêt.', tone: 'neutral' });
    return false;
  }

  const rng = createRng(state.seed, state.rngDraws);
  let item = null;
  try {
    item = rollItem(state, data, rng);
    // P3.1 : consommables du coffre (70 %, 1–2), même PRNG.
    awardConsumables(state, data, 'chest', rng, emit);
  } finally {
    state.rngDraws = rng.draws;
  }

  if (!item) {
    emit?.('log', { text: 'Le coffre est vide — contenu indisponible.', tone: 'danger' });
    return false;
  }

  const gold = TUNING.CHEST_GOLD_BASE + TUNING.CHEST_GOLD_PER_PALIER * state.palier;
  state.gold += gold;
  state.goldEarned += gold;
  state.chest.lastOpenedAt = now > 0 ? now : 1;
  state.lootCount += 1;

  const result = addItemToInventory(state, item);

  emit?.('chest', { gold, item });
  if (result.added) {
    emit?.('log', { text: `Coffre ouvert — +${gold} or et ${item.name}.`, tone: 'gold' });
  } else {
    emit?.('inventoryFull', { item, gold: result.gold });
    emit?.('log', {
      text: `Coffre ouvert — +${gold} or ; inventaire plein, ${item.name} vendu pour ${result.gold} or.`,
      tone: 'neutral',
    });
  }
  return true;
}

export default { chestAvailable, chestRemainingMs, openChest };
