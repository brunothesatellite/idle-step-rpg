import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';

import * as engine from '../js/game/engine.js';
import { createRng, mulberry32 } from '../js/core/rng.js';
import { createState } from '../js/game/state.js';
import { heroAttackInterval, passiveMetersPerSecond, soulCost, staffCost } from '../js/game/stats.js';
import {
  SAVE_KEY,
  BACKUP_KEY,
  deserialize,
  serialize,
  saveToStorage,
  loadFromStorage,
  exportSaveJSON,
  importSaveJSON,
} from '../js/game/save.js';

/* ------------------------------------------------------------------ */
/* Données réelles (lecture fs, aucun DOM)                             */
/* ------------------------------------------------------------------ */

const DATA_DIR = new URL('../js/data/', import.meta.url);

function readJson(name) {
  return JSON.parse(readFileSync(new URL(name, DATA_DIR), 'utf8'));
}

const data = {
  biomes: readJson('biomes.json'),
  mobs: readJson('mobs.json'),
  bosses: readJson('bosses.json'),
  items: readJson('items.json'),
  consumables: readJson('consumables.json'),
  oaths: readJson('oaths.json'),
  achievements: readJson('achievements.json'),
};

function recorder() {
  const events = [];
  return {
    events,
    emit(type, payload) {
      events.push({ type, payload });
    },
  };
}

function newGame(seed = 123456) {
  return engine.createGame({ data, seed, now: 0 });
}

/** Résout un combat en tickant à 20 Hz (clics optionnels pour la ferveur). */
function resolveCombat(state, emit, { autoClick = false, maxTicks = 4000 } = {}) {
  let ticks = 0;
  while ((state.mode === 'fight' || state.mode === 'boss' || state.mode === 'recover')
    && ticks < maxTicks) {
    if (autoClick) engine.clickStep(state, data, state.elapsedMs, emit);
    engine.tick(state, 50, data, emit);
    ticks += 1;
  }
  return ticks;
}

/**
 * Clique jusqu'au portail. `resetFerveur` isole la borne des multiplicateurs
 * de combo (un clic = exactement 1 m).
 */
function walkToGate(state, emit, { resetFerveur = true, maxClicks = 250 } = {}) {
  let clicks = 0;
  while (state.mode !== 'gate' && state.mode !== 'end' && clicks < maxClicks) {
    if (resetFerveur) state.ferveur = 0;
    engine.clickStep(state, data, state.elapsedMs, emit);
    clicks += 1;
    if (state.mode === 'fight' || state.mode === 'boss' || state.mode === 'recover') {
      resolveCombat(state, emit);
    }
  }
  return clicks;
}

/* ------------------------------------------------------------------ */
/* § 7 — déterminisme                                                  */
/* ------------------------------------------------------------------ */

test('PRNG : même graine → même suite, et reconstruction par draws', () => {
  const a = createRng(42);
  const b = createRng(42);
  const suiteA = Array.from({ length: 20 }, () => a.next());
  const suiteB = Array.from({ length: 20 }, () => b.next());
  assert.deepEqual(suiteA, suiteB);

  const again = createRng(42, 10);
  for (let i = 0; i < 10; i += 1) again.next();
  const ref = createRng(42, 20);
  assert.equal(again.next(), ref.next());

  const classic = mulberry32(7);
  assert.equal(typeof classic(), 'number');
});

test('deux parties même graine → états identiques', () => {
  const run = () => {
    const state = newGame(98765);
    const { emit } = recorder();
    for (let i = 0; i < 60; i += 1) {
      state.ferveur = 0;
      engine.clickStep(state, data, state.elapsedMs, emit);
      if (state.mode === 'fight' || state.mode === 'boss' || state.mode === 'recover') {
        resolveCombat(state, emit);
      }
    }
    return state;
  };

  assert.deepEqual(run(), run());
});

