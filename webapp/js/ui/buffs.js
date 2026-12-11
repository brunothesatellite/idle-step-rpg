/* =========================================================================
   ui/buffs.js — P3.1 : buffs actifs près du HUD de ferveur.

   Lecture seule de `state.buffs`. Mise à jour à 10 Hz : les pastilles ne sont
   reconstruites que si l'ensemble des buffs change ; seuls les compteurs de
   secondes sont réécrits, et uniquement lorsque leur valeur change. Les buffs
   absents de l'état (expirés) disparaissent donc au rendu suivant.
   ========================================================================= */

/** Libellé de repli quand le modèle de consommable n'est pas disponible. */
const EFFECT_LABELS = Object.freeze({
  berserk: 'Rage',
  buff_def: 'Défense',
  buff_vit: 'Hâte',
  buff_crit: 'Critique',
  buff_lifesteal: 'Vol de vie',
  buff_regen: 'Régénération',
  atqPct: 'Attaque',
  damageTakenPct: 'Vulnérabilité',
  damageReduction: 'Réduction',
  vitPct: 'Vitesse',
  crit: 'Critique',
  lifesteal: 'Vol de vie',
  regen: 'Régénération',
});

const EFFECT_DESCRIPTIONS = Object.freeze({
  berserk: 'ATQ augmentée, dégâts subis accrus.',
  buff_def: 'Dégâts subis réduits.',
  buff_vit: 'Vitesse d’attaque augmentée.',
  buff_crit: 'Chance de critique augmentée.',
  buff_lifesteal: 'Une part des dégâts rendue en PV.',
  buff_regen: 'Régénération de PV chaque seconde.',
});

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

function consumableDefinitions(data) {
  const source = data?.consumables;
  const list = Array.isArray(source) ? source : (Array.isArray(source?.consumables) ? source.consumables : []);
  const map = new Map();
  for (const def of list) {
    if (def && def.id != null) map.set(String(def.id), def);
  }
  return map;
}

function buffKey(buff) {
  return String(buff?.id ?? buff?.effect ?? 'buff');
}

function remainingOf(buff) {
  const value = Number(buff?.remainingMs);
  return Number.isFinite(value) && value > 0 ? value : 0;
}

/**
 * @param {{
 *   els: object,
 *   getState: () => object | null,
 *   getData: () => object | null,
 * }} options
 */
export function createBuffs({ els, getState, getData }) {
  const state = () => {
    const value = getState?.();
    return value && typeof value === 'object' ? value : null;
  };

  const chipByKey = new Map();
  let signature = '';
  let lastRenderAt = -Infinity;
  let destroyed = false;

  /** Déduplique par identifiant en gardant la durée restante la plus longue. */
  function activeBuffs(current) {
    const list = Array.isArray(current?.buffs) ? current.buffs : [];
    const byKey = new Map();

    for (const buff of list) {
      if (!buff || typeof buff !== 'object') continue;
      const key = buffKey(buff);
      const remaining = remainingOf(buff);
      if (remaining <= 0) continue;
      const previous = byKey.get(key);
      if (!previous || remaining > previous.remaining) {
        byKey.set(key, { key, buff, remaining });
      }
    }

    return [...byKey.values()].sort((a, b) => b.remaining - a.remaining);
  }

  function nameOf(buff, defs) {
    const def = defs.get(String(buff?.id ?? ''));
    if (def?.name) return String(def.name);
    const effect = String(buff?.effect ?? '');
    return EFFECT_LABELS[effect] || String(buff?.id || 'Buff');
  }

  function buildChip(entry, defs) {
    const { key, buff } = entry;
    const name = nameOf(buff, defs);
    const effect = String(buff?.effect || '');
    const chip = makeNode('span', 'buff-chip');
    chip.dataset.buff = key;
    if (effect) chip.dataset.effect = effect;
    chip.title = [name, EFFECT_DESCRIPTIONS[effect]].filter(Boolean).join(' — ');

    chip.appendChild(makeNode('span', 'buff-chip-name', name));
    chip.appendChild(makeNode('span', 'buff-chip-time', ''));
    return chip;
  }

  function render(nowMs = performance.now(), force = false) {
    if (destroyed) return;
    const current = state();
    const strip = els.buffsStrip;
    if (!current || !strip) return;

    const now = Number.isFinite(nowMs) ? nowMs : performance.now();
    if (!force && now - lastRenderAt < 100) return;
    lastRenderAt = now;

    const defs = consumableDefinitions(getData?.() || null);
    const active = activeBuffs(current);
    const nextSignature = active.map((entry) => entry.key).join('|');

    if (force || nextSignature !== signature) {
      signature = nextSignature;
      chipByKey.clear();
      strip.replaceChildren();
      for (const entry of active) {
        const chip = buildChip(entry, defs);
        chipByKey.set(entry.key, chip);
        strip.appendChild(chip);
      }
    }

    for (const entry of active) {
      const chip = chipByKey.get(entry.key);
      if (!chip) continue;
      const seconds = Math.max(1, Math.ceil(entry.remaining / 1000));
      setText(chip.querySelector('.buff-chip-time'), `${seconds} s`);
    }

    const empty = active.length === 0;
    if (strip.hidden !== empty) strip.hidden = empty;
  }

  function reset() {
    signature = '';
    lastRenderAt = -Infinity;
    chipByKey.clear();
    if (els.buffsStrip) {
      els.buffsStrip.replaceChildren();
      els.buffsStrip.hidden = true;
    }
  }

  return { render, reset, destroy() { destroyed = true; } };
}
