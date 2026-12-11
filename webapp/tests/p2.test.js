import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';

import * as engine from '../js/game/engine.js';
import { createRng } from '../js/core/rng.js';
import { createState } from '../js/game/state.js';
import {
  SLOTS,
  addItemToInventory,
  awardLoot,
  createInstance,
  rarityRank,
  saleValue,
} from '../js/game/loot.js';
import { effectiveVit, critChance, refreshHero } from '../js/game/stats.js';
import { chestAvailable, chestRemainingMs } from '../js/game/chest.js';
import { deserialize, serialize } from '../js/game/save.js';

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

const TWO_HOURS = 2 * 60 * 60 * 1000;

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

/** Tire un butin en gérant la reconstruction du PRNG (comme le moteur). */
function lootOnce(state, kind) {
  const rng = createRng(state.seed, state.rngDraws);
  let item;
  try {
    item = awardLoot(state, data, kind, rng, null);
  } finally {
    state.rngDraws = rng.draws;
  }
  return item;
}

/** Objet de test minimal, valide pour l'inventaire. */
function makeItem(uid, slot, level = 1, overrides = {}) {
  return {
    uid,
    templateId: 'test_item',
    name: `Objet ${uid}`,
    slot,
    rarity: 'rare',
    level,
    icon: 'item/test.png',
    atk: 10,
    hp: 0,
    vitPct: 0,
    critPct: 0,
    regen: 0,
    effect: '',
    value: 100,
    locked: false,
    ...overrides,
  };
}

function putItems(state, items) {
  state.inventory.items = items;
  state.inventory.nextUid = Math.max(...items.map((item) => item.uid), 0) + 1;
}

/** Cherche une graine dont le premier tirage satisfait un prédicat. */
function seedFor(predicate) {
  for (let seed = 1; seed < 100000; seed += 1) {
    if (predicate(createRng(seed, 0).next())) return seed;
  }
  throw new Error('graine introuvable');
}

/* ------------------------------------------------------------------ */
/* Migration v1 → v2                                                   */
/* ------------------------------------------------------------------ */

test('migration v1 → v2 : sauvegarde P1 rechargée sans perte', () => {
  const original = newGame(4242);
  original.gold = 777;
  original.palier = 4;
  original.distance = 63.5;
  original.staffLevel = 3;
  original.soulLevel = 2;
  original.totalSteps = 4210;
  original.rngDraws = 37;
  original.hero.hp = 90;

  const raw = JSON.parse(JSON.stringify(original));
  // Une sauvegarde P1 réelle n'a aucun de ces champs.
  delete raw.inventory;
  delete raw.equipment;
  delete raw.pity;
  delete raw.chest;
  delete raw.rations;
  delete raw.shards;
  delete raw.lootCount;
  raw.version = 1;

  const reloaded = deserialize({ version: 1, state: raw });
  assert.ok(reloaded);

  // Aucune perte sur les champs P1.
  assert.equal(reloaded.version, 4);
  assert.equal(reloaded.seed, original.seed);
  assert.equal(reloaded.gold, 777);
  assert.equal(reloaded.palier, 4);
  assert.equal(reloaded.distance, 63.5);
  assert.equal(reloaded.staffLevel, 3);
  assert.equal(reloaded.soulLevel, 2);
  assert.equal(reloaded.totalSteps, 4210);
  assert.equal(reloaded.rngDraws, 37);
  assert.equal(reloaded.hero.hp, 90);

  // Valeurs par défaut P2.
  assert.deepEqual(reloaded.inventory, { items: [], nextUid: 1 });
  assert.deepEqual(reloaded.equipment, {
    weapon: null, body: null, head: null, hands: null, feet: null, talisman: null,
  });
  assert.deepEqual(reloaded.pity, { killsSinceRare: 0, killsSinceSet: 0 });
  assert.equal(reloaded.chest.lastOpenedAt, 0);
  assert.equal(reloaded.rations, 0);
  assert.equal(reloaded.shards, 0);
  assert.equal(reloaded.lootCount, 0);
});

