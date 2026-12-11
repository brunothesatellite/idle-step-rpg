/* =========================================================================
   main.js — amorçage de la webapp P1 « La Marche des Âmes »
   Charge les 7 JSON, branche le moteur sur le DOM, fait tourner la boucle
   à pas fixe 20 Hz et pilote les panneaux de la coquille.

   Contrat : la coquille lit `state` et appelle les actions du moteur.
   Elle ne mute jamais l'état elle-même.
   ========================================================================= */

import * as DataLoader from './data/loader.js';
import * as Engine from './game/engine.js';
import * as Save from './game/save.js';

import { createScene } from './ui/scene.js';
import { createHud, formatDecimal, formatInt } from './ui/hud.js';
import { createInput } from './ui/input.js';
import { createFx } from './ui/fx.js';
import { createAudio } from './ui/audio.js';
import { createMusic } from './ui/music.js';
import { createBuffs } from './ui/buffs.js';
import { createConsumables } from './ui/consumables.js';
import {
  createInventory,
  rarityLabel,
} from './ui/inventory.js';

/* -------------------------------------------------------------------------
   Constantes de la coquille (miroir du contrat § 1, pour l'affichage seul)
   ------------------------------------------------------------------------- */

const STEP_MS = 50;
const MAX_FRAME_MS = 250;
const PALIER_LENGTH_M = 100;
const PORTAL_AT_M = 100;
const PORTAL_REVEAL_FROM_M = 60;
const PALIERS = 10;
const FERVEUR_MAX = 100;

const STAFF = Object.freeze({ base: 80, growth: 1.55, max: 10, perLevel: 0.2 });
const SOUL = Object.freeze({ base: 150, growth: 1.45, max: 10, perLevel: 0.1 });

const SAVE_KEY = 'lma.web.save.v1';
const SAVE_BAK_KEY = 'lma.web.save.v1.bak';
const SOUND_KEY = 'lma.web.sound.v1';

const DATA_FILES = [
  'biomes',
  'mobs',
  'bosses',
  'items',
  'consumables',
  'oaths',
  'achievements',
];

/* -------------------------------------------------------------------------
   Références DOM (contrat § 5 + éléments de confort)
   ------------------------------------------------------------------------- */

const $ = (id) => document.getElementById(id);

const els = {
  app: $('app'),

  scene: $('scene'),
  stage: $('stage'),
  hero: $('hero'),
  enemy: $('enemy'),
  enemyName: $('enemy-name'),
  gateVisual: $('gate-visual'),
  progressFill: $('progress-fill'),
  progressText: $('progress-text'),
  heroBar: $('hero-bar'),
  heroHpFill: $('hero-hp-fill'),
  enemyBar: $('enemy-bar'),
  enemyHpFill: $('enemy-hp-fill'),
  log: $('combat-log'),
  fxLayer: $('fx-layer'),
  frenzyBanner: $('frenzy-banner'),
  sceneHint: $('scene-hint'),
  sceneHintRecover: $('scene-hint-recover'),

  palier: $('hud-palier'),
  biome: $('hud-biome'),
  distance: $('hud-distance'),
  steps: $('hud-steps'),
  gold: $('hud-gold'),
  mode: $('hud-mode'),
  clicks: $('hud-clicks'),
  passive: $('hud-passive'),
  deaths: $('hud-deaths'),
  tier: $('hud-tier'),
  ferveur: $('hud-ferveur'),
  ferveurFill: $('ferveur-fill'),
  ferveurMeter: $('ferveur-meter'),
  frenzy: $('hud-frenzy'),
  hudRations: $('hud-rations'),
  buffsStrip: $('buffs-strip'),

  staffBuy: $('buy-staff'),
  staffCost: $('staff-cost'),
  staffDesc: $('staff-desc'),
  soulBuy: $('buy-soul'),
  soulCost: $('soul-cost'),
  soulDesc: $('soul-desc'),

  chestStatus: $('chest-status'),
  btnChest: $('btn-chest'),
  btnRest: $('btn-rest'),
  campRations: $('camp-rations'),

  tabInventory: $('tab-inventory'),
  panelInventory: $('inventory-panel'),
  equipGrid: $('equip-grid'),
  equippedWeapon: $('equipped-weapon'),
  equippedBody: $('equipped-body'),
  equippedHead: $('equipped-head'),
  equippedHands: $('equipped-hands'),
  equippedFeet: $('equipped-feet'),
  equippedTalisman: $('equipped-talisman'),
  inventoryGrid: $('inventory-grid'),
  inventoryCount: $('inventory-count'),
  inventoryEmpty: $('inventory-empty'),
  itemDetailBody: $('item-detail-body'),
  itemDetailEmpty: $('item-detail-empty'),
  itemDetailGlyph: $('item-detail-glyph'),
  itemDetailName: $('item-detail-name'),
  itemDetailRarity: $('item-detail-rarity'),
  itemDetailSlot: $('item-detail-slot'),
  itemDetailLevel: $('item-detail-level'),
  itemDetailStats: $('item-detail-stats'),
  itemDetailEffect: $('item-detail-effect'),
  itemDetailSet: $('item-detail-set'),
  itemDetailSetLabel: $('item-detail-set-label'),
  itemDetailSetCount: $('item-detail-set-count'),
  itemDetailSetBonuses: $('item-detail-set-bonuses'),
  itemCompare: $('item-compare'),
  itemCompareName: $('item-compare-name'),
  itemCompareList: $('item-compare-list'),
  itemDetailValue: $('item-detail-value'),
  btnEquip: $('btn-equip'),
  btnSell: $('btn-sell'),
  btnLock: $('btn-lock'),
  btnFuse: $('btn-fuse'),
  filterFusion: $('filter-fusion'),
  fusionConfirm: $('fusion-confirm'),
  lootBanner: $('loot-banner'),
  lootBannerName: $('loot-banner-name'),
  lootBannerRarity: $('loot-banner-rarity'),
  consumableBanner: $('consumable-banner'),
  consumableBannerName: $('consumable-banner-name'),
  consumableBannerCount: $('consumable-banner-count'),
  fusionBanner: $('fusion-banner'),
  fusionBannerName: $('fusion-banner-name'),
  fusionBannerRarity: $('fusion-banner-rarity'),
  repliBanner: $('repli-banner'),

  gatePanel: $('gate-panel'),
  gatePass: $('gate-pass'),
  gateFarm: $('gate-farm'),
  gateCamp: $('gate-camp'),

  btnSound: $('btn-sound'),
  btnSave: $('btn-save'),
  btnExport: $('btn-export'),
  btnImport: $('btn-import'),
  fileImport: $('file-import'),
  btnReset: $('btn-reset'),

  tabCamp: $('tab-camp'),
  tabAide: $('tab-aide'),
  panelCamp: $('panel-camp'),
  panelAide: $('panel-aide'),
  btnGoCamp: $('btn-go-camp'),

  setsCount: $('sets-count'),
  setsList: $('sets-list'),
  setsEmpty: $('sets-empty'),
  consumablesCount: $('consumables-count'),
  consumablesList: $('consumables-list'),
  consumablesEmpty: $('consumables-empty'),

  endScreen: $('end-screen'),
  endStats: $('end-stats'),
  endRestart: $('end-restart'),

  srStatus: $('sr-status'),
  loadError: $('load-error'),
  loadErrorText: $('load-error-text'),
};

