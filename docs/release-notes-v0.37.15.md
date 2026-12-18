# DungeonStep - La Marche des Âmes v0.37.15

> Garde-fou de scaling haut EHP : la release récupère de la pression au très haut niveau sans toucher la zone normale ni la debug.

## Étape 0 — zone normale mesurée (18/12/2026, 8 graines × 5 000 pas)

Ratio EHP brut (avant caps) mesuré sur les appels de gardien aux paliers 81-499 :

| Profil / compte | Médiane | p90 | p95 | p99 | Max |
|---|---:|---:|---:|---:|---:|
| Debug réel (rapport 26, palier 72) | — | — | — | — | 1,815 |
| `passif_auto_game` (debug simulé) | 1,80 | 2,78 | 3,07 | 3,35 | 3,47 |
| `optimise` | 2,08 | 2,81 | 3,07 | 3,41 | 3,84 |
| `hyper` (fusion 5) | 2,35 | 3,24 | 3,47 | 4,69 | 4,98 |
| Release réel (rapport 25, palier 222) | — | — | — | — | 3,809 |
| Nouveau compte `hyper` fusion 8 | 3,84 | 5,47 | 6,16 | 7,22 | 7,69 |

Le genou est fixé à **3,5** : `passif_auto_game` reste 100 % inchangé, `optimise` seulement 0,85 % de ses appels, `hyper` 4,7 %. La release réelle est à 3,81.

## Équilibrage

- **Garde-fou ATQ gardien (paliers 81-499 uniquement)** :
  - ratio EHP ≤ 3,5 : formule historique, plafond ×1,40 ;
  - ratio 3,5 → 4,0 : pente douce de ×1,40 à ×2,0 ;
  - ratio ≥ 4,0 : plafond ×2,0 ;
  - paliers ≤ 80, boss final 500 (`FINAL_BOSS_POWER_ATK_MAX = 2,50`) et modificateurs inchangés.
- Sur le compte release réel (ratio 3,809), l'ATQ gardien passe de **×1,40 à ×1,77** (+26,6 % de dégâts gardiens), ce qui doit faire baisser les PV fin et réactiver les auto-rations/potions.
- Aucun changement : PV/TTK des gardiens, auto-ration, butin, consommables, verrouillage 0.37.14, sauvegarde v15, télémétrie 8.

## Simulateur et non-régression

- Option **`--max-fusion-level`** ajoutée (défaut 5) pour tester les fusions 6-8.
- Matrice 5 profils × 5k/8k/15k × 8 graines : **120/120 runs finis**, 8/8 partout, séries ≤3 (24/24 par profil), 0 déficit 7 jours.
- Comparaison avant/après :
  - `passif_plus`, `normal`, `optimise` : résultats identiques ;
  - `passif_auto_game` : identique sauf 15k conso médiane 1,264 → **1,282** (victoires et 0-1 inchangés) ;
  - `hyper` : 8k conso 1,276 → 1,282 et 15k 1,293 → **1,307** (victoires 97,4-98,0 % inchangées).
- Profil frais `hyper` fusion 8 (5k) : **99,1 % de victoires, conso 1,107** — encore trop facile : l'étape 2 (budget stats plates/régén/fusion) reste à faire pour les nouveaux comptes qui poussent les fusions au-delà de 5.

## Validation

- **393 / 393** tests unitaires (23 suites), dont 2 tests du garde-fou haut EHP.
- Lint Android OK ; `check_encoding.py`, `check_constants.py` (110 / 141), `check_hero_items.py` (315/315), `check_docs.py` OK.
- **APK GitHub release** : `La-Marche-des-Ames-v0.37.15.apk` - 131,6 Mo (138 054 510 octets) - SHA-256 `B59F5F2B820CE32A5A6E1DDD0ACF904B84B3036735DB6FE360A66D034535E41A`
- **APK GitHub debug** : `La-Marche-des-Ames-v0.37.15-debug.apk` - 141,1 Mo (148 003 284 octets) - SHA-256 `5E548093E4F0F0763AF40EF0F0343D088FA5E856CDE75D2BA9CD4B1EC72E5BA6`
- Copies dans `C:\Users\bruno\AppData\Local\Temp\opencode\release-0.37.15\`.
- Installés sur le Pixel 7a `36091JEHN02009` (`versionCode 113`, `0.37.15` / `0.37.15-debug`), données conservées.

## Prochaine validation réelle

1. Enchaîner 10-20 gardiens sur la release réelle ; exporter le rapport : viser PV fin 15-35 %, conso ≤1,30 et toujours 0-1 conso sur une part significative des victoires.
2. Confirmer que la debug (palier 72, sous le palier 81) reste identique.
3. Si la release reste >35 % PV fin, ajuster d'abord la pente/plafond de cette étape avant l'étape 2.

## English summary

v0.37.15 adds a high-EHP guardian attack guard for floors 81-499: the ×1.40 attack cap is unchanged up to an EHP ratio of 3.5, then rises smoothly to ×2.0 at ratio 4.0. Normal-range profiles are essentially untouched (debug and `passif_auto_game` unchanged, `optimise` identical, `hyper` only slightly at 8k/15k) while the release account at ratio 3.81 moves from ×1.40 to ×1.77 guardian attack. The simulator gains `--max-fusion-level`; the 120-run matrix still completes 120/120 with all streaks ≤3 and zero 7-day deficits. A fresh hyper-fusion-8 profile is still too easy (99.1% wins, 1.107 consumables), confirming phase 2 (flat stats/regen/fusion budget) remains needed. 393/393 tests, lint, encoding, constants and docs checks pass. Release APK SHA-256: `B59F5F2B820CE32A5A6E1DDD0ACF904B84B3036735DB6FE360A66D034535E41A`. Debug APK SHA-256: `5E548093E4F0F0763AF40EF0F0343D088FA5E856CDE75D2BA9CD4B1EC72E5BA6`.
