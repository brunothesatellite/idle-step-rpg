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

/**
 * Repos au camp : 2 rations, soin de 35 % des PV max (soin complet si PV = 0).
 * Refusé si les PV sont pleins ou si les rations manquent.
 * @returns {boolean} true si le repos a eu lieu
 */
export function restAtCamp(state, emit) {
  if (!state || !state.hero) return false;

  if (state.hero.hp >= state.hero.maxHp) {
    emit?.('log', { text: 'Repos inutile — vos PV sont déjà pleins.', tone: 'neutral' });
    return false;
  }

  if ((state.rations || 0) < TUNING.REST_RATIONS_COST) {
    emit?.('log', { text: 'Pas assez de rations pour vous reposer.', tone: 'danger' });
    return false;
  }

  state.rations -= TUNING.REST_RATIONS_COST;

  const maxHp = state.hero.maxHp;
  // PV à 0 (repli) : soin complet pour repartir ; sinon 35 % des PV max.
  const healed = state.hero.hp <= 0
    ? maxHp
    : Math.min(maxHp - state.hero.hp, Math.max(0, Math.round(maxHp * TUNING.REST_HEAL_PCT)));
  state.hero.hp = Math.min(maxHp, state.hero.hp + healed);

  emit?.('rest', { healed, rations: state.rations });
  emit?.('rations', { rations: state.rations });
  emit?.('log', { text: `Repos au camp — +${healed} PV (${state.rations} rations).`, tone: 'good' });
  return true;
}
