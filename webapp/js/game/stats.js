import { TUNING } from '../data/balance.js';
import { equipmentTotals } from './loot.js';

/**
 * Calculs dérivés : distance par clic, passif, stats du héros et des ennemis.
 * Toutes les fonctions sont pures (elles lisent `state`/`data`, sans mutation).
 */

function clamp(value, min, max) {
  return Math.min(max, Math.max(min, value));
}

/** Distance de base d'un clic (bâton inclus). */
export function baseMetersPerClick(state) {
  return TUNING.METERS_PER_CLICK + TUNING.STAFF_M_PER_LEVEL * (state.staffLevel || 0);
}

/** Multiplicateur de combo : ×1,00 à ×2,00. */
export function comboMultiplier(state) {
  return 1 + TUNING.FERVEUR_COMBO_PER_POINT * (state.ferveur || 0);
}

/** Distance réellement accordée par un clic (bornée à 5 m). */
export function metersPerClick(state) {
  const frenzy = state.frenzy && state.frenzy.active ? TUNING.FRENZY_DISTANCE_MULT : 1;
  return Math.min(
    TUNING.MAX_METERS_PER_CLICK,
    baseMetersPerClick(state) * comboMultiplier(state) * frenzy,
  );
}

/** Distance passive par seconde (âmes errantes). */
export function passiveMetersPerSecond(state) {
  return TUNING.SOUL_MPS_PER_LEVEL * (state.soulLevel || 0);
}

/** Palier de ferveur (affichage UI ; le moteur ne s'en sert pas). */
export const TIERS = Object.freeze([
  { min: 0, name: 'Tison', key: 'tison' },
  { min: 25, name: 'Braise', key: 'braise' },
  { min: 50, name: 'Fournaise', key: 'fournaise' },
  { min: 75, name: 'Tempête', key: 'tempete' },
  { min: 100, name: 'Âme ardente', key: 'ame' },
]);

export function tierOf(ferveur) {
  let tier = TIERS[0];
  for (const item of TIERS) {
    if (ferveur >= item.min) tier = item;
  }
  return tier;
}

/** VIT du héros pour un palier (attaques de base par seconde). */
export function heroVit(palier) {
  return TUNING.HERO_BASE_VIT + TUNING.HERO_VIT_PER_PALIER * (palier - 1);
}

/**
 * VIT effective du héros : VIT du palier × (1 + Σ vitPct / 100), bornée au
 * plafond de 4,0 (plan P2). L'équipement est la seule source de bonus en P2.
 */
export function effectiveVit(state) {
  const encoded = equipmentTotals(state).vitPct;
  const vit = heroVit(state.palier) * (1 + encoded / 100);
  return Math.min(TUNING.VIT_CAP, vit);
}

/**
 * Chance de critique totale (base + ferveur + équipement), bornée à 75 %.
 */
export function critChance(state) {
  const encoded = equipmentTotals(state).critPct;
  return Math.min(
    TUNING.CRIT_CAP,
    TUNING.CRIT_BASE + TUNING.CRIT_PER_FERVEUR * (state.ferveur || 0) + encoded / 100,
  );
}

/**
 * Intervalle d'attaque du héros :
 * max(180 ms, 1000 / (VIT × (1 + 0,004 × F))), puis ÷1,25 en frénésie.
 */
export function heroAttackInterval(state) {
  const vit = effectiveVit(state);
  const ferveur = state.ferveur || 0;
  const base = 1000 / (vit * (1 + 0.004 * ferveur));
  const frenzy = state.frenzy && state.frenzy.active ? TUNING.FRENZY_SPEED_MULT : 1;
  return Math.max(TUNING.ATTACK_FLOOR_MS, base / frenzy);
}

/**
 * Met à jour les stats dérivées du héros pour le palier courant.
 * Ne soigne pas : la valeur courante est seulement bornée.
 */
export function refreshHero(state) {
  const palier = state.palier;
  const totals = equipmentTotals(state);
  // Sommes d'équipement : ATQ et PV plats, VIT/critique en pourcentage.
  const maxHp = Math.max(
    1,
    TUNING.HERO_BASE_HP + TUNING.HERO_HP_PER_PALIER * (palier - 1) + totals.hp,
  );
  const atq = Math.max(
    1,
    TUNING.HERO_BASE_ATQ + TUNING.HERO_ATQ_PER_PALIER * (palier - 1) + totals.atk,
  );

  if (!state.hero) state.hero = { hp: maxHp, maxHp, atq, intervalMs: 0 };
  state.hero.maxHp = maxHp;
  state.hero.atq = atq;
  state.hero.intervalMs = Math.round(heroAttackInterval(state));
  state.hero.hp = clamp(Number.isFinite(state.hero.hp) ? state.hero.hp : maxHp, 0, maxHp);
  return state.hero;
}

