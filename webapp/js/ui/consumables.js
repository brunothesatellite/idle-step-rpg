/* =========================================================================
   ui/consumables.js — P3.1 : section « Consommables » du Camp et bannière
   de consommable trouvé.

   La coquille lit `state.consumables` et appelle `Engine.useConsumable`.
   Elle ne mute jamais l'état. Les lignes ne sont reconstruites que lorsque
   les stocks, le contexte de combat ou les identifiants changent ; sinon un
   simple rendu à 10 Hz rafraîchit les boutons.
   ========================================================================= */

import { formatInt } from './hud.js';
import { setIconNode } from './sprites.js';

/** Icône de repli par effet (aucune image externe n'est requise). */
const ICON_BY_EFFECT = Object.freeze({
  heal_pct: '🧪',
  heal_ferveur: '🌙',
  ferveur: '🍄',
  full_heal: '⚗',
  heal_ration: '🍞',
  berserk: '🔥',
  buff_def: '🛡',
  buff_vit: '⚡',
  damage: '💥',
  buff_lifesteal: '🩸',
  buff_crit: '🎯',
  buff_regen: '🌿',
});

const FALLBACK_ICON = '🎒';
const COMBAT_MODES = new Set(['fight', 'boss']);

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

/** Liste des modèles de consommables, quel que soit l'emballage des données. */
export function consumableList(data) {
  const source = data?.consumables;
  if (Array.isArray(source)) return source.filter(Boolean);
  if (Array.isArray(source?.consumables)) return source.consumables.filter(Boolean);
  return [];
}

function definitionsById(data) {
  const map = new Map();
  for (const def of consumableList(data)) {
    if (def && def.id != null) map.set(String(def.id), def);
  }
  return map;
}

function stockOf(state) {
  const raw = state?.consumables;
  return raw && typeof raw === 'object' ? raw : {};
}

function countOf(stocks, id) {
  const value = Number(stocks?.[id]);
  return Number.isFinite(value) && value > 0 ? Math.floor(value) : 0;
}

