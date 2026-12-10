'use strict';

/* =========================================================================
   LA MARCHE DES ÂMES — PROTOTYPE DE CLIC (phase P0, jetable)

   Objectif : valider le game feel et le rythme « 1 clic = 1 m = 10 pas »
   avant d'écrire le vrai moteur. Tout est simulé localement, sans sauvegarde.

   Contraintes respectées :
   - fichier classique (pas de module ES) pour fonctionner en file:// ;
   - aucune dépendance, aucun build ;
   - boucle logique déterministe à 20 Hz (pas de 50 ms), rendu à 60 Hz ;
   - constantes de tuning regroupées ci-dessous (miroir de l'annexe C).
   ========================================================================= */

const TUNING = Object.freeze({
  // --- Boucle (§ 6.3) ---
  STEP_MS: 50,                  // 20 Hz logique
  MAX_FRAME_MS: 250,            // dt plafonné (anti-spirale)

  // --- Distance (§ 3, annexe A) ---
  METERS_PER_CLICK: 1.0,        // 1 clic = 1 m = 10 pas
  STEPS_PER_METER: 10,
  MAX_METERS_PER_CLICK: 5.0,    // plafond : au moins 2 clics par segment
  PALIER_LENGTH_M: 100,
  PORTAL_AT_M: 100,
  // Retour du test P0 : 10 m (10 clics) entre deux rencontres donnait trop de
  // combats et usait le clic. 20 m = 4 rencontres + 20 m d'approche du portail.
  ENCOUNTER_EVERY_M: 20,
  PALIERS: 10,
  // Bourse de départ (onboarding, § 7.6) : de quoi acheter le bâton et une âme.
  STARTING_GOLD: 250,

  // --- Ferveur / combo (§ 4.3, annexe C) ---
  FERVEUR_MAX: 100,
  FERVEUR_GAIN: 1.0,
  REGULARITY_MIN_MS: 120,
  REGULARITY_MAX_MS: 350,
  REGULARITY_MULT: 1.25,
  SPAM_MS: 80,
  ISOLATED_MS: 600,
  OUT_OF_RHYTHM_MULT: 0.5,
  FERVEUR_DECAY_PER_SEC: 5,
  FERVEUR_DECAY_DELAY_MS: 2000,
  FERVEUR_COMBO_PER_POINT: 0.01, // comboMult = 1 + 0,01 × F

  // --- Frénésie (§ 4.5) ---
  FRENZY_HOLD_MS: 5000,
  FRENZY_DURATION_MS: 12000,
  FRENZY_COOLDOWN_MS: 60000,
  FRENZY_DISTANCE_MULT: 2.0,
  FRENZY_SPEED_MULT: 1.25,
  FRENZY_RETURN_FERVEUR: 50,

  // --- Camp / améliorations (§ 5.2) ---
  STAFF_M_PER_LEVEL: 0.2,
  STAFF_MAX_LEVEL: 10,
  STAFF_BASE_COST: 80,
  STAFF_GROWTH: 1.55,
  SOUL_MPS_PER_LEVEL: 0.1,
  SOUL_MAX_LEVEL: 10,
  SOUL_BASE_COST: 150,
  SOUL_GROWTH: 1.45,

  // --- Combat simulé (inspiré de l'annexe A) ---
  HERO_BASE_ATQ: 18,
  HERO_ATQ_PER_PALIER: 3,
  HERO_BASE_HP: 130,
  HERO_HP_PER_PALIER: 25,
  HERO_ATTACKS_PER_SEC: 1.4,
  ATTACK_FLOOR_MS: 180,
  ENEMY_INTERVAL_MS: 1500,
  BOSS_INTERVAL_MS: 1300,
  CRIT_BASE: 0.05,
  CRIT_PER_FERVEUR: 0.0002,
  CRIT_MULT: 1.6,
  RECOVER_MS: 2500,

  // --- Audio ---
  SOUND_VOLUME: 0.035,
});

/* Éléments d'interface exclus du clic de marche (§ 3.7). */
const EXCLUDED = [
  'button', 'a', 'input', 'select', 'textarea', 'label',
  '[role="button"]', '[data-ui]', '[data-no-step]',
  '.chest', '.gate', '.gate-panel', '.camp-btn', '.tab', '.modal', '.panel', '.tooltip',
].join(',');

const TIERS = [
  { min: 0,  name: 'Tison',        key: 'tison' },
  { min: 25, name: 'Braise',       key: 'braise' },
  { min: 50, name: 'Fournaise',    key: 'fournaise' },
  { min: 75, name: 'Tempête',      key: 'tempete' },
  { min: 100, name: 'Âme ardente', key: 'ame' },
];

const MODE_LABELS = {
  walk: 'Marche',
  fight: 'Combat',
  boss: 'Gardien',
  gate: 'Portail',
  recover: 'Repli',
  end: 'Terminé',
};

const ENEMY_NAMES = [
  'Rôdeur des cryptes', 'Cendreux', 'Ombre voûtée', 'Mange-braise',
  'Veilleur creux', 'Lambeau', 'Suintement', 'Chien de cendre',
  'Écho perdu', 'Cœur froid',
];

const BOSS_NAMES = [
  'Gardien des braises', 'Seigneur cendreux', 'Colosse du seuil',
  'Brasier muet', 'Veilleur du portail', 'Ombre du premier pas',
  'Maître des cryptes', 'Braise ancienne', 'Cœur du palier', 'Seuil incandescent',
];

/* -------------------------------------------------------------------------
   Utilitaires
   ------------------------------------------------------------------------- */

