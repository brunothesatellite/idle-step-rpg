import test from 'node:test';
import assert from 'node:assert/strict';
import { readFileSync } from 'node:fs';

import * as engine from '../js/game/engine.js';
import * as combat from '../js/game/combat.js';
import { createRng } from '../js/core/rng.js';
import { createState } from '../js/game/state.js';
import {
  awardLoot,
  createInstance,
  rarityRank,
  rollItem,
  SLOTS,
} from '../js/game/loot.js';
import {
  awardConsumables,
  tickBuffs,
  useConsumable,
} from '../js/game/consumables.js';
import {
  critChance,
  effectiveVit,
  heroModifiers,
  refreshHero,
  setBonuses,
} from '../js/game/stats.js';
import { deserialize, serialize } from '../js/game/save.js';
import { setBonusFor, SET_IDS } from '../js/data/sets.js';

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

/** RNG factice : suite de valeurs, puis 0. */
function rngSeq(values) {
  let index = 0;
  return {
    next() {
      const value = values[index];
      index += 1;
      return value === undefined ? 0 : value;
    },
  };
}

function makeItem(uid, slot, overrides = {}) {
  return {
    uid,
    templateId: 'test_item',
    name: `Objet ${uid}`,
    slot,
    rarity: 'rare',
    level: 1,
    icon: 'item/test.png',
    atk: 0,
    hp: 0,
    vitPct: 0,
    critPct: 0,
    regen: 0,
    effect: '',
    setName: '',
    value: 100,
    locked: false,
    fusionLevel: 0,
    ...overrides,
  };
}

function putItems(state, items) {
  state.inventory.items = items;
  state.inventory.nextUid = Math.max(...items.map((item) => item.uid), 0) + 1;
}

/** Équipe des objets déjà présents dans l'inventaire. */
function equipAll(state, items, emit = null) {
  putItems(state, items);
  for (const item of items) engine.equipItem(state, item.uid, emit);
}

/* ------------------------------------------------------------------ */
/* Migration v3 → v4                                                   */
/* ------------------------------------------------------------------ */

test('migration v3 → v4 : setName, consumables et buffs ajoutés sans perte', () => {
  const state = newGame(4242);
  state.gold = 777;
  const item = createInstance(state, data.items.templates[0], 1);
  delete item.setName;
  putItems(state, [item]);

  const raw = serialize(state);
  raw.version = 3;
  raw.state.version = 3;
  delete raw.state.consumables;
  delete raw.state.buffs;

  const reloaded = deserialize(raw);
  assert.ok(reloaded);
  assert.equal(reloaded.version, 4);
  assert.equal(reloaded.gold, 777);
  assert.equal(reloaded.inventory.items[0].setName, '');
  assert.deepEqual(reloaded.consumables, {});
  assert.deepEqual(reloaded.buffs, []);
});

test('createState : schéma v4 avec consommables et buffs par défaut', () => {
  const state = createState();
  assert.equal(state.version, 4);
  assert.deepEqual(state.consumables, {});
  assert.ok(Array.isArray(state.buffs));
  assert.equal(state.buffs.length, 0);
});

/* ------------------------------------------------------------------ */
/* Sets : affectation au butin                                         */
/* ------------------------------------------------------------------ */

test('affectation de set : rare+ seulement, famille du biome, PRNG déterministe', () => {
  // Pool filtré rare+ : le set tiré vient de crypts (veilleur, os).
  const state = newGame(1);
  const item = rollItem(state, data, rngSeq([0, 0.1, 0.1]), { minRarity: 'rare' });
  assert.ok(item);
  assert.ok(rarityRank(item.rarity) >= rarityRank('rare'));
  assert.equal(item.setName, 'veilleur');

  // Le second tirage (0,9) dépasse 30 % : aucun set.
  const noSet = rollItem(newGame(1), data, rngSeq([0, 0.9]), { minRarity: 'rare' });
  assert.equal(noSet.setName, '');

  // Invariant : jamais de set sur une rareté inférieure à rare.
  const run = () => {
    const local = newGame(31337);
    const drops = [];
    for (let i = 0; i < 40; i += 1) {
      const rng = createRng(local.seed, local.rngDraws);
      let drop;
      try {
        drop = awardLoot(local, data, i % 5 === 4 ? 'boss' : 'normal', rng, null);
      } finally {
        local.rngDraws = rng.draws;
      }
      if (drop) {
        if (drop.setName) {
          assert.ok(rarityRank(drop.rarity) >= rarityRank('rare'));
          assert.ok(['veilleur', 'os'].includes(drop.setName));
        }
        drops.push({ templateId: drop.templateId, setName: drop.setName });
      } else {
        drops.push(null);
      }
    }
    return { drops, draws: local.rngDraws };
  };
  assert.deepEqual(run(), run());
});