/* -------------------------------------------------------------------------
   État de session de la coquille
   ------------------------------------------------------------------------- */

let data = null;
let state = null;

let audio = null;
let music = null;
let fx = null;
let scene = null;
let hud = null;
let inventory = null;
let consumables = null;
let buffs = null;

let running = false;
let endShown = false;
let loadedFromSave = false;
let sessionClicks = 0;

let lastLogText = '';
let lastLogAt = -Infinity;
let skipNextLogPattern = null;
let repliTimer = 0;

let lastFrame = 0;
let accumulator = 0;
let lastAutosave = 0;
let lastShopAt = -Infinity;
let lastMusicPalier = null;

const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)');

/* -------------------------------------------------------------------------
   Utilitaires
   ------------------------------------------------------------------------- */

function clampInt(value, min, max) {
  const n = Math.floor(Number(value) || 0);
  return Math.min(max, Math.max(min, n));
}

function formatMeters(value) {
  const meters = Number(value) || 0;
  return formatDecimal(meters, meters < 1 ? 2 : 1);
}

function formatDuration(ms) {
  const totalSeconds = Math.max(0, Math.round((Number(ms) || 0) / 1000));
  const minutes = Math.floor(totalSeconds / 60);
  const seconds = totalSeconds % 60;
  return minutes > 0
    ? `${minutes} min ${String(seconds).padStart(2, '0')} s`
    : `${seconds} s`;
}

function makeSeed() {
  return Math.floor(Math.random() * 0x7fffffff);
}

function safeGetItem(key) {
  try {
    return localStorage.getItem(key);
  } catch {
    return null;
  }
}

function safeSetItem(key, value) {
  try {
    localStorage.setItem(key, value);
    return true;
  } catch (error) {
    console.warn('[lma] localStorage indisponible', error);
    return false;
  }
}

function safeRemoveItem(key) {
  try {
    localStorage.removeItem(key);
  } catch {
    /* stockage indisponible : rien à faire */
  }
}

function requireEngine(name) {
  const fn = Engine[name];
  if (typeof fn !== 'function') {
    throw new Error(`Export moteur manquant : ${name}`);
  }
  return fn;
}

function titleCaseBiome(name) {
  const smallWords = new Set(['de', 'du', 'des', 'la', 'le', 'les', 'et']);
  return String(name ?? '')
    .toLocaleLowerCase('fr-FR')
    .split(/\s+/)
    .filter(Boolean)
    .map((word, index) => {
      if (index > 0 && smallWords.has(word)) return word;
      return word.replace(/^\p{L}/u, (letter) => letter.toLocaleUpperCase('fr-FR'));
    })
    .join(' ');
}

/* -------------------------------------------------------------------------
   Données
   ------------------------------------------------------------------------- */

function normalizeData(result) {
  if (!result || typeof result !== 'object') return result;
  if (result.data && typeof result.data === 'object') return result.data;
  return result;
}

async function loadGameData() {
  const candidates = ['loadData', 'loadAll', 'load', 'loadGameData', 'fetchData', 'default'];

  for (const key of candidates) {
    const fn = DataLoader[key];
    if (typeof fn !== 'function') continue;
    try {
      const result = normalizeData(await fn());
      if (result && typeof result === 'object') return result;
    } catch (error) {
      console.warn(`[lma] DataLoader.${key} a échoué`, error);
    }
  }

  // Repli défensif : fetch direct des 7 JSON, avec les chemins exacts.
  const entries = await Promise.all(DATA_FILES.map(async (name) => {
    const url = new URL(`./data/${name}.json`, import.meta.url);
    const response = await fetch(url, { cache: 'no-cache' });
    if (!response.ok) {
      throw new Error(`${name}.json : HTTP ${response.status}`);
    }
    return [name, await response.json()];
  }));

  return Object.fromEntries(entries);
}

function biomeList() {
  const biomes = data?.biomes;
  if (Array.isArray(biomes)) return biomes;
  if (Array.isArray(biomes?.biomes)) return biomes.biomes;
  return [];
}

function biomeForPalier(palier) {
  const list = biomeList();
  let found = null;
  for (const item of list) {
    if (!item) continue;
    const from = Number(item.fromFloor) || 1;
    if (from <= palier) found = item;
  }
  return found;
}

function currentBiomeName() {
  const biome = biomeForPalier(Number(state?.palier) || 1);
  const name = biome?.name || 'Cryptes de Vael';
  return titleCaseBiome(name);
}

