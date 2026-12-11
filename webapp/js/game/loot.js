import { TUNING } from '../data/balance.js';

/**
 * Butin et inventaire (P2).
 *
 * Toutes les fonctions sont pures vis-à-vis du DOM et n'utilisent jamais
 * `Math.random` : les tirages passent par le PRNG seedé fourni par le moteur
 * (`core/rng.js`), et ne sont consommés qu'à la victoire ou à l'ouverture d'un
 * coffre. Les formules sont documentées dans P2-CONTRACTS.md § 2 :
 *
 *   niveau  = palier
 *   stats   = stats du modèle × (1 + 0,12 × (niveau − 1))   (arrondi au plus proche)
 *   valeur  = valeur du modèle × (1 + 0,15 × (niveau − 1))  (arrondi au plus proche)
 *   chute   = 35 % en combat normal, 100 % sur un gardien
 *   pity    = rareté >= rare garantie au 5e combat sans rare
 *   vente   = 50 % de la valeur
 */

/** Emplacements d'équipement, dans l'ordre d'affichage. */
export const SLOTS = Object.freeze(['weapon', 'body', 'head', 'hands', 'feet', 'talisman']);

/** Raretés, de la plus commune à la plus rare. */
export const RARITIES = Object.freeze(['common', 'uncommon', 'rare', 'epic', 'legendary']);

const RARITY_RANK = Object.freeze(
  RARITIES.reduce((acc, rarity, index) => {
    acc[rarity] = index;
    return acc;
  }, {}),
);

/** Rang d'une rareté (0 = commune). -1 si inconnue. */
export function rarityRank(rarity) {
  return rarity in RARITY_RANK ? RARITY_RANK[rarity] : -1;
}

const SLOT_SET = new Set(SLOTS);

export function isValidSlot(slot) {
  return SLOT_SET.has(slot);
}

export function isValidRarity(rarity) {
  return rarity in RARITY_RANK;
}

function round(value) {
  return Math.round(value);
}

function round1(value) {
  return Math.round(value * 10) / 10;
}

/* ------------------------------------------------------------------ */
/* Accès aux modèles                                                   */
/* ------------------------------------------------------------------ */

// Cache par objet `items.json` : évite de reconstruire la Map à chaque butin.
const templateCache = new WeakMap();

function templatesById(items) {
  if (!items || !Array.isArray(items.templates)) return null;
  let map = templateCache.get(items);
  if (!map) {
    map = new Map();
    for (const template of items.templates) {
      if (template && typeof template.id === 'string') map.set(template.id, template);
    }
    templateCache.set(items, map);
  }
  return map;
}

/** Pool de modèles pour le biome de butin courant (fallback générique). */
function lootPool(data) {
  const items = data?.items;
  const map = templatesById(items);
  if (!map) return [];

  const byBiome = items.byBiome || {};
  const ids = byBiome[TUNING.LOOT_BIOME] || byBiome.generic || [];
  const pool = [];
  for (const id of ids) {
    const template = map.get(id);
    if (template) pool.push(template);
  }
  if (pool.length > 0) return pool;

  // Dernier repli : tout le catalogue (ne devrait pas arriver avec les JSON
  // exportés, mais évite un butin silencieusement vide).
  return [...map.values()];
}

/* ------------------------------------------------------------------ */
/* Instances d'objets                                                  */
/* ------------------------------------------------------------------ */

/**
 * Crée une instance à partir d'un modèle, au niveau demandé. Consomme un uid.
 * @returns {object} ItemInstance sérialisable
 */
export function createInstance(state, template, level = state.palier) {
  const lvl = Math.max(1, Math.min(TUNING.ITEM_MAX_LEVEL, Math.trunc(level) || 1));
  const statFactor = 1 + TUNING.LOOT_STAT_GROWTH * (lvl - 1);
  const valueFactor = 1 + TUNING.LOOT_VALUE_GROWTH * (lvl - 1);

  const uid = state.inventory.nextUid;
  state.inventory.nextUid = uid + 1;

  return {
    uid,
    templateId: template.id,
    name: template.name,
    slot: template.slot,
    rarity: template.rarity,
    level: lvl,
    icon: template.icon || '',
    atk: round((template.atk || 0) * statFactor),
    hp: round((template.hp || 0) * statFactor),
    vitPct: round((template.vitPct || 0) * statFactor),
    critPct: round((template.critPct || 0) * statFactor),
    regen: round1((template.regen || 0) * statFactor),
    effect: template.effect || '',
    setName: '',           // P3 : affecté au tirage pour les raretés rare+
    value: round((template.value || 0) * valueFactor),
    locked: false,
    fusionLevel: 0,
  };
}

/**
 * Sets disponibles dans un biome (`biomes.json#setFamilies`). Retourne un
 * tableau vide si le biome est inconnu ou sans set.
 *
 * @param {object} data données chargées (`data.biomes`)
 * @param {string} biomeKey clé de biome (`crypts`)
 * @returns {string[]}
 */
