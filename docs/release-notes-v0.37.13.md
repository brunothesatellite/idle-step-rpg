# DungeonStep - La Marche des Âmes v0.37.13

> Barre de vie moins élastique en release, stats d'objets bornées et télémétrie de l'auto-optimisation lisible.

## Équilibrage

- **Auto-ration sous pression (release)** : à partir du **palier 81** (pression pleine), l'auto-ration se déclenche sous **30 %** des PV au lieu de **40 %** ; avant 81, le seuil reste 40 %. Le soin reste 45 % des PV max, réduit à 33,75 % à pleine pression (`AUTO_RATION_THRESHOLD_FULL = 0.30`). La barre descend donc dans la zone critique avant de remonter vers ~64 % au lieu de ~74 %.
  - Le soin sous pression à 27 % (`AUTO_RATION_PRESSURE_MULT 0.60`) a été testé en simulation puis **écarté** : il reporte davantage sur les potions manuelles et dégrade la consommation.
- **Affixes critique / VIT des objets** : correction de la génération, de la fusion et de la forge.
  - `0` reste `0` (plus d'injection de `+1` critique/VIT sur les objets qui n'en ont pas).
  - Courbes dédiées : critique `min(1,6, 1 + 0,006 × (palier - 1))`, VIT `min(5,0, 1 + 0,06 × (palier - 1))` ; plafond par pièce **23 critique** et **100 % VIT**, toutes raretés.
  - La fusion et la forge sont plafonnées par pièce ; fini les critiques/VIT à plusieurs centaines ou milliers de points.
  - **Migration sauvegarde v15** (idempotente, sans changer la version) : nettoyage des affixes impossibles pour l'emplacement (crit sur torse/pieds, VIT sur arme/tête, gants non-bouclier) et plafonnement des objets existants (23 critique, 120 % VIT legacy). Les builds actuels debug et release conservent leurs caps effectifs (75 % critique, VIT 4,0) ; le débordement debug mesuré retombe sous les seuils d'alerte.

## Télémétrie (schéma 8)

- Nouveaux champs de rapport : `autoHeal`, `autoRerolls`, `autoReserveGold`, `autoConsumableBuyBlockedByReserve`, `autoRerollBlockedByReserve`.
- `BalanceTelemetry.autoRerolls` : cumul des relances automatiques de modificateur.
- `DayTelemetry.consumablesTracked` : `consumablesDaysCovered` ne compte plus que les jours réellement suivis (plus les jours legacy migrés), et l'alerte de dérive 7 jours exige au moins 3 jours suivis.

## Résultats de la validation simulée (0.37.13)

Matrice 5 profils × 5 000/8 000/15 000 pas/jour × 8 graines : **120/120 runs finis (8/8 partout)**, **24/24 runs à série ≤3 par profil**, **0 déficit 7 jours**, 0 tentative >2 consommables par construction.

| Profil | Conso méd. 5k / 8k / 15k | Victoires | Victoires 0-1 conso | Série méd. / pire | Runs ≤3 | Jours | Déficit 7 j |
|---|---:|---:|---:|---:|---:|---:|---:|
| `passif_plus` | 1,196 / 1,269 / 1,204 | 97,3-98,0 % | 70,8-78,0 % | 1,5 / 3 | 24/24 | 48,5-148,2 | 0 |
| `passif_auto_game` | 1,267 / 1,359 / 1,264 | 96,3-97,0 % | 62,7-68,2 % | 1,5 / 3 | 24/24 | 48,8-146,8 | 0 |
| `normal` | 1,462 / 1,446 / 1,475 | 93,3-94,0 % | 49,4-52,6 % | 2,0 / 3 | 24/24 | 49,6-149,9 | 0 |
| `optimise` | 1,172 / 1,146 / 1,148 | 98,4-98,8 % | 79,9-82,7 % | 1,0 / 3 | 24/24 | 53,4-161,6 | 0 |
| `hyper` | 1,313 / 1,276 / 1,293 | 97,4-98,0 % | 61,9-62,9 % | 2,0 / 3 | 24/24 | 63,5-192,1 | 0 |

