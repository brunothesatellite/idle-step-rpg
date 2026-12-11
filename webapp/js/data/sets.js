/**
 * Bonus numériques des 26 sets (P3.1).
 *
 * Portage direct de `android/…/engine/Model.kt#setBonusFor` (lignes ~2899-2952).
 * Les descriptions textuelles restent dans `items.json#sets` (contenu exporté) :
 * ce module ne contient que les coefficients appliqués par le moteur.
 *
 * Unités (contrat P3 § 3) :
 * - `atkPct`, `hpPct`, `lifesteal`, `damageReduction`, `bossDamage`,
 *   `critDamage` : fractions (0,04 = +4 %).
 * - `vitPct` : points de pourcentage (5 = +5 % de VIT), comme les `vitPct`
 *   d'équipement.
 * - `crit` : points de pourcentage de critique (3 = +3 points).
 * - `regen` : PV par seconde.
 *
 * Un palier (`tier`) vaut 1 pour 2 pièces, 2 pour 4 pièces, 3 pour 6 pièces.
 */

function bonus(fields = {}) {
  return {
    atkPct: 0,
    hpPct: 0,
    vitPct: 0,
    crit: 0,
    regen: 0,
    lifesteal: 0,
    damageReduction: 0,
    bossDamage: 0,
    critDamage: 0,
    ...fields,
  };
}

/** Identifiants des 26 sets (ordre de `items.json#sets`). */
export const SET_IDS = Object.freeze([
  'veilleur', 'braise', 'givre', 'os', 'toile', 'cendre', 'forge', 'serment',
  'bois', 'abysse', 'trone', 'marais', 'profondeurs', 'ruche', 'jungle', 'glace',
  'cristal', 'machine', 'enfer', 'vide', 'aube', 'mangrove', 'maree', 'prisme',
  'zenith', 'eternite',
]);

/**
 * Bonus d'un set pour un palier (1/2/3). Retourne toujours un objet complet à
 * zéro pour un set inconnu.
 *
 * @param {string} name identifiant de set
 * @param {1|2|3} tier palier de pièces
 */
export function setBonusFor(name, tier) {
  const t = Math.max(1, Math.min(3, Math.trunc(tier) || 1));

  switch (name) {
    case 'veilleur': return bonus({ atkPct: 0.04 * t, hpPct: 0.04 * t });
    case 'braise': return bonus({ crit: 3 * t, lifesteal: 0.05 * t });
    case 'givre': return bonus({ vitPct: 5 * t, regen: 0.3 * t });
    case 'os': return bonus({ atkPct: 0.04 * t, hpPct: 0.04 * t });
    case 'toile': return bonus({ vitPct: 3 * t, crit: 2 * t });
    case 'cendre': return bonus({ atkPct: 0.04 * t, crit: 2 * t });
    case 'forge': return bonus({ hpPct: 0.04 * t, damageReduction: 0.03 * t });
    case 'serment': return bonus({ atkPct: 0.04 * t, bossDamage: 0.08 * t });
    case 'bois': return bonus({ vitPct: 4 * t, regen: 0.35 * t });
    case 'abysse': return bonus({ hpPct: 0.04 * t, lifesteal: 0.04 * t });
    case 'trone': return bonus({ atkPct: 0.04 * t, critDamage: 0.15 * t });
    case 'marais': return bonus({ atkPct: 0.04 * t, hpPct: 0.04 * t });
    case 'profondeurs': return bonus({ atkPct: 0.04 * t, hpPct: 0.04 * t });
    case 'ruche': return bonus({ vitPct: 3 * t, crit: 2 * t });
    case 'jungle': return bonus({ vitPct: 4 * t, regen: 0.35 * t });
    case 'glace': return bonus({ vitPct: 5 * t, damageReduction: 0.02 * t });
    case 'cristal': return bonus({ crit: 3 * t, critDamage: 0.10 * t });
    case 'machine': return bonus({ hpPct: 0.04 * t, damageReduction: 0.03 * t });
    case 'enfer': return bonus({ atkPct: 0.05 * t, bossDamage: 0.06 * t });
    case 'vide': return bonus({ crit: 2 * t, lifesteal: 0.04 * t });
    case 'aube': return bonus({ hpPct: 0.04 * t, regen: 0.3 * t });
    case 'mangrove':
      return bonus({
        vitPct: 4 * t,
        regen: t >= 2 ? 0.4 * (t - 1) : 0,
        damageReduction: t >= 3 ? 0.04 : 0,
      });
    case 'maree':
      return bonus({
        hpPct: 0.04 * t,
        lifesteal: t >= 2 ? 0.04 * (t - 1) : 0,
        regen: t >= 3 ? 0.4 : 0,
      });
    case 'prisme':
      return bonus({
        crit: 2 * t,
        critDamage: t >= 2 ? 0.12 * (t - 1) : 0,
        atkPct: t >= 3 ? 0.04 : 0,
      });
    case 'zenith':
      return bonus({
        atkPct: 0.04 * t,
        bossDamage: t >= 2 ? 0.08 * (t - 1) : 0,
        vitPct: t >= 3 ? 4 : 0,
      });
    case 'eternite':
      return bonus({
        atkPct: 0.04 * t,
        hpPct: 0.04 * t,
        damageReduction: t >= 3 ? 0.04 : t >= 2 ? 0.03 : 0,
        critDamage: t >= 3 ? 0.06 : 0,
      });
    default:
      return bonus();
  }
}

export default { SET_IDS, setBonusFor };