const nf = new Intl.NumberFormat('fr-FR');

function formatInt(value) {
  return nf.format(Math.floor(value));
}

function formatDecimal(value, digits = 1) {
  return value.toFixed(digits).replace('.', ',');
}

function formatDuration(ms) {
  const total = Math.max(0, Math.round(ms / 1000));
  const m = Math.floor(total / 60);
  const s = total % 60;
  return m > 0 ? `${m} min ${String(s).padStart(2, '0')} s` : `${s} s`;
}

function clamp(value, min, max) {
  return Math.min(max, Math.max(min, value));
}

/** PRNG seedé (mulberry32) : les tirages du moteur sont déterministes. */
function mulberry32(seed) {
  let a = seed >>> 0;
  return function next() {
    a = (a + 0x6D2B79F5) >>> 0;
    let t = a;
    t = Math.imul(t ^ (t >>> 15), t | 1);
    t ^= t + Math.imul(t ^ (t >>> 7), t | 61);
    return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
  };
}

/* -------------------------------------------------------------------------
   État
   ------------------------------------------------------------------------- */

function createState() {
  return {
    // Horloge
    elapsed: 0,               // ms de session visible
    running: true,

    // Progression
    palier: 1,
    distance: 0,              // m dans le palier courant (0–100)
    nextEncounterM: TUNING.ENCOUNTER_EVERY_M,
    totalDistanceM: 0,
    totalSteps: 0,
    gold: TUNING.STARTING_GOLD,
    goldEarned: 0,
    portalPassed: false,

    // Ferveur / frénésie
    ferveur: 0,
    lastClickAt: null,        // null = aucun clic encore
    fullSince: null,
    frenzy: { active: false, remaining: 0 },
    frenzyCooldown: 0,
    frenzyCount: 0,
    deaths: 0,

    // Améliorations
    staffLevel: 0,
    soulLevel: 0,

    // Héros / combat
    hero: { hp: TUNING.HERO_BASE_HP, maxHp: TUNING.HERO_BASE_HP, atq: TUNING.HERO_BASE_ATQ },
    enemy: null,
    heroAtkTimer: 0,
    enemyAtkTimer: 0,
    recoverTimer: 0,
    pendingKind: 'normal',
    mode: 'walk',

    // Mesures (livrable clé)
    startAt: null,
    totalClicks: 0,
    palierClicks: 0,
    palierTime: 0,
    walkTime: 0,
    fightTime: 0,
    palierLog: [],

    // Divers
    sounds: true,
    rng: mulberry32(0x5eed1e),
  };
}

let state = createState();

/* -------------------------------------------------------------------------
   Références DOM
   ------------------------------------------------------------------------- */

const dom = {
  scene: document.getElementById('scene'),
  stage: document.getElementById('stage'),
  hero: document.getElementById('hero'),
  enemy: document.getElementById('enemy'),
  gateVisual: document.getElementById('gate-visual'),
  gatePanel: document.getElementById('gate-panel'),
  gatePass: document.getElementById('gate-pass'),
  gateFarm: document.getElementById('gate-farm'),
  gateCamp: document.getElementById('gate-camp'),
  heroBar: document.getElementById('hero-bar'),
  enemyBar: document.getElementById('enemy-bar'),
  heroHpFill: document.getElementById('hero-hp-fill'),
  enemyHpFill: document.getElementById('enemy-hp-fill'),
  enemyName: document.getElementById('enemy-name'),
  log: document.getElementById('combat-log'),
  fx: document.getElementById('fx-layer'),
  frenzyBanner: document.getElementById('frenzy-banner'),
  soundBtn: document.getElementById('btn-sound'),
  restartBtn: document.getElementById('btn-restart'),
  endScreen: document.getElementById('end-screen'),
  endStats: document.getElementById('end-stats'),
  endPaliers: document.getElementById('end-paliers'),
  endRestart: document.getElementById('end-restart'),
  buyStaff: document.getElementById('buy-staff'),
  buySoul: document.getElementById('buy-soul'),
  staffCost: document.getElementById('staff-cost'),
  staffDesc: document.getElementById('staff-desc'),
  soulCost: document.getElementById('soul-cost'),
  soulDesc: document.getElementById('soul-desc'),
  hud: {
    palier: document.getElementById('hud-palier'),
    distance: document.getElementById('hud-distance'),
    steps: document.getElementById('hud-steps'),
    gold: document.getElementById('hud-gold'),
    passive: document.getElementById('hud-passive'),
    mode: document.getElementById('hud-mode'),
    tier: document.getElementById('hud-tier'),
    ferveur: document.getElementById('hud-ferveur'),
    frenzy: document.getElementById('hud-frenzy'),
    meter: document.getElementById('ferveur-meter'),
    ferveurFill: document.getElementById('ferveur-fill'),
  },
  progressFill: document.getElementById('progress-fill'),
  progressText: document.getElementById('progress-text'),
};

const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)');

/* -------------------------------------------------------------------------
   Audio minimal (WebAudio, déverrouillé au premier geste)
   ------------------------------------------------------------------------- */

let audioCtx = null;

function ensureAudio() {
  if (!state.sounds) return null;
  if (!audioCtx) {
    const Ctx = window.AudioContext || window.webkitAudioContext;
    if (!Ctx) return null;
    try { audioCtx = new Ctx(); } catch { return null; }
  }
  if (audioCtx.state === 'suspended') audioCtx.resume();
  return audioCtx;
}

