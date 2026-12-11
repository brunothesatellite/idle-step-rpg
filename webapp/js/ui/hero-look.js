/* =========================================================================
   ui/hero-look.js — port fidèle du paper-doll Android (`HeroLook.kt`)

   Fonctions pures : elles ne lisent que l'objet équipé (name, icon, rarity)
   et renvoient un chemin d'asset relatif au dossier `assets/`.
   Aucun accès DOM, aucun accès au moteur : testables en isolation.
   ========================================================================= */

/** Préfixe de tous les chemins renvoyés par ce module. */
export const HERO_ASSET_ROOT = 'assets/';

/** Emplacements lus par le paper-doll, dans l'ordre du contrat. */
export const HERO_SLOTS = Object.freeze(['body', 'feet', 'head', 'hands', 'weapon', 'talisman']);

function norm(value) {
  return String(value ?? '').toLocaleLowerCase('fr-FR');
}

/** Nom de fichier d'icône sans dossier ni extension (`item/shield1.png` → `shield1`). */
export function iconStem(icon) {
  return norm(icon).split('/').pop().replace(/\.[a-z0-9]+$/i, '');
}

/**
 * Vrai si l'objet de mains est un bouclier (icône ou nom connu).
 * Reproduit `isShield` de `Model.kt`.
 */
export function isShield(item) {
  if (!item) return false;
  const stem = iconStem(item.icon);
  if (stem.startsWith('buckler') || stem.startsWith('shield') || stem.startsWith('large_shield')) {
    return true;
  }
  const name = norm(item.name);
  return name.includes('rondache') || name.includes('bouclier') || name.includes('pavois');
}

/** Couche du corps selon l'armure. `heroBodyLayer` de `HeroLook.kt`. */
export function heroBodyLayer(body) {
  if (!body) return null;
  const name = norm(body.name);
  const icon = norm(body.icon);
  if (name.includes('robe') || name.includes('suaire') || icon.includes('robe')) {
    return 'hero/body_robe.png';
  }
  if (icon.includes('ice_dragon')) return 'hero/body_metal_blue.png';
  if (icon.includes('shadow_dragon')) return 'hero/body_mesh_black.png';
  if (
    name.includes('plate') || name.includes('harnois') || name.includes('carapace')
    || icon.includes('plate') || icon.includes('gold_dragon')
  ) {
    return 'hero/body_plate.png';
  }
  if (
    name.includes('maille') || name.includes('cotte')
    || icon.includes('scale_mail') || icon.includes('ring_mail')
  ) {
    return 'hero/body_mail_gray.png';
  }
  if (
    name.includes('cuir') || name.includes('peau') || name.includes('écorce')
    || name.includes('mousse') || name.includes('feuille')
    || icon.includes('leather') || icon.includes('animal_skin')
  ) {
    return 'hero/body_leather.png';
  }
  if (
    name.includes('tunique') || name.includes('manteau') || name.includes('veste')
    || icon.includes('coat')
  ) {
    return 'hero/body_coat.png';
  }
  if (body.rarity === 'legendary') return 'hero/aragorn.png';
  return 'hero/coat_red.png';
}

/** Couche de tête. `heroHeadLayer` de `HeroLook.kt`. */
export function heroHeadLayer(head) {
  if (!head) return null;
  const name = norm(head.name);
  const icon = norm(head.icon);
  const high = head.rarity === 'rare' || head.rarity === 'epic' || head.rarity === 'legendary';

  if (name.includes('capuche') || name.includes('masque') || icon.includes('hood')) {
    return 'hero/head_hood.png';
  }
  if (name.includes('couronne') || icon.includes('crown')) return 'hero/head_crown.png';
  if (name.includes('elfique')) return 'hero/head_hood_green.png';
  if (name.includes('art')) return 'hero/helm_plume.png';
  if (
    name.includes('gravé') || name.includes('grave') || name.includes('cryptes')
  ) {
    return 'hero/head_helm_gray.png';
  }
  if (name.includes('plume')) return 'hero/helm_plume.png';
  if (
    name.includes('heaume') || name.includes('casque')
    || icon.includes('helmet') || icon.includes('helm')
  ) {
    if (head.rarity === 'legendary') return 'hero/horned.png';
    return high ? 'hero/head_helm_gray.png' : 'hero/helm_green.png';
  }
  if (head.rarity === 'legendary') return 'hero/horned.png';
  return high ? 'hero/head_helm_gray.png' : 'hero/helm_green.png';
}

/** Couche de bottes. `heroBootsLayer` de `HeroLook.kt`. */
export function heroBootsLayer(feet) {
  if (!feet) return null;
  const name = norm(feet.name);
  const icon = norm(feet.icon);
  if (name.includes('mousse')) return 'hero/middle_green.png';
  if (name.includes('cime') || name.includes('givre') || name.includes('glace')) {
    return 'hero/boots_metal.png';
  }
  if (
    name.includes('soie') || name.includes('limier') || name.includes('feuille')
    || name.includes('cuir') || icon.includes('leather')
  ) {
    return 'hero/boots_leather.png';
  }
  if (
    name.includes('métal') || name.includes('fer') || name.includes('acier')
    || icon.includes('metal')
  ) {
    return 'hero/boots_metal.png';
  }
  if (feet.rarity === 'epic' || feet.rarity === 'rare' || feet.rarity === 'legendary') {
    return 'hero/middle_green.png';
  }
  return 'hero/middle_brown2.png';
}

