# DungeonStep - La Marche des Âmes v0.34.5

> Le guide complet gagne une annexe des 26 ensembles et une planche d'équipement sans double scrollbar, et les noms de créatures FR/EN sont harmonisés.

## Guide complet — Annexe des ensembles

- Nouvelle **Annexe — Ensembles** : les **26 ensembles** du jeu (11 de base, 15 d'extension), les séries de paliers où ils tombent et leurs bonus à **2, 4 et 6 pièces**.
- Le tableau est **généré au build depuis les sources du jeu** : noms, paliers et bonus restent alignés sur le code, sans recopie manuelle.
- L'annexe est disponible en **français et en anglais**, avec les intitulés de sets traduits comme dans le Codex.
- Les colonnes s'empilent sur mobile ; le tableau reste lisible à l'impression.

## Guide complet — Annexe Équipement

- La planche d'équipement intégrée s'adapte désormais à sa **hauteur réelle** : plus de barre de défilement interne ni de **double scrollbar** dans la page du guide.
- Le redimensionnement suit le chargement, la rotation et les changements de taille de fenêtre.

## Noms de créatures

- **153 noms français** corrigés : ordre des mots, hybrides anglais et accords. Exemples : `Mana vipère` → **Vipère de mana**, `Trapdoor araignée` → **Araignée piégeuse**, `Guerrier homme-poisson`, `Scarabée foreur`, `Mite de courroux`.
- **59 noms anglais** rendus descriptifs : les variantes numérotées deviennent des noms de créatures. Exemples : `Hydra 5` → **Five-Headed Hydra**, `Butterfly 1` → **Blue Butterfly**, `Hell Wizard 50` → **Minor Hell Wizard**, `Abomination Large 1` → **Legged Abomination**.
- **Codex et guide FR/EN régénérés** : 636 noms par langue, alignés sur `strings.xml` et vérifiés par `tools/check_docs.py`.

## Données et compatibilité

- **Sauvegarde v13 inchangée**, aucune migration.
- **323 tests** unitaires, lint Android OK, encodage propre, documents alignés.
- Aucun changement de règles, d'équilibrage ou de comportement de jeu : le lot est documentaire et i18n.

## Installation

- **APK** : `La-Marche-des-Ames-v0.34.5.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.34.5.aab` pour Play.
- SHA-256 APK : 145770AA7881071A9998AF35EC9B4E2BF8EBE26CCF5C0C023FEEF9A7214CF182
- SHA-256 AAB : D2287A4AE79755AE9BF769104E8ABC9C8348ABCF56AE1C5C473197BB7486CC93
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## English summary

v0.34.5 adds a **26-set annex** to the complete guide (11 base sets, 15 extensions, floor ranges and 2/4/6-piece bonuses, generated from the game sources at build time in FR and EN) and fixes the embedded equipment board so it grows to its real height with no nested scrollbar. It also harmonises creature names: 153 French fixes and 59 descriptive English names (`Hydra 5` → **Five-Headed Hydra**, `Butterfly 1` → **Blue Butterfly**, `Hell Wizard 50` → **Minor Hell Wizard**). The Codex and both guides are regenerated with 636 aligned names per language. Save v13 is unchanged, 323 unit tests, green Android lint, clean encoding and docs checked. SHA-256 APK : 145770AA7881071A9998AF35EC9B4E2BF8EBE26CCF5C0C023FEEF9A7214CF182.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
