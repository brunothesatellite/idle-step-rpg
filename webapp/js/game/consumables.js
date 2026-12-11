import { TUNING } from '../data/balance.js';
import { rarityRank } from './loot.js';
import { refreshHero } from './stats.js';

/**
 * Consommables (P3.1) : butin, stock sérialisé et utilisation.
 *
 * Tout le hasard passe par le PRNG seedé fourni par le moteur. Aucun accès au
 * DOM, aucune horloge murale : l'expiration des buffs est pilotée par les ticks.
 */

/** Effets qui créent un buff temporaire. */
const BUFF_EFFECTS = new Set([
  'berserk',
  'buff_def',
  'buff_vit',
  'buff_crit',
  'buff_lifesteal',
  'buff_regen',
]);

/** Retrouve un modèle de consommable dans les données chargées. */
export function getConsumable(data, id) {
  const list = data?.consumables?.consumables;
  if (!Array.isArray(list) || typeof id !== 'string') return null;
  return list.find((entry) => entry && entry.id === id) || null;
}

/**
 * Pool de consommables tirables. Avant le palier `CONSUMABLE_RICH_PALIER`, seules
 * les raretés commune / peu commune tombent ; à partir de ce palier, toutes.
 */
export function consumablePool(data, { rich = false } = {}) {
  const list = data?.consumables?.consumables;
  if (!Array.isArray(list)) return [];
  if (rich) return list;
  const common = list.filter((entry) => rarityRank(entry.rarity) <= rarityRank('uncommon'));
  return common.length > 0 ? common : list;
}

/** Crédite le stock d'un consommable (jamais négatif). */
export function addConsumable(state, id, count = 1) {
  if (!state || typeof id !== 'string' || !(count > 0)) return 0;
  if (!state.consumables || typeof state.consumables !== 'object') state.consumables = {};
  const next = Math.max(0, Math.trunc((state.consumables[id] || 0) + count));
  state.consumables[id] = next;
  return next;
}

/**
 * Butin de consommables à la victoire ou à l'ouverture d'un coffre.
 *
 * - `normal` : 18 %, 1 objet ;
 * - `boss` : 100 %, 1–2 objets ;
 * - `chest` : 70 %, 1–2 objets.
 *
 * Consomme 1 tirage de chance, puis (si 2 possibles) 1 tirage de quantité, puis
 * 1 tirage de modèle par objet.
 *
 * @returns {Array<{id:string,name:string,count:number}>} butin agrégé par id
 */
export function awardConsumables(state, data, kind, rng, emit) {
  if (!state || !rng) return [];
  if (!state.consumables || typeof state.consumables !== 'object') state.consumables = {};

  let chance;
  let min = 1;
  let max = 1;
  if (kind === 'boss') {
    chance = TUNING.CONSUMABLE_DROP_BOSS;
    max = 2;
  } else if (kind === 'chest') {
    chance = TUNING.CONSUMABLE_DROP_CHEST;
    max = 2;
  } else {
    chance = TUNING.CONSUMABLE_DROP_MOB;
  }

  if (rng.next() >= chance) return [];

  let amount = min;
  if (max > min) amount = min + Math.floor(rng.next() * (max - min + 1));

  const rich = state.palier >= TUNING.CONSUMABLE_RICH_PALIER;
  const pool = consumablePool(data, { rich });
  if (pool.length === 0) return [];

  const gained = new Map();
  for (let i = 0; i < amount; i += 1) {
    const index = Math.min(pool.length - 1, Math.floor(rng.next() * pool.length));
    const model = pool[index];
    if (!model || typeof model.id !== 'string') continue;
    addConsumable(state, model.id, 1);
    const previous = gained.get(model.id);
    if (previous) previous.count += 1;
    else gained.set(model.id, { id: model.id, name: model.name, count: 1 });
  }

  const results = [...gained.values()];
  for (const entry of results) {
    emit?.('lootConsumable', entry);
    emit?.('log', {
      text: `Butin : ${entry.name} ×${entry.count}.`,
      tone: 'gold',
    });
  }
  return results;
}

/** Vrai si l'objet est utilisable dans le contexte courant. */
function usableInContext(state, definition) {
  if (definition.context !== 'combat') return true;
  return state?.mode === 'fight' || state?.mode === 'boss';
}

function healHero(state, amount) {
  const maxHp = state.hero.maxHp;
  const before = state.hero.hp;
  state.hero.hp = Math.min(maxHp, before + Math.max(0, amount));
  return state.hero.hp - before;
}

function addFerveur(state, amount) {
  const before = state.ferveur;
  state.ferveur = Math.min(TUNING.FERVEUR_MAX, Math.max(0, before + amount));
  return state.ferveur - before;
}

/**
 * Utilise un consommable du stock.
 *
 * Refus (avec `log` clair) si le stock est vide, si l'id est inconnu ou si un
 * objet `combat` est utilisé hors combat. Applique chaque effet du contrat,
 * décrémente le stock, émet `consumable` (+ `buff` le cas échéant).
 *
 * Signature du contrat : `useConsumable(state, id, emit)`. Le 4ᵉ paramètre
 * `data` est optionnel : le moteur le fournit via `createGame`/`loadSave`.
 *
 * @returns {boolean} true si le consommable a été utilisé
 */
