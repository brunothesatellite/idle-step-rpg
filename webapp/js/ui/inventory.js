/* =========================================================================
   ui/inventory.js — P2 : équipement, inventaire, fiche d'objet, forge,
   coffre, repos et bannière de butin.

   La coquille lit `state` et appelle les actions du moteur ; elle ne mute
   jamais l'état. Les exports P2 sont résolus à l'appel : si le moteur n'est
   pas encore intégré, l'UI reste utilisable et le signale dans le journal.

   Performance : la grille n'est reconstruite que sur changement d'inventaire
   ou d'équipement (signature), au plus à 10 Hz. Les écouteurs sont délégués.
   Aucun innerHTML avec des données : uniquement des nœuds + textContent.
   ========================================================================= */

import { formatInt, formatDecimal } from './hud.js';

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

const EMPTY_SELECT_LABEL = '— Choisir —';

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
  let forgeSignature = '';
  const forgeSelection = { a: null, b: null };
  let cellByUid = new Map();
  let lastRenderAt = -Infinity;
  let lastChestStatus = '';
  let lootTimer = 0;
  let destroyed = false;

  /* ----------------------------- grille -------------------------------- */

  function buildGridSignature(items, equipment) {
    const parts = sortItems(items).map(
      (item) => `${item.uid}:${item.level}:${rarityKeyOf(item.rarity)}:${item.locked ? 1 : 0}`,
    );
    const slots = SLOTS.map((slot) => `${slot.key}=${equipment[slot.key] ?? ''}`).join(',');
    return `${parts.join('|')}#${slots}`;
  }

  function cellLabel(item, equipped) {
    const parts = [
      String(item.name ?? 'Objet'),
      rarityLabel(item.rarity),
      `niveau ${Number(item.level) || 1}`,
      slotInfo(item.slot).label,
    ];
    if (equipped) parts.push('équipé');
    if (item.locked) parts.push('verrouillé');
    return parts.join(', ');
  }

  function buildCell(item, equipped) {
    const rarity = rarityKeyOf(item.rarity);
    const button = document.createElement('button');
    button.type = 'button';
    button.className = 'inv-cell';
    button.dataset.uid = String(item.uid);
    button.dataset.rarity = rarity;
    button.setAttribute('aria-pressed', 'false');
    if (equipped) button.classList.add('is-equipped');
    if (item.locked) button.classList.add('is-locked');
    button.setAttribute('aria-label', cellLabel(item, equipped));
    button.title = cellLabel(item, equipped);

    button.appendChild(makeNode('span', 'inv-glyph', slotInfo(item.slot).glyph));
    button.appendChild(makeNode('span', 'inv-level', String(Number(item.level) || 1)));
    button.appendChild(makeNode('span', 'inv-rarity-tag', rarityInfo(item.rarity).short));
    if (equipped) button.appendChild(makeNode('span', 'inv-equipped', 'E'));
    if (item.locked) button.appendChild(makeNode('span', 'inv-lock', '🔒'));

    return button;
  }

  function rebuildGrid(state, items, equipment) {
    const grid = els.inventoryGrid;
    if (!grid) return;

    grid.replaceChildren();
    cellByUid = new Map();

    const sorted = sortItems(items);
    for (const item of sorted) {
      const equipped = isEquipped(state, item);
      const button = buildCell(item, equipped);
      cellByUid.set(Number(item.uid), button);
      grid.appendChild(button);
    }

    if (els.inventoryEmpty) els.inventoryEmpty.hidden = sorted.length > 0;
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

      if (!item) {
        node.dataset.filled = 'false';
        delete node.dataset.rarity;
        node.setAttribute('aria-label', `${slot.label} : emplacement vide`);
        node.title = `${slot.label} : vide`;
        setText(nameNode, slot.label);
        setText(itemNode, 'Vide');
        continue;
      }

      const rarity = rarityKeyOf(item.rarity);
      const level = Number(item.level) || 1;
      node.dataset.filled = 'true';
      node.dataset.rarity = rarity;
      setText(nameNode, `${slot.label} · ${rarityLabel(rarity)} · niv. ${level}`);
      setText(itemNode, String(item.name ?? 'Objet'));
      node.setAttribute(
        'aria-label',
        `${slot.label} : ${item.name}, ${rarityLabel(rarity)}, niveau ${level}. Cliquer pour examiner.`,
      );
      node.title = `${item.name} — ${rarityLabel(rarity)} · niveau ${level}`;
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
      onAnnounce(`${item.name}, ${rarityLabel(item.rarity)}, niveau ${Number(item.level) || 1}`);
    }
    detailKey = '';
    updateGridSelection();
    renderDetail(state(), itemsOf(state()), equipmentOf(state()));
  }

  function handleGridClick(event) {
    const cell = event.target.closest?.('.inv-cell');
    if (!cell || !els.inventoryGrid?.contains(cell)) return;
    selectItem(Number(cell.dataset.uid));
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
      `${equippedFound.name} (niv. ${Number(equippedFound.level) || 1})`,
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

    if (els.itemDetailGlyph) setText(els.itemDetailGlyph, slotInfo(item.slot).glyph);
    setText(els.itemDetailName, item.name || 'Objet');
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

    renderCompare(state, item, equipment);

    setText(els.itemDetailValue, `${formatInt(saleValue(item))} or`);

    if (els.btnEquip) {
      setText(els.btnEquip, equipped ? 'Déséquiper' : 'Équiper');
      els.btnEquip.setAttribute('aria-label', equipped ? `Déséquiper ${item.name}` : `Équiper ${item.name}`);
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

  /* ----------------------------- forge --------------------------------- */

  function fillForgeSelect(select, items, selected) {
    if (!select) return null;
    select.replaceChildren();

    const placeholder = document.createElement('option');
    placeholder.value = '';
    placeholder.textContent = EMPTY_SELECT_LABEL;
    select.appendChild(placeholder);

    const groups = new Map();
    for (const slot of SLOTS) groups.set(slot.key, []);

    for (const item of sortItems(items)) {
      const slotKey = slotInfo(item.slot).key;
      if (!groups.has(slotKey)) groups.set(slotKey, []);
      groups.get(slotKey).push(item);
    }

    for (const [slotKey, slotItems] of groups) {
      if (slotItems.length === 0) continue;
      const group = document.createElement('optgroup');
      group.label = slotInfo(slotKey).label;
      for (const item of slotItems) {
        const option = document.createElement('option');
        option.value = String(item.uid);
        option.textContent = `${item.name} · niv. ${Number(item.level) || 1} · ${rarityLabel(item.rarity)}`;
        group.appendChild(option);
      }
      select.appendChild(group);
    }

    const wanted = selected == null ? '' : String(selected);
    const exists = wanted !== '' && Array.from(select.options).some((option) => option.value === wanted);
    select.value = exists ? wanted : '';
    return select.value === '' ? null : Number(select.value);
  }

  function rebuildForgeOptions(state, items, equipment) {
    const equippedSet = new Set(
      Object.values(equipment)
        .filter((uid) => uid != null)
        .map((uid) => Number(uid)),
    );
    const available = items.filter((item) => !equippedSet.has(Number(item.uid)));

    forgeSelection.a = fillForgeSelect(els.forgeA, available, forgeSelection.a);
    forgeSelection.b = fillForgeSelect(els.forgeB, available, forgeSelection.b);
    forgeSignature = buildGridSignature(items, equipment);
  }

  function forgeCostFor(a, b) {
    return 60 + 40 * Math.max(Number(a.level) || 1, Number(b.level) || 1);
  }

  function renderForge(state, items) {
    const a = findItem(state, forgeSelection.a);
    const b = findItem(state, forgeSelection.b);
    const gold = Number(state?.gold) || 0;

    let cost = null;
    let hint = 'Choisissez deux objets du même emplacement.';
    let valid = false;

    if (a && b) {
      if (Number(a.uid) === Number(b.uid)) {
        hint = 'Choisissez deux objets différents.';
      } else if (a.slot !== b.slot) {
        hint = 'Les deux objets doivent partager le même emplacement.';
      } else {
        cost = forgeCostFor(a, b);
        if (Math.max(Number(a.level) || 1, Number(b.level) || 1) >= 20) {
          hint = 'Un des objets est déjà au niveau maximum (20).';
        } else if (gold < cost) {
          hint = `Il manque ${formatInt(cost - gold)} or pour cette fusion.`;
        } else if (!has('fuseItems')) {
          hint = 'Forge indisponible : le moteur n’expose pas encore fuseItems.';
        } else {
          valid = true;
          const nextLevel = Math.min(20, Math.max(Number(a.level) || 1, Number(b.level) || 1) + 1);
          hint = `Fusion de ${a.name} et ${b.name} · niveau ${nextLevel} · 90 % de réussite.`;
        }
      }
    }

    setText(els.forgeCost, cost == null ? '—' : `${formatInt(cost)} or`);
    if (els.btnFuse) els.btnFuse.disabled = !valid;
    setText(els.forgeHint, hint);

    // Une forge a pu consommer un objet : la sélection est nettoyée par
    // l'appelant, mais on protège aussi le rendu direct.
    if (forgeSelection.a != null && !findItem(state, forgeSelection.a)) forgeSelection.a = null;
    if (forgeSelection.b != null && !findItem(state, forgeSelection.b)) forgeSelection.b = null;
    return items;
  }

  function handleForgeChange() {
    forgeSelection.a = els.forgeA?.value ? Number(els.forgeA.value) : null;
    forgeSelection.b = els.forgeB?.value ? Number(els.forgeB.value) : null;
    renderForge(state(), itemsOf(state()));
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
    const a = findItem(current, forgeSelection.a);
    const b = findItem(current, forgeSelection.b);
    if (!a || !b || a.slot !== b.slot || Number(a.uid) === Number(b.uid)) return;

    const fn = engineFn('fuseItems');
    if (!fn) {
      log('Forge indisponible : le moteur n’expose pas encore fuseItems.');
      return;
    }

    try {
      const fused = fn(current, Number(a.uid), Number(b.uid), emit);
      if (fused) {
        forgeSelection.a = null;
        forgeSelection.b = null;
        invalidate();
        render(performance.now(), true);
      }
    } catch (error) {
      console.error('[lma] fuseItems a échoué', error);
      log('Fusion impossible : erreur du moteur.');
    }
  }

  /* --------------------------- bannière butin -------------------------- */

  function showLootBanner(item) {
    const banner = els.lootBanner;
    if (!banner || !item) return;

    setText(els.lootBannerName, item.name ?? 'Objet');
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
    forgeSignature = '';
  }

  /**
   * Rendu throttlé à 10 Hz. La grille et les selects de forge ne sont
   * reconstruits que si la signature (objets + équipement) a changé.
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
      rebuildForgeOptions(current, items, equipment);
      detailKey = '';

      if (selectedUid != null && !findItem(current, selectedUid)) {
        selectedUid = null;
      }
    }

    updateGridSelection();
    renderDetail(current, items, equipment);
    renderForge(current, items);
  }

  function reset() {
    selectedUid = null;
    gridSignature = '';
    detailKey = '';
    forgeSignature = '';
    forgeSelection.a = null;
    forgeSelection.b = null;
    lastRenderAt = -Infinity;
    lastChestStatus = '';
    cellByUid = new Map();

    if (els.inventoryGrid) els.inventoryGrid.replaceChildren();
    if (els.inventoryEmpty) els.inventoryEmpty.hidden = true;
    if (els.itemDetailBody) els.itemDetailBody.hidden = true;
    if (els.itemDetailEmpty) els.itemDetailEmpty.hidden = false;
    if (els.itemCompare) els.itemCompare.hidden = true;
    if (els.forgeA) els.forgeA.replaceChildren();
    if (els.forgeB) els.forgeB.replaceChildren();
    if (els.lootBanner) {
      els.lootBanner.hidden = true;
      els.lootBanner.classList.remove('is-visible');
    }
    window.clearTimeout(lootTimer);
  }

  function wire() {
    els.inventoryGrid?.addEventListener('click', handleGridClick);
    els.inventoryGrid?.addEventListener('keydown', handleGridKeys);
    els.equipGrid?.addEventListener('click', handleEquipSlotClick);

    els.btnEquip?.addEventListener('click', handleEquipClick);
    els.btnSell?.addEventListener('click', handleSellClick);
    els.btnLock?.addEventListener('click', handleLockClick);

    els.forgeA?.addEventListener('change', handleForgeChange);
    els.forgeB?.addEventListener('change', handleForgeChange);
    els.btnFuse?.addEventListener('click', handleFuseClick);

    els.btnChest?.addEventListener('click', handleChestClick);
    els.btnRest?.addEventListener('click', handleRestClick);
  }

  wire();

  return {
    render,
    invalidate,
    reset,
    showLootBanner,
    selectItem,
    destroy() {
      destroyed = true;
      window.clearTimeout(lootTimer);
    },
  };
}
