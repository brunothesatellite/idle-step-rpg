# Runbook de test v0.37.11

> Build local du 15/12/2026 prêt pour le téléphone. **Rien n'est publié ni installé sur le téléphone.**

## Références

- Branche : `analyse-equilibrage`
- `versionName` : **0.37.11** ; `versionCode` : **109**
- `SAVE_VERSION` : **15** ; télémétrie **schéma 7**
- Notes de version : `docs/release-notes-v0.37.11.md`

## Build validé

- Tests : **358 / 358**, lint Android OK.
- Checks : `check_encoding.py`, `check_constants.py` (110 / 130), `check_hero_items.py` (315/315), `check_docs.py` OK.

## Artefacts

| Rôle | Fichier | Taille | SHA-256 |
|---|---|---:|---|
| APK GitHub release | `La-Marche-des-Ames-v0.37.11.apk` | 131,6 Mo | `3E579E5A603C27FB12ED1D81A5A22782E6E98B95C556A7C639CED0AFC1C8F5AB` |
| APK GitHub debug | `La-Marche-des-Ames-v0.37.11-debug.apk` | 141,1 Mo | `D3D487C11DC30F28CBA79A0296F3F169AADABA004D210990570DE73BE504A4C6` |

Copie locale : `C:\Users\bruno\AppData\Local\Temp\opencode\release-0.37.11\` avec `SHA256SUMS.txt`.

## Installation téléphone

```powershell
$adb='C:\Users\bruno\AppData\Local\Android\Sdk\platform-tools\adb.exe'
$dest='C:\Users\bruno\AppData\Local\Temp\opencode\release-0.37.11'
& $adb -s 36091JEHN02009 install -r "$dest\La-Marche-des-Ames-v0.37.11.apk"
& $adb -s 36091JEHN02009 install -r "$dest\La-Marche-des-Ames-v0.37.11-debug.apk"
```

## À tester

1. Enchaîner 5–10 gardiens en release : vérifier qu'au moins quelques combats à modificateur favorable (`VOLEUR`, sans modificateur) se terminent sans aucun consommable, autour de 5–20 % PV.
2. Vérifier que `RÉGÉNÉRANT` et `BLINDÉ` demandent encore parfois une potion.
3. Surveiller le win rate gardien (cible 70–85 %), le TTK (15–20 s) et les potions par victoire (≤1 sur build optimisé).
4. Vérifier le texte de récompense des événements : `+114 k XP (≈6 % du niveau)` pour la statue, `+228 k XP (≈12 % du niveau)` pour l'autel au palier 189/niveau 126.
