# Runbook de test v0.37.13

> Build local du 17/12/2026 installé sur le Pixel 7a. Branche poussée sur GitHub, **aucune release GitHub publiée** (validation réelle et publication différées).

## Références

- Branche : `analyse-equilibrage`
- `versionName` : **0.37.13** ; `versionCode` : **111**
- `SAVE_VERSION` : **15** ; télémétrie **schéma 8**
- Notes de version : `docs/release-notes-v0.37.13.md`

## Build validé

- Tests : **387 / 387** (21 suites), lint Android OK.
- Checks : `check_encoding.py`, `check_constants.py` (110 / 138), `check_hero_items.py` (315/315), `check_docs.py` OK.
- Simulateur : 120/120 runs finis, sorties dans `tmp/sim-final-0.37.13/results/`.

## Artefacts

| Rôle | Fichier | Taille | SHA-256 |
|---|---|---:|---|
| APK GitHub release | `La-Marche-des-Ames-v0.37.13.apk` | 131,6 Mo | `CE3424B91CBE553590A793A0C8D4A3CF430DF67A9967F1C67D956F130F5DB01D` |
| APK GitHub debug | `La-Marche-des-Ames-v0.37.13-debug.apk` | 141,1 Mo | `2924FB0687394DF9326A956637DDDD087CF80D2D6A4DB36B2ACE6EB4B32EF63C` |

Copie locale : `C:\Users\bruno\AppData\Local\Temp\opencode\release-0.37.13\` avec `SHA256SUMS.txt`.

## Installation téléphone

Installés par `adb install -r -d` sur le Pixel 7a `36091JEHN02009` le 17/12/2026, **sans perte de données** :

```powershell
$adb='C:\Users\bruno\AppData\Local\Android\Sdk\platform-tools\adb.exe'
$dest='C:\Users\bruno\AppData\Local\Temp\opencode\release-0.37.13'
& $adb -s 36091JEHN02009 install -r -d "$dest\La-Marche-des-Ames-v0.37.13.apk"
& $adb -s 36091JEHN02009 install -r -d "$dest\La-Marche-des-Ames-v0.37.13-debug.apk"
```

- release : `com.brunothesatellite.idlesteprpg`, `versionCode 111`, `versionName 0.37.13`
- debug : `com.brunothesatellite.idlesteprpg.debug`, `versionCode 111`, `versionName 0.37.13-debug`
- Les deux applications lancent leur activité principale sans crash après migration.

## À tester

1. **Ressenti release** : enchaîner des gardiens sur la sauvegarde avancée ; la barre doit passer sous 30 % avant l'auto-ration et remonter vers ~64 % (au lieu de ~74 %). Viser 85-92 % de victoires, TTK 15-20 s, PV fin 15-35 %.
2. **Migration des objets** : vérifier que les pièces existantes restent au cap (75 % critique, VIT 4,0) et que l'alerte `auto-optimisation : stats gaspillées` disparaît sur le build debug (nouvelles pièces : critique/VIT bornés à 23 / 100 % par pièce).
3. **Rapports debug/release** : exporter sur la même sauvegarde ; vérifier `autoHeal`, `autoRerolls`, `autoReserveGold`, `autoConsumableBuyBlockedByReserve`, `autoRerollBlockedByReserve`, `consumablesDaysCovered` (seuls les jours suivis) et l'absence de débordement critique/VIT massif.
4. **Consommation** : vérifier que la conso release reste ≤1,30 et que la debug ne dérive pas au-delà ; surveiller le profil manuel `normal` (simulation ~1,45-1,48) et le palier 8k de `passif_auto_game` (1,359) qui restent les points de vigilance.
5. **Non-régression** : bombes de feu, sauvegarde v15, monstres normaux/élites, rations de base et vol de vie inchangés.

## Publication

- Branche `analyse-equilibrage` poussée sur GitHub.
- **Pas de release GitHub ni de PR/Play** : à faire après validation réelle.