function logDataLoad() {
  if (!data) return;
  const loaded = DATA_FILES.filter((name) => data[name] != null);
  console.info(`[lma] données chargées : ${loaded.length}/${DATA_FILES.length}`, loaded);
}

/* -------------------------------------------------------------------------
   Création / chargement de la partie
   ------------------------------------------------------------------------- */

function createNewState() {
  const createGame = requireEngine('createGame');
  return createGame({ data, seed: makeSeed(), now: Date.now() });
}

function backupCorruptSave(raw) {
  if (!raw) return;
  if (safeGetItem(SAVE_BAK_KEY)) return;
  safeSetItem(SAVE_BAK_KEY, raw);
}

function loadOrCreateState() {
  // Le module de sauvegarde gère les deux slots (principal puis .bak).
  if (typeof Save.loadFromStorage === 'function') {
    try {
      const loaded = Save.loadFromStorage();
      if (loaded && typeof loaded === 'object') {
        loadedFromSave = true;
        return loaded;
      }
    } catch (error) {
      console.warn('[lma] loadFromStorage a échoué', error);
    }
  }

  const raw = safeGetItem(SAVE_KEY);
  if (!raw) return createNewState();

  let parsed = null;
  try {
    parsed = JSON.parse(raw);
  } catch (error) {
    console.warn('[lma] sauvegarde illisible', error);
    backupCorruptSave(raw);
    return createNewState();
  }

  if (!parsed || typeof parsed !== 'object') {
    backupCorruptSave(raw);
    return createNewState();
  }

  const save = parsed.state && typeof parsed.state === 'object'
    ? parsed
    : { version: parsed.version ?? 1, state: parsed };

  const loadFn = typeof Engine.loadSave === 'function'
    ? Engine.loadSave
    : (typeof Save.loadSave === 'function' ? Save.loadSave : null);

  if (!loadFn) return createNewState();

  try {
    const loaded = loadFn({ data, save });
    if (loaded && typeof loaded === 'object') {
      loadedFromSave = true;
      return loaded;
    }
  } catch (error) {
    console.warn('[lma] loadSave a refusé la sauvegarde', error);
    backupCorruptSave(raw);
  }

  return createNewState();
}

function buildSavePayload() {
  if (!state) return null;

  const serialize = typeof Save.serialize === 'function'
    ? Save.serialize
    : (typeof Engine.serialize === 'function' ? Engine.serialize : null);

  if (serialize) {
    try {
      const payload = serialize(state);
      if (payload && typeof payload === 'object') return payload;
    } catch (error) {
      console.warn('[lma] serialize a échoué, repli local', error);
    }
  }

  return { version: Number(state.version) || 1, state };
}

function saveNow(reason = 'manual') {
  if (!state) return false;

  // Le module de sauvegarde gère l'écriture et le slot de secours.
  if (typeof Save.saveToStorage === 'function') {
    try {
      const ok = Save.saveToStorage(state);
      if (!ok && reason === 'manual' && hud) {
        hud.log('Sauvegarde impossible : stockage local indisponible.', 'danger');
      }
      return ok;
    } catch (error) {
      console.warn('[lma] saveToStorage a échoué, repli local', error);
    }
  }

  const payload = buildSavePayload();
  if (!payload) return false;

  try {
    const ok = safeSetItem(SAVE_KEY, JSON.stringify(payload));
    if (!ok && reason === 'manual' && hud) {
      hud.log('Sauvegarde impossible : stockage local indisponible.', 'danger');
    }
    return ok;
  } catch (error) {
    console.warn('[lma] sauvegarde impossible', error);
    if (reason === 'manual' && hud) {
      hud.log('Sauvegarde impossible.', 'danger');
    }
    return false;
  }
}

/* -------------------------------------------------------------------------
   Valeurs dérivées (affichage uniquement, avec repli)
   ------------------------------------------------------------------------- */

function safeMetersPerClick() {
  const staffLevel = clampInt(state?.staffLevel, 0, STAFF.max);
  const fallback = Math.min(5, 1 + STAFF.perLevel * staffLevel);
  if (typeof Engine.metersPerClick !== 'function') return fallback;
  try {
    const value = Number(Engine.metersPerClick(state));
    return Number.isFinite(value) ? value : fallback;
  } catch {
    return fallback;
  }
}

function safePassiveMetersPerSecond() {
  const soulLevel = clampInt(state?.soulLevel, 0, SOUL.max);
  const fallback = SOUL.perLevel * soulLevel;
  if (typeof Engine.passiveMetersPerSecond !== 'function') return fallback;
  try {
    const value = Number(Engine.passiveMetersPerSecond(state));
    return Number.isFinite(value) ? value : fallback;
  } catch {
    return fallback;
  }
}

function hudExtras() {
  const clickCount = Number.isFinite(state?.totalClicks) ? state.totalClicks : sessionClicks;
  return {
    biome: currentBiomeName(),
    clicks: clickCount,
    passive: safePassiveMetersPerSecond(),
  };
}

/* -------------------------------------------------------------------------
   Boutique du camp
   ------------------------------------------------------------------------- */

function staffCost(level) {
  if (level >= STAFF.max) return Infinity;
  return Math.round(STAFF.base * (STAFF.growth ** level));
}

function soulCost(level) {
  if (level >= SOUL.max) return Infinity;
  return Math.round(SOUL.base * (SOUL.growth ** level));
}

function setText(node, value) {
  if (node && node.textContent !== String(value)) {
    node.textContent = String(value);
  }
}

