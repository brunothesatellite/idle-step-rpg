# Données webapp — contenu exporté du moteur Kotlin

Ce dossier contient le **contenu de jeu** aujourd'hui codé en dur dans le moteur
Android (`android/app/src/main/java/com/brunothesatellite/idlesteprpg/engine/`),
sérialisé en JSON pour la webapp. Les fichiers sont **générés** : ne pas les
éditer à la main. La source de vérité reste le Kotlin.

## Commandes

Depuis n'importe quel répertoire (les scripts localisent le dépôt à partir de
leur propre chemin) :

```bash
# Régénérer tous les JSON
python webapp/tools/export_web_data.py

# Valider les JSON produits
python webapp/tools/validate_web_data.py
```

Prérequis : Python 3.10+ (testé avec 3.12), aucune dépendance externe.
Le script d'export lit uniquement les `.kt` du moteur ; il n'écrit que dans
`webapp/js/data/`. Le script de validation ne lit que les JSON produits et les
assets Android.

Options utiles :

```bash
python webapp/tools/export_web_data.py --check          # extraction sans écrire
python webapp/tools/export_web_data.py --out /tmp/data  # autre répertoire
python webapp/tools/validate_web_data.py --dir /tmp/data
```

## Format commun

Chaque fichier est un objet JSON avec :

| Champ | Type | Rôle |
|---|---|---|
| `schemaVersion` | entier | Version du schéma. Actuellement `1`. |
| `source.engineVersion` | chaîne | `versionName` lu dans `android/app/build.gradle.kts` (ex. `0.34.5`). |
| `source.engineFiles` | liste | Fichiers Kotlin pris en compte. |
| `counts` | objet | Compteurs de contrôle. |

Il n'y a **pas d'horodatage ni de hash de commit** : deux exports du même contenu
produisent des fichiers identiques, et un export ne salit pas l'arbre Git à
chaque commit. La version du moteur joue le rôle de provenance.

Encodage : UTF-8 sans BOM, indentation 2 espaces, retours à la ligne LF,
fichier terminé par un saut de ligne.

## Fichiers

### `biomes.json`

`biomes[]` : les 48 biomes dans l'ordre de progression.

```json
{
  "key": "crypts",
  "name": "CRYPTES DE VAEL",
  "fromFloor": 1,
  "title": "Pèlerin des Cryptes",
  "poolKey": "crypts",
  "lootBiome": "crypts",
  "setFamilies": ["veilleur", "os"]
}
```

- `key` : identifiant stable (utilisé comme clé de pool et de butin).
- `lootBiome` : clé de `items.json#byBiome` ; vaut `"generic"` pour les 40
  biomes d'extension qui n'ont pas de table de butin propre dans le moteur.
- `setFamilies` : sets pouvant apparaître dans ce biome (source `BIOME_SETS`).

### `mobs.json`

- `creatures[]` : catalogue **unique** des 438 créatures rencontrées en marche.
  `{ id, name, icon, hpMult, atkMult, intervalMult }`.
- `pools` : `{ biomeKey: { easy: [id…], mid: [id…], hard: [id…] } }`.

Les IDs sont ceux du moteur : nom de fichier de l'icône sans dossier ni
extension (`mon/bat.png` → `bat`). Ils sont stables et indépendants du nom
affiché. Le catalogue est dédupliqué par ID ; une même créature peut être
référencée par plusieurs pools.

### `bosses.json`

- `guardians[]` : catalogue **unique** des 201 gardiens.
- `pools` : `{ biomeKey: [id…] }` (gardiens de la rotation des biomes).
- `special[]` : gardiens de jalon hors rotation, avec `floor` et `step`
  (`step: null` = apparition unique à son palier).

Le total 201 = 193 gardiens de pools + 8 gardiens de jalon.

### `items.json`

- `templates[]` : 46 modèles d'objets de butin
  (`{ id, name, slot, rarity, icon, level, atk, hp, vitPct, critPct, regen, value, effect }`).
  Les champs d'état d'une sauvegarde (`locked`, `identified`, `base*`,
  `fusionLevel`, `maxLevel`, `setName`) ne sont pas exportés : ce sont des
  données d'instance, pas de contenu.
