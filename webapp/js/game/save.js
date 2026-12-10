import { TUNING } from '../data/balance.js';
import { SCHEMA_VERSION, VALID_MODES } from './state.js';

/**
 * Sauvegarde / chargement.
 *
 * - Deux slots localStorage : `lma.web.save.v1` et `lma.web.save.v1.bak`.
 * - Aucun `eval` : l'import est un JSON parsé puis validé/normalisé.
 * - En environnement sans localStorage (Node, mode privé), les fonctions
 *   renvoient `false` / `null` sans lever d'exception.
 */

export const SAVE_VERSION = SCHEMA_VERSION;
export const SAVE_KEY = 'lma.web.save.v1';
export const BACKUP_KEY = `${SAVE_KEY}.bak`;

const MAX_LEVEL = Math.max(TUNING.STAFF_MAX_LEVEL, TUNING.SOUL_MAX_LEVEL);

function isObject(value) {
  return value !== null && typeof value === 'object' && !Array.isArray(value);
}

function finiteOr(value, fallback) {
  return Number.isFinite(value) ? value : fallback;
}

function clampNumber(value, min, max, fallback) {
  const n = finiteOr(value, fallback);
  return Math.min(max, Math.max(min, n));
}

function clampInt(value, min, max, fallback) {
  return Math.trunc(clampNumber(value, min, max, fallback));
}

function normalizeEnemy(enemy) {
  if (!isObject(enemy)) return null;
  const maxHp = Math.max(1, finiteOr(enemy.maxHp, 1));
  return {
    id: typeof enemy.id === 'string' ? enemy.id : 'enemy',
    name: typeof enemy.name === 'string' ? enemy.name : 'Ennemi',
    icon: typeof enemy.icon === 'string' ? enemy.icon : 'mon/bat.png',
    maxHp,
    hp: clampNumber(enemy.hp, 0, maxHp, maxHp),
    atq: Math.max(1, finiteOr(enemy.atq, 1)),
    intervalMs: Math.max(1, finiteOr(enemy.intervalMs, TUNING.ENEMY_INTERVAL_MS)),
  };
}

/**
 * Valide et complète un état brut. Retourne `null` si le minimum vital manque
 * ou si la version est inconnue.
 */
function normalizeState(raw) {
  if (!isObject(raw)) return null;

  // Minimum vital : un état sans ces champs n'est pas une sauvegarde valide.
  if (!Number.isFinite(raw.seed) || !Number.isFinite(raw.palier) || !Number.isFinite(raw.gold)) {
    return null;
  }
  if (!Number.isInteger(raw.palier) || raw.palier < 1 || raw.palier > TUNING.PALIERS) {
    return null;
  }
  if (raw.mode !== undefined && !VALID_MODES.has(raw.mode)) return null;
  if (raw.hero !== undefined && !isObject(raw.hero)) return null;

  const palier = raw.palier;
  const distance = clampNumber(raw.distance, 0, TUNING.PALIER_LENGTH_M, 0);
  const maxHp = TUNING.HERO_BASE_HP + TUNING.HERO_HP_PER_PALIER * (palier - 1);
  const heroRaw = isObject(raw.hero) ? raw.hero : {};
  const heroMax = Math.max(1, finiteOr(heroRaw.maxHp, maxHp));
  const frenzyRaw = isObject(raw.frenzy) ? raw.frenzy : {};

  let mode = raw.mode || 'walk';
  const enemy = normalizeEnemy(raw.enemy);
  // Répare un combat orphelin plutôt que de laisser un état incohérent.
  if ((mode === 'fight' || mode === 'boss') && !enemy) mode = 'walk';

  return {
    version: SCHEMA_VERSION,
    seed: Math.trunc(raw.seed) >>> 0,
    rngDraws: clampInt(raw.rngDraws, 0, Number.MAX_SAFE_INTEGER, 0),

    palier,
    distance,
    nextEncounterM: clampNumber(
      raw.nextEncounterM,
      TUNING.ENCOUNTER_EVERY_M,
      TUNING.PALIER_LENGTH_M,
      TUNING.ENCOUNTER_EVERY_M,
    ),
    portalPassed: Boolean(raw.portalPassed),
    totalDistanceM: Math.max(0, finiteOr(raw.totalDistanceM, 0)),
    totalSteps: Math.max(0, finiteOr(raw.totalSteps, 0)),

    gold: Math.max(0, finiteOr(raw.gold, 0)),
    goldEarned: Math.max(0, finiteOr(raw.goldEarned, 0)),

    ferveur: clampNumber(raw.ferveur, 0, TUNING.FERVEUR_MAX, 0),
    lastClickAt: Number.isFinite(raw.lastClickAt) ? raw.lastClickAt : null,
    lastClickWallMs: Number.isFinite(raw.lastClickWallMs) ? raw.lastClickWallMs : null,
    fullSince: Number.isFinite(raw.fullSince) ? raw.fullSince : null,
    frenzy: {
      active: Boolean(frenzyRaw.active),
      remaining: Math.max(0, finiteOr(frenzyRaw.remaining, 0)),
    },
    frenzyCooldown: Math.max(0, finiteOr(raw.frenzyCooldown, 0)),
    frenzyCount: clampInt(raw.frenzyCount, 0, Number.MAX_SAFE_INTEGER, 0),
    deaths: clampInt(raw.deaths, 0, Number.MAX_SAFE_INTEGER, 0),

    staffLevel: clampInt(raw.staffLevel, 0, MAX_LEVEL, 0),
    soulLevel: clampInt(raw.soulLevel, 0, MAX_LEVEL, 0),

    mode,
    enemy: mode === 'fight' || mode === 'boss' || mode === 'recover' ? enemy : null,
    hero: {
      hp: clampNumber(heroRaw.hp, 0, heroMax, heroMax),
      maxHp: heroMax,
      atq: Math.max(1, finiteOr(heroRaw.atq, TUNING.HERO_BASE_ATQ)),
      intervalMs: Math.max(1, finiteOr(heroRaw.intervalMs, Math.round(1000 / TUNING.HERO_BASE_VIT))),
    },
    pendingKind: raw.pendingKind === 'boss' ? 'boss' : raw.pendingKind === 'normal' ? 'normal' : null,
    recoverTimer: Math.max(0, finiteOr(raw.recoverTimer, 0)),

    heroAtkTimer: finiteOr(raw.heroAtkTimer, 0),
    enemyAtkTimer: finiteOr(raw.enemyAtkTimer, 0),

    elapsedMs: Math.max(0, finiteOr(raw.elapsedMs, 0)),
    lastSavedAt: Math.max(0, finiteOr(raw.lastSavedAt, 0)),

    totalClicks: clampInt(raw.totalClicks, 0, Number.MAX_SAFE_INTEGER, 0),
    palierTime: Math.max(0, finiteOr(raw.palierTime, 0)),
    walkTime: Math.max(0, finiteOr(raw.walkTime, 0)),
    fightTime: Math.max(0, finiteOr(raw.fightTime, 0)),
    palierLog: Array.isArray(raw.palierLog)
      ? raw.palierLog
        .filter((entry) => isObject(entry) && Number.isFinite(entry.palier))
        .map((entry) => ({
          palier: Math.trunc(entry.palier),
          ms: Math.max(0, finiteOr(entry.ms, 0)),
          clicks: clampInt(entry.clicks, 0, Number.MAX_SAFE_INTEGER, 0),
        }))
      : [],
  };
}

