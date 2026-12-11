import { TUNING } from '../data/balance.js';
import {
  critChance,
  heroAttackInterval,
  heroModifiers,
  makeEnemy,
  refreshHero,
} from './stats.js';

/**
 * Combat P1 simplifié : attaque automatique, dégâts ATQ × U(0,9;1,1),
 * critique, frénésie +25 % de vitesse. Pas de capacités ni de pression.
 *
 * `tickCombat` retourne `'victory'` / `'defeat'` : les transitions de haut
 * niveau (palier suivant, reprise, etc.) restent dans le moteur.
 */

const HERO_FIRST_DELAY_MS = 320;
const ENEMY_FIRST_DELAY_MS = 700;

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

/**
 * Attaque du héros (P3) :
 * `ATQ × U(0,9;1,1) × (1 + bossDamage si gardien) × (crit ? 1,6 + critDamage : 1)`.
 * Le vol de vie soigne immédiatement. Retourne true si l'ennemi est vaincu.
 */
function heroAttack(state, rng, emit) {
  const enemy = state.enemy;
  if (!enemy) return false;

  const markers = heroModifiers(state);
  const isBoss = state.pendingKind === 'boss' || state.mode === 'boss';
  const crit = rng.next() < critChance(state);
  let damage = state.hero.atq * (0.9 + rng.next() * 0.2);
  if (isBoss) damage *= 1 + markers.bossDamage;
  if (crit) damage *= TUNING.CRIT_MULT + markers.critDamage;
  damage = Math.max(1, Math.round(damage));

  enemy.hp = Math.max(0, enemy.hp - damage);

  if (markers.lifesteal > 0 && state.hero.hp > 0) {
    const healed = damage * markers.lifesteal;
    if (healed > 0) {
      state.hero.hp = Math.min(state.hero.maxHp, state.hero.hp + healed);
    }
  }

  if (crit) {
    emit?.('log', { text: `Critique ! ${damage} dégâts.`, tone: 'gold' });
  }
  return enemy.hp <= 0;
}

/**
 * Attaque de l'ennemi : dégâts réduits par `damageReduction` (≤ 75 %) et
 * augmentés par les buffs « vulnérable » (berserk).
 */
function enemyAttack(state, rng) {
  const enemy = state.enemy;
  if (!enemy) return false;

  const markers = heroModifiers(state);
  let damage = enemy.atq * (0.9 + rng.next() * 0.2);
  damage *= 1 - Math.min(TUNING.DAMAGE_REDUCTION_CAP, markers.damageReduction);
  damage *= 1 + markers.damageTaken;
  damage = Math.max(1, Math.round(damage));

  state.hero.hp = Math.max(0, state.hero.hp - damage);
  return state.hero.hp <= 0;
}

/**
 * Régénération passive : `hero.hp += regen × dt`, plafonnée à `maxHp`.
 * Appliquée à chaque tick, hors combat comprise. Ne ressuscite pas un héros à 0.
 */
export function tickRegen(state, dt) {
  if (!state || !(dt > 0) || state.mode === 'end') return 0;
  const hero = state.hero;
  if (!hero || !(hero.hp > 0) || hero.hp >= hero.maxHp) return 0;

  const regen = heroModifiers(state).regen;
  if (!(regen > 0)) return 0;

  const before = hero.hp;
  hero.hp = Math.min(hero.maxHp, hero.hp + regen * (dt / 1000));
  return hero.hp - before;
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

/**
 * Défaite : repli de 20 m sur la grille de 20 m du palier, puis récupération.
 * On repart en marche (la rencontre perdue n'est pas relancée) et le portail
 * doit être repassé : indispensable après une défaite contre un gardien.
 */
function loseFight(state, emit) {
  const from = state.distance;
  // Recul de 20 m, arrondi vers le bas sur la grille de rencontres (20 m).
  // À 60 m → 40 m ; à 100 m (gardien) → 80 m ; à 20 m → 0 m.
  const to = Math.max(0, Math.floor((from - TUNING.ENCOUNTER_EVERY_M) / TUNING.ENCOUNTER_EVERY_M)
    * TUNING.ENCOUNTER_EVERY_M);

  state.distance = to;
  state.nextEncounterM = Math.min(
    TUNING.PALIER_LENGTH_M,
    to + TUNING.ENCOUNTER_EVERY_M,
  );
  state.portalPassed = false;
  state.pendingKind = null;
  state.enemy = null;

  state.mode = 'recover';
  state.recoverTimer = TUNING.RECOVER_MS;
  state.deaths += 1;
  state.hero.hp = 0;
  state.heroAtkTimer = 0;
  state.enemyAtkTimer = 0;

  emit?.('defeat', { from, to });
  emit?.('log', {
    text: `Défaite — repli de 20 m (${Math.round(from)} m → ${Math.round(to)} m).`,
    tone: 'danger',
  });
}

/**
 * Un pas de combat (dt ms).
 * @returns {'victory'|'defeat'|null}
 */
export function tickCombat(state, dt, rng, emit) {
  if (!state.enemy) return null;

  // Un consommable de dégâts a pu tuer l'ennemi hors du rythme d'attaque.
  if (state.enemy.hp <= 0) {
    rewardVictory(state, emit);
    return 'victory';
  }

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
 * Fin du repli : le héros se relève avec 60 % de ses PV max et repart en
 * marche. La rencontre perdue n'est PAS relancée (pas de boucle infinie) ;
 * la prochaine borne (`nextEncounterM`) déclenchera une nouvelle rencontre.
 * @returns {boolean} true si le repli est terminé
 */
export function tickRecover(state, dt, _data, _rng, emit) {
  if (state.mode !== 'recover') return false;

  state.recoverTimer -= dt;
  if (state.recoverTimer > 0) return false;

  const maxHp = state.hero.maxHp;
  state.hero.hp = Math.max(1, Math.round(maxHp * 0.6));
  state.hero.intervalMs = Math.round(heroAttackInterval(state));
  state.enemy = null;
  state.pendingKind = null;
  state.mode = 'walk';

  emit?.('log', { text: 'Vous vous relevez, à 60 % de vos forces. La marche reprend.', tone: 'neutral' });
  return true;
}