/** Prix du prochain niveau de bâton (Infinity au plafond). */
export function staffCost(level) {
  if (level >= TUNING.STAFF_MAX_LEVEL) return Infinity;
  return Math.round(TUNING.STAFF_BASE_COST * Math.pow(TUNING.STAFF_GROWTH, level));
}

/** Prix du prochain niveau d'âme (Infinity au plafond). */
export function soulCost(level) {
  if (level >= TUNING.SOUL_MAX_LEVEL) return Infinity;
  return Math.round(TUNING.SOUL_BASE_COST * Math.pow(TUNING.SOUL_GROWTH, level));
}

function findCreature(data, id) {
  const list = data?.mobs?.creatures;
  if (!Array.isArray(list)) return null;
  return list.find((creature) => creature.id === id) || null;
}

function findGuardian(data, id) {
  const list = data?.bosses?.guardians;
  if (!Array.isArray(list)) return null;
  return list.find((guardian) => guardian.id === id) || null;
}

/** Pool de monstres utilisé selon la progression dans les 10 paliers P1. */
export function poolKeyForPalier(palier) {
  if (palier <= 3) return 'easy';
  if (palier <= 7) return 'mid';
  return 'hard';
}

/** PV et ATQ de base d'un monstre au palier n (plan, annexe A). */
export function monsterBaseStats(palier) {
  return {
    hp: 55 + 34 * (palier - 1),
    atq: 6 + 2.2 * (palier - 1),
  };
}

/**
 * Construit l'ennemi d'une rencontre à partir des JSON.
 * Consomme un tirage PRNG pour choisir le monstre (pas pour un gardien).
 *
 * @returns {{ id: string, name: string, icon: string, maxHp: number, hp: number,
 *             atq: number, intervalMs: number }}
 */
export function makeEnemy(state, data, kind, rng) {
  const palier = state.palier;

  if (kind === 'boss') {
    const ids = data?.bosses?.pools?.crypts || [];
    const count = Math.min(TUNING.BOSS_COUNT, ids.length);
    const id = count > 0 ? ids[(palier - 1) % count] : null;
    const guardian = id ? findGuardian(data, id) : null;

    // Valeurs de démonstration P1 : base d'un monstre du palier ×5 PV, ×1,6 ATQ.
    const base = monsterBaseStats(palier);
    const maxHp = Math.max(1, Math.round(base.hp * TUNING.BOSS_HP_MULT));
    const atq = Math.max(1, Math.round(base.atq * TUNING.BOSS_ATQ_MULT));

    return {
      id: guardian?.id || `boss_${palier}`,
      name: guardian?.name || 'Gardien du seuil',
      icon: guardian?.icon || 'mon/bone_dragon.png',
      maxHp,
      hp: maxHp,
      atq,
      intervalMs: TUNING.BOSS_INTERVAL_MS,
    };
  }

  const poolKey = poolKeyForPalier(palier);
  const rawIds = data?.mobs?.pools?.crypts?.[poolKey] || [];
  const subset = rawIds.slice(0, TUNING.MOB_SUBSET[poolKey] ?? rawIds.length);
  const index = subset.length > 0 ? Math.floor(rng.next() * subset.length) : -1;
  const id = index >= 0 ? subset[Math.min(index, subset.length - 1)] : null;
  const creature = id ? findCreature(data, id) : null;

  const base = monsterBaseStats(palier);
  const hpMult = creature?.hpMult ?? 1;
  const atkMult = creature?.atkMult ?? 1;
  const intervalMult = creature?.intervalMult ?? 1;

  const maxHp = Math.max(1, Math.round(base.hp * hpMult));
  const atq = Math.max(1, Math.round(base.atq * atkMult));

  return {
    id: creature?.id || `mob_${palier}`,
    name: creature?.name || 'Rôdeur des cryptes',
    icon: creature?.icon || 'mon/bat.png',
    maxHp,
    hp: maxHp,
    atq,
    intervalMs: Math.max(1, Math.round(TUNING.ENEMY_INTERVAL_MS * intervalMult)),
  };
}