test('ferveur : bonus de régularité 120–350 ms, malus spam et clic isolé', () => {
  const state = newGame();
  const { emit } = recorder();

  engine.clickStep(state, data, 0, emit);       // pas d'intervalle précédent
  assert.equal(state.ferveur, 1);

  engine.clickStep(state, data, 200, emit);     // rythme régulier
  assert.equal(state.ferveur, 2.25);

  engine.clickStep(state, data, 250, emit);     // 50 ms → spam
  assert.equal(state.ferveur, 2.75);

  engine.clickStep(state, data, 1200, emit);    // 950 ms → clic isolé
  assert.equal(state.ferveur, 3.25);
});

/* ------------------------------------------------------------------ */
/* § 7 — état et sauvegarde                                            */
/* ------------------------------------------------------------------ */

test('création d’état : valeurs par défaut du contrat', () => {
  const state = newGame();
  assert.equal(state.version, 4); // schéma v4 (sets, consommables, buffs)
  assert.equal(state.palier, 1);
  assert.equal(state.distance, 0);
  assert.equal(state.nextEncounterM, 20);
  assert.equal(state.gold, 250);
  assert.equal(state.mode, 'walk');
  assert.equal(state.staffLevel, 0);
  assert.equal(state.soulLevel, 0);
  assert.equal(state.hero.hp, state.hero.maxHp);
  assert.equal(typeof state.rngDraws, 'number');
});

test('sauvegarde → rechargement → état identique', () => {
  const state = newGame(555);
  const { emit } = recorder();
  for (let i = 0; i < 25; i += 1) {
    engine.clickStep(state, data, state.elapsedMs, emit);
    if (state.mode === 'fight' || state.mode === 'boss' || state.mode === 'recover') {
      engine.tick(state, 50, data, emit);
    }
  }
  engine.buyUpgrade(state, 'staff', emit);

  const reloaded = deserialize(serialize(state));
  assert.deepEqual(reloaded, state);

  const viaLoad = engine.loadSave({ data, save: serialize(state) });
  assert.deepEqual(viaLoad, state);
});

test('import/export JSON : validation, jamais eval', () => {
  const state = newGame(77);
  const text = exportSaveJSON(state);
  assert.deepEqual(importSaveJSON(text), state);

  assert.equal(importSaveJSON('{ ceci n’est pas du JSON'), null);
  assert.equal(importSaveJSON('{"version":1,"state":{"seed":1}}'), null);
  assert.equal(importSaveJSON('{"version":99,"state":{}}'), null);
});

class MemoryStorage {
  constructor() {
    this.map = new Map();
  }
  getItem(key) {
    return this.map.has(key) ? this.map.get(key) : null;
  }
  setItem(key, value) {
    this.map.set(key, String(value));
  }
  removeItem(key) {
    this.map.delete(key);
  }
}

test('localStorage : slot principal, backup, absence sans crash', () => {
  const storage = new MemoryStorage();
  const first = newGame(1);
  first.gold = 111;
  assert.equal(saveToStorage(first, storage), true);

  const second = newGame(2);
  second.gold = 222;
  assert.equal(saveToStorage(second, storage), true);
  assert.ok(storage.getItem(BACKUP_KEY));

  // Slot principal corrompu → le backup doit prendre le relais.
  storage.setItem(SAVE_KEY, '{corrompu');
  const recovered = loadFromStorage(storage);
  assert.ok(recovered);
  assert.equal(recovered.gold, 111);

  // Environnement sans localStorage.
  assert.equal(saveToStorage(second, null), false);
  assert.equal(loadFromStorage(null), null);
  assert.equal(loadFromStorage(new MemoryStorage()), null);
});

/* ------------------------------------------------------------------ */
/* § 7 — marche, rencontres, portail                                   */
/* ------------------------------------------------------------------ */

test('100 clics atteignent le portail à 100 m', () => {
  const state = newGame();
  const { emit } = recorder();
  const clicks = walkToGate(state, emit);

  assert.equal(clicks, 100);
  assert.equal(state.mode, 'gate');
  assert.equal(state.distance, 100);
  assert.equal(state.portalPassed, false);
  assert.equal(state.totalSteps, 1000);
});