function playTone(freq, duration = 0.06, type = 'sine', volume = 1) {
  const ctx = ensureAudio();
  if (!ctx) return;
  const osc = ctx.createOscillator();
  const gain = ctx.createGain();
  osc.type = type;
  osc.frequency.value = freq;
  gain.gain.setValueAtTime(0.0001, ctx.currentTime);
  gain.gain.exponentialRampToValueAtTime(TUNING.SOUND_VOLUME * volume, ctx.currentTime + 0.008);
  gain.gain.exponentialRampToValueAtTime(0.0001, ctx.currentTime + duration);
  osc.connect(gain).connect(ctx.destination);
  osc.start();
  osc.stop(ctx.currentTime + duration + 0.02);
}

function playStepSound() {
  playTone(190 + Math.random() * 70, 0.05, 'sine', 1);
}

function playFightSound() {
  playTone(120 + Math.random() * 40, 0.04, 'triangle', 0.7);
}

function playGoldSound() {
  playTone(520, 0.07, 'triangle', 1);
  setTimeout(() => playTone(680, 0.08, 'triangle', 0.9), 70);
}

function playFrenzySound() {
  [330, 440, 660].forEach((freq, i) => {
    setTimeout(() => playTone(freq, 0.16, 'sawtooth', 0.7), i * 110);
  });
}

/* -------------------------------------------------------------------------
   Calculs dérivés
   ------------------------------------------------------------------------- */

function baseMetersPerClick() {
  return TUNING.METERS_PER_CLICK + TUNING.STAFF_M_PER_LEVEL * state.staffLevel;
}

function comboMultiplier() {
  return 1 + TUNING.FERVEUR_COMBO_PER_POINT * state.ferveur;
}

function metersPerClick() {
  const frenzyMult = state.frenzy.active ? TUNING.FRENZY_DISTANCE_MULT : 1;
  return Math.min(
    TUNING.MAX_METERS_PER_CLICK,
    baseMetersPerClick() * comboMultiplier() * frenzyMult,
  );
}

function passiveMetersPerSecond() {
  return TUNING.SOUL_MPS_PER_LEVEL * state.soulLevel;
}

function palierName() {
  return `Palier ${state.palier}`;
}

function tierOf(ferveur) {
  let tier = TIERS[0];
  for (const item of TIERS) {
    if (ferveur >= item.min) tier = item;
  }
  return tier;
}

function staffCost(level) {
  if (level >= TUNING.STAFF_MAX_LEVEL) return Infinity;
  return Math.round(TUNING.STAFF_BASE_COST * Math.pow(TUNING.STAFF_GROWTH, level));
}

function soulCost(level) {
  if (level >= TUNING.SOUL_MAX_LEVEL) return Infinity;
  return Math.round(TUNING.SOUL_BASE_COST * Math.pow(TUNING.SOUL_GROWTH, level));
}

function enemyStats(kind) {
  const p = state.palier;
  if (kind === 'boss') {
    return {
      name: BOSS_NAMES[(p - 1) % BOSS_NAMES.length],
      maxHp: 360 + 55 * (p - 1),
      atq: 9 + 2.2 * (p - 1),
      interval: TUNING.BOSS_INTERVAL_MS,
    };
  }
  return {
    name: ENEMY_NAMES[(p * 3 + Math.floor(state.distance / 10)) % ENEMY_NAMES.length],
    maxHp: 55 + 34 * (p - 1),
    atq: 6 + 2.2 * (p - 1),
    interval: TUNING.ENEMY_INTERVAL_MS,
  };
}

function heroAttackInterval() {
  const base = 1000 / (TUNING.HERO_ATTACKS_PER_SEC * (1 + 0.004 * state.ferveur));
  const frenzy = state.frenzy.active ? TUNING.FRENZY_SPEED_MULT : 1;
  return Math.max(TUNING.ATTACK_FLOOR_MS, base / frenzy);
}

/* -------------------------------------------------------------------------
   Journal
   ------------------------------------------------------------------------- */

function pushLog(text, className = '') {
  const line = document.createElement('div');
  line.textContent = text;
  if (className) line.className = className;
  dom.log.appendChild(line);
  while (dom.log.children.length > 4) dom.log.removeChild(dom.log.firstChild);
}

/* -------------------------------------------------------------------------
   Ferveur, frénésie
   ------------------------------------------------------------------------- */

/** Ajoute de la ferveur avec le bonus/malus de régularité. Retourne le gain. */
function addFerveur(base) {
  const now = state.elapsed;
  let gain = base;

  if (state.lastClickAt !== null) {
    const delta = now - state.lastClickAt;
    if (delta >= TUNING.REGULARITY_MIN_MS && delta <= TUNING.REGULARITY_MAX_MS) {
      gain *= TUNING.REGULARITY_MULT;
    } else if (delta < TUNING.SPAM_MS || delta > TUNING.ISOLATED_MS) {
      gain *= TUNING.OUT_OF_RHYTHM_MULT;
    }
  }

  state.ferveur = Math.min(TUNING.FERVEUR_MAX, state.ferveur + gain);
  state.lastClickAt = now;
  return gain;
}

function startFrenzy() {
  state.frenzy.active = true;
  state.frenzy.remaining = TUNING.FRENZY_DURATION_MS;
  state.frenzyCount += 1;
  state.fullSince = null;
  if (!reducedMotion.matches) document.body.classList.add('is-frenzy');

  dom.frenzyBanner.hidden = false;
  // La bannière disparaît toute seule.
  window.setTimeout(() => { dom.frenzyBanner.hidden = true; }, 1800);

  pushLog('Frénésie ! Distance ×2 et attaques accélérées.', 'log-gold');
  playFrenzySound();
}

