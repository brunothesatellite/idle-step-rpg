# DungeonStep - La Marche des Âmes v0.37.14

> Correctif : le verrouillage protège aussi les équipements équipés.

## Verrouillage des équipements

- **Objet équipé verrouillé = emplacement protégé** :
  - « Équiper le meilleur » ignore les emplacements dont l'objet équipé est verrouillé, tout en continuant d'optimiser les autres ;
  - l'auto-optimisation applique la même règle (elle ne remplace plus un objet équipé verrouillé).
- **Remplacement manuel avec confirmation** : choisir un autre objet pour cet emplacement puis appuyer sur « Équiper » ouvre une confirmation (« Remplacer un équipement verrouillé ? »). En confirmant, l'ancien objet retourne dans l'inventaire **toujours verrouillé** ; en annulant, rien ne change.
- **Objet verrouillé dans l'inventaire** : le bouton « Équiper » est désactivé ; il faut d'abord le déverrouiller.
- **Règles et guide** mis à jour (FR/EN), chaînes UI FR/EN ajoutées.

## Inchangés

- Équilibrage des gardiens, butin, consommables, auto-ration, sauvegarde **v15**, télémétrie **schéma 8**, bombe de feu.

## Validation

- **391 / 391** tests unitaires (22 suites), dont 4 nouveaux tests de verrouillage.
- Lint Android OK ; `check_encoding.py`, `check_constants.py` (110 / 138), `check_hero_items.py` (315/315), `check_docs.py` OK.
- **APK GitHub release** : `La-Marche-des-Ames-v0.37.14.apk` - **131,6 Mo** (138 054 506 octets) - SHA-256 `51414CC2726E33867C6B29E26EBD17896C100806CAAF9E5240485DEB6DDEC1CB`
- **APK GitHub debug** : `La-Marche-des-Ames-v0.37.14-debug.apk` - **141,1 Mo** (148 003 284 octets) - SHA-256 `471E86B3B7163F7F2658900889663CFB88447328F0703DEB579BF8188785CCA3`
- Copies dans `C:\Users\bruno\AppData\Local\Temp\opencode\release-0.37.14\`.
- Installés par `adb install -r -d` sur le Pixel 7a `36091JEHN02009` le 18/12/2026 (`versionCode 112`, données conservées).

## English summary

v0.37.14 fixes equipment locking: a locked equipped item protects its slot from both **Equip best** and auto-optimization, while other slots remain optimized. Manually equipping another item in that slot asks for confirmation; the old item returns to the inventory still locked. Equipping a locked inventory item is disabled until it is unlocked. Guardian balance, loot, consumables, save v15 and telemetry schema 8 are unchanged. 391/391 tests, Android lint, encoding, constants and docs checks pass. Release APK SHA-256: `51414CC2726E33867C6B29E26EBD17896C100806CAAF9E5240485DEB6DDEC1CB`. Debug APK SHA-256: `471E86B3B7163F7F2658900889663CFB88447328F0703DEB579BF8188785CCA3`.