test('4 rencontres à 20/40/60/80, portail à 100, gardien immédiat', () => {
  const state = newGame();
  const positions = [];
  const emit = (type, payload) => {
    if (type === 'encounter' || type === 'portal') {
      positions.push({ type, kind: payload.kind, distance: state.distance });
    }
  };

  walkToGate(state, emit);
  assert.deepEqual(
    positions.filter((entry) => entry.type === 'encounter').map((entry) => entry.distance),
    [20, 40, 60, 80],
  );
  assert.ok(positions.some((entry) => entry.type === 'portal' && entry.distance === 100));

  positions.length = 0;
  assert.equal(engine.engageBoss(state, data, emit), true);
  assert.equal(state.mode, 'boss');
  assert.equal(state.distance, 100);
  assert.deepEqual(positions.map((entry) => entry.type), ['encounter']);
  assert.equal(positions[0].kind, 'boss');
});

test('victoire du gardien : palier +1, distance 0', () => {
  const state = newGame(2024);
  const { emit } = recorder();
  walkToGate(state, emit);
  engine.engageBoss(state, data, emit);
  resolveCombat(state, emit, { autoClick: true });

  assert.equal(state.palier, 2);
  assert.equal(state.distance, 0);
  assert.equal(state.mode, 'walk');
  assert.equal(state.portalPassed, false);
  assert.equal(state.nextEncounterM, 20);
  assert.ok(state.gold > 250);
});

test('farmer : distance 0, portail non franchi', () => {
  const state = newGame();
  const { emit } = recorder();
  walkToGate(state, emit);
  assert.equal(state.mode, 'gate');

  assert.equal(engine.farmFromGate(state, emit), true);
  assert.equal(state.mode, 'walk');
  assert.equal(state.distance, 0);
  assert.equal(state.portalPassed, false);
  assert.equal(state.nextEncounterM, 20);
  assert.equal(engine.farmFromGate(state, emit), false);
});

test('après le gardien du palier 10 : mode end + événement end', () => {
  const state = newGame();
  const { events, emit } = recorder();

  // Mise en scène directe d'un gardien du palier 10 à 1 PV.
  state.palier = 10;
  state.distance = 100;
  state.portalPassed = true;
  state.nextEncounterM = 100;
  state.mode = 'boss';
  state.pendingKind = 'boss';
  state.hero.atq = 1000;
  state.heroAtkTimer = 0;
  state.enemyAtkTimer = 100000;
  state.enemy = {
    id: 'test-boss', name: 'Gardien test', icon: 'mon/bone_dragon.png',
    maxHp: 1, hp: 1, atq: 1, intervalMs: 100000,
  };

  engine.tick(state, 50, data, emit);

  assert.equal(state.mode, 'end');
  assert.ok(events.some((entry) => entry.type === 'end'));
});

/* ------------------------------------------------------------------ */
/* § 7 — camp                                                          */
/* ------------------------------------------------------------------ */