- `byBiome` : `{ biomeKey: [itemId…] }`, plus une clé `"generic"`.
- `sets[]` : les 26 sets `{ id, label, biomes, bonuses: { "2", "4", "6" } }`.
  Les bonus sont les **descriptions textuelles** du moteur ; les valeurs
  numériques sont appliquées par `statsOf` / `setBonusFor` (privé dans
  `Model.kt`, lignes ~2899-2952) et devront être portées en JS, pas lues ici.
- `effects[]` : les 6 effets d'objet avec libellé et description.

Les pièces de set ne sont pas des modèles de butin : le moteur les génère à la
volée (`lootItem` dans `GameEngine.kt`). Seuls le catalogue, les ids de sets et
leurs bonus sont donc exportés.

### `consumables.json`

`consumables[]` : les 16 consommables (les 15 du plan + `viande_sechee`),
avec `id`, `name`, `icon`, `rarity`, `description`, `effect`, `magnitude`,
`durationMs`, `context`, `value`, `secondary`.

### `oaths.json`

- `poolVersion` : version du tirage (`OathEngine.POOL_VERSION`).
- `oaths[]` : les 24 serments `{ id, family, titleFr, titleEn, metric, baseTarget, scale }`.
- `rewards` : `{ FAMILY: { gold, shards, itemChance } }`.

Les cibles sont des valeurs de base ; la mise à l'échelle par palier
(`OathEngine.scaleFactor`) est de la logique, à porter en JS.

### `achievements.json`

- `metaId` : exploit méta (`ach_meta_100`).
- `categoryIcons` : `{ CATEGORY: "ach/…" }`.
- `achievements[]` : les 120 exploits
  `{ id, category, titleFr, titleEn, metric, target, capstone, hidden }`.

## Écarts par rapport au plan

| Élément | Plan (§ 6.5 / § 8.1) | Export réel | Commentaire |
|---|---:|---:|---|
| Biomes | 48 | 48 | 8 de base + 40 d'extension. |
| Créatures | ~438 | **438** | Catalogue dédupliqué par ID. |
| Gardiens | ~201 | **201** | 193 en pools + 8 de jalon. |
| Sets | 26 | **26** | Bonus textuels + appartenance aux biomes. |
| Consommables | 15 | **16** | `viande_sechee` existe dans `CONSUMABLES`. |
| Serments | 24 | **24** | — |
| Exploits | 120 | **120** | — |
| Modèles d'objets | non chiffré | **46** | Butin de biome + butin générique. |

Granularité retenue : un catalogue unique par type + des pools qui référencent
des IDs, plutôt que des objets complets répétés dans chaque pool. Cela garantit
l'unicité des IDs et évite les divergences entre copies.

### Pour la v1 « Cryptes »

Le biome `crypts` contient 15 créatures (5 easy, 6 mid, 4 hard) et 4 gardiens.
La v1 n'en utilisera qu'un sous-ensemble (8 monstres / 2 gardiens) : c'est un
choix de jeu au runtime, pas une donnée à retirer de l'export.

## Points de vigilance pour le portage JS

- **Arrondis** : les stats viennent d'entiers Kotlin (`roundToInt`) ; reproduire
  l'arrondi au plus proche, pas `Math.floor`.
- **Noms** : les `name` exportés sont les noms **bruts du moteur** (souvent en
  français, parfois en anglais pour les créatures). La localisation d'affichage
  passe par des clés i18n ; ne pas coder ces noms en dur dans le rendu.
- **Bonus de sets** : seules les descriptions sont exportées. Les coefficients
  numériques sont dans `setBonusFor` et devront être portés avec `statsOf`.
- **Butin d'extension** : `lootBiome: "generic"` signifie « butin générique »,
  pas « aucun butin ».
- **Gardiens de jalon** : `step: 50` pour la Mère des Abysses (paliers 25, 75,
  125…), les autres n'apparaissent qu'à leur palier de référence.
- **Déterminisme** : ne pas ajouter d'horodatage ni d'ordre dépendant du
  système de fichiers ; l'ordre des listes suit l'ordre de déclaration Kotlin.
