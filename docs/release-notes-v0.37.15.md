# DungeonStep - La Marche des Âmes v0.37.15

> Garde-fou de scaling haut EHP : la release récupère de la pression au très haut niveau sans toucher la zone normale ni la debug.

## Équilibrage — garde-fou ATQ gardien (paliers 81-499)

- **ATQ adaptative des gardiens** : plafond historique **×1,40** maintenu jusqu'à un ratio EHP de **3,5**.
- **Zone haute EHP** : au-delà de 3,5, pente douce de **×1,40 à ×2,0** jusqu'à un ratio de 4,0, puis plafond **×2,0**.
- **Portée** : paliers **81-499** uniquement. Les paliers ≤80 (zone normale, debug incluse), le palier 100 et le boss final 500 (plafond ×2,50) sont inchangés.
- **Effet sur le compte release réel** (ratio 3,81) : ATQ gardien de **×1,40 à ×1,77** (+26,6 % de dégâts gardiens), pour faire baisser les PV fin et réactiver auto-rations et potions.
- **Inchangés** : PV/TTK des gardiens, auto-ration, butin, consommables, verrouillage 0.37.14, sauvegarde v15, télémétrie 8.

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

## Simulateur et non-régression

- Option **`--max-fusion-level`** ajoutée (défaut 5) pour tester les fusions 6-8.
- Matrice 5 profils × 5k/8k/15k × 8 graines : **120/120 runs finis**, 8/8 partout, séries ≤3 (24/24 par profil), 0 déficit 7 jours.
- Comparaison avant/après :
  - `passif_plus`, `normal`, `optimise` : résultats identiques ;
  - `passif_auto_game` : identique sauf 15k conso médiane 1,264 → **1,282** (victoires et 0-1 inchangés) ;
  - `hyper` : 8k conso 1,276 → 1,282 et 15k 1,293 → **1,307** (victoires 97,4-98,0 % inchangées).
- Profil frais `hyper` fusion 8 (5k) : **99,1 % de victoires, conso 1,107** — encore trop facile : l'étape 2 (budget stats plates/régén/fusion) reste à faire pour les nouveaux comptes qui poussent les fusions au-delà de 5.

## Données et compatibilité

- **Sauvegarde v15** inchangée, migration automatique ; télémétrie **schéma 8**.
- **395 tests** unitaires (23 suites), lint Android OK, encodage propre, constantes (110 / 141) et documents alignés.
- Même `applicationId` (`com.brunothesatellite.idlesteprpg`) et même clé release (`CN=La Marche des Ames`) : mise à jour croisée Play ↔ GitHub sans perte de données.

## Installation

- **APK** : `La-Marche-des-Ames-v0.37.15.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.37.15.aab` pour Play.
- SHA-256 APK : 053CCCEA1EAF6A29E9C5DAC9648268704B1B70E3A0119CE625CECE6FB2FBF42E
- SHA-256 AAB : D626060EA305B89C571FF44FDC1F78B95DC9FEDBB63776B84F3A48F40E0EAE32
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## Validation

- **395 / 395** tests unitaires (23 suites), lint Android OK, `check_encoding.py`, `check_constants.py` (110 / 141), `check_hero_items.py` (315/315), `check_docs.py` OK.
- Contrôles PAD : pack `soundtrack_pack` **102** pistes, base **0**, `fast-follow` ; APK GitHub **102** pistes, aucune classe Play Core ; AAB Play sans `REQUEST_INSTALL_PACKAGES`.
- Signature release vérifiée (`CN=La Marche des Ames`, empreinte SHA-256 `0F:1A:F2:6C:56:21:F0:AD:7A:AD:09:DB:BB:70:9C:52:99:E5:F0:88:52:2A:D7:BB:91:E2:C2:68:E1:67:8F:BE`).
- **APK GitHub release** : `La-Marche-des-Ames-v0.37.15.apk` — `versionCode 114`, `versionName 0.37.15` — 131,7 Mo (138 055 358 octets).
- **AAB Play** : `La-Marche-des-Ames-v0.37.15.aab` — 110,4 Mo (115 780 410 octets).

## English summary

v0.37.15 adds a high-EHP guardian attack guard for floors 81-499: the ×1.40 attack cap is unchanged up to an EHP ratio of 3.5, then rises smoothly to ×2.0 at ratio 4.0. Normal-range profiles are essentially untouched (debug and `passif_auto_game` unchanged, `optimise` identical, `hyper` only slightly at 8k/15k) while the release account at ratio 3.81 moves from ×1.40 to ×1.77 guardian attack. The simulator gains `--max-fusion-level`; the 120-run matrix still completes 120/120 with all streaks ≤3 and zero 7-day deficits. A fresh hyper-fusion-8 profile is still too easy (99.1% wins, 1.107 consumables), confirming phase 2 (flat stats/regen/fusion budget) remains needed. Save v15 and telemetry schema 8 are unchanged. 395/395 tests, Android lint, encoding, constants and docs checks pass. SHA-256 APK : 053CCCEA1EAF6A29E9C5DAC9648268704B1B70E3A0119CE625CECE6FB2FBF42E. SHA-256 AAB : D626060EA305B89C571FF44FDC1F78B95DC9FEDBB63776B84F3A48F40E0EAE32.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