test('sauvegarde v2 : objets et équipement conservés, uid invalides écartés', () => {
  const state = newGame(99);
  const item = createInstance(state, data.items.templates[0], state.palier);
  state.inventory.items.push(item);
  state.equipment.weapon = item.uid;

  const reloaded = deserialize(serialize(state));
  assert.deepEqual(reloaded, state);

  // Référence d'équipement invalide → déséquipée, pas de crash.
  const raw = JSON.parse(JSON.stringify(serialize(state)));
  raw.state.equipment.weapon = 999999;
  const repaired = deserialize(raw);
  assert.equal(repaired.equipment.weapon, null);
  assert.equal(repaired.inventory.items.length, 1);

  // uid dupliqué écarté.
  const dup = JSON.parse(JSON.stringify(serialize(state)));
  dup.state.inventory.items.push({ ...dup.state.inventory.items[0] });
  const deduped = deserialize(dup);
  assert.equal(deduped.inventory.items.length, 1);
});

/* ------------------------------------------------------------------ */
/* Butin déterministe + pity                                           */
/* ------------------------------------------------------------------ */

test('butin déterministe : même graine → mêmes objets', () => {
  const run = () => {
    const state = newGame(31337);
    const drops = [];
    for (let i = 0; i < 20; i += 1) {
      const item = lootOnce(state, i % 5 === 4 ? 'boss' : 'normal');
      drops.push(item ? { templateId: item.templateId, uid: item.uid, level: item.level } : null);
    }
    return { drops, draws: state.rngDraws };
  };

  assert.deepEqual(run(), run());
});

test('pity : le 5e combat sans rare donne au moins rare', () => {
  const state = newGame(7);
  // PRNG forcé haut : aucun tirage de chute ne passe avant le pity.
  const unlucky = { next: () => 0.99 };

  const results = [];
  for (let i = 0; i < 5; i += 1) {
    results.push(awardLoot(state, data, 'normal', unlucky, null));
  }

  assert.equal(results[0], null);
  assert.equal(results[1], null);
  assert.equal(results[2], null);
  assert.equal(results[3], null);
  assert.ok(results[4], 'le 5e combat doit lâcher un objet');
  assert.ok(rarityRank(results[4].rarity) >= rarityRank('rare'));
  assert.equal(state.pity.killsSinceRare, 0, 'une rareté rare+ remet le pity à zéro');
});

/* ------------------------------------------------------------------ */
/* Inventaire plein                                                    */
/* ------------------------------------------------------------------ */

test('inventaire plein : auto-vente + événement inventoryFull', () => {
  const state = newGame(12);
  const { events, emit } = recorder();
  const template = data.items.templates[0];
  for (let i = 0; i < 24; i += 1) addItemToInventory(state, createInstance(state, template, 1));
  assert.equal(state.inventory.items.length, 24);

  const goldBefore = state.gold;
  const rng = createRng(state.seed, state.rngDraws);
  const item = awardLoot(state, data, 'boss', rng, emit);
  state.rngDraws = rng.draws;

  assert.ok(item);
  assert.equal(state.inventory.items.length, 24);
  assert.equal(state.gold, goldBefore + saleValue(item));

  const full = events.find((entry) => entry.type === 'inventoryFull');
  assert.ok(full);
  assert.equal(full.payload.item.uid, item.uid);
  assert.equal(full.payload.gold, saleValue(item));
  assert.ok(!events.some((entry) => entry.type === 'loot'));
});

/* ------------------------------------------------------------------ */
/* Équipement                                                          */
/* ------------------------------------------------------------------ */