export function useConsumable(state, id, emit, data) {
  if (!state || typeof id !== 'string') return false;

  const definition = getConsumable(data, id);
  if (!definition) {
    emit?.('log', { text: 'Consommable inconnu.', tone: 'danger' });
    return false;
  }

  if (!state.consumables || typeof state.consumables !== 'object') state.consumables = {};
  const count = Math.max(0, Math.trunc(state.consumables[id] || 0));
  if (count <= 0) {
    emit?.('log', { text: `Aucun ${definition.name} en stock.`, tone: 'neutral' });
    return false;
  }

  if (!usableInContext(state, definition)) {
    emit?.('log', {
      text: `${definition.name} ne s’utilise qu’en combat.`,
      tone: 'neutral',
    });
    return false;
  }

  const magnitude = Number(definition.magnitude) || 0;
  const secondary = Number(definition.secondary) || 0;
  const maxHp = state.hero?.maxHp || 0;
  let applied = true;

  switch (definition.effect) {
    case 'heal_pct': {
      const healed = healHero(state, maxHp * magnitude);
      emit?.('log', {
        text: `${definition.name} — +${Math.round(healed)} PV.`,
        tone: 'good',
      });
      break;
    }
    case 'heal_ferveur': {
      const healed = healHero(state, maxHp * magnitude);
      const gain = addFerveur(state, secondary);
      emit?.('log', {
        text: `${definition.name} — +${Math.round(healed)} PV, +${Math.round(gain)} ferveur.`,
        tone: 'good',
      });
      break;
    }
    case 'ferveur': {
      const gain = addFerveur(state, magnitude);
      emit?.('log', {
        text: `${definition.name} — +${Math.round(gain)} ferveur.`,
        tone: 'good',
      });
      break;
    }
    case 'full_heal': {
      const healed = healHero(state, maxHp);
      emit?.('log', {
        text: `${definition.name} — PV restaurés (+${Math.round(healed)}).`,
        tone: 'good',
      });
      break;
    }
    case 'heal_ration': {
      const healed = healHero(state, maxHp * magnitude);
      const rationBefore = state.rations || 0;
      state.rations = Math.min(TUNING.MAX_RATIONS, rationBefore + Math.trunc(secondary));
      const rations = state.rations - rationBefore;
      if (rations > 0) emit?.('rations', { rations: state.rations });
      emit?.('log', {
        text: `${definition.name} — +${Math.round(healed)} PV, +${rations} ration.`,
        tone: 'good',
      });
      break;
    }
    case 'damage': {
      const enemy = state.enemy;
      if (!enemy) {
        applied = false;
        emit?.('log', { text: 'Aucune cible pour ce consommable.', tone: 'neutral' });
        break;
      }
      const damage = Math.max(1, Math.round(magnitude * (state.hero?.atq || 0)));
      enemy.hp = Math.max(0, enemy.hp - damage);
      emit?.('log', {
        text: `${definition.name} — ${damage} dégâts infligés.`,
        tone: 'gold',
      });
      break;
    }
    case 'berserk':
    case 'buff_def':
    case 'buff_vit':
    case 'buff_crit':
    case 'buff_lifesteal':
    case 'buff_regen': {
      if (!state.buffs || !Array.isArray(state.buffs)) state.buffs = [];
      const duration = definition.durationMs > 0
        ? definition.durationMs
        : TUNING.BUFF_DEFAULT_DURATION_MS;
      const existing = state.buffs.find((buff) => buff && buff.id === definition.id);
      if (existing) {
        existing.effect = definition.effect;
        existing.value = magnitude;
        existing.secondary = secondary;
        existing.remainingMs = duration;
      } else {
        state.buffs.push({
          id: definition.id,
          effect: definition.effect,
          value: magnitude,
          secondary,
          remainingMs: duration,
        });
      }
      emit?.('buff', { id: definition.id, remainingMs: duration });
      emit?.('log', {
        text: `${definition.name} — effet actif ${Math.round(duration / 1000)} s.`,
        tone: 'good',
      });
      break;
    }
    default:
      applied = false;
      emit?.('log', { text: `${definition.name} — effet inconnu.`, tone: 'danger' });
      break;
  }

  if (!applied) return false;

  const remaining = count - 1;
  if (remaining > 0) state.consumables[id] = remaining;
  else delete state.consumables[id];

  refreshHero(state);
  emit?.('consumable', { id, item: definition });
  return true;
}

/**
 * Met à jour les buffs (dt en ms), purge les expirés et rafraîchit le héros si
 * un buff est tombé. Émet `buff { id, remainingMs: 0 }` à l'expiration.
 */
export function tickBuffs(state, dt, emit) {
  if (!state || !Array.isArray(state.buffs) || state.buffs.length === 0) return false;
  if (!(dt > 0)) return false;

  let changed = false;
  for (let index = state.buffs.length - 1; index >= 0; index -= 1) {
    const buff = state.buffs[index];
    if (!buff) {
      state.buffs.splice(index, 1);
      changed = true;
      continue;
    }
    buff.remainingMs = Math.max(0, (Number(buff.remainingMs) || 0) - dt);
    if (buff.remainingMs <= 0) {
      const id = buff.id;
      state.buffs.splice(index, 1);
      changed = true;
      emit?.('buff', { id, remainingMs: 0 });
      emit?.('log', { text: `${id} : effet terminé.`, tone: 'neutral' });
    }
  }

  if (changed) refreshHero(state);
  return changed;
}

export default {
  getConsumable,
  consumablePool,
  addConsumable,
  awardConsumables,
  useConsumable,
  tickBuffs,
};