export function setPoolFor(data, biomeKey) {
  const root = data?.biomes;
  const list = Array.isArray(root) ? root : root?.biomes;
  if (!Array.isArray(list) || typeof biomeKey !== 'string') return [];
  const biome = list.find((entry) => entry && (entry.key === biomeKey || entry.poolKey === biomeKey));
  return Array.isArray(biome?.setFamilies) ? [...biome.setFamilies] : [];
}

/** Raretés éligibles à un set (rare et au-delà). */
function canHaveSet(rarity) {
  return rarityRank(rarity) >= rarityRank('rare');
}

/**
 * Tire un objet dans le pool du biome. Consomme un tirage PRNG pour le modèle,
 * puis (P3) un tirage de chance « set » pour les raretés rare+ et, le cas
 * échéant, un tirage du set dans `biomes.json#setFamilies`.
 *
 * @param {{ minRarity?: string }} [options] contrainte de rareté (pity)
 */
export function rollItem(state, data, rng, { minRarity = null } = {}) {
  let pool = lootPool(data);
  if (pool.length === 0) return null;

  if (minRarity) {
    const min = rarityRank(minRarity);
    const filtered = pool.filter((template) => rarityRank(template.rarity) >= min);
    // Repli si le biome ne contient aucune pièce assez rare (ne devrait pas
    // arriver pour `crypts`, qui a du rare/épique).
    if (filtered.length > 0) pool = filtered;
  }

  const index = Math.min(pool.length - 1, Math.floor(rng.next() * pool.length));
  const item = createInstance(state, pool[index]);

  // Affectation de set : uniquement rare+, une chance sur ~30 %, puis tirage
  // uniforme dans les familles du biome. Deux tirages PRNG déterministes.
  if (canHaveSet(item.rarity) && rng.next() < TUNING.SET_ASSIGN_CHANCE) {
    const sets = setPoolFor(data, TUNING.LOOT_BIOME);
    if (sets.length > 0) {
      const setIndex = Math.min(sets.length - 1, Math.floor(rng.next() * sets.length));
      item.setName = sets[setIndex] || '';
    }
  }

  return item;
}

/** Valeur de vente d'un objet (50 %, arrondie). */
export function saleValue(item) {
  return Math.max(0, Math.round((item?.value || 0) * TUNING.SELL_RATE));
}

/**
 * Butin d'une victoire : applique le taux de chute, le pity et l'ajout à
 * l'inventaire. À n'appeler qu'à la victoire (jamais par tick).
 *
 * @param {'normal'|'boss'} kind
 * @returns {object|null} l'instance générée, ou null si pas de chute
 */
export function awardLoot(state, data, kind, rng, emit) {
  const pity = state.pity;
  pity.killsSinceRare += 1;
  const forceRare = pity.killsSinceRare >= TUNING.LOOT_PITY_KILLS;

  let shouldDrop = kind === 'boss';
  if (!shouldDrop) {
    if (forceRare) shouldDrop = true;
    else shouldDrop = rng.next() < TUNING.LOOT_DROP_CHANCE;
  }

  if (!shouldDrop) return null;

  const item = rollItem(state, data, rng, { minRarity: forceRare ? 'rare' : null });
  if (!item) return null;

  state.lootCount += 1;

  // Pity : une pièce rare ou mieux remet le compteur à zéro.
  if (rarityRank(item.rarity) >= rarityRank('rare')) pity.killsSinceRare = 0;

  const result = addItemToInventory(state, item);
  if (result.added) {
    emit?.('loot', { item });
    emit?.('log', { text: `Butin : ${item.name} (${item.rarity}).`, tone: 'gold' });
  } else {
    emit?.('inventoryFull', { item, gold: result.gold });
    emit?.('log', {
      text: `Inventaire plein — ${item.name} vendu pour ${result.gold} or.`,
      tone: 'neutral',
    });
  }
  return item;
}

/**
 * Ajoute un objet à l'inventaire. Si l'inventaire est plein (24), l'objet est
 * auto-vendu au prix de vente et l'or est crédité : jamais de perte silencieuse.
 *
 * @returns {{ added: boolean, gold: number }} `gold` = prix crédité si plein
 */
export function addItemToInventory(state, item) {
  const inventory = state.inventory;
  if (!inventory || !Array.isArray(inventory.items)) {
    return { added: false, gold: 0 };
  }

  if (inventory.items.length >= TUNING.INVENTORY_MAX) {
    const gold = saleValue(item);
    state.gold += gold;
    return { added: false, gold };
  }

  inventory.items.push(item);
  return { added: true, gold: 0 };
}

/* ------------------------------------------------------------------ */
/* Lecture / équipement                                               */
/* ------------------------------------------------------------------ */

/** Retrouve un objet possédé par uid (équipé ou non). */
export function getItemByUid(state, uid) {
  const items = state?.inventory?.items;
  if (!Array.isArray(items) || !Number.isInteger(uid)) return null;
  return items.find((item) => item.uid === uid) || null;
}