function iconFor(def) {
  return ICON_BY_EFFECT[def?.effect] || FALLBACK_ICON;
}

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
export function createConsumables({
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
  const data = () => getData?.() || null;
  const engineFn = (name) => (typeof engine?.[name] === 'function' ? engine[name] : null);

  /** Identifiants déjà possédés : une ligne vidée reste visible et grisée. */
  const seenIds = new Set();
  let signature = '';
  let lastRenderAt = -Infinity;
  let bannerTimer = 0;
  let destroyed = false;

  function log(text, tone = 'danger') {
    try {
      emit('log', { text, tone });
    } catch {
      /* journal indisponible */
    }
  }

  function inCombat(current) {
    return COMBAT_MODES.has(current?.mode);
  }

  function canUse(def, count, current) {
    if (count <= 0) return false;
    if (def?.context === 'combat' && !inCombat(current)) return false;
    return true;
  }

  function disabledReason(def, count, current) {
    if (count <= 0) return 'Stock épuisé.';
    if (def?.context === 'combat' && !inCombat(current)) {
      return 'Utilisable uniquement en combat.';
    }
    return '';
  }

  function buildEntries(current, defs, stocks) {
    for (const [id, value] of Object.entries(stocks)) {
      if (Number(value) > 0) seenIds.add(String(id));
    }

    const entries = [];
    for (const id of seenIds) {
      const def = defs.get(id) || null;
      const count = countOf(stocks, id);
      entries.push({
        id,
        def,
        name: String(def?.name || id),
        description: String(def?.description || ''),
        rarity: String(def?.rarity || 'common'),
        count,
        usable: canUse(def, count, current),
        reason: disabledReason(def, count, current),
        combatOnly: def?.context === 'combat',
      });
    }

    return entries.sort((a, b) => {
      if (a.count !== b.count) return b.count - a.count;
      return a.name.localeCompare(b.name, 'fr-FR');
    });
  }

  function buildSignature(entries) {
    return entries
      .map((e) => `${e.id}:${e.count}:${e.usable ? 1 : 0}:${e.combatOnly ? 1 : 0}`)
      .join('|');
  }

  function buildRow(entry) {
    const row = document.createElement('div');
    row.className = 'cons-row';
    row.dataset.id = entry.id;
    row.dataset.rarity = entry.rarity;
    if (entry.count <= 0) row.classList.add('is-depleted');

    const icon = makeNode('span', 'cons-icon');
    setIconNode(icon, entry.def?.icon, iconFor(entry.def));
    icon.setAttribute('aria-hidden', 'true');

    const info = makeNode('div', 'cons-info');
    const nameLine = makeNode('div', 'cons-name-line');
    nameLine.appendChild(makeNode('span', 'cons-name', entry.name));
    nameLine.appendChild(makeNode('span', 'cons-qty', `×${formatInt(entry.count)}`));
    info.appendChild(nameLine);

    const desc = makeNode('span', 'cons-desc', entry.description);
    info.appendChild(desc);
    if (entry.combatOnly) {
      info.appendChild(makeNode('span', 'cons-context', 'Combat'));
    }

    const button = makeNode('button', 'btn cons-use', 'Utiliser');
    button.type = 'button';
    button.dataset.id = entry.id;
    button.disabled = !entry.usable;
    if (entry.reason) button.title = entry.reason;
    button.setAttribute('aria-label', `Utiliser ${entry.name} (${entry.count} en stock)`);

    row.append(icon, info, button);
    return row;
  }

  function rebuild(current, entries) {
    const list = els.consumablesList;
    if (!list) return;

    list.replaceChildren();
    for (const entry of entries) list.appendChild(buildRow(entry));

    const empty = entries.length === 0;
    if (els.consumablesEmpty) els.consumablesEmpty.hidden = !empty;

    const total = entries.reduce((sum, entry) => sum + entry.count, 0);
    setText(els.consumablesCount, `×${formatInt(total)}`);
  }

  function render(nowMs = performance.now(), force = false) {
    if (destroyed) return;
    const current = state();
    if (!current || !els.consumablesList) return;

    const now = Number.isFinite(nowMs) ? nowMs : performance.now();
    if (!force && now - lastRenderAt < 100) return;
    lastRenderAt = now;

    const defs = definitionsById(data());
    const stocks = stockOf(current);
    const entries = buildEntries(current, defs, stocks);
    const nextSignature = buildSignature(entries);

    if (force || nextSignature !== signature) {
      signature = nextSignature;
      rebuild(current, entries);
    } else {
      // Les boutons peuvent changer d'état sans reconstruction.
      const buttons = els.consumablesList.querySelectorAll('.cons-use');
      for (const button of buttons) {
        const entry = entries.find((item) => item.id === button.dataset.id);
        if (entry) button.disabled = !entry.usable;
      }
    }
  }

  function invalidate() {
    signature = '';
  }

  function handleClick(event) {
    const button = event.target.closest?.('.cons-use');
    if (!button || !els.consumablesList?.contains(button)) return;

    const current = state();
    if (!current) return;

    const id = String(button.dataset.id || '');
    const defs = definitionsById(data());
    const def = defs.get(id) || null;
    const count = countOf(stockOf(current), id);
    if (!canUse(def, count, current)) {
      const reason = disabledReason(def, count, current);
      if (reason) log(reason, 'neutral');
      return;
    }

    const fn = engineFn('useConsumable');
    if (!fn) {
      log('Utilisation indisponible : le moteur n’expose pas encore useConsumable.');
      return;
    }

    try {
      // 4ᵉ argument optionnel (données) : le moteur le fournit normalement via
      // createGame/loadSave ; on l'explicite pour rester robuste au rechargement.
      const used = fn(current, id, emit, getData?.() || null);
      if (used) {
        onAnnounce(`Consommable utilisé : ${def?.name || id}`);
        invalidate();
        render(performance.now(), true);
      }
    } catch (error) {
      console.error('[lma] useConsumable a échoué', error);
      log('Utilisation impossible : erreur du moteur.');
    }
  }

  function showLootBanner(payload = {}) {
    const banner = els.consumableBanner;
    if (!banner) return;

    const defs = definitionsById(data());
    const id = payload.id != null ? String(payload.id) : '';
    const def = defs.get(id) || null;
    const name = String(payload.name || def?.name || 'Consommable');
    const count = Math.max(1, Math.floor(Number(payload.count) || 1));

    setText(els.consumableBannerName, name);
    setText(els.consumableBannerCount, `×${formatInt(count)}`);

    banner.hidden = false;
    banner.classList.remove('is-visible');
    // Reflow léger pour rejouer l'apparition sur des trouvailles rapprochées.
    void banner.offsetWidth;
    banner.classList.add('is-visible');

    window.clearTimeout(bannerTimer);
    bannerTimer = window.setTimeout(() => {
      banner.classList.remove('is-visible');
      banner.hidden = true;
    }, reducedMotion?.matches ? 2200 : 2600);
  }

  function reset() {
    seenIds.clear();
    signature = '';
    lastRenderAt = -Infinity;
    window.clearTimeout(bannerTimer);
    if (els.consumablesList) els.consumablesList.replaceChildren();
    if (els.consumablesEmpty) els.consumablesEmpty.hidden = false;
    setText(els.consumablesCount, '×0');
    if (els.consumableBanner) {
      els.consumableBanner.hidden = true;
      els.consumableBanner.classList.remove('is-visible');
    }
  }

  els.consumablesList?.addEventListener('click', handleClick);

  return {
    render,
    invalidate,
    reset,
    showLootBanner,
    destroy() {
      destroyed = true;
      window.clearTimeout(bannerTimer);
    },
  };
}