test('setPoolFor : familles du biome crypts', () => {
  // Import indirect via un set tiré : crypts = veilleur + os.
  const pool = data.biomes.biomes.find((biome) => biome.key === 'crypts').setFamilies;
  assert.deepEqual([...pool], ['veilleur', 'os']);
});

/* ------------------------------------------------------------------ */
/* Sets : bonus 2/4/6 et cumul                                         */
/* ------------------------------------------------------------------ */

function equipSet(state, setName, count, startUid = 1) {
  const items = [];
  for (let i = 0; i < count; i += 1) {
    items.push(makeItem(startUid + i, SLOTS[i], { setName }));
  }
  equipAll(state, items);
  return startUid + count;
}

test('bonus 2/4/6 : veilleur +4/+8/+12 % ATQ et PV', () => {
  const state = newGame(2);
  const baseAtq = state.hero.atq;
  const baseHp = state.hero.maxHp;

  equipSet(state, 'veilleur', 2);
  let active = setBonuses(state);
  assert.equal(active.activeSets.length, 1);
  assert.equal(active.activeSets[0].count, 2);
  assert.equal(active.activeSets[0].tier, 1);
  assert.ok(Math.abs(active.totals.atkPct - 0.04) < 1e-9);
  assert.equal(state.hero.atq, Math.round(baseAtq * 1.04));
  assert.equal(state.hero.maxHp, Math.round(baseHp * 1.04));

  // Deux pièces de plus → palier 2 (4 pièces).
  for (let uid = 3; uid <= 4; uid += 1) {
    const piece = makeItem(uid, SLOTS[uid - 1], { setName: 'veilleur' });
    putItems(state, [...state.inventory.items, piece]);
    engine.equipItem(state, piece.uid, null);
  }
  active = setBonuses(state);
  assert.equal(active.activeSets[0].tier, 2);
  assert.ok(Math.abs(active.totals.atkPct - 0.08) < 1e-9);

  // Encore deux → palier 3 (6 pièces).
  for (let uid = 5; uid <= 6; uid += 1) {
    const piece = makeItem(uid, SLOTS[uid - 1], { setName: 'veilleur' });
    putItems(state, [...state.inventory.items, piece]);
    engine.equipItem(state, piece.uid, null);
  }
  active = setBonuses(state);
  assert.equal(active.activeSets[0].count, 6);
  assert.equal(active.activeSets[0].tier, 3);
  assert.ok(Math.abs(active.totals.atkPct - 0.12) < 1e-9);
  assert.equal(state.hero.atq, Math.round(baseAtq * 1.12));
});

test('cumul de sets : deux sets de 2 pièces additionnent leurs bonus', () => {
  const state = newGame(3);
  equipAll(state, [
    makeItem(1, 'weapon', { setName: 'veilleur' }),
    makeItem(2, 'body', { setName: 'veilleur' }),
    makeItem(3, 'head', { setName: 'os' }),
    makeItem(4, 'hands', { setName: 'os' }),
  ]);

  const active = setBonuses(state);
  assert.equal(active.activeSets.length, 2);
  assert.ok(Math.abs(active.totals.atkPct - 0.08) < 1e-9);
  assert.ok(Math.abs(active.totals.hpPct - 0.08) < 1e-9);
  assert.equal(state.hero.atq, Math.round(newGame(3).hero.atq * 1.08));
});

test('setActive émis à chaque changement de palier de set', () => {
  const state = newGame(4);
  const { events, emit } = recorder();
  equipAll(state, [
    makeItem(1, 'weapon', { setName: 'braise' }),
    makeItem(2, 'body', { setName: 'braise' }),
    makeItem(3, 'head', { setName: 'braise' }),
    makeItem(4, 'hands', { setName: 'braise' }),
  ], emit);

  const setEvents = events.filter((entry) => entry.type === 'setActive');
  assert.ok(setEvents.length >= 2);
  assert.deepEqual(
    setEvents.map((entry) => ({ setName: entry.payload.setName, tier: entry.payload.tier })),
    [{ setName: 'braise', tier: 1 }, { setName: 'braise', tier: 2 }],
  );
});