function updateShop(nowMs = performance.now(), force = false) {
  if (!state) return;
  if (!force && nowMs - lastShopAt < 150) return;
  lastShopAt = nowMs;

  const gold = Number(state.gold) || 0;

  const staffLevel = clampInt(state.staffLevel, 0, STAFF.max);
  const staffMaxed = staffLevel >= STAFF.max;
  const staffPrice = staffCost(staffLevel);

  setText(els.staffCost, staffMaxed ? 'Niveau max' : `${formatInt(staffPrice)} or`);
  setText(
    els.staffDesc,
    staffMaxed
      ? `+${formatDecimal(safeMetersPerClick(), 1)} m par clic · niveau max`
      : `+${formatDecimal(STAFF.perLevel, 1)} m par clic · niveau ${staffLevel} / ${STAFF.max}`,
  );
  if (els.staffBuy) els.staffBuy.disabled = staffMaxed || gold < staffPrice;

  const soulLevel = clampInt(state.soulLevel, 0, SOUL.max);
  const soulMaxed = soulLevel >= SOUL.max;
  const soulPrice = soulCost(soulLevel);

  setText(els.soulCost, soulMaxed ? 'Niveau max' : `${formatInt(soulPrice)} or`);
  setText(
    els.soulDesc,
    soulMaxed
      ? `+${formatDecimal(safePassiveMetersPerSecond(), 1)} m/s · niveau max`
      : `+${formatDecimal(SOUL.perLevel, 1)} m/s passif · niveau ${soulLevel} / ${SOUL.max}`,
  );
  if (els.soulBuy) els.soulBuy.disabled = soulMaxed || gold < soulPrice;
}

function attemptPurchase(item) {
  if (!state) return;
  if (typeof Engine.buyUpgrade !== 'function') {
    hud?.log('Achat indisponible pour le moment.', 'danger');
    return;
  }

  try {
    const bought = Engine.buyUpgrade(state, item, emit);
    if (bought) {
      updateShop(performance.now(), true);
      hud.updateBars(state, performance.now());
    }
  } catch (error) {
    console.error('[lma] buyUpgrade a échoué', error);
    hud?.log('Achat impossible : erreur du moteur.', 'danger');
  }
}

/* -------------------------------------------------------------------------
   Événements du moteur → journal, FX, audio, annonces
   ------------------------------------------------------------------------- */

function itemLabel(item) {
  if (item === 'soul') return 'Âme errante';
  if (item === 'staff') return 'Bâton de marche';
  return String(item ?? 'Amélioration');
}

/** Petite bannière de repli, sans reprendre le style de la frénésie. */
function showRepliBanner() {
  if (!els.repliBanner) return;
  els.repliBanner.hidden = false;
  els.repliBanner.classList.remove('is-visible');
  void els.repliBanner.offsetWidth;
  els.repliBanner.classList.add('is-visible');
  window.clearTimeout(repliTimer);
  repliTimer = window.setTimeout(() => {
    els.repliBanner.hidden = true;
    els.repliBanner.classList.remove('is-visible');
  }, 1600);
}