function endFrenzy() {
  state.frenzy.active = false;
  state.frenzy.remaining = 0;
  state.ferveur = TUNING.FRENZY_RETURN_FERVEUR;
  state.frenzyCooldown = TUNING.FRENZY_COOLDOWN_MS;
  state.fullSince = null;
  document.body.classList.remove('is-frenzy');
  pushLog('La frénésie retombe. Ferveur ramenée à 50.', '');
}

function tickFrenzy(dt) {
  const s = state;

  if (s.frenzy.active) {
    s.frenzy.remaining -= dt;
    if (s.frenzy.remaining <= 0) endFrenzy();
    return;
  }

  if (s.frenzyCooldown > 0) {
    s.frenzyCooldown = Math.max(0, s.frenzyCooldown - dt);
    s.fullSince = null;
    return;
  }

  if (s.ferveur >= TUNING.FERVEUR_MAX - 0.001) {
    if (s.fullSince === null) s.fullSince = s.elapsed;
    else if (s.elapsed - s.fullSince >= TUNING.FRENZY_HOLD_MS) startFrenzy();
  } else {
    s.fullSince = null;
  }
}

/* -------------------------------------------------------------------------
   Distance, rencontres, portail
   ------------------------------------------------------------------------- */

/**
 * Avance la distance en s'arrêtant à la prochaine borne (rencontre, portail,
 * gardien). Retourne la distance réellement parcourue.
 */
function advanceDistance(amount) {
  const s = state;
  if (s.mode !== 'walk' || amount <= 0) return 0;

  let remaining = amount;
  let moved = 0;

  while (remaining > 1e-9) {
    const limit = nextBoundaryM();
    const room = limit - s.distance;

    if (room > 1e-9) {
      const step = Math.min(room, remaining);
      s.distance += step;
      s.totalDistanceM += step;
      moved += step;
      remaining -= step;
      if (s.distance < limit - 1e-9) break;
    }

    // Borne atteinte : la rencontre coupe la marche.
    onBoundary();
    if (s.mode !== 'walk') break;
  }

  return moved;
}

/** Prochaine borne : rencontre, portail (une fois) ou gardien de palier. */
function nextBoundaryM() {
  const s = state;
  let limit = Math.min(s.nextEncounterM, TUNING.PALIER_LENGTH_M);
  if (!s.portalPassed && TUNING.PORTAL_AT_M <= limit) limit = TUNING.PORTAL_AT_M;
  return limit;
}

function onBoundary() {
  const s = state;
  const at = s.distance;
  // Le portail prime sur la rencontre : à 100 m, c'est le gardien qui suit.
  if (!s.portalPassed && at >= TUNING.PORTAL_AT_M - 1e-9) {
    openGate();
  } else if (at >= TUNING.PALIER_LENGTH_M - 1e-9) {
    startEncounter('boss');
  } else {
    startEncounter('normal');
  }
}

function openGate() {
  const s = state;
  s.mode = 'gate';
  dom.gatePanel.hidden = false;
  pushLog(`Le portail se dresse à ${TUNING.PORTAL_AT_M} m. Choisissez.`, 'log-gold');
}

function passGate() {
  const s = state;
  if (s.mode !== 'gate') return;
  // Comme le moteur Android (prepareGate -> engageBoss) : franchir le portail
  // engage immédiatement le gardien, sans marche intermédiaire.
  s.portalPassed = true;
  s.nextEncounterM = TUNING.PALIER_LENGTH_M;
  dom.gatePanel.hidden = true;
  pushLog('Vous franchissez le portail — le gardien se dresse devant vous.', 'log-danger');
  startEncounter('boss');
}

/** Comme le moteur Android (farmFromGate) : repartir du début du palier. */
function farmFromGate() {
  const s = state;
  if (s.mode !== 'gate') return;
  s.portalPassed = false;
  s.distance = 0;
  s.nextEncounterM = TUNING.ENCOUNTER_EVERY_M;
  s.mode = 'walk';
  dom.gatePanel.hidden = true;
  pushLog('Vous rebroussez chemin pour farmer le palier.', '');
}

function startEncounter(kind) {
  const s = state;
  const stats = enemyStats(kind);

  s.mode = kind === 'boss' ? 'boss' : 'fight';
  s.pendingKind = kind;
  s.enemy = { ...stats, hp: stats.maxHp };
  s.hero.maxHp = TUNING.HERO_BASE_HP + TUNING.HERO_HP_PER_PALIER * (s.palier - 1);
  s.hero.atq = TUNING.HERO_BASE_ATQ + TUNING.HERO_ATQ_PER_PALIER * (s.palier - 1);
  s.hero.hp = Math.min(s.hero.hp, s.hero.maxHp);
  if (s.hero.hp <= 0) s.hero.hp = s.hero.maxHp;
  s.heroAtkTimer = 320;
  s.enemyAtkTimer = 700;

  pushLog(
    kind === 'boss'
      ? `Le ${stats.name} barre le passage.`
      : `Une rencontre : ${stats.name}.`,
    kind === 'boss' ? 'log-danger' : '',
  );
}

/* -------------------------------------------------------------------------
   Combat automatique
   ------------------------------------------------------------------------- */

function tickCombat(dt) {
  const s = state;
  if (!s.enemy) return;

  s.heroAtkTimer -= dt;
  s.enemyAtkTimer -= dt;

  if (s.heroAtkTimer <= 0 && s.enemy.hp > 0) {
    heroAttack();
    s.heroAtkTimer = heroAttackInterval();
  }

  if (s.mode !== 'fight' && s.mode !== 'boss') return;

  if (s.enemyAtkTimer <= 0 && s.hero.hp > 0 && s.enemy.hp > 0) {
    enemyAttack();
    s.enemyAtkTimer = s.enemy.interval;
  }
}