/** Couche de jambes. `heroLegsLayer` de `HeroLook.kt`. */
export function heroLegsLayer(body) {
  if (!body) return 'hero/pants_brown.png';
  const name = norm(body.name);
  const icon = norm(body.icon);
  if (
    name.includes('plate') || name.includes('harnois') || name.includes('carapace')
    || icon.includes('plate') || icon.includes('gold_dragon')
  ) {
    return 'hero/legs_plate.png';
  }
  if (
    name.includes('maille') || name.includes('cotte')
    || icon.includes('scale_mail') || icon.includes('ring_mail')
  ) {
    return 'hero/legs_mail.png';
  }
  if (
    name.includes('robe') || name.includes('suaire') || name.includes('tunique')
    || name.includes('manteau') || icon.includes('robe') || icon.includes('coat')
  ) {
    return 'hero/legs_cloth.png';
  }
  return 'hero/pants_brown.png';
}

/** Couche d'arme. `heroWeaponLayerAt` de `HeroLook.kt`. */
export function heroWeaponLayerAt(weapon, rarity) {
  if (!weapon) return null;
  const name = norm(weapon.name);
  const icon = norm(weapon.icon);
  const high = rarity === 'rare' || rarity === 'epic' || rarity === 'legendary';
  if (icon.includes('staff') || name.includes('bâton') || name.includes('sceptre')) {
    return 'hero/weapon_staff.png';
  }
  if (icon.includes('dagger') || name.includes('dague')) return 'hero/weapon_dagger.png';
  if (icon.includes('axe') || name.includes('hache')) return 'hero/weapon_axe.png';
  if (
    icon.includes('mace') || icon.includes('eveningstar') || icon.includes('flail')
    || name.includes('masse') || name.includes('marteau') || name.includes('fléau')
  ) {
    return 'hero/weapon_mace.png';
  }
  if (
    icon.includes('spear') || icon.includes('lance') || icon.includes('halberd')
    || name.includes('lance') || name.includes('hallebarde')
  ) {
    return 'hero/weapon_spear.png';
  }
  if (icon.includes('whip') || name.includes('fouet')) return 'hero/weapon_whip.png';
  if (
    icon.includes('greatsword')
    || (high && (name.includes('épée') || name.includes('lame')))
  ) {
    return 'hero/weapon_greatsword.png';
  }
  return high ? 'hero/long_sword_slant.png' : 'hero/broadsword.png';
}

/** Couche d'arme avec la rareté de l'objet. */
export function heroWeaponLayer(weapon) {
  return weapon ? heroWeaponLayerAt(weapon, weapon.rarity) : null;
}

/** Couche de bouclier. `heroShieldLayer` de `HeroLook.kt`. */
export function heroShieldLayer(hands) {
  if (!hands || !isShield(hands)) return null;
  const stem = iconStem(hands.icon);
  if (stem.startsWith('buckler1')) return 'hero/buckler_round.png';
  if (stem.startsWith('buckler2')) return 'hero/buckler_rb.png';
  if (stem.startsWith('buckler3')) return 'hero/buckler_green.png';
  if (stem.startsWith('shield1')) return 'hero/shield_kite1.png';
  if (stem.startsWith('shield2')) return 'hero/shield_kite4.png';
  if (stem.startsWith('shield3')) return 'hero/shield_kite_abyss.png';
  if (stem.startsWith('large_shield1')) return 'hero/lshield_long_red.png';
  if (stem.startsWith('large_shield2')) return 'hero/lshield_quartered.png';
  if (stem.startsWith('large_shield3')) return 'hero/lshield_gold.png';
  return null;
}

/** Item équipé d'un emplacement, quel que soit le format d'état (uid ou objet). */
export function equippedItem(state, slot) {
  const raw = state?.equipment?.[slot];
  if (!raw) return null;
  if (typeof raw === 'object') return raw;
  const items = state?.inventory?.items;
  if (!Array.isArray(items)) return null;
  return items.find((item) => item && Number(item.uid) === Number(raw)) || null;
}

/**
 * Couches du paper-doll dans l'ordre de dessin (fond → premier plan).
 * Port de `heroLookLayers` : human, body, legs, boots, head, shield, weapon.
 */
export function heroLookLayers(state) {
  const body = equippedItem(state, 'body');
  const feet = equippedItem(state, 'feet');
  const head = equippedItem(state, 'head');
  const hands = equippedItem(state, 'hands');
  const weapon = equippedItem(state, 'weapon');

  const layers = ['hero/human_m.png'];
  const push = (layer) => {
    if (layer && !layers.includes(layer)) layers.push(layer);
  };
  push(heroBodyLayer(body));
  push(heroLegsLayer(body));
  push(heroBootsLayer(feet));
  push(heroHeadLayer(head));
  push(heroShieldLayer(hands));
  push(heroWeaponLayer(weapon));
  return layers;
}

/** Signature stable des couches : sert de clé de cache au rendu DOM. */
export function heroLookSignature(layers) {
  return Array.isArray(layers) ? layers.join('|') : '';
}

/** Vrai si un talisman équipé justifie un halo discret (objet à effet). */
export function hasTalismanHalo(state) {
  const talisman = equippedItem(state, 'talisman');
  return Boolean(talisman?.effect);
}

/** Chemin webapp d'une couche : `hero/x.png` → `assets/hero/x.png`. */
export function heroAssetPath(relative) {
  return `${HERO_ASSET_ROOT}${String(relative).replace(/^\/+/, '')}`;
}
