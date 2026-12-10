/* =========================================================================
   ui/hud.js — valeurs HUD à 10 Hz, barres à 20 Hz, journal 4 lignes
   La coquille lit l'état, ne le mute jamais.
   ========================================================================= */

const numberFormat = new Intl.NumberFormat('fr-FR');

const TIERS = Object.freeze([
  { min: 0, name: 'Tison', key: 'tison' },
  { min: 25, name: 'Braise', key: 'braise' },
  { min: 50, name: 'Fournaise', key: 'fournaise' },
  { min: 75, name: 'Tempête', key: 'tempete' },
  { min: 100, name: 'Âme ardente', key: 'ame' },
]);

const MODE_LABELS = Object.freeze({
  walk: 'Marche',
  fight: 'Combat',
  boss: 'Gardien',
  gate: 'Portail',
  recover: 'Repli',
  end: 'Terminé',
});

/** Raretés acceptées comme tonalité de journal (couleur + libellé). */
const RARITY_TONES = new Set(['common', 'uncommon', 'rare', 'epic', 'legendary']);
const LOG_TONES = new Set(['neutral', 'good', 'danger', 'gold']);

export function formatInt(value) {
  const n = Number(value);
  return numberFormat.format(Number.isFinite(n) ? Math.floor(n) : 0);
}

export function formatDecimal(value, digits = 1) {
  const n = Number(value);
  if (!Number.isFinite(n)) return (0).toFixed(digits).replace('.', ',');
  return n.toFixed(digits).replace('.', ',');
}

export function tierOf(ferveur) {
  const value = Number(ferveur) || 0;
  let found = TIERS[0];
  for (const tier of TIERS) {
    if (value >= tier.min) found = tier;
  }
  return found;
}

export function createHud({ els, config }) {
  const palierLength = Number(config?.palierLength) || 100;
  const paliers = Number(config?.paliers) || 10;
  const ferveurMax = Number(config?.ferveurMax) || 100;

  let lastTextAt = -Infinity;
  let lastBarsAt = -Infinity;
  let announceTimer = 0;

  function setText(node, value) {
    if (!node) return;
    const text = String(value ?? '');
    if (node.textContent !== text) node.textContent = text;
  }

  function setBar(node, ratio) {
    if (!node) return;
    const clamped = Math.max(0, Math.min(1, Number(ratio) || 0));
    node.style.transform = `scaleX(${clamped})`;
  }

  /** Barres à 20 Hz, via transform: scaleX(). */
  function updateBars(state, nowMs) {
    if (!state) return;
    if (nowMs - lastBarsAt < 50) return;
    lastBarsAt = nowMs;

    const distance = Math.max(0, Number(state.distance) || 0);
    setBar(els.progressFill, distance / palierLength);
    setBar(els.ferveurFill, (Number(state.ferveur) || 0) / ferveurMax);

    const hero = state.hero;
    setBar(els.heroHpFill, hero ? (Number(hero.hp) || 0) / Math.max(1, Number(hero.maxHp) || 1) : 0);

    const enemy = state.enemy;
    setBar(els.enemyHpFill, enemy ? (Number(enemy.hp) || 0) / Math.max(1, Number(enemy.maxHp) || 1) : 0);
  }

  /** Valeurs HUD à 10 Hz, uniquement si le texte change. */
  function update(state, nowMs, extras = {}) {
    if (!state) return;
    if (nowMs - lastTextAt < 100) return;
    lastTextAt = nowMs;

    const distance = Math.max(0, Number(state.distance) || 0);
    const ferveur = Math.max(0, Number(state.ferveur) || 0);
    const tier = tierOf(ferveur);

    setText(els.palier, `${state.palier ?? 1} / ${paliers}`);
    setText(els.biome, extras.biome || 'Cryptes de Vael');
    setText(els.distance, `${Math.floor(distance)} / ${palierLength} m`);
    setText(els.steps, formatInt(state.totalSteps));
    setText(els.gold, formatInt(state.gold));
    setText(els.mode, MODE_LABELS[state.mode] || state.mode || '—');
    setText(els.clicks, formatInt(extras.clicks ?? 0));
    setText(els.passive, `${formatDecimal(extras.passive ?? 0, 1)} m/s`);
    setText(els.deaths, formatInt(state.deaths ?? 0));

    setText(els.tier, tier.name);
    if (els.tier) els.tier.dataset.tier = tier.key;
    setText(els.ferveur, `${Math.round(Math.min(ferveur, ferveurMax))} / ${ferveurMax}`);
    if (els.ferveurMeter) {
      els.ferveurMeter.setAttribute('aria-valuenow', String(Math.round(Math.min(ferveur, ferveurMax))));
    }

    if (els.frenzy) {
      const frenzy = state.frenzy;
      if (frenzy && frenzy.active) {
        setText(els.frenzy, `Frénésie ${formatDecimal((Number(frenzy.remaining) || 0) / 1000, 1)} s`);
      } else if ((Number(state.frenzyCooldown) || 0) > 0) {
        setText(els.frenzy, `Repos ${Math.ceil((Number(state.frenzyCooldown) || 0) / 1000)} s`);
      } else {
        setText(els.frenzy, '');
      }
    }

    setText(els.progressText, `${Math.floor(distance)} m / ${palierLength} m`);
  }

  /** Journal limité à 4 lignes. textContent uniquement : jamais innerHTML.
   *  `tone` accepte aussi une rareté (ligne colorée par la rareté du butin). */
  function log(text, tone = 'neutral') {
    if (!els.log) return;
    const line = document.createElement('div');
    const isRarity = RARITY_TONES.has(tone);
    const safeTone = isRarity || LOG_TONES.has(tone) ? tone : 'neutral';
    line.className = isRarity
      ? `log-line log-loot rarity-${safeTone}`
      : `log-line log-${safeTone}`;
    line.textContent = String(text ?? '');
    els.log.appendChild(line);

    while (els.log.children.length > 4) {
      const first = els.log.firstElementChild;
      if (!first) break;
      first.remove();
    }
  }

  /** Annonces réservées au palier, au gardien et aux achats (niveau). */
  function announce(text) {
    if (!els.srStatus) return;
    const value = String(text ?? '');
    els.srStatus.textContent = '';
    window.clearTimeout(announceTimer);
    announceTimer = window.setTimeout(() => {
      els.srStatus.textContent = value;
    }, 30);
  }

  function reset() {
    lastTextAt = -Infinity;
    lastBarsAt = -Infinity;
    if (els.log) els.log.replaceChildren();
    if (els.srStatus) els.srStatus.textContent = '';
  }

  return { update, updateBars, log, announce, reset };
}
