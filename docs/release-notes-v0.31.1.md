# DungeonStep - La Marche des Âmes v0.31.1

> Correctif de publication Play : le même jeu que la 0.31.0, avec un AAB Play propre et un `versionCode` 83.

## Correctif de publication Play

- L'AAB de la v0.31.0 avait été construit depuis la variante **GitHub** : il déclarait `REQUEST_INSTALL_PACKAGES` et embarquait l'updater.
- La v0.31.1 fournit l'AAB de la variante **Play**, sans permission d'installation ni mise à jour GitHub.
- `versionCode 83` : Google Play refuse de réutiliser le code 82 déjà associé à l'upload précédent.
- **Aucun changement de gameplay**, de sauvegarde ou d'équilibrage.

## Contenu inchangé

- **Trône des Âmes** en trois actes (71–100), 20 créatures dont 8 échos.
- **Héraut du Trône** au 80, **Vice-roi déchu** au 90, **Asmodée** au 100.
- Cartes narratives, palettes, particules et musiques par acte.
- Codex : **438 créatures** et **201 gardiens**.

## Données et compatibilité

- **Sauvegarde v13 inchangée**, aucune migration.
- **302 tests** unitaires, lint Android OK.
- APK GitHub et AAB Play signés avec la même clé release.

## Installation

- **APK GitHub** : `La-Marche-des-Ames-v0.31.1.apk` (Android 14+).
- **AAB Play** : `La-Marche-des-Ames-v0.31.1.aab`.
- SHA-256 APK : `d812a8c8d67839296fef77085150bc845300ec76c5a5fe392edc19fe1aec36a8`
- SHA-256 AAB : `b6039f07e33935b776b3867295484999954fcad2fbf0915e1625f2e026d87317`
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## English summary

v0.31.1 is a Play publication fix. The v0.31.0 AAB had been built from the GitHub flavour and declared `REQUEST_INSTALL_PACKAGES`; v0.31.1 ships the proper Play AAB without the installer permission or GitHub updater. Version code 83 is required because Play already associates code 82 with the previous upload. Gameplay, save data and balance are unchanged: the Throne of Souls still has three acts, 20 creatures including 8 echoes, named guardians at 80/90/100, narrative cards, per-act music and a 438/201 Codex. 302 unit tests, green lint. SHA-256 APK: `d812a8c8d67839296fef77085150bc845300ec76c5a5fe392edc19fe1aec36a8`.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
