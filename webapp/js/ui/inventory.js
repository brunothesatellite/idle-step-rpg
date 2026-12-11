/* =========================================================================
   ui/inventory.js — P2 : équipement, inventaire, fiche d'objet, fusion
   façon Android, coffre, repos et bannières de butin/fusion.

   La coquille lit `state` et appelle les actions du moteur ; elle ne mute
   jamais l'état. Les exports P2 sont résolus à l'appel : si le moteur n'est
   pas encore intégré, l'UI reste utilisable et le signale dans le journal.

   Performance : la grille n'est reconstruite que sur changement d'inventaire,
   d'équipement ou de filtre (signature), au plus à 10 Hz. Les écouteurs sont
   délégués. Aucun innerHTML avec des données : uniquement des nœuds +
   textContent.
   ========================================================================= */

import { formatInt, formatDecimal } from './hud.js';
import { setIconNode } from './sprites.js';

export const INVENTORY_MAX = 24;
export const CHEST_COOLDOWN_MS = 2 * 60 * 60 * 1000;

/** Raretés : libellé complet, abréviation (indice non chromatique) et ordre. */
export const RARITY = Object.freeze({
  common: Object.freeze({ order: 1, label: 'Commun', short: 'C' }),
  uncommon: Object.freeze({ order: 2, label: 'Peu commun', short: 'PC' }),
  rare: Object.freeze({ order: 3, label: 'Rare', short: 'R' }),
  epic: Object.freeze({ order: 4, label: 'Épique', short: 'É' }),
  legendary: Object.freeze({ order: 5, label: 'Légendaire', short: 'L' }),
});

const RARITY_KEYS = Object.keys(RARITY);

/** Emplacements dans l'ordre du contrat. */
export const SLOTS = Object.freeze([
  Object.freeze({ key: 'weapon', label: 'Arme', glyph: '⚔' }),
  Object.freeze({ key: 'body', label: 'Corps', glyph: '🛡' }),
  Object.freeze({ key: 'head', label: 'Tête', glyph: '⛑' }),
  Object.freeze({ key: 'hands', label: 'Mains', glyph: '✋' }),
  Object.freeze({ key: 'feet', label: 'Pieds', glyph: '👢' }),
  Object.freeze({ key: 'talisman', label: 'Talisman', glyph: '🔮' }),
]);

const SLOT_BY_KEY = new Map(SLOTS.map((slot) => [slot.key, slot]));

/** Statistiques comparées et affichées. */
const STATS = Object.freeze([
  Object.freeze({ key: 'atk', label: 'ATQ', suffix: '' }),
  Object.freeze({ key: 'hp', label: 'PV', suffix: '' }),
  Object.freeze({ key: 'vitPct', label: 'VIT', suffix: ' %' }),
  Object.freeze({ key: 'critPct', label: 'Critique', suffix: ' %' }),
  Object.freeze({ key: 'regen', label: 'Régén', suffix: ' /s' }),
]);

const EMPTY_INVENTORY = 'Aucun objet. Le butin tombe après les combats.';
const EMPTY_FUSION = 'Aucun équipement fusionnable : il faut 3 objets du même emplacement ET de la même rareté.';
const FUSION_CONFIRM_KEY = 'lma.ui.fusionConfirm';
const FUSION_CONFIRM_MS = 4000;

export function rarityKeyOf(rarity) {
  return RARITY_KEYS.includes(rarity) ? rarity : 'common';
}

export function rarityInfo(rarity) {
  return RARITY[rarityKeyOf(rarity)];
}

/** Libellé de rareté (pour le journal et la bannière). */
export function rarityLabel(rarity) {
  return rarityInfo(rarity).label;
}

/** Nom affiché : suffixe « — Fusion N » quand l'objet a déjà fusionné. */
export function itemDisplayName(item) {
  const name = String(item?.name ?? 'Objet');
  const fusionLevel = Math.max(0, Math.floor(Number(item?.fusionLevel) || 0));
  return fusionLevel > 0 ? `${name} — Fusion ${fusionLevel}` : name;
}

/** Rareté obtenue par une fusion (le légendaire reste légendaire). */
export function targetRarity(rarity) {
  const index = RARITY_KEYS.indexOf(rarityKeyOf(rarity));
  return RARITY_KEYS[Math.min(RARITY_KEYS.length - 1, index + 1)];
}

export function slotInfo(slot) {
  return SLOT_BY_KEY.get(slot) || { key: String(slot || ''), label: 'Objet', glyph: '•' };
}

/** Valeur de vente = 50 % de la valeur de base, arrondie au plus proche. */
export function saleValue(item) {
  return Math.round((Number(item?.value) || 0) / 2);
}

/** Effet d'objet : libellé + description depuis items.json, sinon repli. */
export function effectInfo(effectId, data) {
  if (!effectId) return null;
  const effects = data?.items?.effects;
  if (Array.isArray(effects)) {
    const found = effects.find((effect) => effect && effect.id === effectId);
    if (found) {
      return {
        label: String(found.label || effectId),
        description: String(found.description || ''),
      };
    }
  }
  return { label: String(effectId), description: '' };
}

/* -------------------------------------------------------------------------
   Sets : définitions et cumuls (P3.1)
   ------------------------------------------------------------------------- */

/** Table des sets de items.json, quelle que soit l'enveloppe des données. */
function setDefinitions(data) {
  const sets = data?.items?.sets;
  const map = new Map();
  if (Array.isArray(sets)) {
    for (const def of sets) {
      if (def && def.id != null) map.set(String(def.id), def);
    }
  }
  return map;
}

export function setDefinition(setName, data) {
  if (!setName) return null;
  return setDefinitions(data).get(String(setName)) || null;
}

/** Libellé lisible d'un set (repli : identifiant brut). */
export function setLabel(setName, data) {
  if (!setName) return '';
  const def = setDefinition(setName, data);
  return String(def?.label || setName);
}

/** Palier atteint à partir du nombre de pièces équipées. */
export function setTierForCount(count) {
  const n = Math.max(0, Math.floor(Number(count) || 0));
  if (n >= 6) return 3;
  if (n >= 4) return 2;
  if (n >= 2) return 1;
  return 0;
}