function heroAttack() {
  const s = state;
  if (!s.enemy) return;

  const critChance = TUNING.CRIT_BASE + TUNING.CRIT_PER_FERVEUR * s.ferveur;
  const crit = s.rng() < critChance;
  let dmg = s.hero.atq * (0.9 + s.rng() * 0.2);
  if (crit) dmg *= TUNING.CRIT_MULT;
  dmg = Math.max(1, Math.round(dmg));

  s.enemy.hp = Math.max(0, s.enemy.hp - dmg);
  if (crit) pushLog(`Critique ! ${dmg} dégâts.`, 'log-gold');

  if (s.enemy.hp <= 0) winFight();
}

function enemyAttack() {
  const s = state;
  if (!s.enemy) return;

  let dmg = s.enemy.atq * (0.9 + s.rng() * 0.2);
  dmg = Math.max(1, Math.round(dmg));
  s.hero.hp = Math.max(0, s.hero.hp - dmg);

  if (s.hero.hp <= 0) loseFight();
}

function winFight() {
  const s = state;
  const isBoss = s.mode === 'boss';
  const gold = isBoss ? (6 + 3 * s.palier) * 5 + 25 : 6 + 3 * s.palier;

  s.gold += gold;
  s.goldEarned += gold;
  playGoldSound();
  floatText(`+${gold} or`, null, null, 'is-gold');

  if (isBoss) {
    finishPalier();
  } else {
    s.mode = 'walk';
    s.enemy = null;
    s.hero.hp = Math.min(s.hero.maxHp, s.hero.hp + s.hero.maxHp * 0.3);
    s.nextEncounterM += TUNING.ENCOUNTER_EVERY_M;
    pushLog(`Victoire — +${gold} or.`, 'log-gold');
  }
}

function loseFight() {
  const s = state;
  s.mode = 'recover';
  s.recoverTimer = TUNING.RECOVER_MS;
  s.deaths += 1;
  s.hero.hp = 0;
  pushLog('Vous tombez. La défaite n’est qu’un détour…', 'log-danger');
}

function tickRecover(dt) {
  const s = state;
  s.recoverTimer -= dt;
  if (s.recoverTimer > 0) return;

  s.hero.hp = s.hero.maxHp;
  s.enemy = null;
  pushLog('Vous vous relevez. La rencontre reprend.', '');
  startEncounter(s.pendingKind);
}

function finishPalier() {
  const s = state;
  const bonus = 100 + 50 * s.palier;
  s.gold += bonus;
  s.goldEarned += bonus;

  s.palierLog.push({
    palier: s.palier,
    ms: s.palierTime,
    clicks: s.palierClicks,
  });

  pushLog(`${palierName()} franchi — +${bonus} or.`, 'log-gold');

  if (s.palier >= TUNING.PALIERS) {
    endSession();
    return;
  }

  s.palier += 1;
  s.distance = 0;
  s.nextEncounterM = TUNING.ENCOUNTER_EVERY_M;
  s.portalPassed = false;
  s.palierTime = 0;
  s.palierClicks = 0;
  s.hero.maxHp = TUNING.HERO_BASE_HP + TUNING.HERO_HP_PER_PALIER * (s.palier - 1);
  s.hero.hp = s.hero.maxHp;
  s.enemy = null;
  s.mode = 'walk';
}

/* -------------------------------------------------------------------------
   Tick principal (20 Hz)
   ------------------------------------------------------------------------- */

function tick(dt) {
  const s = state;
  if (!s.running || s.mode === 'end') return;

  s.elapsed += dt;
  s.palierTime += dt;

  if (s.mode === 'walk' || s.mode === 'gate') {
    s.walkTime += dt;
  } else if (s.mode === 'fight' || s.mode === 'boss' || s.mode === 'recover') {
    s.fightTime += dt;
  }

  // Marche passive des âmes errantes (uniquement hors combat / portail).
  if (s.mode === 'walk') {
    const passive = passiveMetersPerSecond();
    if (passive > 0) {
      const moved = advanceDistance(passive * (dt / 1000));
      if (moved > 0) {
        s.totalSteps += moved * TUNING.STEPS_PER_METER;
      }
    }
  }

  // Décroissance de la ferveur après 2 s sans clic (pas pendant la frénésie).
  if (!s.frenzy.active && s.lastClickAt !== null) {
    const since = s.elapsed - s.lastClickAt;
    if (since > TUNING.FERVEUR_DECAY_DELAY_MS) {
      s.ferveur = Math.max(0, s.ferveur - TUNING.FERVEUR_DECAY_PER_SEC * (dt / 1000));
    }
  }

  tickFrenzy(dt);

  if (s.mode === 'fight' || s.mode === 'boss') {
    tickCombat(dt);
  } else if (s.mode === 'recover') {
    tickRecover(dt);
  }
}

/* -------------------------------------------------------------------------
   Clic / pas
   ------------------------------------------------------------------------- */

