import { TUNING } from '../data/balance.js';
import { heroAttackInterval, makeEnemy, refreshHero } from './stats.js';

/**
 * Combat P1 simplifié : attaque automatique, dégâts ATQ × U(0,9;1,1),
 * critique, frénésie +25 % de vitesse. Pas de capacités ni de pression.
 *
 * `tickCombat` retourne `'victory'` / `'defeat'` : les transitions de haut
 * niveau (palier suivant, reprise, etc.) restent dans le moteur.
 */

const HERO_FIRST_DELAY_MS = 320;
const ENEMY_FIRST_DELAY_MS = 700;

function critChance(state) {
  return Math.min(
    TUNING.CRIT_CAP,
    TUNING.CRIT_BASE + TUNING.CRIT_PER_FERVEUR * (state.ferveur || 0),
  );
}

/** Démarre une rencontre (normale ou gardien) et réinitialise les minuteurs. */
export function startEncounter(state, data, kind, rng, emit) {
  const enemy = makeEnemy(state, data, kind, rng);

  state.mode = kind === 'boss' ? 'boss' : 'fight';
  state.pendingKind = kind;
  state.enemy = enemy;

  refreshHero(state);
  if (state.hero.hp <= 0) state.hero.hp = state.hero.maxHp;

  state.heroAtkTimer = HERO_FIRST_DELAY_MS;
  state.enemyAtkTimer = ENEMY_FIRST_DELAY_MS;

  emit?.('encounter', { kind, enemyName: enemy.name });
  emit?.('log', {
    text: kind === 'boss'
      ? `${enemy.name} barre le passage.`
      : `Une rencontre : ${enemy.name}.`,
    tone: kind === 'boss' ? 'danger' : 'neutral',
  });
}

/** Attaque du héros ; retourne true si l'ennemi est vaincu. */
function heroAttack(state, rng, emit) {
  const enemy = state.enemy;
  if (!enemy) return false;

  const crit = rng.next() < critChance(state);
  let damage = state.hero.atq * (0.9 + rng.next() * 0.2);
  if (crit) damage *= TUNING.CRIT_MULT;
  damage = Math.max(1, Math.round(damage));

  enemy.hp = Math.max(0, enemy.hp - damage);
  if (crit) {
    emit?.('log', { text: `Critique ! ${damage} dégâts.`, tone: 'gold' });
  }
  return enemy.hp <= 0;
}

/** Attaque de l'ennemi ; retourne true si le héros tombe. */
function enemyAttack(state, rng) {
  const enemy = state.enemy;
  if (!enemy) return false;

  let damage = enemy.atq * (0.9 + rng.next() * 0.2);
  damage = Math.max(1, Math.round(damage));
  state.hero.hp = Math.max(0, state.hero.hp - damage);
  return state.hero.hp <= 0;
}

function rewardVictory(state, emit) {
  const kind = state.pendingKind === 'boss' ? 'boss' : 'normal';
  const palier = state.palier;
  const gold = kind === 'boss' ? (6 + 3 * palier) * 5 + 25 : 6 + 3 * palier;

  state.gold += gold;
  state.goldEarned += gold;

  emit?.('victory', { gold, kind });
  emit?.('log', { text: `Victoire — +${gold} or.`, tone: 'gold' });
  return { gold, kind };
}

function loseFight(state, emit) {
  state.mode = 'recover';
  state.recoverTimer = TUNING.RECOVER_MS;
  state.deaths += 1;
  state.hero.hp = 0;
  state.heroAtkTimer = 0;
  state.enemyAtkTimer = 0;

  emit?.('defeat', {});
  emit?.('log', { text: 'Vous tombez. La défaite n’est qu’un détour…', tone: 'danger' });
}

/**
 * Un pas de combat (dt ms).
 * @returns {'victory'|'defeat'|null}
 */
export function tickCombat(state, dt, rng, emit) {
  if (!state.enemy) return null;

  state.heroAtkTimer -= dt;
  state.enemyAtkTimer -= dt;

  if (state.heroAtkTimer <= 0 && state.enemy.hp > 0) {
    const killed = heroAttack(state, rng, emit);
    state.heroAtkTimer = heroAttackInterval(state);
    state.hero.intervalMs = Math.round(state.heroAtkTimer);
    if (killed) {
      rewardVictory(state, emit);
      return 'victory';
    }
  }

  if (state.mode !== 'fight' && state.mode !== 'boss') return null;

  if (state.enemyAtkTimer <= 0 && state.hero.hp > 0 && state.enemy.hp > 0) {
    const fallen = enemyAttack(state, rng);
    state.enemyAtkTimer = state.enemy.intervalMs;
    if (fallen) {
      loseFight(state, emit);
      return 'defeat';
    }
  }

  return null;
}

/**
 * Repli non punitif : après 2,5 s, le héros se relève et la rencontre reprend.
 * @returns {boolean} true si la rencontre a repris
 */
export function tickRecover(state, dt, data, rng, emit) {
  if (state.mode !== 'recover') return false;

  state.recoverTimer -= dt;
  if (state.recoverTimer > 0) return false;

  state.hero.hp = state.hero.maxHp;
  state.enemy = null;
  emit?.('log', { text: 'Vous vous relevez. La rencontre reprend.', tone: 'neutral' });
  startEncounter(state, data, state.pendingKind || 'normal', rng, emit);
  return true;
}
