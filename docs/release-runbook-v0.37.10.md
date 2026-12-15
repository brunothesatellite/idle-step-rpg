# Runbook de test v0.37.10

> Build local du 15/12/2026 prêt pour le téléphone. **Rien n'est publié ni installé sur le téléphone.**

## Références

- Branche : `analyse-equilibrage` (0.37.9 + PR #11 + events XP)
- `versionName` : **0.37.10** ; `versionCode` : **108**
- `SAVE_VERSION` : **15** (inchangée) ; télémétrie **schéma 7**
- Notes de version : `docs/release-notes-v0.37.10.md`

## Build validé

- Tests : **358 / 358**, lint Android OK.
- Checks : `check_encoding.py`, `check_constants.py` (110 / 130), `check_hero_items.py` (315/315), `check_docs.py` OK.

## Artefacts

| Rôle | Fichier | Taille | SHA-256 |
|---|---|---:|---|
| APK GitHub release | `La-Marche-des-Ames-v0.37.10.apk` | 131,6 Mo | `BBE317203A398D8B9880816E70E137852D2AF717ED122F3936168AF1AE21B501` |
| APK GitHub debug | `La-Marche-des-Ames-v0.37.10-debug.apk` | 141,1 Mo | `1A4C0C9BB0C775BF44B005DBFD3BE08D8191E44E1A37AEF21C22C78E01B558DE` |

Copie locale : `C:\Users\bruno\AppData\Local\Temp\opencode\release-0.37.10\` avec `SHA256SUMS.txt`.

## Validation AVD effectuée

- Installation debug 0.37.10 et lancement OK.
- Popup Statue du Serment au palier 189 / niveau 126 : affichage `+15 ferveur, +1 éclat, +114 k XP (≈6 % du niveau)` vérifié.
- État AVD restauré après test.

## Installation téléphone

```powershell
$adb='C:\Users\bruno\AppData\Local\Android\Sdk\platform-tools\adb.exe'
$dest='C:\Users\bruno\AppData\Local\Temp\opencode\release-0.37.10'
& $adb -s 36091JEHN02009 install -r "$dest\La-Marche-des-Ames-v0.37.10.apk"
& $adb -s 36091JEHN02009 install -r "$dest\La-Marche-des-Ames-v0.37.10-debug.apk"
```

## À vérifier sur téléphone

1. Statue du Serment et Autel de braise : le texte de récompense affiche l'XP et `≈6 % / ≈12 % du niveau`.
2. Après acceptation d'un autel : vérifier la dépense de 2 éclats et le gain d'XP correspondant à ~12 % du niveau.
3. Début de partie : vérifier que les anciennes valeurs basses restent inchangées.