Lecture : les profils cibles **release** (`optimise`, 1,146-1,172) et **debug auto** (`passif_auto_game`, 1,264-1,359 ; un palier 8k à 1,359) restent proches de la cible ≤1,30 ; `passif_plus` est sous 1,30. Le profil manuel `normal` monte à ~1,45-1,48 et `hyper` à 1,28-1,31 : la baisse du seuil d'auto-ration reporte les soins sur les potions manuelles, ce qui est le comportement voulu pour redonner du poids aux consommables. Les caps de build simulés atteignent critique 75 / VIT 4,0 dès le palier 100 sur les profils cibles (snapshots TTK).

## Inchangés

- Bombe de feu, compatibilité sauvegarde **v15**, PV/TTK/plancher des gardiens, pression/ATQ/bursts/modificateurs, monstres normaux et élites, rations de base.
- `AUTO_RATION_PRESSURE_MULT` reste 0,75 ; le soin sous pression reste 33,75 % PV.

## Validation

- **387 / 387** tests unitaires (21 suites), lint Android OK.
- `check_constants.py` : 110 constantes courantes, 138 cibles alignées.
- `check_encoding.py`, `check_hero_items.py` (315/315), `check_docs.py` : OK.
- **APK GitHub release** : `La-Marche-des-Ames-v0.37.13.apk` - **131,6 Mo** (138 036 530 octets) - SHA-256 `CE3424B91CBE553590A793A0C8D4A3CF430DF67A9967F1C67D956F130F5DB01D`
- **APK GitHub debug** : `La-Marche-des-Ames-v0.37.13-debug.apk` - **141,1 Mo** (148 001 688 octets) - SHA-256 `2924FB0687394DF9326A956637DDDD087CF80D2D6A4DB36B2ACE6EB4B32EF63C`
- Copies dans `C:\Users\bruno\AppData\Local\Temp\opencode\release-0.37.13\`.

## Installation

- APK release et debug **installés sur le Pixel 7a** (`36091JEHN02009`) le 17/12/2026 via `adb install -r -d`, sans perte de données :
  - release : `com.brunothesatellite.idlesteprpg`, `versionCode 111`, `versionName 0.37.13` ;
  - debug : `com.brunothesatellite.idlesteprpg.debug`, `versionCode 111`, `versionName 0.37.13-debug`.
- Les deux applications ont été lancées sur le téléphone sans crash (données conservées, migration v15 idempotente).

## À vérifier sur les prochains combats réels

1. Release : la barre descend sous 30 % avant l'auto-ration et remonte moins haut ; vérifier le ressenti 85-92 % de victoires, TTK 15-20 s, PV fin 15-35 %, conso ≤1,30.
2. Debug : exporter un nouveau rapport ; vérifier `autoHeal`, `autoRerolls`, les blocages par réserve, `consumablesDaysCovered` exact et la disparition du débordement massif critique/VIT.
3. Vérifier que les builds actuels conservent leurs caps après migration et que les nouveaux butins ne dépassent plus 23 critique / 100 % VIT par pièce.

## English summary

v0.37.13 makes the release health bar less elastic: from floor 81, auto-ration triggers below 30% HP (40% before), still healing 45% max HP (33.75% at full pressure); lowering the pressure heal to 27% was tested and rejected because it increased manual potion usage. Percent affixes (crit/VIT) now use dedicated curves, keep zero as zero, are capped per item at 23 crit / 100% VIT across drops, fusion and forging, and legacy v15 items are cleaned of slot-impossible affixes and clamped (23 crit / 120% legacy VIT) in an idempotent migration that preserves current debug/release caps. Telemetry schema 8 adds auto-optimisation diagnostics (`autoHeal`, `autoRerolls`, `autoReserveGold`, reserve-block flags) and only counts tracked days in `consumablesDaysCovered`. The 5-profile × 3-step × 8-seed matrix finishes 120/120 runs with all streaks ≤3 and zero 7-day deficits; target profiles stay near the ≤1.30 budget (`optimise` 1.15-1.17, `passif_auto_game` 1.26-1.36), while the manual `normal` profile rises to ~1.45-1.48 as potions take over from later auto-rations. 387/387 tests, Android lint, encoding, constants and docs checks pass. Save v15 and the fire bomb are unchanged. Release APK SHA-256: `CE3424B91CBE553590A793A0C8D4A3CF430DF67A9967F1C67D956F130F5DB01D`. Debug APK SHA-256: `2924FB0687394DF9326A956637DDDD087CF80D2D6A4DB36B2ACE6EB4B32EF63C`.
