# DungeonStep - La Marche des Âmes v0.37.17

> Ergonomie du camp, des filtres et des fiches objet, avec documentation et captures actualisées.

## Camp

- **Journal depuis le camp** : le journal s'ouvre par-dessus le camp, qui reste conservé dessous ; Retour ramène au camp.
- **En-tête du camp** : croix de fermeture à droite, lune à gauche, icône pixel de feu de camp.
- **Accès plein écran à AMÉLIORER** : l'onglet Améliorer s'ouvre en overlay plein écran depuis le camp ; Retour ramène au camp.

## Filtres de l'inventaire et du coffre

- **Puces sans défilement horizontal** : les filtres tiennent sur la largeur disponible, avec ellipse si le libellé est trop long.
- **Emplacement et rareté basculables** : un second appui sur la puce active la désélectionne (retour à TOUT).
- **NON IDENTIFIÉ cumulable avec l'emplacement** : le filtre NON IDENTIFIÉ respecte aussi le filtre d'emplacement ; rareté, ensemble et fusion restent ignorés ou désactivés dans ce mode.
- **PRENDRE LES OBJETS AFFICHÉS** suit les filtres actifs.

## Fiche objet

- **AU COFFRE** est déplacé dans les actions du bas, à côté de VENDRE, loin de la croix de fermeture.
- Libellé court `AU COFFRE` / `TO STASH`, avec la description complète conservée pour l'accessibilité.

## Documentation et captures

- **Règles** : la pause cite désormais l'écran **INVENTAIRE** comme overlay bloquant (horloge de jeu gelée).
- **Guide complet, manuel et captures FR/EN** actualisés (camp, filtres, fiches, inventaire).
- Guides et manuels régénérés avec le badge **0.37.17**.

## Données et compatibilité

- **Sauvegarde v15** inchangée, aucune migration ; télémétrie **schéma 8** inchangée.
- **Règles de jeu et équilibrage inchangés** : gardiens, butin, consommables, auto-ration, modificateurs.
- **399 tests** unitaires (23 suites), lint Android OK, encodage propre, constantes (110 / 141) et documents alignés.
- Même `applicationId` (`com.brunothesatellite.idlesteprpg`) et même clé release (`CN=La Marche des Ames`) : mise à jour croisée Play ↔ GitHub sans perte de données.

## Installation

- **APK** : `La-Marche-des-Ames-v0.37.17.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.37.17.aab` pour Play.
- SHA-256 APK : 2CC832DF2EB1B1382BBED6D3BDEBCB740D33D1BB1CA0554FB09833E1993B640B
- SHA-256 AAB : 5FED289CC03F156FA89F6DC952B7FDDE65880B373B9174A955EF12B40EBC5CF8
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## Validation

- **399 / 399** tests unitaires (23 suites), lint Android OK, `check_encoding.py`, `check_constants.py` (110 / 141), `check_hero_items.py` (315/315), `check_docs.py` OK.
- Contrôles PAD : pack `soundtrack_pack` **102** pistes, base **0**, `fast-follow` ; APK GitHub **102** pistes, aucune classe Play Core ; AAB Play sans `REQUEST_INSTALL_PACKAGES`.
- Signature release vérifiée (`CN=La Marche des Ames`).
- **APK GitHub release** : `La-Marche-des-Ames-v0.37.17.apk` — `versionCode 116`, `versionName 0.37.17`.
- **AAB Play** : `La-Marche-des-Ames-v0.37.17.aab`.

## English summary

v0.37.17 polishes the camp, inventory filters and item sheet. Opening the journal from camp now keeps camp underneath, and the Upgrades tab opens as a fullscreen overlay that returns to camp; the camp header gets the close cross on the right, the moon on the left and a pixel campfire icon. Filter chips no longer scroll horizontally (ellipsis when needed), slot and rarity chips toggle off on a second tap, and the NON IDENTIFIED filter can now combine with a slot while still ignoring rarity, set and fusion. The item sheet moves `TO STASH` into the bottom action row next to SELL, away from the close cross. Rules, full guide, manual and FR/EN screenshots are updated (the pause rule now names the INVENTORY screen). Rules, balance, save v15 and telemetry schema 8 are unchanged. 399/399 tests, Android lint, encoding, constants and docs checks pass. SHA-256 APK : 2CC832DF2EB1B1382BBED6D3BDEBCB740D33D1BB1CA0554FB09833E1993B640B. SHA-256 AAB : 5FED289CC03F156FA89F6DC952B7FDDE65880B373B9174A955EF12B40EBC5CF8.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