/* ------------------------------------------------------------------ */
/* Sets : table complète et plafonds                                   */
/* ------------------------------------------------------------------ */

test('les 26 sets sont portés avec des bonus à chaque palier', () => {
  assert.equal(SET_IDS.length, 26);
  for (const id of SET_IDS) {
    for (const tier of [1, 2, 3]) {
      const bonus = setBonusFor(id, tier);
      assert.equal(typeof bonus.atkPct, 'number');
      assert.equal(typeof bonus.damageReduction, 'number');
    }
  }
  // Quelques valeurs de contrôle (portage Kotlin).
  assert.ok(Math.abs(setBonusFor('givre', 2).vitPct - 10) < 1e-9);
  assert.ok(Math.abs(setBonusFor('braise', 3).lifesteal - 0.15) < 1e-9);
  assert.ok(Math.abs(setBonusFor('trone', 3).critDamage - 0.45) < 1e-9);
  assert.ok(Math.abs(setBonusFor('eternite', 3).damageReduction - 0.04) < 1e-9);
});

test('plafonds : DR 75 %, crit 75 %, VIT 4,0', () => {
  const state = newGame(5);
  // Buffs extrêmes : les plafonds doivent borner les valeurs dérivées.
  state.buffs = [
    { id: 'def', effect: 'buff_def', value: 2, secondary: 0, remainingMs: 1000 },
    { id: 'crit', effect: 'buff_crit', value: 5, secondary: 0, remainingMs: 1000 },
    { id: 'vit', effect: 'buff_vit', value: 20, secondary: 0, remainingMs: 1000 },
  ];
  const markers = heroModifiers(state);
  assert.equal(markers.damageReduction, 0.75);
  assert.ok(Math.abs(markers.lifesteal) < 1e-9);
  assert.equal(critChance(state), 0.75);
  assert.equal(effectiveVit(state), 4.0);
});

/* ------------------------------------------------------------------ */
/* Effets d'objet actifs                                               */
/* ------------------------------------------------------------------ */

test('effets d’objet : vampirisme, rempart, frénésie, chasse, vitalité, précision', () => {
  const state = newGame(6);
  equipAll(state, [
    makeItem(1, 'weapon', { effect: 'vampirisme' }),
    makeItem(2, 'body', { effect: 'rempart' }),
    makeItem(3, 'head', { effect: 'frenesie' }),
    makeItem(4, 'hands', { effect: 'chasse' }),
    makeItem(5, 'feet', { effect: 'vitalite' }),
    makeItem(6, 'talisman', { effect: 'precision' }),
  ]);

  const markers = heroModifiers(state);
  assert.ok(Math.abs(markers.lifesteal - 0.08) < 1e-9);
  assert.ok(Math.abs(markers.damageReduction - 0.10) < 1e-9);
  assert.ok(Math.abs(markers.critDamage - 0.40) < 1e-9);
  assert.ok(Math.abs(markers.bossDamage - 0.25) < 1e-9);
  assert.ok(Math.abs(markers.regen - 1.2) < 1e-9);
  assert.ok(Math.abs(markers.critPct - 5) < 1e-9);
  assert.ok(Math.abs(critChance(state) - 0.10) < 1e-9);
});

/* ------------------------------------------------------------------ */
/* Combat : formules P3                                                */
/* ------------------------------------------------------------------ */

function fightState(seed = 7) {
  const state = newGame(seed);
  state.mode = 'fight';
  state.pendingKind = 'normal';
  state.heroAtkTimer = 0;
  state.enemyAtkTimer = 1e9;
  state.enemy = {
    id: 'test', name: 'Test', icon: '', maxHp: 100000, hp: 100000, atq: 100, intervalMs: 1e9,
  };
  return state;
}

test('dégâts héros : critique avec critDamage (frénésie)', () => {
  const state = fightState();
  equipAll(state, [makeItem(1, 'weapon', { effect: 'frenesie' })]);
  const atq = state.hero.atq;
  const before = state.enemy.hp;

  // next() = 0 → critique ; U(0,9;1,1) = 0,9.
  combat.tickCombat(state, 50, rngSeq([0, 0]), null);
  const expected = Math.round(atq * 0.9 * (1.6 + 0.4));
  assert.equal(before - state.enemy.hp, expected);
});

