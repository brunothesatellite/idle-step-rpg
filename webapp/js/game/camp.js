import { TUNING } from '../data/balance.js';
import { soulCost, staffCost } from './stats.js';

/**
 * Camp : achats du bâton (distance par clic) et de l'âme errante (passif).
 * Aucune ressource ne peut devenir négative ; les plafonds sont stricts.
 */

const ITEMS = Object.freeze({
  staff: {
    label: 'Bâton de marche',
    maxKey: 'staffLevel',
    maxLevel: TUNING.STAFF_MAX_LEVEL,
    cost: staffCost,
  },
  soul: {
    label: 'Âme errante',
    maxKey: 'soulLevel',
    maxLevel: TUNING.SOUL_MAX_LEVEL,
    cost: soulCost,
  },
});

export function upgradeCost(state, item) {
  const definition = ITEMS[item];
  if (!definition) return Infinity;
  return definition.cost(state[definition.maxKey] || 0);
}

export function upgradeLevel(state, item) {
  const definition = ITEMS[item];
  if (!definition) return 0;
  return state[definition.maxKey] || 0;
}

export function isUpgradeMaxed(state, item) {
  const definition = ITEMS[item];
  if (!definition) return true;
  return (state[definition.maxKey] || 0) >= definition.maxLevel;
}

/**
 * Achète un niveau d'amélioration.
 * @returns {boolean} true si l'achat a eu lieu
 */
export function buyUpgrade(state, item, emit) {
  const definition = ITEMS[item];
  if (!definition) return false;

  const level = state[definition.maxKey] || 0;
  if (level >= definition.maxLevel) {
    emit?.('maxLevel', { item });
    emit?.('log', { text: `${definition.label} — niveau maximum atteint.`, tone: 'neutral' });
    return false;
  }

  const cost = definition.cost(level);
  if (!Number.isFinite(cost) || state.gold < cost) return false;

  state.gold -= cost;
  state[definition.maxKey] = level + 1;

  emit?.('purchase', { item, level: state[definition.maxKey] });
  emit?.('log', {
    text: `${definition.label} — niveau ${state[definition.maxKey]}.`,
    tone: 'gold',
  });
  return true;
}

export function buyStaff(state, emit) {
  return buyUpgrade(state, 'staff', emit);
}

export function buySoul(state, emit) {
  return buyUpgrade(state, 'soul', emit);
}
