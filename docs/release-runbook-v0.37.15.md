# Runbook de test v0.37.15

> Build local du 18/12/2026 installé sur le Pixel 7a. Branche poussée sur GitHub, **aucune release GitHub publiée**.

## Références

- Branche : `analyse-equilibrage`
- `versionName` : **0.37.15** ; `versionCode` : **113**
- `SAVE_VERSION` : **15** ; télémétrie **schéma 8**
- Notes de version : `docs/release-notes-v0.37.15.md`

## Build validé

- Tests : **393 / 393** (23 suites), lint Android OK.
- Checks : `check_encoding.py`, `check_constants.py` (110 / 141), `check_hero_items.py` (315/315), `check_docs.py` OK.
- Simulateur : 120/120 runs finis (`C:\Users\bruno\AppData\Local\Temp\opencode\sim-final-0.37.15`), `hyper` fusion 8 testé séparément.
- **APK release** : `La-Marche-des-Ames-v0.37.15.apk` - 131,6 Mo - SHA-256 `B59F5F2B820CE32A5A6E1DDD0ACF904B84B3036735DB6FE360A66D034535E41A`
- **APK debug** : `La-Marche-des-Ames-v0.37.15-debug.apk` - 141,1 Mo - SHA-256 `5E548093E4F0F0763AF40EF0F0343D088FA5E856CDE75D2BA9CD4B1EC72E5BA6`
- Copies : `C:\Users\bruno\AppData\Local\Temp\opencode\release-0.37.15\` avec `SHA256SUMS.txt`.

## Installation

Installés par `adb install -r -d` sur le Pixel 7a `36091JEHN02009` (`versionCode 113`, `0.37.15` / `0.37.15-debug`), données conservées.

## À tester

1. **Release** : enchaîner 10-20 gardiens et exporter le rapport ; vérifier baisse des PV fin (cible 15-35 %), réapparition des auto-rations/potions (conso >0 et ≤1,30), TTK toujours 15-20 s.
2. **Debug** : palier 72 < 81, aucun changement attendu ; vérifier que le ressenti et les rapports restent identiques.
3. **Palier 100 / boss 500** : le boss final garde son plafond ×2,50 ; pas de changement aux paliers ≤80.
4. **Simulateur** : `python tools/equilibrage/progression_sim_500.py --profiles hyper --steps 5000 --seeds 8 --max-fusion-level 8 --out ...` pour l'étape 2 (budget stats plates / fusions).