/**
 * Recalcule stats et valeur d'une instance pour un nouveau niveau, à partir de
 * ses valeurs courantes (mêmes facteurs que `createInstance`). Utilisé par la
 * forge : +1 niveau, plafond 20.
 */
export function scaleItemToLevel(item, newLevel) {
  const next = Math.max(1, Math.min(TUNING.ITEM_MAX_LEVEL, Math.trunc(newLevel) || 1));
  if (next === item.level) return item;

  const statFactor = (1 + TUNING.LOOT_STAT_GROWTH * (next - 1))
    / (1 + TUNING.LOOT_STAT_GROWTH * (item.level - 1));
  const valueFactor = (1 + TUNING.LOOT_VALUE_GROWTH * (next - 1))
    / (1 + TUNING.LOOT_VALUE_GROWTH * (item.level - 1));

  item.atk = Math.max(0, round((item.atk || 0) * statFactor));
  item.hp = Math.max(0, round((item.hp || 0) * statFactor));
  item.vitPct = Math.max(0, round((item.vitPct || 0) * statFactor));
  item.critPct = Math.max(0, round((item.critPct || 0) * statFactor));
  item.regen = Math.max(0, round1((item.regen || 0) * statFactor));
  item.value = Math.max(0, round((item.value || 0) * valueFactor));
  item.level = next;
  return item;
}

/** Retire un objet de l'inventaire. @returns {boolean} */
export function removeItemFromInventory(state, uid) {
  const items = state?.inventory?.items;
  if (!Array.isArray(items)) return false;
  const index = items.findIndex((item) => item.uid === uid);
  if (index < 0) return false;
  items.splice(index, 1);
  return true;
}

/** Emplacement sur lequel l'objet est équipé, ou null. */
export function equippedSlotOf(state, uid) {
  const equipment = state?.equipment;
  if (!equipment) return null;
  for (const slot of SLOTS) {
    if (equipment[slot] === uid) return slot;
  }
  return null;
}

/* ------------------------------------------------------------------ */
/* Fusion façon Android                                               */
/* ------------------------------------------------------------------ */

const NEXT_RARITY = Object.freeze({
  common: 'uncommon',
  uncommon: 'rare',
  rare: 'epic',
  epic: 'legendary',
  legendary: 'legendary',
});

export const RARITY_LABELS_FR = Object.freeze({
  common: 'Commun',
  uncommon: 'Peu commun',
  rare: 'Rare',
  epic: 'Épique',
  legendary: 'Légendaire',
});

export function nextRarity(rarity) {
  return NEXT_RARITY[rarity] || 'legendary';
}

/** Score de puissance d'un objet, pour choisir les deux meilleurs d'un groupe. */
export function itemScore(item) {
  if (!item) return 0;
  return (
    (item.atk || 0) * 2
    + (item.hp || 0) * 0.4
    + (item.vitPct || 0) * 2
    + (item.critPct || 0) * 1.5
    + (item.regen || 0) * 4
    + rarityRank(item.rarity) * 5
    + (item.level || 1)
  );
}

/**
 * Objets fusionnables avec `uid` : même emplacement ET même rareté, ni
 * verrouillés ni équipés (règle du moteur Android, `fusionGroup`).
 * L'objet lui-même est inclus.
 */
export function fusionGroup(state, uid) {
  const item = getItemByUid(state, uid);
  const items = state?.inventory?.items;
  if (!item || !Array.isArray(items)) return [];

  return items.filter((candidate) => (
    candidate.slot === item.slot
    && candidate.rarity === item.rarity
    && !candidate.locked
    && !equippedSlotOf(state, candidate.uid)
  ));
}

/** Vrai si l'objet peut être fusionné (groupe d'au moins 3). */
export function canFuse(state, uid) {
  return fusionGroup(state, uid).length >= 3;
}

/** Somme des bonus de tous les objets équipés (valeurs par défaut à 0). */
export function equipmentTotals(state) {
  const totals = { atk: 0, hp: 0, vitPct: 0, critPct: 0, regen: 0 };
  const equipment = state?.equipment;
  if (!equipment) return totals;

  for (const slot of SLOTS) {
    const uid = equipment[slot];
    if (!Number.isInteger(uid)) continue;
    const item = getItemByUid(state, uid);
    if (!item) continue;
    totals.atk += item.atk || 0;
    totals.hp += item.hp || 0;
    totals.vitPct += item.vitPct || 0;
    totals.critPct += item.critPct || 0;
    totals.regen += item.regen || 0;
  }
  return totals;
}

export default {
  SLOTS,
  RARITIES,
  rarityRank,
  isValidSlot,
  isValidRarity,
  createInstance,
  rollItem,
  saleValue,
  awardLoot,
  addItemToInventory,
  scaleItemToLevel,
  removeItemFromInventory,
  getItemByUid,
  equippedSlotOf,
  equipmentTotals,
  nextRarity,
  RARITY_LABELS_FR,
  itemScore,
  fusionGroup,
  canFuse,
};