function emit(type, payload = {}) {
  const safePayload = payload && typeof payload === 'object' ? payload : {};

  /** Évite de doubler un message que le moteur vient de journaliser. */
  function recentlyLogged(pattern, windowMs = 900) {
    return performance.now() - lastLogAt < windowMs && pattern.test(lastLogText);
  }

  /** Journal différé : le moteur émet `log` dans le même tour, on vérifie après. */
  function logLater(pattern, text, tone) {
    queueMicrotask(() => {
      if (!recentlyLogged(pattern, 1200)) hud?.log(text, tone);
    });
  }

  switch (type) {
    case 'log': {
      const text = String(safePayload.text ?? '');
      if (/critique/i.test(text)) audio?.play('crit');
      if (skipNextLogPattern) {
        const pattern = skipNextLogPattern;
        skipNextLogPattern = null;
        if (pattern.test(text)) {
          // Déjà affiché par l'UI avec la couleur de rareté.
          lastLogText = text;
          lastLogAt = performance.now();
          break;
        }
      }
      lastLogText = text;
      lastLogAt = performance.now();
      hud?.log(text, safePayload.tone ?? 'neutral');
      break;
    }

    case 'encounter':
      if (safePayload.kind === 'boss') {
        hud?.announce(`Gardien : ${safePayload.enemyName ?? 'inconnu'}`);
        audio?.play('boss');
      }
      break;

    case 'victory':
      audio?.play('victory');
      if (safePayload.gold != null) {
        fx?.floatText(`+${formatInt(safePayload.gold)} or`, null, null, 'is-gold');
      }
      break;

    case 'defeat': {
      audio?.play('defeat');
      fx?.shake(true);
      const from = Number(safePayload.from);
      const to = Number(safePayload.to);
      const hasRepli = Number.isFinite(from) && Number.isFinite(to) && to < from;
      if (hasRepli) {
        logLater(/défaite|repli/i, 'Défaite — repli de 20 m.', 'danger');
        hud?.announce('Défaite : repli de 20 m.');
        showRepliBanner();
      }
      break;
    }

    case 'floor':
      hud?.announce(`Palier ${safePayload.palier ?? ''} atteint`);
      audio?.play('floor');
      fx?.banner(`Palier ${safePayload.palier ?? ''}`, 2200);
      break;

    case 'portal':
      audio?.play('portal');
      fx?.banner('Portail', 1800);
      break;

    case 'frenzy':
      audio?.play('frenzy');
      fx?.banner('Frénésie', 1900);
      document.body.classList.add('is-frenzy');
      break;

    case 'frenzyEnd':
      document.body.classList.remove('is-frenzy');
      break;

    case 'purchase':
      audio?.play('upgrade');
      hud?.announce(`${itemLabel(safePayload.item)} — niveau ${safePayload.level ?? ''}`);
      updateShop(performance.now(), true);
      break;

    case 'maxLevel':
      hud?.announce(`${itemLabel(safePayload.item)} : niveau maximum`);
      updateShop(performance.now(), true);
      break;

    case 'loot': {
      const item = safePayload.item;
      if (item) {
        hud?.log(`Butin : ${item.name ?? 'Objet'} (${rarityLabel(item.rarity)})`, item.rarity);
        skipNextLogPattern = /^butin/i;
        inventory?.showLootBanner(item);
        if (item.rarity === 'epic' || item.rarity === 'legendary') {
          hud?.announce(`Butin ${rarityLabel(item.rarity)} : ${item.name ?? 'objet'}`);
        }
        inventory?.invalidate();
        inventory?.render(performance.now(), true);
      }
      break;
    }

    case 'inventoryFull': {
      const item = safePayload.item;
      const gold = Number(safePayload.gold) || 0;
      hud?.log(
        `Inventaire plein : ${item?.name ?? 'objet'} vendu pour ${formatInt(gold)} or.`,
        'gold',
      );
      skipNextLogPattern = /^inventaire plein/i;
      hud?.announce('Inventaire plein : l’objet a été vendu automatiquement.');
      inventory?.invalidate();
      inventory?.render(performance.now(), true);
      break;
    }

    case 'equip':
      inventory?.invalidate();
      inventory?.render(performance.now(), true);
      if (safePayload.item) hud?.announce(`Équipé : ${safePayload.item.name ?? 'objet'}`);
      break;

    case 'unequip':
      inventory?.invalidate();
      inventory?.render(performance.now(), true);
      break;

    case 'sell':
      logLater(
        /vendu|vente/i,
        `Vendu : ${safePayload.item?.name ?? 'objet'} (+${formatInt(safePayload.gold)} or).`,
        'gold',
      );
      inventory?.invalidate();
      inventory?.render(performance.now(), true);
      break;

    case 'fuse': {
      const item = safePayload.item;
      if (!item) break;
      // Le moteur journalise déjà la fusion : on ne duplique pas le message.
      inventory?.showFusionBanner(item);
      hud?.announce(`Fusion — ${item.name ?? 'objet'} (${rarityLabel(item.rarity)})`);
      audio?.play('upgrade');
      inventory?.invalidate();
      inventory?.render(performance.now(), true);
      break;
    }

    case 'chest': {
      const item = safePayload.item;
      const gold = Number(safePayload.gold) || 0;
      logLater(
        /coffre/i,
        `Coffre : +${formatInt(gold)} or${item ? ` et ${item.name ?? 'un objet'}` : ''}.`,
        'gold',
      );
      hud?.announce(`Coffre ouvert : +${formatInt(gold)} or.`);
      if (item) inventory?.showLootBanner(item);
      audio?.play('chest');
      inventory?.invalidate();
      inventory?.render(performance.now(), true);
      break;
    }

    case 'rest': {
      const healed = Math.max(0, Math.round(Number(safePayload.healed) || 0));
      logLater(
        /repos|soin/i,
        `Repos : +${formatInt(healed)} PV${safePayload.rations != null ? ` · ${formatInt(safePayload.rations)} rations restantes` : ''}.`,
        'good',
      );
      hud?.announce(`Repos : +${formatInt(healed)} PV.`);
      audio?.play('consume');
      inventory?.render(performance.now(), true);
      break;
    }

    case 'rations':
      inventory?.render(performance.now(), true);
      break;

    case 'save':
      break;

    case 'consumable': {
      const item = safePayload.item;
      consumables?.invalidate();
      consumables?.render(performance.now(), true);
      buffs?.render(performance.now(), true);
      if (item?.name) hud?.announce(`Consommable : ${item.name}`);
      audio?.play('consume');
      break;
    }

    case 'setActive': {
      inventory?.invalidate();
      inventory?.render(performance.now(), true);
      if (Number(safePayload.tier) > 0) {
        hud?.announce(`Set actif : ${safePayload.setName ?? 'set'} (${safePayload.count ?? 0}/6)`);
      }
      break;
    }

    case 'buff':
      buffs?.render(performance.now(), true);
      break;

    case 'lootConsumable': {
      const name = String(safePayload.name ?? safePayload.id ?? 'Consommable');
      const count = Math.max(1, Math.floor(Number(safePayload.count) || 1));
      logLater(
        /consommable|butin/i,
        `Consommable trouvé : ${name} ×${formatInt(count)}.`,
        'good',
      );
      consumables?.showLootBanner({ ...safePayload, name, count });
      consumables?.invalidate();
      consumables?.render(performance.now(), true);
      break;
    }

    case 'end':
      showEndScreen();
      break;

    default:
      // Type inconnu : on ne casse pas la boucle.
      break;
  }
}

/* -------------------------------------------------------------------------
   Clic / pas
   ------------------------------------------------------------------------- */

function doStep(clientX, clientY) {
  if (!state) return;

  audio?.unlock();
  music?.start();

  if (state.mode === 'end') return;

  // Pendant le repli, aucun pas n'est possible : l'UI ne simule rien.
  if (state.mode === 'recover') return;

  if (typeof Engine.clickStep !== 'function') {
    hud?.log('Le moteur n’est pas prêt.', 'danger');
    return;
  }

  const beforeMode = state.mode;
  const beforeDistance = Number(state.distance) || 0;

  try {
    Engine.clickStep(state, data, performance.now(), emit);
  } catch (error) {
    console.error('[lma] clickStep a échoué', error);
    fatal('Le moteur a rencontré une erreur pendant le pas.', error);
    return;
  }

  sessionClicks += 1;

  const moved = (Number(state.distance) || 0) - beforeDistance;
  if (moved > 0.0001) {
    fx?.floatText(`+${formatMeters(moved)} m`, clientX, clientY, '');
  } else if (beforeMode === 'fight' || beforeMode === 'boss' || beforeMode === 'gate') {
    fx?.floatText('+ ferveur', clientX, clientY, 'is-ferveur');
  }

  fx?.shake();
  audio?.play(beforeMode === 'walk' ? 'step' : 'hit');

  hud?.updateBars(state, performance.now());
  scene?.render(state);
  syncUiState();
}

/* -------------------------------------------------------------------------
   Panneaux : portail, fin de partie, onglets
   ------------------------------------------------------------------------- */

