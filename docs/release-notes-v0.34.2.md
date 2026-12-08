# DungeonStep - La Marche des Âmes v0.34.2

> La seconde passe de noms français corrige les matières, les zombies, les élémentaires et les rôles, et le guide complet retrouve un Codex à jour.

## Noms de créatures, suite

- **87 corrections supplémentaires** dans le Codex FR.
- Matières et domaines remis dans l'ordre français : `Lave poisson` → **Poisson de lave**, `Lave serpent` → **Serpent de lave**, `Feu drake` → **Drakon de feu**, `Enfer porc` → **Porc infernal**.
- Zombies corrigés : `Zombi de ogre` → **Ogre zombie**, `Zombi de tortue` → **Tortue zombie**, `Zombi de kraken head` → **Tête de kraken zombie**.
- Élémentaires et statues : `Terre elemental` → **Élémentaire de terre**, `Eau elemental` → **Élémentaire d'eau**.
- Rôles remis dans l'ordre français : `Orc grand prêtre` → **Grand prêtre orc**, `Naga guerrier` → **Guerrier naga**, `Gnoll chaman` → **Chaman gnoll**.
- Hybrides nettoyés : `Two à deux têtes ogre` → **Ogre à deux têtes**, `Hideux thing I` → **Chose hideuse I**, `Insubstantial feu follet` → **Feu follet insubstantiel**, `Beast` → **Bête**.

## Guide complet

- Codex FR et EN régénéré.
- Badges de version remis à **0.34.2**.
- Les 636 noms de créatures FR du guide correspondent à `values-fr/strings.xml`.
- Le guide EN, encore en 0.32.0, est également remis à jour.

## Pipeline des documents

- Le guide est désormais régénéré par `generateFullGuide` au build, comme le manuel.
- `tools/check_docs.py` vérifie les noms du Codex et les badges de version.
- Les workflows CI vérifient que les documents générés sont bien commités.

## Données et compatibilité

- **Sauvegarde v13 inchangée**, aucune migration.
- **322 tests** unitaires, lint Android OK, encodage propre.
- Aucun changement d'équilibrage, de progression ou de récompense.

## Installation

- **APK** : `La-Marche-des-Ames-v0.34.2.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.34.2.aab` pour Play.
- SHA-256 APK : CB4A22448A52E736CF37F6706016F8744F56884F6BBF3AFBF221F489B9B52D9C
- SHA-256 AAB : AD176E13C8AD39EE846B8AD8D9B1EC6401A47B9CF427E4FD891EA6A70D90F925
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## Statistiques du projet

- [Page de statistiques](https://brunothesatellite.github.io/idle-step-rpg/stats.html)

## English summary

v0.34.2 is the second French creature-name pass: 87 more fixes for materials, zombies, elementals, roles and English hybrids (Poisson de lave, Ogre zombie, Ogre à deux têtes, Bête). The FR and EN complete guides were regenerated, their version badges updated to 0.34.2, and the build now regenerates the guide while CI checks the docs. Save v13 is unchanged, 322 unit tests, green Android lint. SHA-256 APK : CB4A22448A52E736CF37F6706016F8744F56884F6BBF3AFBF221F489B9B52D9C.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
