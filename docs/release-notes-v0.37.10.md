# DungeonStep - La Marche des Âmes v0.37.10

> Événements rares : XP utile pour la Statue du Serment et l'Autel de braise, avec affichage de la part du niveau.

## Équilibrage des événements rares

- **Statue du Serment** : XP = `max(ancienne récompense, 6 % de xpNext(niveau), 1 × XP d'un monstre normal au palier)`. Conserve +15 ferveur, +1 éclat et le coût en or.
- **Autel de braise** : XP = `max(ancienne récompense, 12 % de xpNext(niveau), 2 × XP d'un monstre normal au palier)`. Conserve le coût de 2 éclats.
- L'ancienne récompense reste un plancher pour préserver le début de partie.
- Le texte de récompense du popup affiche l'XP et la part approximative du niveau : `≈6 % du niveau` pour la statue, `≈12 % du niveau` pour l'autel (FR/EN).
- Le message de résolution reprend la même information.
- **Exemple au palier 189, niveau 126** : statue ~114 700 XP (6 %), autel ~229 400 XP (12 %), contre 258 et 3 182 XP avant.

## Inchangé

- Coûts, ferveur, éclats, sauvegarde v15, télémétrie schéma 7, équilibrage des gardiens, bombe de feu.

## Validation

- **358 / 358** tests unitaires, lint Android OK.
- `check_encoding.py`, `check_constants.py` (110 / 130), `check_hero_items.py` (315/315), `check_docs.py` : OK.
- APK release : `com.brunothesatellite.idlesteprpg`, `versionCode 108`, `versionName 0.37.10`.
- APK debug : `com.brunothesatellite.idlesteprpg.debug`, `versionCode 108`, `versionName 0.37.10-debug`.

## Installation

- **APK GitHub release** : `La-Marche-des-Ames-v0.37.10.apk` (Android 14+, **131,6 Mo**).
- **APK GitHub debug** : `La-Marche-des-Ames-v0.37.10-debug.apk` (**141,1 Mo**).
- SHA-256 APK release : `BBE317203A398D8B9880816E70E137852D2AF717ED122F3936168AF1AE21B501`
- SHA-256 APK debug : `1A4C0C9BB0C775BF44B005DBFD3BE08D8191E44E1A37AEF21C22C78E01B558DE`
- Copie prête dans `C:\Users\bruno\AppData\Local\Temp\opencode\release-0.37.10\`.

## English summary

v0.37.10 makes rare events worth their XP: Statue of the Oath grants max(legacy, 6% of current level XP, 1 normal monster XP) and Altar of Embers grants max(legacy, 12% of current level XP, 2 normal monsters XP). The reward popup and resolution message show the approximate share of the current level (≈6% / ≈12%). 358 unit tests, green Android lint, clean encoding, checked docs. Release APK SHA-256: `BBE317203A398D8B9880816E70E137852D2AF717ED122F3936168AF1AE21B501`. Debug APK SHA-256: `1A4C0C9BB0C775BF44B005DBFD3BE08D8191E44E1A37AEF21C22C78E01B558DE`.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