function syncUiState() {
  if (!state) return;

  const atGate = state.mode === 'gate';
  if (els.gatePanel) {
    if (atGate && els.gatePanel.hidden) els.gatePanel.hidden = false;
    else if (!atGate && !els.gatePanel.hidden) els.gatePanel.hidden = true;
  }

  const recovering = state.mode === 'recover';
  if (els.sceneHint) els.sceneHint.hidden = recovering;
  if (els.sceneHintRecover) els.sceneHintRecover.hidden = !recovering;

  if (state.mode === 'end' && !endShown) {
    showEndScreen();
  }
}

function renderEndStats() {
  if (!els.endStats || !state) return;

  const rows = [
    ['Temps de marche', formatDuration(state.elapsedMs)],
    ['Clics', formatInt(Number.isFinite(state.totalClicks) ? state.totalClicks : sessionClicks)],
    ['Distance totale', `${formatInt(state.totalDistanceM)} m`],
    ['Pas', formatInt(state.totalSteps)],
    ['Or gagné', `${formatInt(state.goldEarned ?? state.gold)} or`],
    ['Palier atteint', `${state.palier ?? 1} / ${PALIERS}`],
    ['Frénésies', formatInt(state.frenzyCount ?? 0)],
    ['Replis', formatInt(state.deaths ?? 0)],
  ];

  els.endStats.replaceChildren();

  for (const [label, value] of rows) {
    const row = document.createElement('div');
    row.className = 'end-row';

    const left = document.createElement('span');
    left.className = 'end-label';
    left.textContent = label;

    const right = document.createElement('span');
    right.className = 'end-value';
    right.textContent = value;

    row.append(left, right);
    els.endStats.appendChild(row);
  }
}

function showEndScreen() {
  if (endShown || !state) return;
  endShown = true;

  renderEndStats();

  if (els.gatePanel) els.gatePanel.hidden = true;
  if (els.endScreen) els.endScreen.hidden = false;

  document.body.classList.remove('is-frenzy');
  audio?.play('end');
  hud?.announce('Fin des dix paliers.');
  fx?.banner('Fin de la marche', 2200);

  if (els.endRestart) els.endRestart.focus();
}

const TAB_ORDER = Object.freeze(['camp', 'inventaire', 'aide']);

function tabElements(which) {
  if (which === 'inventaire') {
    return { tab: els.tabInventory, panel: els.panelInventory };
  }
  if (which === 'aide') {
    return { tab: els.tabAide, panel: els.panelAide };
  }
  return { tab: els.tabCamp, panel: els.panelCamp };
}

function selectTab(which) {
  const current = TAB_ORDER.includes(which) ? which : 'camp';

  for (const key of TAB_ORDER) {
    const { tab, panel } = tabElements(key);
    const selected = key === current;
    if (tab) tab.setAttribute('aria-selected', String(selected));
    if (panel) panel.hidden = !selected;
  }

  if (current === 'inventaire') {
    inventory?.render(performance.now(), true);
  }
}

function handleTabKeys(event) {
  const keys = ['ArrowLeft', 'ArrowRight', 'Home', 'End'];
  if (!keys.includes(event.key)) return;

  const currentTab = event.currentTarget;
  const currentKey = TAB_ORDER.find((key) => tabElements(key).tab === currentTab) || 'camp';
  let index = TAB_ORDER.indexOf(currentKey);

  if (event.key === 'ArrowLeft') index = (index + TAB_ORDER.length - 1) % TAB_ORDER.length;
  else if (event.key === 'ArrowRight') index = (index + 1) % TAB_ORDER.length;
  else if (event.key === 'Home') index = 0;
  else if (event.key === 'End') index = TAB_ORDER.length - 1;

  event.preventDefault();
  const targetKey = TAB_ORDER[index];
  selectTab(targetKey);
  const target = tabElements(targetKey).tab;
  if (target) {
    target.focus();
    target.setAttribute('aria-selected', 'true');
  }
}

/* -------------------------------------------------------------------------
   Sauvegarde manuelle : export / import / réinitialisation
   ------------------------------------------------------------------------- */

function exportSave() {
  if (!state) return;

  try {
    const text = typeof Save.exportSaveJSON === 'function'
      ? Save.exportSaveJSON(state)
      : JSON.stringify(buildSavePayload(), null, 2);
    const blob = new Blob([text], { type: 'application/json' });
    const url = URL.createObjectURL(blob);

    const link = document.createElement('a');
    const stamp = new Date().toISOString().slice(0, 10);
    link.href = url;
    link.download = `la-marche-des-ames-${stamp}.json`;
    document.body.appendChild(link);
    link.click();
    link.remove();

    window.setTimeout(() => URL.revokeObjectURL(url), 1000);
    hud?.log('Sauvegarde exportée.', 'good');
  } catch (error) {
    console.error('[lma] export impossible', error);
    hud?.log('Export impossible.', 'danger');
  }
}

async function importSaveFile(file) {
  if (!file || !state) return;

  let text;
  try {
    text = await file.text();
  } catch (error) {
    console.error('[lma] lecture du fichier impossible', error);
    hud?.log('Import impossible : fichier illisible.', 'danger');
    return;
  }

  let parsed;
  try {
    parsed = JSON.parse(text);
  } catch {
    hud?.log('Import refusé : JSON invalide.', 'danger');
    return;
  }

  if (!parsed || typeof parsed !== 'object') {
    hud?.log('Import refusé : format inattendu.', 'danger');
    return;
  }

  const save = parsed.state && typeof parsed.state === 'object'
    ? parsed
    : { version: parsed.version ?? 1, state: parsed };

  if (!save.state || typeof save.state !== 'object') {
    hud?.log('Import refusé : état manquant.', 'danger');
    return;
  }

  const loadFn = typeof Engine.loadSave === 'function'
    ? Engine.loadSave
    : (typeof Save.loadSave === 'function' ? Save.loadSave : null);

  if (!loadFn) {
    hud?.log('Import indisponible : moteur non chargé.', 'danger');
    return;
  }

  try {
    const loaded = loadFn({ data, save });
    if (!loaded || typeof loaded !== 'object') {
      throw new Error('état invalide après chargement');
    }

    state = loaded;
    sessionClicks = 0;
    endShown = false;
    accumulator = 0;
    lastFrame = performance.now();

    if (els.endScreen) els.endScreen.hidden = true;
    if (els.gatePanel) els.gatePanel.hidden = true;

    scene?.reset();
    hud?.reset();
    fx?.clear();
    inventory?.reset();
    consumables?.reset();
    buffs?.reset();
    document.body.classList.remove('is-frenzy');

    hud?.log('Sauvegarde importée.', 'good');
    updateShop(performance.now(), true);
    hud?.update(state, performance.now(), hudExtras());
    hud?.updateBars(state, performance.now());
    scene?.render(state);
    inventory?.render(performance.now(), true);
    consumables?.render(performance.now(), true);
    buffs?.render(performance.now(), true);
    syncUiState();
    saveNow('import');
  } catch (error) {
    console.error('[lma] import refusé', error);
    hud?.log('Import refusé : sauvegarde invalide.', 'danger');
  }
}

