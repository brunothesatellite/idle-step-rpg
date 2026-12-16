# DungeonStep - La Marche des Âmes v0.37.12

> Gardiens : chaînes de défaites cassées, consommation maîtrisée et pression précoce adoucie.

## Équilibrage

- **Pression et puissance des gardiens** : `BOSS_PRESSURE_RAMP_END` et `BOSS_POWER_RAMP_END` passent de **51 à 81**. La pression et les caps de puissance montent plus progressivement sur les paliers **1–80** (environ 30 % au palier 25) et sont pleins au palier 81. Le palier 100, le boss final 500 et les combats au-delà de 81 restent à pleine pression.
- **Pitié gardien** : `PITY_HP_STEP` passe de **5 % à 7 % par défaite** (cap −25 % inchangé), pour casser les chaînes de défaites et les défaites répétées.
- **Politique de consommation du simulateur** :
  - `hyper` ne consomme son buff offensif que sur un gardien à modificateur, hors farm optionnel ;
  - `normal` et `optimise` ne consomment un buff situationnel que face à `RÉGÉNÉRANT` ou `BERSERK` ;
  - aucune tentative de farm optionnelle ne consomme de buff ni d'élixir ;
  - le taux de reroll d'un profil s'applique aussi aux mauvais modificateurs (`RÉGÉNÉRANT`, `BERSERK`) sous réserve d'or.
- **Simulateur** : sorties enrichies avec l'histogramme **0/1/2 consommables**, la ventilation **soin/élixir/buff**, les modificateurs finaux, la séparation **progression/farm**, le revenu brut avant plafond de stock et le **solde glissant 7 jours**.

## Résultats de la validation simulée (0.37.12)

Matrice 5 profils × 5 000/8 000/15 000 pas/jour × 8 graines : **120/120 runs finis (8/8 partout)**.

| Profil | Conso médiane 5k / 8k / 15k | Victoires | Victoires 0–1 conso | Série max méd. / pire | Runs ≤3 | Déficit 7 j |
|---|---:|---:|---:|---:|---:|---:|
| `passif_plus` | 0,754 / 0,657 / 0,810 | 97,4–97,6 % | 80,7–86,2 % | 1,5–2,0 / 3 | 24/24 | 0 |
| `passif_auto_game` | 1,183 / 0,786 / 0,856 | 95,3–97,6 % | 70,7–81,4 % | 1,0–2,0 / 3 | 24/24 | 0 |
| `normal` | 1,232 / 1,156 / 1,160 | 93,3–95,4 % | 62,7–67,8 % | 2,0–2,5 / 3 | 24/24 | 0 |
| `optimise` | 0,615 / 0,500 / 0,781 | 98,4–99,1 % | 84,7–91,2 % | 1,0 / 3 | 24/24 | 0 |
| `hyper` | 0,843 / 0,843 / 0,768 | 98,5–98,6 % | 67,8–69,9 % | 1,5–2,0 / 3 | 24/24 | 0 |

Lecture : toutes les cellules passent sous **≤1,30 consommable par tentative**, avec au moins un tiers des victoires à 0–1 consommable, séries ≤3 sur les 24 runs et aucune fenêtre de déficit 7 jours. Les taux de victoire simulés des profils auto sont élevés (95–99 %) car la rampe 81 n'adoucit que les paliers 1–80 ; le ressenti réel sur sauvegarde avancée reste à valider sur téléphone.

## Inchangés

- PV des gardiens, courbe à deux pentes, `BOSS_TARGET_TTK` 19,5 s, plancher TTK 12 s.
- Pression/ATQ (`1,40` puis `1,18`), ondes 13/18 %, modificateurs (`RÉGÉNÉRANT` 1,12 / 0,5 %, `BLINDÉ` 1,25, `BERSERK` 1,30), `POTION_HEAL_CUT_CAP` 40 %, ration sous pression 33,75 %, dégâts des capacités.
- Monstres normaux et élites, rations de base, bombe de feu, butin, prix.
- Sauvegarde **v15** compatible, télémétrie **schéma 7**.
- Le code Kotlin ne change que les constantes de rampe et de pitié ; les politiques de consommation conditionnelles sont dans le modèle du simulateur.

## Validation

- **378 / 378** tests unitaires (20 suites), lint Android OK.
- `check_constants.py` : 110 constantes courantes, 130 cibles alignées.
- `check_encoding.py`, `check_hero_items.py` (315/315), `check_docs.py` : OK.
- **APK GitHub release** : `La-Marche-des-Ames-v0.37.12.apk` — **131,6 Mo** — SHA-256 `3615CD78168C58CA81BC8A87FC44B35519E1DE2E37DE8AE7F17134017E59C1A8`
- **APK GitHub debug** : `La-Marche-des-Ames-v0.37.12-debug.apk` — **141,1 Mo** — SHA-256 `EDF736A7847604A7F47A8C848FB9792F2EB374DBE0B06D7EAE4F3C7CEBAC4300`
- Copies dans `C:\Users\bruno\AppData\Local\Temp\opencode\release-0.37.12\`.

## Installation

- APK release et debug **installés sur le Pixel 7a** (`36091JEHN02009`) le 16/12/2026 à 21:32 :
  - release : `com.brunothesatellite.idlesteprpg`, `versionCode 110`, `versionName 0.37.12` ;
  - debug : `com.brunothesatellite.idlesteprpg.debug`, `versionCode 110`, `versionName 0.37.12-debug`.
- Mise à jour `-r` sans perte de données ; **sauvegarde v15 conservée**.

## À tester demain

1. Vérifier sur la sauvegarde existante que le ressenti release reste dans la cible (≈85–92 % de victoires gardiens, TTK 15–20 s, PV fin 15–35 %).
2. Vérifier que les chaînes de défaites ne dépassent plus 3 et que la pitié à 7 % est perceptible sans rendre les gardiens faciles.
3. Exporter les rapports debug et release sur la même sauvegarde : consommation moyenne ≤1,3 par tentative, victoires 0–1 ≥1/3, alertes de pression/dérive absentes ou justifiées.
4. Vérifier la pression précoce sur les paliers 1–80 (plus progressive) et l'absence de changement au palier 100 / boss 500.

## English summary

v0.37.12 extends the guardian pressure and power ramps from floor 51 to 81 (floors 1–80 smoother, floor 100 and final boss 500 unchanged) and raises guardian pity from 5% to 7% per defeat (25% cap unchanged). Simulator consumption policies are conditional (no offensive buff on non-modified or optional farm fights, no buff/elixir on farm, bad-modifier rerolls under gold reserve) with richer output metrics. The 5-profile × 3-step × 8-seed matrix finishes 120/120 runs: median consumables per attempt 0.50–1.23, every profile has ≥1/3 of wins at 0–1 consumables, all streaks ≤3 and zero 7-day deficit windows. 378/378 tests, Android lint, encoding, constants and docs checks pass. Save v15 and telemetry schema 7 are unchanged. Release APK SHA-256: `3615CD78168C58CA81BC8A87FC44B35519E1DE2E37DE8AE7F17134017E59C1A8`. Debug APK SHA-256: `EDF736A7847604A7F47A8C848FB9792F2EB374DBE0B06D7EAE4F3C7CEBAC4300`.