test('équiper / déséquiper : ATQ, PV, VIT, plafond 4,0', () => {
  const state = newGame(5);
  const baseAtq = state.hero.atq;
  const baseHp = state.hero.maxHp;
  const baseVit = effectiveVit(state);

  const sword = makeItem(1, 'weapon', 1, { atk: 12 });
  const plate = makeItem(2, 'body', 1, { hp: 52 });
  const boots = makeItem(3, 'feet', 1, { vitPct: 500 });
  putItems(state, [sword, plate, boots]);

  assert.equal(engine.equipItem(state, 1, null), true);
  assert.equal(state.hero.atq, baseAtq + 12);

  assert.equal(engine.equipItem(state, 2, null), true);
  assert.equal(state.hero.maxHp, baseHp + 52);

  assert.equal(engine.equipItem(state, 3, null), true);
  assert.ok(effectiveVit(state) <= 4.0);
  assert.equal(effectiveVit(state), 4.0);
  assert.ok(critChance(state) <= 0.75);

  assert.equal(state.equipment.feet, 3);
  assert.equal(engine.unequipItem(state, 'feet', null), true);
  assert.equal(state.equipment.feet, null);
  assert.ok(Math.abs(effectiveVit(state) - baseVit) < 1e-9);
  assert.equal(engine.unequipItem(state, 'feet', null), false);
});

test('équiper un second objet du même slot déséquipe l’ancien', () => {
  const state = newGame(6);
  const a = makeItem(1, 'weapon', 1, { atk: 5 });
  const b = makeItem(2, 'weapon', 1, { atk: 9 });
  putItems(state, [a, b]);

  engine.equipItem(state, 1, null);
  engine.equipItem(state, 2, null);
  assert.equal(state.equipment.weapon, 2);
  // Les deux restent dans l'inventaire.
  assert.equal(state.inventory.items.length, 2);
  assert.equal(state.hero.atq, newGame(6).hero.atq + 9);
});

/* ------------------------------------------------------------------ */
/* Vente                                                               */
/* ------------------------------------------------------------------ */

test('vente : 50 % de la valeur, refus si équipé ou verrouillé', () => {
  const state = newGame(8);
  const { events, emit } = recorder();
  const item = makeItem(1, 'weapon', 1, { value: 101 });
  putItems(state, [item]);

  // Équipé → refus.
  engine.equipItem(state, 1, emit);
  const goldEquipped = state.gold;
  assert.equal(engine.sellItem(state, 1, emit), false);
  assert.equal(state.gold, goldEquipped);
  assert.equal(state.inventory.items.length, 1);

  // Verrouillé → refus.
  engine.unequipItem(state, 'weapon', emit);
  item.locked = true;
  assert.equal(engine.sellItem(state, 1, emit), false);
  assert.equal(state.inventory.items.length, 1);

  // Vente autorisée.
  item.locked = false;
  const before = state.gold;
  assert.equal(engine.sellItem(state, 1, emit), true);
  assert.equal(state.gold, before + 51); // round(101 × 0,5)
  assert.equal(state.inventory.items.length, 0);

  const sold = events.find((entry) => entry.type === 'sell');
  assert.ok(sold);
  assert.equal(sold.payload.gold, 51);
  assert.equal(sold.payload.item.uid, 1);

  // uid inconnu.
  assert.equal(engine.sellItem(state, 999, emit), false);
});

test('verrou : bascule, journal, et déverrouillage permettant la vente', () => {
  const state = newGame(9);
  const { events, emit } = recorder();
  const item = makeItem(1, 'weapon', 1, { value: 100 });
  putItems(state, [item]);

  assert.equal(item.locked, false);
  assert.equal(engine.toggleItemLock(state, 1, emit), true);
  assert.equal(item.locked, true);
  assert.equal(engine.sellItem(state, 1, emit), false);

  assert.equal(engine.toggleItemLock(state, 1, emit), true);
  assert.equal(item.locked, false);
  assert.equal(engine.sellItem(state, 1, emit), true);

  assert.equal(engine.toggleItemLock(state, 999, emit), false);
  assert.ok(events.some((entry) => entry.type === 'log' && /verrouill/i.test(entry.payload.text)));
});

/* ------------------------------------------------------------------ */
/* Fusion façon Android                                               */
/* ------------------------------------------------------------------ */