function restartGame() {
  if (!data) return;

  try {
    state = createNewState();
  } catch (error) {
    fatal('Impossible de créer une nouvelle partie.', error);
    return;
  }

  sessionClicks = 0;
  accumulator = 0;
  lastFrame = performance.now();
  lastAutosave = performance.now();
  lastShopAt = -Infinity;
  endShown = false;
  loadedFromSave = false;

  if (els.endScreen) els.endScreen.hidden = true;
  if (els.gatePanel) els.gatePanel.hidden = true;

  scene?.reset();
  hud?.reset();
  fx?.clear();
  inventory?.reset();
  consumables?.reset();
  buffs?.reset();
  document.body.classList.remove('is-frenzy');

  hud?.log('La marche reprend au premier palier.', 'neutral');
  updateShop(performance.now(), true);
  hud?.update(state, performance.now(), hudExtras());
  hud?.updateBars(state, performance.now());
  scene?.render(state);
  inventory?.render(performance.now(), true);
  consumables?.render(performance.now(), true);
  buffs?.render(performance.now(), true);
  syncUiState();

  els.scene?.focus();
  saveNow('restart');
}

function resetGame() {
  const confirmed = window.confirm(
    'Réinitialiser la partie ? La sauvegarde locale sera effacée et une nouvelle marche commencera.',
  );
  if (!confirmed) return;

  safeRemoveItem(SAVE_KEY);
  safeRemoveItem(SAVE_BAK_KEY);
  restartGame();
}

/* -------------------------------------------------------------------------
   Son
   ------------------------------------------------------------------------- */

function readSoundPreference() {
  const stored = safeGetItem(SOUND_KEY);
  if (stored === '0') return false;
  if (stored === '1') return true;
  return true;
}

function updateSoundButton() {
  if (!els.btnSound || !audio) return;
  const on = audio.isEnabled();
  els.btnSound.textContent = on ? 'Son : activé' : 'Son : coupé';
  els.btnSound.setAttribute('aria-pressed', String(on));
}

function toggleSound() {
  if (!audio) return;
  const next = !audio.isEnabled();
  audio.setEnabled(next);
  music?.setEnabled(next);
  safeSetItem(SOUND_KEY, next ? '1' : '0');
  updateSoundButton();
  if (next) {
    audio.play('purchase');
    music?.start();
  }
}

/* -------------------------------------------------------------------------
   Câblage des contrôles (avant chargement : les handlers vérifient state)
   ------------------------------------------------------------------------- */

function wireUi() {
  els.staffBuy?.addEventListener('click', () => attemptPurchase('staff'));
  els.soulBuy?.addEventListener('click', () => attemptPurchase('soul'));

  els.gatePass?.addEventListener('click', () => {
    if (!state) return;
    if (state.mode !== 'gate') return;
    if (typeof Engine.engageBoss !== 'function') {
      hud?.log('Le portail ne répond pas : moteur non chargé.', 'danger');
      return;
    }
    try {
      Engine.engageBoss(state, data, emit);
    } catch (error) {
      console.error('[lma] engageBoss a échoué', error);
    }
    syncUiState();
  });

  els.gateFarm?.addEventListener('click', () => {
    if (!state || state.mode !== 'gate') return;
    if (typeof Engine.farmFromGate !== 'function') {
      hud?.log('Le retour au palier est indisponible.', 'danger');
      return;
    }
    try {
      Engine.farmFromGate(state, emit);
    } catch (error) {
      console.error('[lma] farmFromGate a échoué', error);
    }
    syncUiState();
  });

  els.gateCamp?.addEventListener('click', () => {
    selectTab('camp');
    hud?.log('Vous campez au seuil. Le portail attend toujours.', 'neutral');
    els.staffBuy?.focus();
  });

  els.btnSave?.addEventListener('click', () => {
    if (saveNow('manual')) hud?.log('Partie sauvegardée.', 'good');
  });

  els.btnExport?.addEventListener('click', exportSave);

  els.btnImport?.addEventListener('click', () => {
    els.fileImport?.click();
  });

  els.fileImport?.addEventListener('change', (event) => {
    const file = event.target.files && event.target.files[0];
    if (file) importSaveFile(file);
    // Permet de réimporter le même fichier plus tard.
    event.target.value = '';
  });

  els.btnReset?.addEventListener('click', resetGame);

  els.tabCamp?.addEventListener('click', () => selectTab('camp'));
  els.tabInventory?.addEventListener('click', () => selectTab('inventaire'));
  els.tabAide?.addEventListener('click', () => selectTab('aide'));
  els.tabCamp?.addEventListener('keydown', handleTabKeys);
  els.tabInventory?.addEventListener('keydown', handleTabKeys);
  els.tabAide?.addEventListener('keydown', handleTabKeys);

  els.btnGoCamp?.addEventListener('click', () => {
    selectTab('camp');
    els.staffBuy?.focus();
  });

  els.btnSound?.addEventListener('click', toggleSound);
  els.endRestart?.addEventListener('click', restartGame);

  createInput({
    scene: els.scene,
    onStep: doStep,
    isEnabled: () => Boolean(state) && state.mode !== 'end',
    onGesture: () => {
      audio?.unlock();
      music?.start();
    },
  });

  // La musique attend une interaction réelle : jamais de lecture au boot.
  const startMusicOnGesture = () => music?.start();
  window.addEventListener('pointerdown', startMusicOnGesture, { once: true });
  window.addEventListener('keydown', startMusicOnGesture, { once: true });
}

