#!/usr/bin/env node
/* =========================================================================
   tools/validate_assets.mjs — vérifie que chaque `icon` référencé par les
   données de jeu existe bien dans `webapp/assets/`.

   Usage : node tools/validate_assets.mjs
   Sortie : 0 si tout est présent, 1 sinon (liste des manques).
   ========================================================================= */

import { existsSync, readFileSync, readdirSync, statSync } from 'node:fs';
import { fileURLToPath } from 'node:url';
import { dirname, join, resolve } from 'node:path';

const here = dirname(fileURLToPath(import.meta.url));
const webappRoot = resolve(here, '..');
const assetsRoot = join(webappRoot, 'assets');
const dataRoot = join(webappRoot, 'js', 'data');

/** Sources de données et fonction d'extraction des listes d'objets. */
const SOURCES = [
  { file: 'items.json', label: 'items', pick: (json) => json.templates },
  { file: 'mobs.json', label: 'mobs', pick: (json) => json.creatures },
  { file: 'bosses.json', label: 'bosses', pick: (json) => json.guardians },
  { file: 'consumables.json', label: 'consumables', pick: (json) => json.consumables },
];

const REQUIRED_DIRS = ['fonts', 'hero', 'mon', 'item', 'env', 'fx', 'audio', 'music'];

const REQUIRED_FILES = [
  'fonts/press-start-2p.woff2',
  'fonts/pixelify-sans.woff2',
  'fx/cloud_fire0.png',
  'fx/cloud_fire1.png',
  'fx/heart.png',
  'CREDITS.md',
  'licenses/CC0-1.0.txt',
  // 14 WAV réellement présents dans le dépôt (le contrat en annonce 15).
  'audio/boss.wav',
  'audio/chest.wav',
  'audio/consume.wav',
  'audio/crit.wav',
  'audio/defeat.wav',
  'audio/hit.wav',
  'audio/hurt.wav',
  'audio/level.wav',
  'audio/spell_bell.wav',
  'audio/spell_fire.wav',
  'audio/spell_ice.wav',
  'audio/ui_tap.wav',
  'audio/upgrade.wav',
  'audio/victory.wav',
  // Couches minimales du paper-doll (mapping HeroLook.kt).
  'hero/human_m.png',
  'hero/body_robe.png',
  'hero/body_plate.png',
  'hero/body_mail_gray.png',
  'hero/body_leather.png',
  'hero/body_coat.png',
  'hero/aragorn.png',
  'hero/coat_red.png',
  'hero/legs_plate.png',
  'hero/legs_mail.png',
  'hero/legs_cloth.png',
  'hero/pants_brown.png',
  'hero/middle_green.png',
  'hero/middle_brown2.png',
  'hero/boots_metal.png',
  'hero/boots_leather.png',
  'hero/head_hood.png',
  'hero/head_crown.png',
  'hero/head_helm_gray.png',
  'hero/helm_plume.png',
  'hero/helm_green.png',
  'hero/horned.png',
  'hero/buckler_round.png',
  'hero/shield_kite1.png',
  'hero/lshield_gold.png',
  'hero/weapon_staff.png',
  'hero/weapon_dagger.png',
  'hero/weapon_axe.png',
  'hero/weapon_mace.png',
  'hero/weapon_spear.png',
  'hero/weapon_whip.png',
  'hero/weapon_greatsword.png',
  'hero/long_sword_slant.png',
  'hero/broadsword.png',
];

const REQUIRED_MUSIC = ['crypts_1.ogg', 'crypts_2.ogg'];

function fail(message) {
  console.error(`✗ ${message}`);
  process.exitCode = 1;
}

function main() {
  if (!existsSync(assetsRoot)) {
    fail(`dossier assets introuvable : ${assetsRoot}`);
    return;
  }

  let checked = 0;
  let missing = 0;
  const seen = new Set();

  for (const source of SOURCES) {
    const file = join(dataRoot, source.file);
    if (!existsSync(file)) {
      fail(`données introuvables : ${source.file}`);
      continue;
    }

    let json;
    try {
      json = JSON.parse(readFileSync(file, 'utf8'));
    } catch (error) {
      fail(`${source.file} : JSON invalide (${error.message})`);
      continue;
    }

    const list = source.pick(json);
    if (!Array.isArray(list)) {
      fail(`${source.file} : liste « ${source.label} » absente`);
      continue;
    }

    const icons = [...new Set(list.map((entry) => entry?.icon).filter(Boolean))];
    let sourceMissing = 0;

    for (const icon of icons) {
      const rel = String(icon).replace(/^\/+/, '');
      if (seen.has(rel)) continue;
      seen.add(rel);
      checked += 1;

      const target = join(assetsRoot, rel);
      if (!existsSync(target) || !statSync(target).isFile()) {
        sourceMissing += 1;
        missing += 1;
        console.error(`  manquant : assets/${rel}  (${source.file})`);
      }
    }

    console.log(
      `${source.file.padEnd(18)} ${String(icons.length).padStart(4)} icônes · `
      + `${sourceMissing === 0 ? 'OK' : `${sourceMissing} manquante(s)`}`,
    );
  }

  for (const dir of REQUIRED_DIRS) {
    const target = join(assetsRoot, dir);
    if (!existsSync(target) || !statSync(target).isDirectory()) {
      fail(`dossier attendu absent : assets/${dir}`);
    }
  }

  for (const rel of REQUIRED_FILES) {
    const target = join(assetsRoot, rel);
    if (!existsSync(target) || !statSync(target).isFile()) {
      fail(`fichier attendu absent : assets/${rel}`);
    }
  }

  for (const track of REQUIRED_MUSIC) {
    const target = join(assetsRoot, 'music', track);
    if (!existsSync(target) || !statSync(target).isFile()) {
      fail(`piste musicale attendue absente : assets/music/${track}`);
    }
  }

  let musicCount = 0;
  try {
    musicCount = readdirSync(join(assetsRoot, 'music')).filter((name) => name.endsWith('.ogg')).length;
  } catch {
    musicCount = 0;
  }
  if (musicCount < 8 || musicCount > 12) {
    fail(`${musicCount} pistes OGG : la sélection doit rester entre 8 et 12.`);
  }

  if (missing > 0) {
    fail(`${missing} icône(s) manquante(s) sur ${checked} référencées.`);
    return;
  }

  console.log(`\n✓ ${checked} icônes vérifiées — toutes présentes dans webapp/assets/`);
}

main();