/** Applique les migrations de version. */
export function migrate(save) {
  if (!isObject(save)) return null;

  const version = Number.isFinite(save.version) ? save.version : 0;
  if (version > SAVE_VERSION) return null;

  const raw = isObject(save.state) ? save.state : save;
  const stateVersion = Number.isFinite(raw.version) ? raw.version : version;
  if (stateVersion > SAVE_VERSION) return null;

  return normalizeState(raw);
}

/**
 * Sérialise l'état dans l'enveloppe `{ version, state }`.
 * Aucune fonction ni objet runtime n'est inclus.
 */
export function serialize(state) {
  return {
    version: SAVE_VERSION,
    state: JSON.parse(JSON.stringify(state)),
  };
}

/**
 * Désérialise une enveloppe, un état brut ou une chaîne JSON.
 * Retourne `null` si la sauvegarde est invalide.
 */
export function deserialize(save) {
  try {
    const value = typeof save === 'string' ? JSON.parse(save) : save;
    return migrate(value);
  } catch {
    return null;
  }
}

/** Export texte (téléchargement côté UI). */
export function exportSaveJSON(state) {
  return JSON.stringify(serialize(state), null, 2);
}

/** Import texte : JSON validé, jamais évalué. */
export function importSaveJSON(text) {
  return deserialize(text);
}

function resolveStorage(storage) {
  if (storage !== undefined) return storage;
  try {
    return globalThis.localStorage ?? null;
  } catch {
    return null;
  }
}

/**
 * Écrit la sauvegarde. L'ancienne valeur devient le slot `.bak`.
 * @returns {boolean} succès de l'écriture principale
 */
export function saveToStorage(state, storage) {
  const store = resolveStorage(storage);
  if (!store || typeof store.setItem !== 'function') return false;

  state.lastSavedAt = Date.now();

  let payload;
  try {
    payload = JSON.stringify(serialize(state));
  } catch {
    return false;
  }

  try {
    const previous = typeof store.getItem === 'function' ? store.getItem(SAVE_KEY) : null;
    if (previous) store.setItem(BACKUP_KEY, previous);
  } catch {
    // Un backup raté ne doit pas empêcher la sauvegarde principale.
  }

  try {
    store.setItem(SAVE_KEY, payload);
    return true;
  } catch {
    return false;
  }
}

/**
 * Charge le slot principal, puis le backup si le premier est corrompu.
 * @returns {object|null} état normalisé ou null
 */
export function loadFromStorage(storage) {
  const store = resolveStorage(storage);
  if (!store || typeof store.getItem !== 'function') return null;

  for (const key of [SAVE_KEY, BACKUP_KEY]) {
    let text = null;
    try {
      text = store.getItem(key);
    } catch {
      text = null;
    }
    if (!text) continue;
    const state = deserialize(text);
    if (state) return state;
  }
  return null;
}

export function clearStorage(storage) {
  const store = resolveStorage(storage);
  if (!store || typeof store.removeItem !== 'function') return false;
  try {
    store.removeItem(SAVE_KEY);
    store.removeItem(BACKUP_KEY);
    return true;
  } catch {
    return false;
  }
}