test('migration v2 → v3 : les objets sans fusionLevel prennent 0', () => {
  const state = newGame(41);
  const item = makeItem(1, 'weapon');
  delete item.fusionLevel;
  putItems(state, [item]);

  const raw = serialize(state);
  raw.version = 2;
  raw.state.version = 2;

  const reloaded = deserialize(raw);
  assert.ok(reloaded);
  assert.equal(reloaded.version, 4);
  assert.equal(reloaded.inventory.items[0].fusionLevel, 0);
});

test('fusion Android : 3 objets de même slot/rareté → 1 de rareté supérieure, gratuit', () => {
  const state = newGame(31);
  state.gold = 500;
  putItems(state, [
    makeItem(1, 'weapon', 3, { atk: 10, effect: '' }),
    makeItem(2, 'weapon', 5, { atk: 20, effect: 'precision' }),
    makeItem(3, 'weapon', 2, { atk: 30, effect: 'vampirisme' }),
  ]);

  const { events, emit } = recorder();
  const fused = engine.fuseItem(state, 1, emit);

  assert.ok(fused);
  assert.equal(fused.rarity, 'epic');
  assert.equal(fused.atk, Math.round((10 + 20 + 30) * 0.9)); // 54
  assert.equal(fused.level, 5);
  assert.equal(fused.fusionLevel, 1);
  assert.equal(fused.name, 'Objet 1');
  assert.equal(fused.value, 300 + 120 + 10); // somme + base + palier
  assert.equal(state.gold, 500); // gratuite
  assert.equal(state.inventory.items.length, 1);
  assert.equal(state.inventory.items[0].uid, fused.uid);

  const event = events.find((entry) => entry.type === 'fuse');
  assert.ok(event);
  assert.deepEqual(event.payload.consumed.sort(), [1, 2, 3]);
  assert.equal(event.payload.item.uid, fused.uid);
});

test('fusion : refus si moins de 3 objets, rareté différente, verrouillé ou équipé', () => {
  const two = newGame(32);
  putItems(two, [makeItem(1, 'weapon'), makeItem(2, 'weapon')]);
  assert.equal(engine.fuseItem(two, 1, null), null);
  assert.equal(two.inventory.items.length, 2);

  const mixedRarity = newGame(33);
  putItems(mixedRarity, [
    makeItem(1, 'weapon', 1, { rarity: 'rare' }),
    makeItem(2, 'weapon', 1, { rarity: 'rare' }),
    makeItem(3, 'weapon', 1, { rarity: 'epic' }),
  ]);
  assert.equal(engine.fuseItem(mixedRarity, 1, null), null);

  const otherSlot = newGame(34);
  putItems(otherSlot, [
    makeItem(1, 'weapon'), makeItem(2, 'weapon'), makeItem(3, 'body'),
  ]);
  assert.equal(engine.fuseItem(otherSlot, 1, null), null);

  const locked = newGame(35);
  putItems(locked, [
    makeItem(1, 'weapon', 1, { locked: true }),
    makeItem(2, 'weapon'), makeItem(3, 'weapon'),
  ]);
  assert.equal(engine.fuseItem(locked, 1, null), null);
  assert.equal(locked.inventory.items.length, 3);
});

test('fusion : groupe exclut l’objet équipé, légendaire conservé avec fusionLevel', () => {
  const equipped = newGame(36);
  putItems(equipped, [
    makeItem(1, 'weapon'), makeItem(2, 'weapon'), makeItem(3, 'weapon'),
  ]);
  engine.equipItem(equipped, 1, null);
  assert.equal(engine.fuseItem(equipped, 1, null), null);

  // Un objet équipé ne compte pas dans le groupe : il en reste 2.
  assert.equal(engine.fuseItem(equipped, 2, null), null);

  const legendary = newGame(37);
  putItems(legendary, [
    makeItem(1, 'weapon', 1, { rarity: 'epic' }),
    makeItem(2, 'weapon', 1, { rarity: 'epic' }),
    makeItem(3, 'weapon', 1, { rarity: 'epic' }),
  ]);
  const fused = engine.fuseItem(legendary, 1, null);
  assert.equal(fused.rarity, 'legendary');
  assert.ok(fused.effect.length > 0);

  const again = newGame(38);
  putItems(again, [
    makeItem(1, 'weapon', 1, { rarity: 'legendary', fusionLevel: 2 }),
    makeItem(2, 'weapon', 1, { rarity: 'legendary', fusionLevel: 1 }),
    makeItem(3, 'weapon', 1, { rarity: 'legendary', fusionLevel: 1 }),
  ]);
  const upgraded = engine.fuseItem(again, 1, null);
  assert.equal(upgraded.rarity, 'legendary');
  assert.equal(upgraded.fusionLevel, 3);
});