const SET_BONUS_LABELS = Object.freeze([
  Object.freeze({ key: 'atkPct', label: 'ATQ', suffix: ' %' }),
  Object.freeze({ key: 'hpPct', label: 'PV', suffix: ' %' }),
  Object.freeze({ key: 'vitPct', label: 'VIT', suffix: ' %' }),
  Object.freeze({ key: 'crit', label: 'Critique', suffix: ' %' }),
  Object.freeze({ key: 'regen', label: 'Régén', suffix: ' /s' }),
  Object.freeze({ key: 'lifesteal', label: 'Vol de vie', suffix: ' %' }),
  Object.freeze({ key: 'damageReduction', label: 'Réduction', suffix: ' %' }),
  Object.freeze({ key: 'bossDamage', label: 'Gardiens', suffix: ' %' }),
  Object.freeze({ key: 'critDamage', label: 'Dégâts crit.', suffix: ' %' }),
]);

function percentValue(value) {
  const n = Number(value);
  if (!Number.isFinite(n)) return 0;
  // Les valeurs du contrat sont des fractions (0,08) ou déjà des points (8).
  return Math.abs(n) <= 1 ? n * 100 : n;
}

function formatSetBonuses(bonuses) {
  if (!bonuses || typeof bonuses !== 'object') return '';
  const parts = [];
  for (const entry of SET_BONUS_LABELS) {
    const raw = Number(bonuses[entry.key]);
    if (!Number.isFinite(raw) || raw === 0) continue;
    const value = entry.key === 'regen'
      ? raw
      : percentValue(raw);
    const sign = value < 0 ? '−' : '+';
    const digits = entry.key === 'regen' ? 1 : 0;
    parts.push(`${entry.label} ${sign}${formatDecimal(Math.abs(value), digits)}${entry.suffix}`);
  }
  return parts.join(', ');
}

/** Compte les pièces équipées par set (jamais l'inventaire). */
function equippedSetCounts(state) {
  const counts = new Map();
  const equipment = equipmentOf(state);
  for (const slot of SLOTS) {
    const item = findItem(state, equipment[slot.key]);
    const setName = item?.setName ? String(item.setName) : '';
    if (!setName) continue;
    counts.set(setName, (counts.get(setName) || 0) + 1);
  }
  return counts;
}


/** Description courte d'un objet pour le journal : « Lame runique (Rare) ». */
export function lootLabel(item) {
  const name = String(item?.name ?? 'Objet');
  return `${name} (${rarityLabel(item?.rarity)})`;
}

/* -------------------------------------------------------------------------
   Utilitaires DOM (jamais innerHTML avec des données)
   ------------------------------------------------------------------------- */

function setText(node, value) {
  if (!node) return;
  const text = String(value ?? '');
  if (node.textContent !== text) node.textContent = text;
}

function makeNode(tag, className, text) {
  const node = document.createElement(tag);
  if (className) node.className = className;
  if (text != null) node.textContent = String(text);
  return node;
}

function statValue(item, key) {
  const value = Number(item?.[key]);
  return Number.isFinite(value) ? value : 0;
}

function hasAnyStat(item) {
  return STATS.some((stat) => statValue(item, stat.key) !== 0);
}

function statDisplay(stat, value) {
  const n = Number(value) || 0;
  const abs = stat.key === 'regen' ? formatDecimal(n, 1) : formatInt(n);
  const sign = n < 0 ? '−' : '+';
  return `${sign}${abs}${stat.suffix}`;
}

/* -------------------------------------------------------------------------
   Lecture défensive de l'état
   ------------------------------------------------------------------------- */

function itemsOf(state) {
  const items = state?.inventory?.items;
  return Array.isArray(items) ? items.filter((item) => item && Number.isFinite(Number(item.uid))) : [];
}

function equipmentOf(state) {
  const equipment = state?.equipment;
  return equipment && typeof equipment === 'object' ? equipment : {};
}

function findItem(state, uid) {
  if (uid == null) return null;
  const wanted = Number(uid);
  return itemsOf(state).find((item) => Number(item.uid) === wanted) || null;
}

function equippedUidOf(state, slot) {
  const value = equipmentOf(state)[slot];
  return value == null ? null : Number(value);
}

function isEquipped(state, item) {
  if (!item) return false;
  const uid = equippedUidOf(state, item.slot);
  return uid != null && uid === Number(item.uid);
}

function sortItems(items) {
  return [...items].sort((a, b) => {
    const rarityDiff = rarityInfo(b.rarity).order - rarityInfo(a.rarity).order;
    if (rarityDiff) return rarityDiff;
    const levelDiff = (Number(b.level) || 0) - (Number(a.level) || 0);
    if (levelDiff) return levelDiff;
    return String(a.name || '').localeCompare(String(b.name || ''), 'fr-FR');
  });
}

function formatCooldown(remainMs) {
  const totalSeconds = Math.max(0, Math.ceil(remainMs / 1000));
  const hours = Math.floor(totalSeconds / 3600);
  const minutes = Math.floor((totalSeconds % 3600) / 60);
  const seconds = totalSeconds % 60;
  const pad = (n) => String(n).padStart(2, '0');
  return hours > 0 ? `${hours}:${pad(minutes)}:${pad(seconds)}` : `${pad(minutes)}:${pad(seconds)}`;
}

function readFusionConfirm() {
  try {
    return window.localStorage.getItem(FUSION_CONFIRM_KEY) === '1';
  } catch {
    return false;
  }
}

function writeFusionConfirm(value) {
  try {
    window.localStorage.setItem(FUSION_CONFIRM_KEY, value ? '1' : '0');
  } catch {
    /* stockage indisponible : la préférence reste en mémoire */
  }
}

/* -------------------------------------------------------------------------
   Module
   ------------------------------------------------------------------------- */

/**
 * @param {{
 *   els: object,
 *   getState: () => object | null,
 *   getData: () => object | null,
 *   engine: object,
 *   emit: (type: string, payload?: object) => void,
 *   reducedMotion?: MediaQueryList,
 *   onAnnounce?: (text: string) => void,
 * }} options
 */