function doStep(clientX, clientY) {
  const s = state;
  if (s.mode === 'end' || s.mode === 'recover') return;

  ensureAudio();
  s.totalClicks += 1;
  s.palierClicks += 1;

  // Pendant un combat : la ferveur seulement (pas de dégâts, pas de distance).
  if (s.mode === 'fight' || s.mode === 'boss') {
    const gain = addFerveur(TUNING.FERVEUR_GAIN);
    floatText(`+${formatDecimal(gain, 2)} ferveur`, clientX, clientY, 'is-ferveur');
    shakeScene();
    playFightSound();
    return;
  }

  // Au portail : la ferveur seulement.
  if (s.mode === 'gate') {
    const gain = addFerveur(0.5);
    floatText(`+${formatDecimal(gain, 2)} ferveur`, clientX, clientY, 'is-ferveur');
    shakeScene();
    playFightSound();
    return;
  }

  if (s.mode !== 'walk') return;

  const wanted = metersPerClick();
  const moved = advanceDistance(wanted);

  s.totalSteps += moved * TUNING.STEPS_PER_METER;

  floatText(`+${formatDecimal(moved, moved < 1 ? 2 : 1)} m`, clientX, clientY, '');
  addFerveur(TUNING.FERVEUR_GAIN);
  shakeScene();
  playStepSound();
}

/* -------------------------------------------------------------------------
   Feedback visuel
   ------------------------------------------------------------------------- */

let shakeTimer = null;

function shakeScene() {
  if (reducedMotion.matches) return;
  dom.stage.classList.remove('shake');
  // Forcer un reflow pour rejouer l'animation même sur des clics rapprochés.
  void dom.stage.offsetWidth;
  dom.stage.classList.add('shake');
  window.clearTimeout(shakeTimer);
  shakeTimer = window.setTimeout(() => dom.stage.classList.remove('shake'), 120);
}

function floatText(text, clientX, clientY, className) {
  const rect = dom.scene.getBoundingClientRect();
  const x = clientX == null ? rect.width * 0.5 : clientX - rect.left;
  const y = clientY == null ? rect.height * 0.45 : clientY - rect.top;

  const span = document.createElement('span');
  span.className = 'float-num' + (className ? ' ' + className : '');
  span.textContent = text;
  span.style.left = `${clamp(x, 30, rect.width - 30)}px`;
  span.style.top = `${clamp(y, 30, rect.height - 80)}px`;
  dom.fx.appendChild(span);

  span.addEventListener('animationend', () => span.remove(), { once: true });
  // Filet de sécurité si l'animation est désactivée.
  window.setTimeout(() => span.remove(), 1200);
}

/* -------------------------------------------------------------------------
   Camp (achats)
   ------------------------------------------------------------------------- */

function buyStaff() {
  const s = state;
  if (s.staffLevel >= TUNING.STAFF_MAX_LEVEL) return;
  const cost = staffCost(s.staffLevel);
  if (s.gold < cost) return;

  s.gold -= cost;
  s.staffLevel += 1;
  pushLog(`Bâton de marche — niveau ${s.staffLevel}.`, 'log-gold');
  playGoldSound();
  updateShop();
}

function buySoul() {
  const s = state;
  if (s.soulLevel >= TUNING.SOUL_MAX_LEVEL) return;
  const cost = soulCost(s.soulLevel);
  if (s.gold < cost) return;

  s.gold -= cost;
  s.soulLevel += 1;
  pushLog(`Âme errante — niveau ${s.soulLevel} (+${formatDecimal(passiveMetersPerSecond(), 1)} m/s).`, 'log-gold');
  playGoldSound();
  updateShop();
}

function updateShop() {
  const s = state;

  const staffMaxed = s.staffLevel >= TUNING.STAFF_MAX_LEVEL;
  const staffPrice = staffCost(s.staffLevel);
  dom.staffCost.textContent = staffMaxed ? 'Niveau max' : `${formatInt(staffPrice)} or`;
  dom.staffDesc.textContent = staffMaxed
    ? `+${formatDecimal(baseMetersPerClick(), 1)} m par clic · niveau max atteint`
    : `+${formatDecimal(TUNING.STAFF_M_PER_LEVEL, 1)} m par clic · niveau ${s.staffLevel} / ${TUNING.STAFF_MAX_LEVEL}`;
  dom.buyStaff.disabled = staffMaxed || s.gold < staffPrice;

  const soulMaxed = s.soulLevel >= TUNING.SOUL_MAX_LEVEL;
  const soulPrice = soulCost(s.soulLevel);
  dom.soulCost.textContent = soulMaxed ? 'Niveau max' : `${formatInt(soulPrice)} or`;
  dom.soulDesc.textContent = soulMaxed
    ? `+${formatDecimal(passiveMetersPerSecond(), 1)} m/s · niveau max atteint`
    : `+${formatDecimal(TUNING.SOUL_MPS_PER_LEVEL, 1)} m/s passif · niveau ${s.soulLevel} / ${TUNING.SOUL_MAX_LEVEL}`;
  dom.buySoul.disabled = soulMaxed || s.gold < soulPrice;
}

/* -------------------------------------------------------------------------
   Rendu (60 Hz, valeurs différées)
   ------------------------------------------------------------------------- */

let lastHudUpdate = -Infinity;

function setText(node, value) {
  if (node && node.textContent !== value) node.textContent = value;
}