test('achats bâton / âme : coût, plafond, effets', () => {
  const state = newGame();
  const { events, emit } = recorder();

  // Courbes validées : 80 × 1,55^n et 150 × 1,45^n.
  assert.equal(staffCost(0), 80);
  assert.equal(staffCost(1), 124);
  assert.equal(soulCost(0), 150);
  assert.equal(soulCost(1), 218);
  assert.equal(staffCost(10), Infinity);
  assert.equal(soulCost(10), Infinity);

  assert.equal(engine.metersPerClick(state), 1);
  assert.equal(engine.passiveMetersPerSecond(state), 0);

  assert.equal(engine.buyUpgrade(state, 'staff', emit), true);
  assert.equal(state.staffLevel, 1);
  assert.equal(state.gold, 170);
  assert.ok(Math.abs(engine.metersPerClick(state) - 1.2) < 1e-9);

  assert.equal(engine.buyUpgrade(state, 'soul', emit), true);
  assert.equal(state.soulLevel, 1);
  assert.equal(state.gold, 20);
  assert.ok(Math.abs(engine.passiveMetersPerSecond(state) - 0.1) < 1e-9);

  // Fonds insuffisants : rien ne change, l'or ne devient pas négatif.
  assert.equal(engine.buyUpgrade(state, 'staff', emit), false);
  assert.equal(state.gold, 20);
  assert.equal(state.staffLevel, 1);
  assert.ok(events.some((entry) => entry.type === 'purchase'));

  // Plafond.
  state.gold = 1e9;
  state.staffLevel = 10;
  assert.equal(engine.buyUpgrade(state, 'staff', emit), false);
  assert.ok(events.some((entry) => entry.type === 'maxLevel'));
  assert.equal(state.staffLevel, 10);
});

test('aucune ressource négative après achats et combats', () => {
  const state = newGame(31);
  const { emit } = recorder();
  state.gold = 0;

  for (let i = 0; i < 30; i += 1) engine.buyUpgrade(state, i % 2 ? 'staff' : 'soul', emit);
  assert.ok(state.gold >= 0);
  assert.equal(state.staffLevel, 0);
  assert.equal(state.soulLevel, 0);

  for (let i = 0; i < 40; i += 1) {
    engine.clickStep(state, data, state.elapsedMs, emit);
    engine.tick(state, 250, data, emit);
    assert.ok(state.gold >= 0);
    assert.ok(state.ferveur >= 0 && state.ferveur <= 100);
    assert.ok(state.distance >= 0 && state.distance <= 100);
    assert.ok(state.hero.hp >= 0 && state.hero.hp <= state.hero.maxHp);
  }
});

/* ------------------------------------------------------------------ */
/* § 7 — formules de combat                                            */
/* ------------------------------------------------------------------ */

test('intervalle d’attaque : VIT du palier, ferveur, frénésie, plancher', () => {
  const state = createState();
  state.palier = 1;
  state.ferveur = 0;
  assert.ok(Math.abs(heroAttackInterval(state) - 1000 / 1.4) < 1e-9);

  state.ferveur = 100;
  assert.ok(Math.abs(heroAttackInterval(state) - 1000 / (1.4 * 1.4)) < 1e-9);

  state.frenzy.active = true;
  state.frenzy.remaining = 1000;
  assert.ok(Math.abs(heroAttackInterval(state) - 1000 / (1.4 * 1.4) / 1.25) < 1e-9);

  state.palier = 10;
  assert.ok(Math.abs(heroAttackInterval(state) - Math.max(180, 1000 / (2.48 * 1.4) / 1.25)) < 1e-9);

  // Plancher de 180 ms, même à VIT et ferveur extrêmes.
  state.palier = 10;
  state.ferveur = 100;
  state.hero.maxHp = 1;
  assert.ok(heroAttackInterval(state) >= 180);
});

test('stats monstres issues des JSON (multiplicateurs appliqués)', () => {
  const state = newGame(4242);
  const { emit } = recorder();
  walkToGate(state, emit);

  // Le premier combat a consommé un tirage ; on vérifie les bornes du pool easy.
  const easyIds = data.mobs.pools.crypts.easy.slice(0, 2);
  const seenIds = new Set();
  let guard = 0;

  while (state.mode === 'gate' && guard < 30) {
    state.ferveur = 0;
    engine.farmFromGate(state, emit);
    // Avance jusqu'au premier combat.
    while (state.mode === 'walk') engine.clickStep(state, data, state.elapsedMs, emit);
    if (state.enemy) {
      seenIds.add(state.enemy.id);
      assert.ok(easyIds.includes(state.enemy.id));
      assert.equal(state.enemy.intervalMs, 1500);
    }
    resolveCombat(state, emit);
    guard += 1;
  }

  assert.ok(seenIds.size > 0);
});