export function createInventory({
  els,
  getState,
  getData,
  engine = {},
  emit = () => {},
  reducedMotion = null,
  onAnnounce = () => {},
}) {
  const state = () => {
    const value = getState?.();
    return value && typeof value === 'object' ? value : null;
  };
  const engineFn = (name) => (typeof engine?.[name] === 'function' ? engine[name] : null);
  const has = (name) => Boolean(engineFn(name));

  /** Groupe de fusion d'un objet (défensif : tableau vide si indisponible). */
  function fusionGroupOf(current, uid) {
    const fn = engineFn('fusionGroup');
    if (!fn) return [];
    try {
      const group = fn(current, Number(uid));
      return Array.isArray(group) ? group : [];
    } catch {
      return [];
    }
  }

  /** Vrai si l'objet peut être fusionné (groupe d'au moins 3). */
  function canFuseUid(current, uid) {
    const fn = engineFn('canFuse');
    if (fn) {
      try {
        return Boolean(fn(current, Number(uid)));
      } catch {
        return false;
      }
    }
    return fusionGroupOf(current, uid).length >= 3;
  }

  function log(text, tone = 'danger') {
    try {
      emit('log', { text, tone });
    } catch {
      /* journal indisponible : on ne casse pas l'UI */
    }
  }

  let selectedUid = null;
  let gridSignature = '';
  let detailKey = '';
  let setsSignature = '';
  let cellByUid = new Map();
  let lastRenderAt = -Infinity;
  let lastChestStatus = '';
  let lootTimer = 0;
  let fusionTimer = 0;
  let destroyed = false;

  let fusionOnly = false;
  let fusionConfirm = readFusionConfirm();
  let armedUid = null;
  let armedTimer = 0;

  if (els.fusionConfirm) els.fusionConfirm.checked = fusionConfirm;

  /* ----------------------------- grille -------------------------------- */

  function buildGridSignature(items, equipment) {
    const parts = sortItems(items).map(
      (item) => `${item.uid}:${item.level}:${item.fusionLevel || 0}:${rarityKeyOf(item.rarity)}:${item.locked ? 1 : 0}:${item.setName || ''}`,
    );
    const slots = SLOTS.map((slot) => `${slot.key}=${equipment[slot.key] ?? ''}`).join(',');
    return `${parts.join('|')}#${slots}#fusion=${fusionOnly ? 1 : 0}`;
  }

  function cellLabel(item, equipped) {
    const parts = [
      itemDisplayName(item),
      rarityLabel(item.rarity),
      `niveau ${Number(item.level) || 1}`,
      slotInfo(item.slot).label,
    ];
    if (item.setName) parts.push(`set ${setLabel(item.setName, getData())}`);
    if (equipped) parts.push('équipé');
    if (item.locked) parts.push('verrouillé');
    if (fusionOnly) {
      const group = fusionGroupOf(state(), item.uid);
      parts.push(`fusionnable ×${group.length}`);
      parts.push(`rareté cible ${rarityLabel(targetRarity(item.rarity))}`);
    }
    return parts.join(', ');
  }

  function buildCell(item, equipped) {
    const current = state();
    const rarity = rarityKeyOf(item.rarity);
    const button = document.createElement('button');
    button.type = 'button';
    button.className = 'inv-cell';
    button.dataset.uid = String(item.uid);
    button.dataset.rarity = rarity;
    button.setAttribute('aria-pressed', 'false');
    if (equipped) button.classList.add('is-equipped');
    if (item.locked) button.classList.add('is-locked');
    if (item.setName) {
      button.classList.add('is-set');
      button.dataset.set = String(item.setName);
    }

    if (fusionOnly) {
      button.classList.add('is-fusion');
      const group = fusionGroupOf(current, item.uid);
      const count = group.length;
      const label = cellLabel(item, equipped);
      button.dataset.baseLabel = label;
      button.dataset.baseTitle = `${itemDisplayName(item)} → ${rarityLabel(targetRarity(item.rarity))} (${count}/3)`;
      button.setAttribute('aria-label', label);
      button.title = button.dataset.baseTitle;
      button.dataset.fuseCount = String(count);

      if (armedUid != null && Number(armedUid) === Number(item.uid)) {
        button.classList.add('is-armed');
        button.setAttribute('aria-label', `${label}. Cliquer pour confirmer la fusion.`);
      }
    } else {
      const label = cellLabel(item, equipped);
      button.setAttribute('aria-label', label);
      button.title = label;
    }

    const iconNode = makeNode('span', 'inv-icon');
    setIconNode(iconNode, item.icon, slotInfo(item.slot).glyph);
    button.appendChild(iconNode);
    if (item.setName) {
      const label = setLabel(item.setName, getData());
      const tag = makeNode('span', 'inv-set-tag', label);
      tag.title = label;
      button.appendChild(tag);
    }
    button.appendChild(makeNode('span', 'inv-level', String(Number(item.level) || 1)));
    button.appendChild(makeNode('span', 'inv-rarity-tag', rarityInfo(item.rarity).short));
    if (fusionOnly) {
      button.appendChild(makeNode('span', 'inv-fuse-count', `x${button.dataset.fuseCount || 0}`));
      if (armedUid != null && Number(armedUid) === Number(item.uid)) {
        button.appendChild(makeNode('span', 'inv-armed-hint', 'Cliquer pour confirmer'));
      }
    }
    if (equipped) button.appendChild(makeNode('span', 'inv-equipped', 'E'));
    if (item.locked) button.appendChild(makeNode('span', 'inv-lock', '🔒'));

    return button;
  }

  function rebuildGrid(current, items, equipment) {
    const grid = els.inventoryGrid;
    if (!grid) return;

    grid.replaceChildren();
    cellByUid = new Map();

    const sorted = sortItems(items);
    const fusibleCount = sorted.filter((item) => canFuseUid(current, item.uid)).length;
    if (els.filterFusion) {
      els.filterFusion.title = fusibleCount > 0
        ? `Afficher les équipements fusionnables (${fusibleCount} prêt(s))`
        : 'Aucun équipement fusionnable : il faut 3 objets du même emplacement ET de la même rareté.';
    }
    const visible = fusionOnly
      ? sorted.filter((item) => canFuseUid(current, item.uid))
      : sorted;

    for (const item of visible) {
      const equipped = isEquipped(current, item);
      const button = buildCell(item, equipped);
      cellByUid.set(Number(item.uid), button);
      grid.appendChild(button);
    }

    const empty = visible.length === 0;
    if (els.inventoryEmpty) {
      els.inventoryEmpty.hidden = !empty;
      setText(els.inventoryEmpty, fusionOnly ? EMPTY_FUSION : EMPTY_INVENTORY);
    }

    grid.setAttribute(
      'aria-label',
      fusionOnly
        ? 'Objets fusionnables. Un clic fusionne immédiatement. Tab pour parcourir.'
        : 'Objets possédés. Tab pour parcourir, Entrée pour examiner.',
    );

    if (fusionOnly && armedUid != null && !cellByUid.has(Number(armedUid))) {
      disarmFusion();
    }
  }

  /* --------------------------- équipement ------------------------------ */

  const equipNodes = new Map([
    ['weapon', els.equippedWeapon],
    ['body', els.equippedBody],
    ['head', els.equippedHead],
    ['hands', els.equippedHands],
    ['feet', els.equippedFeet],
    ['talisman', els.equippedTalisman],
  ]);

  function renderEquipped(state, equipment) {
    for (const slot of SLOTS) {
      const node = equipNodes.get(slot.key);
      if (!node) continue;

      const item = findItem(state, equipment[slot.key]);
      const nameNode = node.querySelector('.slot-name');
      const itemNode = node.querySelector('.slot-item');
      const glyphNode = node.querySelector('.slot-glyph');

      if (!item) {
        node.dataset.filled = 'false';
        delete node.dataset.rarity;
        node.setAttribute('aria-label', `${slot.label} : emplacement vide`);
        node.title = `${slot.label} : vide`;
        setText(nameNode, slot.label);
        setText(itemNode, 'Vide');
        if (glyphNode) setIconNode(glyphNode, null, slot.glyph);
        continue;
      }

      const rarity = rarityKeyOf(item.rarity);
      const level = Number(item.level) || 1;
      node.dataset.filled = 'true';
      node.dataset.rarity = rarity;
      if (glyphNode) setIconNode(glyphNode, item.icon, slot.glyph);
      setText(nameNode, `${slot.label} · ${rarityLabel(rarity)} · niv. ${level}`);
      setText(itemNode, itemDisplayName(item));
      node.setAttribute(
        'aria-label',
        `${slot.label} : ${itemDisplayName(item)}, ${rarityLabel(rarity)}, niveau ${level}. Cliquer pour examiner.`,
      );
      node.title = `${itemDisplayName(item)} — ${rarityLabel(rarity)} · niveau ${level}`;
    }
  }

  function updateGridSelection() {
    for (const [uid, button] of cellByUid) {
      const selected = selectedUid != null && uid === Number(selectedUid);
      button.classList.toggle('is-selected', selected);
      button.setAttribute('aria-pressed', String(selected));
    }
    setText(els.inventoryCount, `${itemsOf(state()).length} / ${INVENTORY_MAX}`);
  }

  function selectItem(uid) {
    if (uid == null) {
      selectedUid = null;
    } else {
      const item = findItem(state(), uid);
      if (!item) return;
      selectedUid = Number(item.uid);
      onAnnounce(`${itemDisplayName(item)}, ${rarityLabel(item.rarity)}, niveau ${Number(item.level) || 1}`);
    }
    detailKey = '';
    updateGridSelection();
    renderDetail(state(), itemsOf(state()), equipmentOf(state()));
  }

  function applyArmedState() {
    for (const [uid, button] of cellByUid) {
      const on = armedUid != null && Number(armedUid) === uid;
      button.classList.toggle('is-armed', on);
      const base = button.dataset.baseLabel || button.getAttribute('aria-label') || '';
      button.setAttribute('aria-label', on ? `${base}. Cliquer pour confirmer la fusion.` : base);
      const hint = button.querySelector('.inv-armed-hint');
      if (on && !hint) {
        button.appendChild(makeNode('span', 'inv-armed-hint', 'Cliquer pour confirmer'));
      } else if (!on && hint) {
        hint.remove();
      }
    }
  }

  function disarmFusion() {
    if (armedUid == null) return;
    window.clearTimeout(armedTimer);
    armedUid = null;
    applyArmedState();
  }

  function armFusion(uid) {
    armedUid = Number(uid);
    window.clearTimeout(armedTimer);
    armedTimer = window.setTimeout(() => {
      if (armedUid === Number(uid)) {
        armedUid = null;
        applyArmedState();
      }
    }, FUSION_CONFIRM_MS);
    applyArmedState();
  }

  function handleGridClick(event) {
    const cell = event.target.closest?.('.inv-cell');
    if (!cell || !els.inventoryGrid?.contains(cell)) return;

    const uid = Number(cell.dataset.uid);
    if (!fusionOnly) {
      // Jamais de fusion depuis la grille normale : clic = fiche.
      disarmFusion();
      selectItem(uid);
      return;
    }

    const current = state();
    if (!current || !canFuseUid(current, uid)) return;

    if (fusionConfirm) {
      if (armedUid != null && Number(armedUid) === uid) {
        disarmFusion();
        fuseFromGrid(uid, cell);
        return;
      }
      armFusion(uid);
      onAnnounce('Fusion armée. Cliquez à nouveau pour confirmer.');
      return;
    }

    fuseFromGrid(uid, cell);
  }

  function handleGridKeys(event) {
    const cell = event.target.closest?.('.inv-cell');
    if (!cell) return;

    const keys = ['ArrowLeft', 'ArrowRight', 'ArrowUp', 'ArrowDown', 'Home', 'End'];
    if (!keys.includes(event.key)) return;

    const cells = Array.from(els.inventoryGrid.querySelectorAll('.inv-cell'));
    const index = cells.indexOf(cell);
    if (index < 0) return;

    const columns = 6;
    let next = index;
    if (event.key === 'ArrowLeft') next = Math.max(0, index - 1);
    else if (event.key === 'ArrowRight') next = Math.min(cells.length - 1, index + 1);
    else if (event.key === 'ArrowUp') next = Math.max(0, index - columns);
    else if (event.key === 'ArrowDown') next = Math.min(cells.length - 1, index + columns);
    else if (event.key === 'Home') next = 0;
    else if (event.key === 'End') next = cells.length - 1;

    if (next === index) return;
    event.preventDefault();
    cells[next]?.focus();
  }

  function handleEquipSlotClick(event) {
    const slotNode = event.target.closest?.('[data-slot]');
    if (!slotNode) return;
    const slot = slotNode.dataset.slot;
    const uid = equippedUidOf(state(), slot);
    if (uid == null) {
      onAnnounce(`${slotInfo(slot).label} : emplacement vide`);
      return;
    }
    selectItem(uid);
  }

  /* ----------------------------- fiche --------------------------------- */

  function renderStatList(state, item) {
    const list = els.itemDetailStats;
    if (!list) return;
    list.replaceChildren();

    let shown = 0;
    for (const stat of STATS) {
      const value = statValue(item, stat.key);
      if (value === 0) continue;
      shown += 1;
      const row = makeNode('div', '');
      row.appendChild(makeNode('dt', '', stat.label));
      row.appendChild(makeNode('dd', '', statDisplay(stat, value)));
      list.appendChild(row);
    }

    if (shown === 0) {
      const row = makeNode('div', 'is-empty');
      row.appendChild(makeNode('dt', '', 'Bonus'));
      row.appendChild(makeNode('dd', 'muted', 'Aucun'));
      list.appendChild(row);
    }
  }

  function renderCompare(state, item, equipment) {
    const box = els.itemCompare;
    const list = els.itemCompareList;
    if (!box || !list) return;

    const equippedFound = findItem(state, equippedUidOf(state, item.slot));
    if (!equippedFound || Number(equippedFound.uid) === Number(item.uid)) {
      box.hidden = true;
      list.replaceChildren();
      return;
    }

    box.hidden = false;
    setText(
      els.itemCompareName,
      `${itemDisplayName(equippedFound)} (niv. ${Number(equippedFound.level) || 1})`,
    );

    list.replaceChildren();
    let differences = 0;

    for (const stat of STATS) {
      const incoming = statValue(item, stat.key);
      const current = statValue(equippedFound, stat.key);
      const diff = incoming - current;
      if (diff === 0) continue;

      differences += 1;
      const row = makeNode('li', 'cmp-row');
      row.appendChild(makeNode('span', 'cmp-label', stat.label));
      row.appendChild(makeNode('span', 'cmp-value', statDisplay(stat, incoming)));

      const amount = stat.key === 'regen' ? formatDecimal(Math.abs(diff), 1) : formatInt(Math.abs(diff));
      const sign = diff > 0 ? '+' : '−';
      const diffNode = makeNode('span', `cmp-diff ${diff > 0 ? 'diff-pos' : 'diff-neg'}`, `${sign}${amount}`);
      row.appendChild(diffNode);
      list.appendChild(row);
    }

    if (differences === 0) {
      list.appendChild(makeNode('li', 'cmp-row cmp-same', 'Stats identiques'));
    }
  }

  function engineSetResult(current) {
    const fn = engineFn('setBonuses');
    if (!fn) return null;
    try {
      const result = fn(current);
      return result && typeof result === 'object' ? result : null;
    } catch (error) {
      console.warn('[lma] setBonuses a échoué', error);
      return null;
    }
  }

  function renderSetInfo(current, item) {
    const box = els.itemDetailSet;
    if (!box) return;

    if (!item?.setName) {
      box.hidden = true;
      if (els.itemDetailSetBonuses) els.itemDetailSetBonuses.replaceChildren();
      return;
    }

    const setName = String(item.setName);
    const def = setDefinition(setName, getData());
    const counts = equippedSetCounts(current);
    const result = engineSetResult(current);
    const active = Array.isArray(result?.activeSets)
      ? result.activeSets.find((entry) => entry && String(entry.setName) === setName)
      : null;

    const count = Math.max(
      0,
      Math.floor(Number(active?.count ?? counts.get(setName) ?? 0) || 0),
    );
    const tier = Number.isFinite(Number(active?.tier))
      ? Math.max(0, Math.floor(Number(active.tier)))
      : setTierForCount(count);

    box.hidden = false;
    setText(els.itemDetailSetLabel, def?.label || setName);
    setText(
      els.itemDetailSetCount,
      `${count} / 6 équipées · ${tier > 0 ? `palier ${tier * 2} pièces` : 'aucun palier'}`,
    );

    const list = els.itemDetailSetBonuses;
    if (!list) return;
    list.replaceChildren();

    const bonuses = def?.bonuses && typeof def.bonuses === 'object' ? def.bonuses : null;
    if (bonuses) {
      for (const key of ['2', '4', '6']) {
        const text = String(bonuses[key] || '');
        if (!text) continue;
        const reached = count >= Number(key);
        const line = makeNode('li', reached ? 'is-reached' : '', `Palier ${key} — ${text}`);
        list.appendChild(line);
      }
    }

    const cumulative = formatSetBonuses(active?.bonuses);
    if (cumulative) {
      list.appendChild(makeNode('li', 'is-reached', `Cumul actif — ${cumulative}`));
    } else if (!bonuses) {
      list.appendChild(makeNode('li', '', 'Bonus de set indisponibles pour le moment.'));
    }
  }

  function renderDetail(state, items, equipment) {
    if (!els.itemDetailBody || !els.itemDetailEmpty) return;

    const item = findItem(state, selectedUid);
    const gold = Number(state?.gold) || 0;
    const key = `${item ? item.uid : 'none'}#${gridSignature}#${Math.floor(gold)}`;
    if (key === detailKey) return;
    detailKey = key;

    if (!item) {
      els.itemDetailBody.hidden = true;
      els.itemDetailEmpty.hidden = false;
      setText(els.itemDetailEmpty, items.length
        ? 'Sélectionnez un objet pour voir sa fiche.'
        : 'Aucun objet en inventaire pour le moment.');
      return;
    }

    const equipped = isEquipped(state, item);
    const rarity = rarityKeyOf(item.rarity);

    els.itemDetailEmpty.hidden = true;
    els.itemDetailBody.hidden = false;

    if (els.itemDetailGlyph) setIconNode(els.itemDetailGlyph, item.icon, slotInfo(item.slot).glyph);
    setText(els.itemDetailName, itemDisplayName(item));
    if (els.itemDetailName) els.itemDetailName.dataset.rarity = rarity;

    setText(els.itemDetailRarity, rarityLabel(item.rarity));
    if (els.itemDetailRarity) els.itemDetailRarity.dataset.rarity = rarity;
    setText(els.itemDetailSlot, slotInfo(item.slot).label);
    setText(els.itemDetailLevel, `Niv. ${Number(item.level) || 1}`);

    renderStatList(state, item);

    const effect = effectInfo(item.effect, getData());
    if (els.itemDetailEffect) {
      if (effect) {
        els.itemDetailEffect.hidden = false;
        setText(
          els.itemDetailEffect,
          effect.description ? `Effet : ${effect.label} — ${effect.description}` : `Effet : ${effect.label}`,
        );
      } else {
        els.itemDetailEffect.hidden = true;
        setText(els.itemDetailEffect, '');
      }
    }

    renderSetInfo(state, item);

    renderCompare(state, item, equipment);

    setText(els.itemDetailValue, `${formatInt(saleValue(item))} or`);

    if (els.btnEquip) {
      setText(els.btnEquip, equipped ? 'Déséquiper' : 'Équiper');
      els.btnEquip.setAttribute('aria-label', equipped ? `Déséquiper ${item.name}` : `Équiper ${item.name}`);
    }

    if (els.btnFuse) {
      const groupCount = fusionGroupOf(state, item.uid).length;
      const supported = has('fuseItem');
      const canFuse = !equipped && !item.locked && groupCount >= 3 && supported;
      setText(els.btnFuse, `Fusionner (${groupCount}/3)`);
      els.btnFuse.disabled = !canFuse;
      els.btnFuse.title = equipped
        ? 'Déséquipez l’objet avant de le fusionner.'
        : (item.locked
          ? 'Objet verrouillé : déverrouillez-le pour le fusionner.'
          : (supported
            ? `Consomme cet objet et les 2 meilleurs du même emplacement et de même rareté (${groupCount} disponibles).`
            : 'La fusion sera active avec l’intégration du moteur.'));
      els.btnFuse.setAttribute(
        'aria-label',
        `Fusionner ${itemDisplayName(item)} (${groupCount}/3)`,
      );
    }

    if (els.btnSell) {
      setText(els.btnSell, `Vendre (${formatInt(saleValue(item))} or)`);
      els.btnSell.disabled = equipped || Boolean(item.locked);
      els.btnSell.title = equipped
        ? 'Déséquipez l’objet avant de le vendre.'
        : (item.locked ? 'Objet verrouillé : déverrouillez-le pour le vendre.' : '');
      els.btnSell.setAttribute('aria-label', `Vendre ${item.name} pour ${formatInt(saleValue(item))} or`);
    }

    if (els.btnLock) {
      setText(els.btnLock, item.locked ? 'Déverrouiller' : 'Verrouiller');
      const supported = Boolean(lockFunction());
      els.btnLock.disabled = !supported;
      els.btnLock.title = supported ? '' : 'Le verrou sera actif avec l’intégration du moteur.';
      els.btnLock.setAttribute('aria-label', item.locked
        ? `Déverrouiller ${item.name}`
        : `Verrouiller ${item.name}`);
    }
  }

  /* ------------------------------ sets --------------------------------- */

  function buildSetRow(setName, count, activeEntry, data) {
    const def = setDefinition(setName, data);
    const label = String(def?.label || setName);
    const tier = Number.isFinite(Number(activeEntry?.tier))
      ? Math.max(0, Math.floor(Number(activeEntry.tier)))
      : setTierForCount(count);

    const row = makeNode('li', 'set-row');
    row.dataset.set = setName;

    const head = makeNode('div', 'set-row-head');
    head.appendChild(makeNode('span', 'set-row-name', label));
    head.appendChild(makeNode('span', 'set-row-count', `${count} / 6`));
    row.appendChild(head);

    const tierRow = makeNode('div', 'set-tier-row');
    for (const key of [2, 4, 6]) {
      const reached = count >= key;
      const tag = makeNode('span', `set-tier-tag${reached ? ' is-reached' : ''}`, `${key} pièces`);
      tag.title = reached ? 'Palier atteint' : `Encore ${key - count} pièce(s)`;
      tierRow.appendChild(tag);
    }
    row.appendChild(tierRow);

    const bonuses = makeNode('ul', 'set-bonus-list');
    const defBonuses = def?.bonuses && typeof def.bonuses === 'object' ? def.bonuses : null;
    if (defBonuses) {
      for (const key of ['2', '4', '6']) {
        const text = String(defBonuses[key] || '');
        if (!text) continue;
        const reached = count >= Number(key);
        bonuses.appendChild(makeNode('li', reached ? 'is-reached' : '', `Palier ${key} : ${text}`));
      }
    }

    const cumulative = formatSetBonuses(activeEntry?.bonuses);
    if (cumulative) {
      bonuses.appendChild(makeNode('li', 'is-reached', `Cumul du set : ${cumulative}`));
    }
    if (!bonuses.children.length) {
      bonuses.appendChild(makeNode('li', '', 'Bonus de set indisponibles pour le moment.'));
    }
    row.appendChild(bonuses);

    if (tier > 0) row.dataset.tier = String(tier);
    return row;
  }

  function renderSets(current) {
    const list = els.setsList;
    if (!list) return;

    const counts = equippedSetCounts(current);
    const result = engineSetResult(current);
    const activeList = Array.isArray(result?.activeSets) ? result.activeSets : [];
    const activeByName = new Map();
    for (const entry of activeList) {
      if (entry && entry.setName != null) activeByName.set(String(entry.setName), entry);
    }

    const rows = [...counts.entries()]
      .filter(([, count]) => count >= 2)
      .sort((a, b) => {
        if (b[1] !== a[1]) return b[1] - a[1];
        return setLabel(a[0], getData()).localeCompare(setLabel(b[0], getData()), 'fr-FR');
      });

    setText(els.setsCount, `${formatInt(rows.length)} actif${rows.length > 1 ? 's' : ''}`);

    const signature = rows
      .map(([name, count]) => {
        const active = activeByName.get(name);
        const tier = Number.isFinite(Number(active?.tier)) ? Number(active.tier) : setTierForCount(count);
        return `${name}:${count}:${tier}`;
      })
      .join('|');

    if (signature !== setsSignature) {
      setsSignature = signature;
      list.replaceChildren();
      for (const [setName, count] of rows) {
        list.appendChild(buildSetRow(setName, count, activeByName.get(setName), getData()));
      }
    }

    if (els.setsEmpty) els.setsEmpty.hidden = rows.length > 0;
  }

  /* ----------------------------- fusion -------------------------------- */

  function focusableAfterFusion() {
    const cell = els.inventoryGrid?.querySelector('.inv-cell');
    return cell || els.filterFusion || els.tabInventory || null;
  }

  /** Appelle `fuseItem` et rafraîchit l'UI sans dupliquer le journal moteur. */
  function runFusion(uid) {
    const current = state();
    if (!current) return null;

    const fn = engineFn('fuseItem');
    if (!fn) {
      log('Fusion indisponible : le moteur n’expose pas encore fuseItem.');
      return null;
    }

    let fused = null;
    try {
      fused = fn(current, Number(uid), emit);
    } catch (error) {
      console.error('[lma] fuseItem a échoué', error);
      log('Fusion impossible : erreur du moteur.');
      return null;
    }

    if (!fused) return null;

    window.clearTimeout(armedTimer);
    armedUid = null;

    // Le handler 'fuse' de main.js a normalement déjà invalidé/rendu la grille.
    const items = itemsOf(current);
    const equipment = equipmentOf(current);
    if (buildGridSignature(items, equipment) !== gridSignature) {
      invalidate();
      render(performance.now(), true);
    } else {
      updateGridSelection();
      renderDetail(current, items, equipment);
    }
    return fused;
  }

  function fuseFromGrid(uid, cell) {
    const grid = els.inventoryGrid;
    const cells = grid ? Array.from(grid.querySelectorAll('.inv-cell')) : [];
    const index = cells.indexOf(cell);

    const fused = runFusion(uid);
    if (!fused) return;

    // La cellule cliquée a disparu : on garde un focus valide, à la même place.
    const remaining = grid ? Array.from(grid.querySelectorAll('.inv-cell')) : [];
    const target = remaining[Math.min(Math.max(index, 0), remaining.length - 1)]
      || focusableAfterFusion();
    target?.focus?.();
  }

  function setFusionOnly(next) {
    const value = Boolean(next);
    if (value === fusionOnly) return;

    fusionOnly = value;
    if (!value) disarmFusion();

    if (els.filterFusion) {
      els.filterFusion.setAttribute('aria-pressed', String(value));
      els.filterFusion.classList.toggle('is-active', value);
    }

    selectedUid = null;
    detailKey = '';
    invalidate();
    render(performance.now(), true);
    els.filterFusion?.focus?.();
    onAnnounce(value ? 'Filtre Fusion activé.' : 'Filtre Fusion désactivé.');

    if (value) {
      const current = state();
      const fusible = current ? sortItems(itemsOf(current)).filter(
        (item) => canFuseUid(current, item.uid),
      ) : [];
      if (fusible.length === 0) {
        log('Aucun équipement fusionnable : il faut 3 objets du même emplacement ET de la même rareté.', 'neutral');
      }
    }
  }

  function handleFilterClick() {
    setFusionOnly(!fusionOnly);
  }

  function handleConfirmChange() {
    fusionConfirm = Boolean(els.fusionConfirm?.checked);
    writeFusionConfirm(fusionConfirm);
    if (!fusionConfirm) disarmFusion();
    onAnnounce(
      fusionConfirm ? 'Confirmation de fusion activée.' : 'Confirmation de fusion désactivée.',
    );
  }

  function showFusionBanner(item) {
    const banner = els.fusionBanner;
    if (!banner || !item) return;

    setText(els.fusionBannerName, itemDisplayName(item));
    setText(els.fusionBannerRarity, rarityLabel(item.rarity));
    banner.dataset.rarity = rarityKeyOf(item.rarity);
    banner.hidden = false;
    banner.classList.remove('is-visible');
    // Reflow léger pour rejouer l'apparition sur des fusions rapprochées.
    void banner.offsetWidth;
    banner.classList.add('is-visible');

    window.clearTimeout(fusionTimer);
    fusionTimer = window.setTimeout(() => {
      banner.classList.remove('is-visible');
      banner.hidden = true;
    }, reducedMotion?.matches ? 2200 : 2600);
  }

  /* ------------------------- coffre & repos ---------------------------- */

  function chestRemainingMs(state, nowMs) {
    const last = Number(state?.chest?.lastOpenedAt) || 0;
    if (!last) return 0;
    return CHEST_COOLDOWN_MS - (nowMs - last);
  }

  function updateChest(state, nowMs) {
    const remaining = chestRemainingMs(state, nowMs);
    const ready = remaining <= 0;
    const supported = has('openChest');

    const status = ready ? 'Prêt à ouvrir.' : `Prêt dans ${formatCooldown(remaining)}.`;
    if (status !== lastChestStatus) {
      lastChestStatus = status;
      setText(els.chestStatus, status);
    }

    if (els.btnChest) {
      els.btnChest.disabled = !ready || !supported;
      els.btnChest.title = !ready
        ? status
        : (supported ? '' : 'Le coffre sera actif avec l’intégration du moteur.');
    }
  }

  function updateRest(state) {
    const rations = Math.max(0, Math.floor(Number(state?.rations) || 0));
    const supported = has('restAtCamp');
    const hero = state?.hero;
    const hp = Number(hero?.hp) || 0;
    const maxHp = Number(hero?.maxHp) || 0;
    const full = maxHp > 0 && hp >= maxHp;

    if (els.btnRest) {
      els.btnRest.disabled = rations < 2 || full || !supported;
      els.btnRest.title = full
        ? 'Vos PV sont déjà au maximum.'
        : (rations < 2
          ? 'Il faut 2 rations pour se reposer.'
          : (supported ? '' : 'Le repos sera actif avec l’intégration du moteur.'));
    }

    setText(els.hudRations, formatInt(rations));
    setText(els.campRations, formatInt(rations));
  }

  function handleChestClick() {
    const current = state();
    if (!current) return;
    if (chestRemainingMs(current, Date.now()) > 0) return;

    const fn = engineFn('openChest');
    if (!fn) {
      log('Coffre indisponible : le moteur n’expose pas encore openChest.');
      return;
    }

    try {
      const opened = fn(current, getData(), Date.now(), emit);
      if (opened) {
        invalidate();
        render(performance.now(), true);
      }
    } catch (error) {
      console.error('[lma] openChest a échoué', error);
      log('Ouverture du coffre impossible : erreur du moteur.');
    }
  }

  function handleRestClick() {
    const current = state();
    if (!current) return;

    const fn = engineFn('restAtCamp');
    if (!fn) {
      log('Repos indisponible : le moteur n’expose pas encore restAtCamp.');
      return;
    }

    try {
      const rested = fn(current, emit);
      if (rested) {
        invalidate();
        render(performance.now(), true);
      }
    } catch (error) {
      console.error('[lma] restAtCamp a échoué', error);
      log('Repos impossible : erreur du moteur.');
    }
  }

  /* ------------------------- actions objet ----------------------------- */

  function handleEquipClick() {
    const current = state();
    const item = findItem(current, selectedUid);
    if (!item) return;

    if (isEquipped(current, item)) {
      const fn = engineFn('unequipItem');
      if (!fn) {
        log('Déséquipement indisponible : le moteur n’expose pas encore unequipItem.');
        return;
      }
      try {
        const done = fn(current, item.slot, emit);
        if (done) {
          invalidate();
          render(performance.now(), true);
        }
      } catch (error) {
        console.error('[lma] unequipItem a échoué', error);
        log('Déséquipement impossible : erreur du moteur.');
      }
      return;
    }

    const fn = engineFn('equipItem');
    if (!fn) {
      log('Équipement indisponible : le moteur n’expose pas encore equipItem.');
      return;
    }
    try {
      const done = fn(current, Number(item.uid), emit);
      if (done) {
        invalidate();
        render(performance.now(), true);
      }
    } catch (error) {
      console.error('[lma] equipItem a échoué', error);
      log('Équipement impossible : erreur du moteur.');
    }
  }

  function handleSellClick() {
    const current = state();
    const item = findItem(current, selectedUid);
    if (!item) return;

    const fn = engineFn('sellItem');
    if (!fn) {
      log('Vente indisponible : le moteur n’expose pas encore sellItem.');
      return;
    }

    try {
      const sold = fn(current, Number(item.uid), emit);
      if (sold) {
        selectedUid = null;
        invalidate();
        render(performance.now(), true);
      }
    } catch (error) {
      console.error('[lma] sellItem a échoué', error);
      log('Vente impossible : erreur du moteur.');
    }
  }

  /** Le contrat P2 ne définit pas d'export de verrou : on tente les noms
   *  usuels, sans jamais muter l'état depuis l'UI. */
  function lockFunction() {
    const candidates = ['toggleItemLocked', 'toggleItemLock', 'toggleLock', 'setItemLocked', 'lockItem'];
    for (const name of candidates) {
      const fn = engineFn(name);
      if (fn) return { name, fn };
    }
    return null;
  }

  function handleLockClick() {
    const current = state();
    const item = findItem(current, selectedUid);
    if (!item) return;

    const support = lockFunction();
    if (!support) {
      log('Verrou indisponible : le moteur n’expose pas encore d’action de verrou.');
      return;
    }

    try {
      const done = support.name === 'setItemLocked'
        ? support.fn(current, Number(item.uid), !item.locked, emit)
        : support.fn(current, Number(item.uid), emit);
      if (done) {
        invalidate();
        render(performance.now(), true);
      }
    } catch (error) {
      console.error('[lma] verrou a échoué', error);
      log('Verrou impossible : erreur du moteur.');
    }
  }

  function handleFuseClick() {
    const current = state();
    const item = findItem(current, selectedUid);
    if (!item) return;
    if (isEquipped(current, item)) return;
    if (!canFuseUid(current, item.uid)) return;

    const fused = runFusion(item.uid);
    if (fused) {
      selectedUid = null;
      focusableAfterFusion()?.focus?.();
    }
  }

  /* --------------------------- bannière butin -------------------------- */

  function showLootBanner(item) {
    const banner = els.lootBanner;
    if (!banner || !item) return;

    setText(els.lootBannerName, itemDisplayName(item));
    setText(els.lootBannerRarity, rarityLabel(item.rarity));
    banner.dataset.rarity = rarityKeyOf(item.rarity);
    banner.hidden = false;
    banner.classList.remove('is-visible');
    // Reflow léger pour rejouer l'apparition sur des butins rapprochés.
    void banner.offsetWidth;
    banner.classList.add('is-visible');

    window.clearTimeout(lootTimer);
    lootTimer = window.setTimeout(() => {
      banner.classList.remove('is-visible');
      banner.hidden = true;
    }, reducedMotion?.matches ? 2200 : 2600);
  }

  /* ----------------------------- rendu --------------------------------- */

  function invalidate() {
    gridSignature = '';
    detailKey = '';
    setsSignature = '';
  }

  /**
   * Rendu throttlé à 10 Hz. La grille n'est reconstruite que si la signature
   * (objets + équipement + filtre) a changé.
   */
  function render(nowMs = performance.now(), force = false) {
    if (destroyed) return;
    const current = state();
    if (!current) return;

    const now = Number.isFinite(nowMs) ? nowMs : performance.now();
    if (!force && now - lastRenderAt < 100) return;
    lastRenderAt = now;

    const items = itemsOf(current);
    const equipment = equipmentOf(current);

    updateRest(current);
    updateChest(current, Date.now());

    const signature = buildGridSignature(items, equipment);

    if (force || signature !== gridSignature) {
      gridSignature = signature;
      rebuildGrid(current, items, equipment);
      renderEquipped(current, equipment);
      detailKey = '';

      if (selectedUid != null && !findItem(current, selectedUid)) {
        selectedUid = null;
      }
    }

    updateGridSelection();
    renderDetail(current, items, equipment);
    renderSets(current);
  }

  function reset() {
    selectedUid = null;
    gridSignature = '';
    detailKey = '';
    setsSignature = '';
    lastRenderAt = -Infinity;
    lastChestStatus = '';
    cellByUid = new Map();

    fusionOnly = false;
    armedUid = null;
    window.clearTimeout(armedTimer);
    if (els.filterFusion) {
      els.filterFusion.setAttribute('aria-pressed', 'false');
      els.filterFusion.classList.remove('is-active');
    }

    if (els.inventoryGrid) els.inventoryGrid.replaceChildren();
    if (els.setsList) els.setsList.replaceChildren();
    if (els.setsEmpty) els.setsEmpty.hidden = false;
    setText(els.setsCount, '0 actif');
    if (els.itemDetailSet) els.itemDetailSet.hidden = true;
    if (els.itemDetailSetBonuses) els.itemDetailSetBonuses.replaceChildren();
    if (els.inventoryEmpty) {
      els.inventoryEmpty.hidden = true;
      setText(els.inventoryEmpty, EMPTY_INVENTORY);
    }
    if (els.itemDetailBody) els.itemDetailBody.hidden = true;
    if (els.itemDetailEmpty) els.itemDetailEmpty.hidden = false;
    if (els.itemCompare) els.itemCompare.hidden = true;
    if (els.lootBanner) {
      els.lootBanner.hidden = true;
      els.lootBanner.classList.remove('is-visible');
    }
    if (els.fusionBanner) {
      els.fusionBanner.hidden = true;
      els.fusionBanner.classList.remove('is-visible');
    }
    window.clearTimeout(lootTimer);
    window.clearTimeout(fusionTimer);
  }

  function wire() {
    els.inventoryGrid?.addEventListener('click', handleGridClick);
    els.inventoryGrid?.addEventListener('keydown', handleGridKeys);
    els.equipGrid?.addEventListener('click', handleEquipSlotClick);

    els.btnEquip?.addEventListener('click', handleEquipClick);
    els.btnSell?.addEventListener('click', handleSellClick);
    els.btnLock?.addEventListener('click', handleLockClick);
    els.btnFuse?.addEventListener('click', handleFuseClick);

    els.filterFusion?.addEventListener('click', handleFilterClick);
    els.fusionConfirm?.addEventListener('change', handleConfirmChange);

    els.btnChest?.addEventListener('click', handleChestClick);
    els.btnRest?.addEventListener('click', handleRestClick);
  }

  wire();

  return {
    render,
    invalidate,
    reset,
    showLootBanner,
    showFusionBanner,
    selectItem,
    destroy() {
      destroyed = true;
      window.clearTimeout(lootTimer);
      window.clearTimeout(fusionTimer);
      window.clearTimeout(armedTimer);
    },
  };
}
