# Runbook de test v0.37.12

> Build local du 16/12/2026 prêt pour le téléphone. Branche poussée sur GitHub, **aucune release GitHub publiée** (validation réelle et publication différées).

## Références

- Branche : `analyse-equilibrage`
- `versionName` : **0.37.12** ; `versionCode` : **110**
- `SAVE_VERSION` : **15** ; télémétrie **schéma 7**
- Notes de version : `docs/release-notes-v0.37.12.md`

## Build validé

- Tests : **378 / 378** (20 suites), lint Android OK.
- Checks : `check_encoding.py`, `check_constants.py` (110 / 130), `check_hero_items.py` (315/315), `check_docs.py` OK.
- Simulateur : 120/120 runs finis, sorties dans `tmp/sim-final-0.37.12/results/`.

## Artefacts

| Rôle | Fichier | Taille | SHA-256 |
|---|---|---:|---|
| APK GitHub release | `La-Marche-des-Ames-v0.37.12.apk` | 131,6 Mo | `3615CD78168C58CA81BC8A87FC44B35519E1DE2E37DE8AE7F17134017E59C1A8` |
| APK GitHub debug | `La-Marche-des-Ames-v0.37.12-debug.apk` | 141,1 Mo | `EDF736A7847604A7F47A8C848FB9792F2EB374DBE0B06D7EAE4F3C7CEBAC4300` |

Copie locale : `C:\Users\bruno\AppData\Local\Temp\opencode\release-0.37.12\` avec `SHA256SUMS.txt`.

## Installation téléphone

Installés par `adb install -r -d` sur le Pixel 7a `36091JEHN02009` le 16/12/2026 à 21:32, **sans perte de données** :

```powershell
$adb='C:\Users\bruno\AppData\Local\Android\Sdk\platform-tools\adb.exe'
$dest='C:\Users\bruno\AppData\Local\Temp\opencode\release-0.37.12'
& $adb -s 36091JEHN02009 install -r -d "$dest\La-Marche-des-Ames-v0.37.12.apk"
& $adb -s 36091JEHN02009 install -r -d "$dest\La-Marche-des-Ames-v0.37.12-debug.apk"
```

- release : `com.brunothesatellite.idlesteprpg`, `versionCode 110`, `versionName 0.37.12`
- debug : `com.brunothesatellite.idlesteprpg.debug`, `versionCode 110`, `versionName 0.37.12-debug`

## À tester

1. **Ressenti release** : enchaîner quelques gardiens sur la sauvegarde avancée ; viser ≈85–92 % de victoires, TTK 15–20 s, PV fin 15–35 %.
2. **Pitié et chaînes** : vérifier qu'après une défaite la pitié monte à 7 %/défaite et qu'aucune série ne dépasse 3.
3. **Pression précoce** : sur les paliers 1–80, la pression et les caps de puissance montent plus doucement (pleins au 81) ; vérifier palier 100 et boss 500 inchangés.
4. **Rapports** : exporter debug et release sur la même sauvegarde ; vérifier conso moyenne ≤1,3, victoires 0–1 ≥1/3, absence d'alerte de pression ou de dérive non justifiée.
5. **Non-régression** : `RÉGÉNÉRANT` et `BLINDÉ` restent des combats à potion ; aucun changement sur monstres normaux, élites, rations de base ni bombe de feu.

## Publication

- Branche `analyse-equilibrage` poussée sur GitHub.
- **Pas de release GitHub ni de PR/Play** : à faire après validation réelle du 17/12.