function render(now) {
  const s = state;

  // Barres et position : chaque frame pour rester fluide.
  const progress = clamp(s.distance / TUNING.PALIER_LENGTH_M, 0, 1);
  dom.progressFill.style.transform = `scaleX(${progress})`;

  const heroPos = 8 + 78 * progress;
  dom.hero.style.left = `${heroPos}%`;

  if (s.hero) {
    const heroRatio = clamp(s.hero.hp / Math.max(1, s.hero.maxHp), 0, 1);
    dom.heroHpFill.style.transform = `scaleX(${heroRatio})`;
  }
  if (s.enemy) {
    const enemyRatio = clamp(s.enemy.hp / Math.max(1, s.enemy.maxHp), 0, 1);
    dom.enemyHpFill.style.transform = `scaleX(${enemyRatio})`;
  }

  // Portail : de plus en plus visible à l'approche.
  const revealFrom = Math.min(60, TUNING.PORTAL_AT_M - 10);
  const gateOpacity = s.distance < revealFrom
    ? 0.18
    : 0.18 + 0.72 * clamp((s.distance - revealFrom) / Math.max(1, TUNING.PORTAL_AT_M - revealFrom), 0, 1);
  dom.gateVisual.style.opacity = String(gateOpacity);

  const inCombat = s.mode === 'fight' || s.mode === 'boss' || s.mode === 'recover';
  dom.enemy.hidden = !inCombat;
  dom.enemyBar.hidden = !inCombat;
  dom.heroBar.hidden = !inCombat;
  if (s.enemy) setText(dom.enemyName, s.enemy.name);

  // HUD : rafraîchi à ~10 Hz seulement (§ 6.7).
  if (now - lastHudUpdate < 100) return;
  lastHudUpdate = now;

  setText(dom.hud.palier, `${s.palier} / ${TUNING.PALIERS}`);
  setText(dom.hud.distance, `${Math.floor(s.distance)} / ${TUNING.PALIER_LENGTH_M} m`);
  setText(dom.hud.steps, formatInt(s.totalSteps));
  setText(dom.hud.gold, formatInt(s.gold));
  setText(dom.hud.passive, `${formatDecimal(passiveMetersPerSecond(), 1)} m/s`);
  setText(dom.hud.mode, MODE_LABELS[s.mode] || s.mode);

  const tier = tierOf(s.ferveur);
  setText(dom.hud.tier, tier.name);
  dom.hud.tier.dataset.tier = tier.key;
  setText(dom.hud.ferveur, `${Math.round(s.ferveur)} / ${TUNING.FERVEUR_MAX}`);
  dom.hud.meter.setAttribute('aria-valuenow', String(Math.round(s.ferveur)));
  dom.hud.ferveurFill.style.transform = `scaleX(${clamp(s.ferveur / TUNING.FERVEUR_MAX, 0, 1)})`;

  if (s.frenzy.active) {
    setText(dom.hud.frenzy, `Frénésie ${formatDecimal(s.frenzy.remaining / 1000, 1)} s`);
  } else if (s.frenzyCooldown > 0) {
    setText(dom.hud.frenzy, `Repos ${Math.ceil(s.frenzyCooldown / 1000)} s`);
  } else {
    setText(dom.hud.frenzy, '');
  }

  setText(dom.progressText, `${Math.floor(s.distance)} m`);
  updateShop();

  // Le mode "recover" fige le panneau du portail.
  dom.gatePanel.hidden = s.mode !== 'gate';
}

/* -------------------------------------------------------------------------
   Fin de session et statistiques (livrable clé)
   ------------------------------------------------------------------------- */

function endSession() {
  const s = state;
  s.mode = 'end';
  s.running = false;

  const totalSec = Math.max(0.001, s.elapsed / 1000);
  const totalDuration = s.elapsed;
  const fightPct = totalDuration > 0 ? Math.round((s.fightTime / totalDuration) * 100) : 0;
  const walkPct = 100 - fightPct;
  const clicksPerSec = s.totalClicks / totalSec;
  const avgMetersPerClick = s.totalClicks > 0 ? s.totalDistanceM / s.totalClicks : 0;
  const avgClicksPerPalier = s.palierLog.length > 0
    ? s.palierLog.reduce((sum, p) => sum + p.clicks, 0) / s.palierLog.length
    : 0;

  const rows = [
    ['Temps total', formatDuration(totalDuration)],
    ['Clics totaux', formatInt(s.totalClicks)],
    ['Clics / s (moyenne)', formatDecimal(clicksPerSec, 2)],
    ['Distance totale', `${formatInt(Math.round(s.totalDistanceM))} m`],
    ['Pas', formatInt(Math.round(s.totalSteps))],
    ['Distance moyenne par clic', `${formatDecimal(avgMetersPerClick, 2)} m`],
    ['Clics moyens par palier', formatInt(avgClicksPerPalier)],
    ['Or gagné', `${formatInt(s.goldEarned)} or`],
    ['Temps de combat', `${formatDuration(s.fightTime)} (${fightPct} %)`],
    ['Temps de marche', `${formatDuration(s.walkTime)} (${walkPct} %)`],
    ['Frénésies déclenchées', formatInt(s.frenzyCount)],
    ['Replis (défaites)', formatInt(s.deaths)],
  ];

  dom.endStats.replaceChildren();
  for (const [label, value] of rows) {
    const row = document.createElement('div');
    row.className = 'end-row';
    const left = document.createElement('span');
    left.textContent = label;
    const right = document.createElement('span');
    right.textContent = value;
    row.append(left, right);
    dom.endStats.appendChild(row);
  }

  dom.endPaliers.replaceChildren();
  for (const entry of s.palierLog) {
    const row = document.createElement('div');
    row.className = 'end-palier';
    const left = document.createElement('span');
    left.innerHTML = `<strong>Palier ${entry.palier}</strong>`;
    const right = document.createElement('span');
    right.textContent = `${formatDuration(entry.ms)} · ${formatInt(entry.clicks)} clics`;
    row.append(left, right);
    dom.endPaliers.appendChild(row);
  }

  dom.gatePanel.hidden = true;
  dom.endScreen.hidden = false;
  dom.endRestart.focus();
  document.body.classList.remove('is-frenzy');
}