test('dégâts héros : bossDamage contre un gardien', () => {
  const state = fightState();
  state.mode = 'boss';
  state.pendingKind = 'boss';
  equipAll(state, [makeItem(1, 'weapon', { effect: 'chasse' })]);
  const atq = state.hero.atq;
  const before = state.enemy.hp;

  // 0,5 → pas de critique ; U = 1,0.
  combat.tickCombat(state, 50, rngSeq([0.5, 0.5]), null);
  assert.equal(before - state.enemy.hp, Math.round(atq * 1.0 * 1.25));
});

test('vol de vie : soin = dégâts infligés × lifesteal', () => {
  const state = fightState();
  equipAll(state, [makeItem(1, 'weapon', { effect: 'vampirisme' })]);
  state.hero.hp = 50;
  const before = state.enemy.hp;

  combat.tickCombat(state, 50, rngSeq([0.5, 0.5]), null);
  const damage = before - state.enemy.hp;
  assert.ok(Math.abs(state.hero.hp - (50 + damage * 0.08)) < 1e-9);
});

test('réduction de dégâts : rempart réduit les dégâts ennemis', () => {
  const state = fightState();
  equipAll(state, [makeItem(1, 'body', { effect: 'rempart' })]);
  state.hero.hp = 1000;
  state.heroAtkTimer = 1e9;
  state.enemyAtkTimer = 0;

  combat.tickCombat(state, 50, rngSeq([0.5]), null);
  assert.equal(state.hero.hp, 1000 - Math.round(100 * (1 - 0.10)));
});

test('régénération : regen × dt, plafonnée aux PV max', () => {
  const state = newGame(8);
  equipAll(state, [makeItem(1, 'feet', { effect: 'vitalite' })]);
  state.hero.hp = state.hero.maxHp - 10;

  const gained = combat.tickRegen(state, 1000);
  assert.ok(Math.abs(gained - 1.2) < 1e-9);

  state.hero.hp = state.hero.maxHp - 0.1;
  combat.tickRegen(state, 100000);
  assert.equal(state.hero.hp, state.hero.maxHp);
});

/* ------------------------------------------------------------------ */
/* Consommables : butin, stock, refus                                  */
/* ------------------------------------------------------------------ */

test('butin de consommables : mob 18 %, boss 100 % 1–2, coffre 70 % 1–2', () => {
  // Mob : chance 0,05 (< 18 %), 1 objet.
  const mob = newGame(9);
  const mobDrops = awardConsumables(mob, data, 'normal', rngSeq([0.05, 0]), null);
  assert.equal(mobDrops.length, 1);
  assert.equal(mobDrops[0].count, 1);
  assert.equal(Object.values(mob.consumables).reduce((a, b) => a + b, 0), 1);

  // Mob hors chance : aucun butin, aucun tirage de modèle supplémentaire.
  const unlucky = newGame(9);
  assert.deepEqual(awardConsumables(unlucky, data, 'normal', rngSeq([0.9]), null), []);
  assert.deepEqual(unlucky.consumables, {});

  // Boss : 100 %, quantité 2 (0,99).
  const boss = newGame(9);
  const bossDrops = awardConsumables(boss, data, 'boss', rngSeq([0, 0.99, 0, 0]), null);
  assert.equal(bossDrops.reduce((total, entry) => total + entry.count, 0), 2);

  // Coffre : 70 %, quantité 1 (0,1).
  const chest = newGame(9);
  const chestDrops = awardConsumables(chest, data, 'chest', rngSeq([0.1, 0.1, 0]), null);
  assert.equal(chestDrops.reduce((total, entry) => total + entry.count, 0), 1);
});

test('butin : événement lootConsumable + rareté riche au palier 10', () => {
  const state = newGame(10);
  state.palier = 10;
  const { events, emit } = recorder();
  awardConsumables(state, data, 'boss', rngSeq([0, 0, 0]), emit);
  const loot = events.find((entry) => entry.type === 'lootConsumable');
  assert.ok(loot);
  assert.ok(state.consumables[loot.payload.id] >= 1);
});

