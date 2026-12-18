# Runbook de test v0.37.14

> Build local du 18/12/2026 installé sur le Pixel 7a. Branche poussée sur GitHub, **aucune release GitHub publiée**.

## Références

- Branche : `analyse-equilibrage`
- `versionName` : **0.37.14** ; `versionCode` : **112**
- `SAVE_VERSION` : **15** ; télémétrie **schéma 8**
- Notes de version : `docs/release-notes-v0.37.14.md`

## Build validé

- Tests : **391 / 391** (22 suites), lint Android OK.
- Checks : `check_encoding.py`, `check_constants.py` (110 / 138), `check_hero_items.py` (315/315), `check_docs.py` OK.
- **APK release** : `La-Marche-des-Ames-v0.37.14.apk` - 131,6 Mo - SHA-256 `51414CC2726E33867C6B29E26EBD17896C100806CAAF9E5240485DEB6DDEC1CB`
- **APK debug** : `La-Marche-des-Ames-v0.37.14-debug.apk` - 141,1 Mo - SHA-256 `471E86B3B7163F7F2658900889663CFB88447328F0703DEB579BF8188785CCA3`
- Copies : `C:\Users\bruno\AppData\Local\Temp\opencode\release-0.37.14\` avec `SHA256SUMS.txt`.

## Installation

Installés par `adb install -r -d` sur le Pixel 7a `36091JEHN02009` (`versionCode 112`, `0.37.14` / `0.37.14-debug`), données conservées.

## À tester

1. Sur un objet équipé, activer le verrou ; lancer « Équiper le meilleur » ou attendre l'auto-optimisation : l'emplacement verrouillé doit rester inchangé, les autres peuvent changer.
2. Depuis l'inventaire, choisir un autre objet du même emplacement, appuyer sur « Équiper » : une confirmation « Remplacer un équipement verrouillé ? » doit apparaître ; annuler ne change rien, confirmer remplace et l'ancien objet revient verrouillé dans l'inventaire.
3. Un objet verrouillé dans l'inventaire ne propose plus « Équiper » tant qu'il n'est pas déverrouillé.
4. Équilibrage inchangé par rapport à 0.37.13 (le debug reste la référence ; la release sera traitée dans une proposition ultérieure).