/* -------------------------------------------------------------------------
   Redémarrage
   ------------------------------------------------------------------------- */

function restart() {
  const keepSounds = state.sounds;
  state = createState();
  state.sounds = keepSounds;
  lastHudUpdate = -Infinity;
  dom.endScreen.hidden = true;
  dom.gatePanel.hidden = true;
  dom.frenzyBanner.hidden = true;
  dom.log.replaceChildren();
  dom.fx.replaceChildren();
  dom.enemy.hidden = true;
  dom.enemyBar.hidden = true;
  dom.heroBar.hidden = true;
  dom.hero.style.left = '8%';
  dom.progressFill.style.transform = 'scaleX(0)';
  dom.heroHpFill.style.transform = 'scaleX(1)';
  dom.enemyHpFill.style.transform = 'scaleX(1)';
  dom.hud.ferveurFill.style.transform = 'scaleX(0)';
  document.body.classList.remove('is-frenzy');
  updateShop();
  updateSoundButton();
  pushLog('La marche reprend au premier palier.', '');
  dom.scene.focus();
}

/* -------------------------------------------------------------------------
   Entrées : pointeur, clavier
   ------------------------------------------------------------------------- */

let pointerStart = null;

dom.scene.addEventListener('pointerdown', (event) => {
  if (event.button !== 0) return;
  if (event.target.closest(EXCLUDED)) return;
  pointerStart = { x: event.clientX, y: event.clientY, id: event.pointerId };
});

dom.scene.addEventListener('pointerup', (event) => {
  if (!pointerStart || event.pointerId !== pointerStart.id) return;
  const dx = event.clientX - pointerStart.x;
  const dy = event.clientY - pointerStart.y;
  pointerStart = null;

  if (Math.hypot(dx, dy) > 8) return;          // drag : pas de pas
  if (event.target.closest(EXCLUDED)) return;   // bouton / panneau
  if (state.mode === 'end') return;

  doStep(event.clientX, event.clientY);
});

dom.scene.addEventListener('pointercancel', () => { pointerStart = null; });

dom.scene.addEventListener('contextmenu', (event) => event.preventDefault());

window.addEventListener('keydown', (event) => {
  if (event.key !== ' ' && event.key !== 'Enter') return;

  const active = document.activeElement;
  const isInteractive = active && (
    active.tagName === 'INPUT' ||
    active.tagName === 'TEXTAREA' ||
    active.tagName === 'SELECT' ||
    active.tagName === 'BUTTON' ||
    active.isContentEditable
  );
  if (isInteractive) return;
  if (state.mode === 'end') return;

  event.preventDefault();
  const rect = dom.scene.getBoundingClientRect();
  doStep(rect.left + rect.width * 0.5, rect.top + rect.height * 0.42);
});

/* -------------------------------------------------------------------------
   Boutons
   ------------------------------------------------------------------------- */

dom.buyStaff.addEventListener('click', buyStaff);
dom.buySoul.addEventListener('click', buySoul);
dom.gatePass.addEventListener('click', passGate);
dom.gateFarm.addEventListener('click', farmFromGate);
dom.gateCamp.addEventListener('click', () => {
  pushLog('Vous campez au seuil. Le portail attend toujours.', '');
  dom.buyStaff.focus();
});

dom.restartBtn.addEventListener('click', () => {
  if (window.confirm('Recommencer la session du prototype ?')) restart();
});
dom.endRestart.addEventListener('click', restart);

function updateSoundButton() {
  dom.soundBtn.textContent = state.sounds ? 'Sons : activés' : 'Sons : coupés';
  dom.soundBtn.setAttribute('aria-pressed', String(state.sounds));
}

dom.soundBtn.addEventListener('click', () => {
  state.sounds = !state.sounds;
  updateSoundButton();
  if (state.sounds) {
    ensureAudio();
    playTone(420, 0.06, 'sine', 0.8);
  }
});

/* -------------------------------------------------------------------------
   Visibilité : pause de la boucle, pas de production hors ligne
   ------------------------------------------------------------------------- */

document.addEventListener('visibilitychange', () => {
  if (document.hidden) {
    pointerStart = null;
  } else {
    lastFrame = performance.now();
    accumulator = 0;
  }
});

/* -------------------------------------------------------------------------
   Boucle : logique 20 Hz, rendu 60 Hz (annexe B / § 6.3)
   ------------------------------------------------------------------------- */

let lastFrame = performance.now();
let accumulator = 0;

function frame(now) {
  // dt plafonné : un onglet en arrière-plan ne déclenche pas 10 000 ticks.
  const dt = Math.min(TUNING.MAX_FRAME_MS, now - lastFrame);
  lastFrame = now;

  if (!document.hidden && state.running) {
    accumulator += dt;
    let guard = 0;
    while (accumulator >= TUNING.STEP_MS && guard < 20) {
      tick(TUNING.STEP_MS);
      accumulator -= TUNING.STEP_MS;
      guard += 1;
    }
  } else {
    accumulator = 0;
  }

  render(now);
  requestAnimationFrame(frame);
}

/* -------------------------------------------------------------------------
   Démarrage
   ------------------------------------------------------------------------- */

function boot() {
  state.startAt = performance.now();
  updateShop();
  updateSoundButton();
  pushLog('Cliquez dans la scène pour faire votre premier pas.', '');
  render(performance.now());
  requestAnimationFrame(frame);
}

boot();