/* -------------------------------------------------------------------------
   Erreur visible
   ------------------------------------------------------------------------- */

function fatal(message, error) {
  console.error('[lma]', message, error);

  running = false;

  const detail = error && error.message ? `${message} (${error.message})` : message;
  if (els.loadErrorText) els.loadErrorText.textContent = detail;
  if (els.loadError) els.loadError.hidden = false;
  hud?.log(message, 'danger');
}

/* -------------------------------------------------------------------------
   Boucle : logique 20 Hz, rendu à chaque frame
   ------------------------------------------------------------------------- */

function frame(nowMs) {
  if (!running) return;

  const rawDelta = nowMs - lastFrame;
  const delta = Math.min(MAX_FRAME_MS, Math.max(0, rawDelta));
  lastFrame = nowMs;

  if (!document.hidden && state) {
    accumulator += delta;

    let guard = 0;
    while (accumulator >= STEP_MS && guard < 20) {
      try {
        requireEngine('tick')(state, STEP_MS, data, emit);
      } catch (error) {
        fatal('Le moteur a rencontré une erreur pendant un tick.', error);
        return;
      }
      accumulator -= STEP_MS;
      guard += 1;
    }
  } else {
    accumulator = 0;
  }

  if (state) {
    hud?.updateBars(state, nowMs);
    scene?.render(state);
    hud?.update(state, nowMs, hudExtras());
    updateShop(nowMs);
    inventory?.render(nowMs);
    consumables?.render(nowMs);
    buffs?.render(nowMs);
    syncUiState();

    if (state.palier !== lastMusicPalier) {
      lastMusicPalier = state.palier;
      music?.setBiome(currentBiomeName());
      music?.setPalier(state.palier);
    }

    if (nowMs - lastAutosave >= 10000) {
      lastAutosave = nowMs;
      saveNow('auto');
    }
  }

  requestAnimationFrame(frame);
}

/* -------------------------------------------------------------------------
   Amorçage
   ------------------------------------------------------------------------- */

async function boot() {
  audio = createAudio();
  audio.setEnabled(readSoundPreference());
  music = createMusic();
  music.setEnabled(readSoundPreference());
  updateSoundButton();

  fx = createFx({
    scene: els.scene,
    layer: els.fxLayer,
    banner: els.frenzyBanner,
    reducedMotion,
  });

  scene = createScene({
    els,
    config: {
      palierLength: PALIER_LENGTH_M,
      portalAtM: PORTAL_AT_M,
      revealFromM: PORTAL_REVEAL_FROM_M,
      paliers: PALIERS,
    },
    reducedMotion,
  });

  hud = createHud({
    els,
    config: {
      palierLength: PALIER_LENGTH_M,
      paliers: PALIERS,
      ferveurMax: FERVEUR_MAX,
    },
  });

  inventory = createInventory({
    els,
    getState: () => state,
    getData: () => data,
    engine: Engine,
    emit,
    reducedMotion,
    onAnnounce: (text) => hud?.announce(text),
  });

  consumables = createConsumables({
    els,
    getState: () => state,
    getData: () => data,
    engine: Engine,
    emit,
    reducedMotion,
    onAnnounce: (text) => hud?.announce(text),
  });

  buffs = createBuffs({
    els,
    getState: () => state,
    getData: () => data,
  });

  wireUi();
  selectTab('camp');

  try {
    data = await loadGameData();
    if (!data || typeof data !== 'object') {
      throw new Error('aucune donnée de jeu reçue');
    }
    logDataLoad();
  } catch (error) {
    fatal('Impossible de charger les données du jeu.', error);
    return;
  }

  try {
    state = loadOrCreateState();
  } catch (error) {
    fatal('Impossible de charger ou de créer la partie.', error);
    return;
  }

  if (!state || typeof state !== 'object') {
    fatal('Le moteur a renvoyé un état invalide.');
    return;
  }

  hud.log(
    loadedFromSave
      ? 'Sauvegarde chargée. La marche reprend.'
      : 'Cliquez dans la scène pour faire votre premier pas.',
    loadedFromSave ? 'good' : 'neutral',
  );

  updateShop(performance.now(), true);
  hud.update(state, performance.now(), hudExtras());
  hud.updateBars(state, performance.now());
  scene.warm(state);
  scene.render(state);
  music.setBiome(currentBiomeName());
  music.setPalier(state.palier);
  inventory?.render(performance.now(), true);
  consumables?.render(performance.now(), true);
  buffs?.render(performance.now(), true);
  syncUiState();

  running = true;
  lastFrame = performance.now();
  lastAutosave = lastFrame;
  accumulator = 0;

  requestAnimationFrame(frame);
}

/* -------------------------------------------------------------------------
   Sauvegarde de sécurité
   ------------------------------------------------------------------------- */

document.addEventListener('visibilitychange', () => {
  if (document.hidden) {
    saveNow('visibility');
  } else {
    lastFrame = performance.now();
    accumulator = 0;
  }
});

window.addEventListener('pagehide', () => saveNow('pagehide'));
window.addEventListener('beforeunload', () => saveNow('unload'));

window.addEventListener('error', (event) => {
  // Une erreur de module avant l'amorçage laisse le DOM visible : on informe.
  if (event?.message && els.loadError && els.loadError.hidden) {
    els.loadErrorText.textContent = event.message;
    els.loadError.hidden = false;
  }
});

boot().catch((error) => {
  fatal('Le démarrage de la webapp a échoué.', error);
});