/* ------------------------------------------------------------------ */
/* Coffre                                                              */
/* ------------------------------------------------------------------ */

test('coffre : disponible au départ, or + objet, cooldown 2 h', () => {
  const state = newGame(21);
  const { events, emit } = recorder();

  assert.equal(chestAvailable(state, 0), true);
  assert.equal(chestRemainingMs(state, 0), 0);

  const t0 = 1000;
  const goldBefore = state.gold;
  assert.equal(engine.openChest(state, data, t0, emit), true);

  const expectedGold = 50 + 25 * state.palier;
  assert.equal(state.gold, goldBefore + expectedGold);
  assert.equal(state.inventory.items.length, 1);

  const chestEvent = events.find((entry) => entry.type === 'chest');
  assert.ok(chestEvent);
  assert.equal(chestEvent.payload.gold, expectedGold);
  assert.ok(chestEvent.payload.item);
  assert.equal(chestEvent.payload.item.level, state.palier);

  // Cooldown.
  assert.equal(chestAvailable(state, t0 + 60 * 60 * 1000), false);
  assert.equal(engine.openChest(state, data, t0 + 60 * 60 * 1000, emit), false);
  assert.equal(chestAvailable(state, t0 + TWO_HOURS), true);
  assert.equal(engine.openChest(state, data, t0 + TWO_HOURS, emit), true);
  assert.equal(state.inventory.items.length, 2);
});

/* ------------------------------------------------------------------ */
/* Repos au camp                                                       */
/* ------------------------------------------------------------------ */

test('repos : coût 2 rations, soin 35 %, refus si PV pleins ou rations', () => {
  const state = newGame(3);
  const { events, emit } = recorder();

  // PV pleins → refus.
  state.rations = 5;
  assert.equal(engine.restAtCamp(state, emit), false);
  assert.equal(state.rations, 5);

  // Rations insuffisantes → refus.
  state.hero.hp = 10;
  state.rations = 1;
  assert.equal(engine.restAtCamp(state, emit), false);
  assert.equal(state.hero.hp, 10);
  assert.equal(state.rations, 1);

  // Repos valide.
  state.rations = 2;
  const maxHp = state.hero.maxHp;
  const expectedHeal = Math.round(maxHp * 0.35);
  assert.equal(engine.restAtCamp(state, emit), true);
  assert.equal(state.rations, 0);
  assert.equal(state.hero.hp, 10 + expectedHeal);

  const rest = events.find((entry) => entry.type === 'rest');
  assert.ok(rest);
  assert.equal(rest.payload.healed, expectedHeal);
  assert.equal(rest.payload.rations, 0);
  assert.ok(events.some((entry) => entry.type === 'rations' && entry.payload.rations === 0));
});

/* ------------------------------------------------------------------ */
/* Défaite : repli de 20 m                                            */
/* ------------------------------------------------------------------ */

function forceDefeat(state, distance, mode = 'fight', pendingKind = 'normal') {
  const { events, emit } = recorder();
  state.distance = distance;
  state.mode = mode;
  state.pendingKind = pendingKind;
  state.portalPassed = mode === 'boss';
  state.nextEncounterM = Math.min(100, distance + 20);
  state.enemy = {
    id: 'test-enemy', name: 'Test', icon: '', maxHp: 100, hp: 100, atq: 1e9, intervalMs: 1,
  };
  state.hero.hp = 1;
  state.heroAtkTimer = 1e9;
  state.enemyAtkTimer = 0;
  engine.tick(state, 50, data, emit);
  return events;
}