test('utilisation : refus stock vide, id inconnu, contexte combat', () => {
  const state = newGame(11);
  const { events, emit } = recorder();

  assert.equal(engine.useConsumable(state, 'potion_soin', emit), false);
  assert.equal(engine.useConsumable(state, 'inconnu', emit), false);

  // Bombe de feu (combat) en marche → refus, stock conservé.
  state.consumables.bombe_feu = 1;
  assert.equal(engine.useConsumable(state, 'bombe_feu', emit), false);
  assert.equal(state.consumables.bombe_feu, 1);
  assert.ok(events.some((entry) => entry.type === 'log' && /combat/i.test(entry.payload.text)));
});

test('utilisation : soins, ferveur, rations, dégâts', () => {
  const state = newGame(12);
  const maxHp = state.hero.maxHp;

  // Potion de soin : +30 % PV.
  state.hero.hp = maxHp / 2;
  state.consumables.potion_soin = 1;
  assert.equal(engine.useConsumable(state, 'potion_soin', null), true);
  assert.ok(Math.abs(state.hero.hp - (maxHp / 2 + maxHp * 0.3)) < 1e-9);
  assert.equal(state.consumables.potion_soin, undefined);

  // Herbe de lune : 12 % PV + 6 ferveur.
  state.hero.hp = maxHp / 2;
  state.ferveur = 0;
  state.consumables.herbe_lune = 1;
  engine.useConsumable(state, 'herbe_lune', null);
  assert.ok(Math.abs(state.hero.hp - (maxHp / 2 + maxHp * 0.12)) < 1e-9);
  assert.equal(state.ferveur, 6);

  // Champignon de braise : +20 ferveur, plafonné.
  state.ferveur = 95;
  state.consumables.champignon_braise = 1;
  engine.useConsumable(state, 'champignon_braise', null);
  assert.equal(state.ferveur, 100);

  // Élixir du veilleur : soin complet.
  state.hero.hp = 1;
  state.consumables.elixir_veilleur = 1;
  engine.useConsumable(state, 'elixir_veilleur', null);
  assert.equal(state.hero.hp, maxHp);

  // Pain de route : 20 % PV + 1 ration.
  state.hero.hp = 1;
  state.rations = 0;
  state.consumables.pain_route = 1;
  engine.useConsumable(state, 'pain_route', null);
  assert.ok(Math.abs(state.hero.hp - (1 + maxHp * 0.2)) < 1e-9);
  assert.equal(state.rations, 1);

  // Bombe de feu : 2 × ATQ de dégâts immédiats.
  state.mode = 'fight';
  state.enemy = { id: 'x', name: 'X', icon: '', maxHp: 1000, hp: 1000, atq: 1, intervalMs: 1500 };
  const atq = state.hero.atq;
  state.consumables.bombe_feu = 1;
  engine.useConsumable(state, 'bombe_feu', null);
  assert.equal(state.enemy.hp, 1000 - Math.round(2 * atq));
});

test('utilisation : buffs berserk, def, vit, crit, lifesteal, regen', () => {
  const state = newGame(13);
  state.mode = 'fight';
  state.pendingKind = 'normal';
  state.enemy = { id: 'x', name: 'X', icon: '', maxHp: 1000, hp: 1000, atq: 1, intervalMs: 1500 };
  const baseAtq = state.hero.atq;

  state.consumables.fiole_rage = 1;
  engine.useConsumable(state, 'fiole_rage', null);
  assert.equal(state.buffs.length, 1);
  assert.equal(state.buffs[0].effect, 'berserk');
  assert.equal(state.hero.atq, Math.round(baseAtq * 1.5));
  assert.ok(Math.abs(heroModifiers(state).damageTaken - 0.5) < 1e-9);

  state.consumables.ecorce_fer = 1;
  engine.useConsumable(state, 'ecorce_fer', null);
  assert.ok(Math.abs(heroModifiers(state).damageReduction - 0.4) < 1e-9);

  state.consumables.poudre_eclair = 1;
  engine.useConsumable(state, 'poudre_eclair', null);
  assert.ok(Math.abs(effectiveVit(state) - Math.min(4, 1.4 * 1.6)) < 1e-9);

  state.consumables.parchemin_critique = 1;
  engine.useConsumable(state, 'parchemin_critique', null);
  assert.ok(Math.abs(critChance(state) - 0.55) < 1e-9);

  state.consumables.elixir_vampire = 1;
  engine.useConsumable(state, 'elixir_vampire', null);
  assert.ok(Math.abs(heroModifiers(state).lifesteal - 0.2) < 1e-9);

  state.consumables.potion_regen = 1;
  engine.useConsumable(state, 'potion_regen', null);
  assert.ok(Math.abs(heroModifiers(state).regen - 2) < 1e-9);
});

