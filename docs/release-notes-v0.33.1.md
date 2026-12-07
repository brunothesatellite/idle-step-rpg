# DungeonStep - La Marche des Âmes v0.33.1

> Les combats de gardien restent lisibles : le nom, la capacité et la barre de vie ne sont plus recouverts par le bandeau ni par le coffre, en portrait comme en paysage.

## Scène en flux

- La scène est structurée en **Column** : HUD haut mesuré, **zone de jeu pondérée**, puis HUD bas. La plaque du gardien ne peut plus remonter sous le bandeau ou les chips.
- Actions Sync/Pause sur une ligne, SAC et coffre sur une ligne, bandeau de niveau et effets confinés à la zone de jeu.
- Part de scène portrait adaptée : **46 %** (Petit/Normal), **50 %** (Grand), **54 %** (Maximal) ; le Dashboard défile.

## Bandeau de gardien en paysage

- Bandeau compact d'une ligne `GARDIEN · Nom · Niv.` dans la rangée haute, centré entre les boutons et SAC/coffre.
- Il remplace le spacer de 16 dp : aucune hauteur retirée à la zone de jeu, la plaque reste dégagée.
- Le modificateur n'est plus affiché deux fois : la plaque porte le nom complet (`DISPATER · BLINDÉ`), le bandeau garde le nom de base.
- Bandeau plein conservé en portrait ; bandeau de niveau toujours masqué en paysage.

## Données et compatibilité

- **Sauvegarde v13 inchangée**, aucune migration.
- **307 tests** unitaires, lint Android OK, encodage propre.

## Installation

- **APK** : `La-Marche-des-Ames-v0.33.1.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.33.1.aab` pour Play.
- SHA-256 APK : ff7623c3f2e88cdb56d801a48890b83fb94e8dc82f2285c66e564690a9517b8c
- SHA-256 AAB : 87e4d1451b02f378c321e6d2fd5b314a18dc65c16bf57ae70915ceda05c955dd
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## English summary

v0.33.1 fixes guardian fight readability. The scene now flows as a measured top HUD, a weighted play area and a bottom HUD, so the guardian plate can no longer be hidden behind the boss banner or the chest chip. In landscape, a compact one-line guardian banner (GUARDIAN · Name · Lv.) sits in the free gap between the action buttons and the bag/chest chips, replacing the old 16 dp spacer without shrinking the play area. Portrait keeps the full banner. The boss modifier is no longer duplicated: the plate carries the full name. Save v13 is unchanged. 307 unit tests, green lint. SHA-256 APK : ff7623c3f2e88cdb56d801a48890b83fb94e8dc82f2285c66e564690a9517b8c.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