function finishRecover(state) {
  let guard = 0;
  while (state.mode === 'recover' && guard < 200) {
    engine.tick(state, 50, data, null);
    guard += 1;
  }
  return guard;
}

test('défaite à 100 m : repli à 80 m, portail à repasser', () => {
  const state = newGame(1);
  const events = forceDefeat(state, 100, 'boss', 'boss');

  assert.equal(state.distance, 80);
  assert.equal(state.nextEncounterM, 100);
  assert.equal(state.portalPassed, false);
  assert.equal(state.mode, 'recover');
  assert.equal(state.pendingKind, null);
  assert.equal(state.deaths, 1);

  const defeat = events.find((entry) => entry.type === 'defeat');
  assert.ok(defeat);
  assert.deepEqual(defeat.payload, { from: 100, to: 80 });

  finishRecover(state);
  assert.equal(state.mode, 'walk');
  assert.equal(state.hero.hp, Math.round(state.hero.maxHp * 0.6));

  // En marchant de 80 m, on repasse le portail (pas de combat).
  let guard = 0;
  while (state.mode === 'walk' && guard < 200) {
    state.ferveur = 0;
    engine.clickStep(state, data, state.elapsedMs, null);
    guard += 1;
  }
  assert.equal(state.mode, 'gate');
  assert.equal(state.distance, 100);
});

test('défaite à 60 m → 40 m ; défaite à 20 m → 0 m', () => {
  const mid = newGame(2);
  forceDefeat(mid, 60);
  assert.equal(mid.distance, 40);
  assert.equal(mid.nextEncounterM, 60);
  assert.equal(mid.portalPassed, false);

  const low = newGame(2);
  forceDefeat(low, 20);
  assert.equal(low.distance, 0);
  assert.equal(low.nextEncounterM, 20);
});

test('défaite : PV à 60 % après repli, pas de boucle infinie', () => {
  const state = newGame(4);
  forceDefeat(state, 60);
  finishRecover(state);

  assert.equal(state.mode, 'walk');
  assert.equal(state.hero.hp, Math.round(state.hero.maxHp * 0.6));
  assert.equal(state.enemy, null);
  assert.equal(state.pendingKind, null);

  // Sans clic ni âme, la marche ne bouge pas : la rencontre perdue n'est pas
  // relancée et aucun nouveau repli ne se produit.
  const distance = state.distance;
  for (let i = 0; i < 400; i += 1) engine.tick(state, 50, data, null);
  assert.equal(state.mode, 'walk');
  assert.equal(state.distance, distance);
  assert.equal(state.deaths, 1);
});

/* ------------------------------------------------------------------ */
/* Invariants                                                          */
/* ------------------------------------------------------------------ */

test('aucune ressource négative, aucune référence d’uid invalide', () => {
  const state = newGame(11);
  state.gold = 0;
  state.rations = 0;

  // Actions refusées sur des uid inconnus.
  assert.equal(engine.equipItem(state, 123, null), false);
  assert.equal(engine.unequipItem(state, 'weapon', null), false);
  assert.equal(engine.sellItem(state, 123, null), false);
  assert.equal(engine.fuseItem(state, 1, null), null);

  putItems(state, [makeItem(1, 'weapon')]);
  state.hero.hp = 1;
  engine.restAtCamp(state, null); // rations 0 → refus

  assert.ok(state.gold >= 0);
  assert.ok(state.rations >= 0);
  for (const slot of SLOTS) {
    const uid = state.equipment[slot];
    assert.ok(uid === null || state.inventory.items.some((item) => item.uid === uid));
  }
});

/* ------------------------------------------------------------------ */
/* Ressources par les pas                                              */
/* ------------------------------------------------------------------ */

function settle(state, emit) {
  let guard = 0;
  while ((state.mode === 'fight' || state.mode === 'boss' || state.mode === 'recover')
    && guard < 4000) {
    engine.tick(state, 50, data, emit);
    guard += 1;
  }
}

