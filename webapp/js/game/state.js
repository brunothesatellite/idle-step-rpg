import { TUNING } from '../data/balance.js';

/** Version du schéma d'état sérialisé (P3 : sets, consommables, buffs). */
export const SCHEMA_VERSION = 4;

/** Modes du moteur. */
export const MODES = Object.freeze(['walk', 'fight', 'boss', 'gate', 'recover', 'end']);
export const VALID_MODES = new Set(MODES);

/**
 * Crée un état de partie neuf, strictement sérialisable (aucune fonction,
 * aucune classe). Le PRNG n'est pas stocké : voir `rngDraws`.
 *
 * @param {{ seed?: number, now?: number }} [options]
 */
export function createState({ seed = 0x5eed1e, now = 0 } = {}) {
  const start = Number.isFinite(now) ? now : 0;
  const maxHp = TUNING.HERO_BASE_HP;

  return {
    version: SCHEMA_VERSION,
    seed: Math.trunc(seed) >>> 0,
    rngDraws: 0,

    palier: 1,
    distance: 0,
    nextEncounterM: TUNING.ENCOUNTER_EVERY_M,
    portalPassed: false,
    totalDistanceM: 0,
    totalSteps: 0,

    gold: TUNING.STARTING_GOLD,
    goldEarned: 0,

    ferveur: 0,
    lastClickAt: null,
    // Horodatage mural du dernier clic : sert uniquement au calcul de
    // régularité, jamais à la décroissance ni à la sauvegarde logique.
    lastClickWallMs: null,
    fullSince: null,
    frenzy: { active: false, remaining: 0 },
    frenzyCooldown: 0,
    frenzyCount: 0,
    deaths: 0,

    staffLevel: 0,
    soulLevel: 0,

    mode: 'walk',
    enemy: null,
    hero: {
      hp: maxHp,
      maxHp,
      atq: TUNING.HERO_BASE_ATQ,
      intervalMs: Math.round(1000 / TUNING.HERO_BASE_VIT),
    },
    pendingKind: null,
    recoverTimer: 0,

    // Minuteurs de combat internes (ms).
    heroAtkTimer: 0,
    enemyAtkTimer: 0,

    // Temps de session (repart de 0) ; `lastSavedAt` garde l'horloge murale.
    elapsedMs: 0,
    lastSavedAt: start,

    // Compteurs de session (statistiques de fin, sans effet sur le jeu).
    totalClicks: 0,
    palierTime: 0,
    walkTime: 0,
    fightTime: 0,
    palierLog: [],

    // --- P2 : butin, équipement, inventaire ---
    inventory: {
      items: [],            // ItemInstance[] — max 24
      nextUid: 1,
    },
    equipment: {
      weapon: null,
      body: null,
      head: null,
      hands: null,
      feet: null,
      talisman: null,
    },                      // chaque valeur = uid (number) ou null
    pity: {
      killsSinceRare: 0,    // rareté >= rare garantie tous les 5 combats
      killsSinceSet: 0,     // réservé P3
    },
    chest: {
      lastOpenedAt: 0,      // horodatage mural (ms)
    },
    rations: 0,             // ressource de soin au camp
    shards: 0,              // ressource future
    lootCount: 0,           // compteur de session (butin obtenu)
    stepsTowardRation: 0,   // pas accumulés vers la prochaine ration
    stepsTowardShard: 0,    // pas accumulés vers le prochain éclat

    // --- P3 : consommables et buffs temporaires ---
    consumables: {},        // { [id]: count } — ids de consumables.json
    buffs: [],              // [{ id, effect, value, secondary, remainingMs }]
  };
}

/** Clone profond d'un objet JSON-compatible. */
export function cloneState(state) {
  return JSON.parse(JSON.stringify(state));
}