test('buff par défaut : durée 20 s si durationMs = 0 pour un effet combat', () => {
  const localData = JSON.parse(JSON.stringify(data));
  const rage = localData.consumables.consumables.find((entry) => entry.id === 'fiole_rage');
  rage.durationMs = 0;

  const state = newGame(14);
  state.mode = 'fight';
  state.enemy = { id: 'x', name: 'X', icon: '', maxHp: 100, hp: 100, atq: 1, intervalMs: 1500 };
  state.consumables.fiole_rage = 1;
  useConsumable(state, 'fiole_rage', null, localData);
  assert.equal(state.buffs[0].remainingMs, 20000);
});

test('expiration des buffs : purge, événement et retour aux stats de base', () => {
  const state = newGame(15);
  state.mode = 'fight';
  state.enemy = { id: 'x', name: 'X', icon: '', maxHp: 100, hp: 100, atq: 1, intervalMs: 1500 };
  state.consumables.potion_regen = 1;
  const { events, emit } = recorder();
  engine.useConsumable(state, 'potion_regen', emit);
  assert.equal(state.buffs.length, 1);

  tickBuffs(state, 30000, emit);
  assert.equal(state.buffs.length, 0);
  assert.equal(heroModifiers(state).regen, 0);
  const expired = events.filter((entry) => entry.type === 'buff' && entry.payload.remainingMs === 0);
  assert.ok(expired.length >= 1);
});

/* ------------------------------------------------------------------ */
/* Sauvegarde / rechargement des buffs et stocks                       */
/* ------------------------------------------------------------------ */

test('sauvegarde v4 : buffs et stocks conservés, buffs expirés purgés', () => {
  const state = newGame(16);
  state.consumables = { potion_soin: 3, bombe_feu: 2 };
  state.buffs = [
    { id: 'potion_regen', effect: 'buff_regen', value: 2, secondary: 0, remainingMs: 5000 },
    { id: 'fiole_rage', effect: 'berserk', value: 0.5, secondary: 0.5, remainingMs: 12000 },
  ];

  const reloaded = deserialize(serialize(state));
  assert.deepEqual(reloaded.consumables, { potion_soin: 3, bombe_feu: 2 });
  assert.deepEqual(reloaded.buffs, state.buffs);

  // Un buff orphelin (expiré) est écarté au chargement.
  const raw = serialize(state);
  raw.state.buffs = [
    { id: 'vieux', effect: 'buff_regen', value: 2, secondary: 0, remainingMs: 0 },
  ];
  const cleaned = deserialize(raw);
  assert.deepEqual(cleaned.buffs, []);

  // via engine.loadSave
  const loaded = engine.loadSave({ data, save: serialize(state) });
  assert.deepEqual(loaded.buffs, state.buffs);
  assert.deepEqual(loaded.consumables, state.consumables);
});

test('aucun stock négatif, aucun buff inconnu conservé', () => {
  const state = newGame(17);
  state.consumables = { potion_soin: 0, bombe_feu: -3 };
  state.buffs = [{ id: 'x', effect: 'inconnu', value: 1, secondary: 0, remainingMs: 100 }];

  const reloaded = deserialize(serialize(state));
  assert.deepEqual(reloaded.consumables, {});
  assert.deepEqual(reloaded.buffs, []);
});

/* ------------------------------------------------------------------ */
/* Intégration : victoire et coffre font tomber des consommables       */
/* ------------------------------------------------------------------ */

test('victoire : les consommables tombent via le moteur (PRNG seedé)', () => {
  // Cherche une graine où un mob vaincu lâche un consommable.
  let found = null;
  for (let seed = 1; seed < 500 && !found; seed += 1) {
    const state = newGame(seed);
    state.mode = 'fight';
    state.pendingKind = 'normal';
    state.distance = 20;
    state.nextEncounterM = 40;
    state.hero.atq = 100000;
    state.heroAtkTimer = 0;
    state.enemyAtkTimer = 1e9;
    state.enemy = {
      id: 'x', name: 'X', icon: '', maxHp: 1, hp: 1, atq: 1, intervalMs: 1e9,
    };
    engine.tick(state, 50, data, null);
    if (Object.keys(state.consumables).length > 0) found = state;
  }
  assert.ok(found, 'au moins une graine doit lâcher un consommable');
});