/** Clique (1 m, ferveur remise à 0) jusqu'à atteindre `target` pas. */
function earnSteps(state, target, emit) {
  let guard = 0;
  while (state.totalSteps < target - 1e-9 && guard < 20000) {
    if (state.mode === 'walk') {
      state.ferveur = 0;
      engine.clickStep(state, data, state.elapsedMs, emit);
    } else if (state.mode === 'gate') {
      engine.farmFromGate(state, emit);
    } else if (state.mode === 'fight' || state.mode === 'boss' || state.mode === 'recover') {
      engine.tick(state, 50, data, emit);
    } else {
      break;
    }
    guard += 1;
  }
  return state.totalSteps;
}

test('pas → ressources : 1 000 pas donnent 5 rations et 2 éclats', () => {
  const state = newGame(101);
  const { events, emit } = recorder();

  earnSteps(state, 1000, emit);
  assert.equal(state.totalSteps, 1000);
  assert.equal(state.rations, 5);
  assert.equal(state.shards, 2);
  assert.equal(state.stepsTowardRation, 0);
  assert.equal(state.stepsTowardShard, 0);
  assert.ok(events.some((entry) => entry.type === 'rations' && entry.payload.rations === 5));
});

test('ressources par les pas : plafonds 30 rations / 24 éclats', () => {
  const state = newGame(102);
  state.rations = 30;
  state.shards = 24;

  earnSteps(state, 1000, null);
  assert.equal(state.rations, 30);
  assert.equal(state.shards, 24);
  assert.ok(state.stepsTowardRation < 200);
  assert.ok(state.stepsTowardShard < 500);
});

test('clic multi-mètres : les pas correspondants sont bien crédités', () => {
  const state = newGame(103);
  state.staffLevel = 10;      // 1 + 10 × 0,2 = 3 m de base
  state.ferveur = 100;        // combo ×2 → 6 m, plafonné à 5 m
  state.distance = 0;
  state.mode = 'walk';

  engine.clickStep(state, data, state.elapsedMs, null);
  assert.equal(state.totalSteps, 50); // 5 m × 10 pas/m
  assert.equal(state.stepsTowardRation, 50);
  assert.equal(state.stepsTowardShard, 50);
  assert.equal(state.rations, 0);
});

test('marche passive : des mètres, pas de pas ni de ressources', () => {
  const state = newGame(104);
  state.soulLevel = 10; // 1 m/s
  for (let i = 0; i < 200; i += 1) engine.tick(state, 50, data, null);

  assert.ok(Math.abs(state.totalDistanceM - 10) < 1e-6);
  assert.equal(state.totalSteps, 0);
  assert.equal(state.stepsTowardRation, 0);
  assert.equal(state.stepsTowardShard, 0);
  assert.equal(state.rations, 0);
});

test('compteurs de pas : sauvegarde/rechargement sans double comptage', () => {
  const state = newGame(105);
  earnSteps(state, 190, null); // 19 clics de 10 pas, avant le seuil
  assert.equal(state.totalSteps, 190);
  assert.equal(state.stepsTowardRation, 190);
  assert.equal(state.rations, 0);

  const reloaded = deserialize(serialize(state));
  assert.equal(reloaded.stepsTowardRation, 190);
  assert.equal(reloaded.stepsTowardShard, 190);
  assert.equal(reloaded.totalSteps, 190);

  // Un seul clic après reload franchit le seuil : une seule ration.
  reloaded.ferveur = 0;
  engine.clickStep(reloaded, data, reloaded.elapsedMs, null);
  assert.equal(reloaded.rations, 1);
  assert.equal(reloaded.stepsTowardRation, 0);
  assert.equal(reloaded.totalSteps, 200);
});

test('createState expose le schéma v4 minimal', () => {
  const state = createState();
  assert.equal(state.version, 4);
  assert.ok(Array.isArray(state.inventory.items));
  assert.equal(state.inventory.nextUid, 1);
  assert.ok(SLOTS.every((slot) => state.equipment[slot] === null));
  assert.equal(refreshHero(state).maxHp, state.hero.maxHp);
});
