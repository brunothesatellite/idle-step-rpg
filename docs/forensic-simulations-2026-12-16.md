# Forensique — simulations d'équilibrage des lots 0, 1, 2 et validation 0.37.12 (16/12/2026)

> **Objet** : consigner les résultats détaillés des quatre campagnes de simulation — baseline Lot 0, Lot 1 reconstitué, Lot 2, puis validation finale 0.37.12 — pour permettre une revue forensique sans relancer les calculs.
> **Date d'exécution** : 16 décembre 2026 (les lots 0–2 dans l'après-midi/soirée ; la validation finale a été jouée vers 21:27–21:32, avant le commit `561ba8f`).
> **Périmètre** : simulations uniquement (`tools/equilibrage/progression_sim_500.py`). Les essais sur téléphone restent à faire le 17/12 ; aucune release GitHub/Play n'a été publiée.

## 1. Résumé exécutif

- **4 campagnes × 120 runs = 480 runs simulés** : 5 profils garantis (`passif_plus`, `passif_auto_game`, `normal`, `optimise`, `hyper`) × 3 cadences (5 000 / 8 000 / 15 000 pas/jour) × 8 graines.
- **Lots 0–2** : baseline 120/120 finis, Lot 1 120/120, Lot 2 120/120. Les consommables par tentative passent de **1,58–1,97** (baseline) à **1,51–1,70** (Lot 1) puis **1,38–1,96** (Lot 2) : la cible ≤1,30 n'était toujours pas atteinte, et les chaînes de défaites restaient hors cible (4 à 6,5 en médiane).
- **Validation finale 0.37.12** : 120/120 finis, consommation médiane **0,500–1,232** selon profil/cadence (toutes les cellules ≤1,30), **≥62,7 %** des victoires à 0–1 consommable, **série maximale ≤3 sur les 24 runs de chaque profil**, **0 fenêtre de déficit 7 jours**.
- **Contrôles** : 378/378 tests unitaires, lint Android OK, `check_constants.py` 110/130, `check_encoding.py`, `check_hero_items.py` 315/315, `check_docs.py` OK.
- **Archive brute** : `C:\Users\bruno\AppData\Local\Temp\opencode\forensic-simulations-2026-12-16.zip` — 2 094 890 octets — SHA-256 `6E3448554E90E7F0089CF13F1745BA17B31D595804A823FF71470A3DAD53F914` (résultats JSON, métriques agrégées, snapshots des scripts ; ne contient pas ce document).

## 2. Sources, commits et méthode

| Campagne | Source exacte | Date du commit | Contenu simulé |
|---|---|---|---|
| Baseline Lot 0 | `0a83aa9c03b612d8787fc228891d742cd436f09d` | 2026-12-16 15:28:19 +01:00 | Télémétrie des consommables et modèle de stock (Lot 0) |
| Lot 1 reconstitué | dérivé de `d2f1827` avec les 5 changements Lot 2 retirés (voir ci-dessous) | — | Auto-optimisation par build (Lot 1) seule |
| Lot 2 | `d2f1827d06b2319ffb2c9fdb7df138fb8536b895` | 2026-12-16 16:40:27 +01:00 | Lots 1 + 2 combinés |
| Validation finale 0.37.12 | `561ba8f6965cacfeab349f03628eb4056daaf735` (copie de travail avant commit) | 2026-12-16 21:33:48 +01:00 | HEAD local après sync `723bd07` + rampe 81/81, pitié 7 %, politiques conditionnelles, instrumentation |

**Reconstitution du Lot 1** : il n'existe pas de commit Git séparé pour le Lot 1 dans le dépôt distant ; il a été reconstitué dans une copie isolée de `d2f1827` en retirant les cinq changements attribués au Lot 2 :

1. `BOSS_REGEN_RATE` : `0.005 → 0.008` (valeur d'avant Lot 2) ;
2. `BOSS_MOD_REGEN_HP` : `1.12 → 1.15` ;
3. `AUTO_RATION_PRESSURE_MULT` : `0.75 → 0.6666666667` ;
4. `modifier_pool` : réintégration de `berserk` dans le pool des capacités `roots` ;
5. `attempt_boss` : suppression du reroll automatique des mauvais modificateurs (`auto_bad_modifier`).

Le contrôle d'isolation a montré que les sorties **normal** et **hyper** sont strictement identiques entre baseline et Lot 1 (runs, résumés et tableaux TTK égaux), et que seuls les profils `smart`/`build` (`passif_plus`, `passif_auto_game`, `optimise`) diffèrent — ce qui valide la reconstitution.

**Protocole commun** :
- `progression_sim_500.py --profiles <profil> --steps 5000,8000,15000 --seeds 8` ;
- graines : `seed = 0..7`, graine effective `seed * 7919 + 17` ;
- 8 runs par couple (profil, cadence), soit 24 runs par profil et 120 runs par campagne ;
- agrégation : médianes des 8 runs pour les colonnes « méd. » ; ratios poolés = somme des numérateurs / somme des dénominateurs pour « pool », « victoire % », « 0–1 % », « part défaites » ;
- environnement : Windows, Python 3.11.9 ; aucun GPU, aucune dépendance externe.

**Commandes de lancement (forme utilisée)** :
```powershell
python tools/equilibrage/progression_sim_500.py --profiles <profil> `
  --steps 5000,8000,15000 --seeds 8 --out <sortie.json>
```
Pour la validation finale, les constantes du dépôt étaient déjà à 81/81 et 0,07 (pitié) ; les variantes A–G d'exploration ont utilisé les options `--pressure-ramp-end`, `--power-ramp-end`, `--pity-step` sur des copies jetables du simulateur.

**Définitions des métriques** :
- `conso méd.` : médiane par run de `consumables_used_total / boss_attempts` ; `conso pool` : somme des consommables / somme des tentatives ;
- `victoire %` : `kills_boss / boss_attempts` (inclut les tentatives de farm de gardiens pour `optimise` et `hyper`) ;
- `0–1 %` : part des victoires de gardien avec 0 ou 1 consommable (`wins_0_1_consumables / kills_boss`) ;
- `part défaites` : part des consommables totaux brûlés sur les tentatives perdues ; `conso/défaite` : consommables moyens par défaite de gardien ;
- `série méd./max` : médiane et maximum, sur les 8 runs, de `max_loss_streak_guardian` ; `≤3` : nombre de runs dont la série maximale est ≤3 ;
- `jours dérive` : médiane du nombre de jours où la consommation dépasse les gains de stock (mesure historique du simulateur) ;
- `0/1/2` (validation finale) : nombre cumulé de tentatives ayant utilisé 0, 1 ou 2 consommables ; `farm` = tentatives de farm optionnel ; `progression` = tentatives hors farm ;
- `déficit 7 j` (validation finale) : nombre de fenêtres glissantes de 7 jours où la consommation dépasse le **revenu brut** (drops/achats avant plafond de stock) ; `max` = déficit maximal en consommables.

## 3. Résultats détaillés — baseline Lot 0, Lot 1, Lot 2

### 3.1 Tableaux complets par profil (8 graines par cellule)

#### `passif_plus`

| Variante | Pas/j | Finis | Jours méd. | Victoire | Conso méd. | Conso pool | 0–1 | Part défaites | Conso/défaite | Série méd./max | Runs ≤3 | Jours dérive | Stock fin | Rerolls | Fermes |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| baseline | 5000 | 8/8 | 152,2 | 80,5 % | 1,627 | 1,61 | 31,4 % | 16,8 % | 1,39 | 4,0 / 5 | 1/8 | 23,0 | 97,0 | 0,0 | 0,0 |
| baseline | 8000 | 8/8 | 94,7 | 80,9 % | 1,591 | 1,59 | 34,4 % | 17,7 % | 1,47 | 4,0 / 5 | 0/8 | 14,5 | 97,0 | 0,0 | 0,0 |
| baseline | 15000 | 8/8 | 50,9 | 80,5 % | 1,635 | 1,57 | 34,9 % | 18,0 % | 1,45 | 4,0 / 7 | 3/8 | 10,0 | 98,0 | 0,0 | 0,0 |
| lot1 | 5000 | 8/8 | 151,7 | 81,2 % | 1,579 | 1,55 | 36,4 % | 16,3 % | 1,34 | 4,0 / 5 | 0/8 | 22,5 | 99,0 | 0,0 | 0,0 |
| lot1 | 8000 | 8/8 | 94,9 | 82,4 % | 1,514 | 1,49 | 41,5 % | 16,4 % | 1,39 | 4,0 / 4 | 1/8 | 12,5 | 98,0 | 0,0 | 0,0 |
| lot1 | 15000 | 8/8 | 50,4 | 80,0 % | 1,590 | 1,53 | 37,7 % | 18,1 % | 1,38 | 4,0 / 8 | 1/8 | 7,5 | 97,5 | 0,0 | 0,0 |
| lot2 | 5000 | 8/8 | 149,6 | 84,3 % | 1,426 | 1,40 | 51,0 % | 14,5 % | 1,29 | 3,5 / 5 | 4/8 | 18,5 | 98,0 | 120,0 | 0,0 |
| lot2 | 8000 | 8/8 | 93,7 | 82,0 % | 1,544 | 1,50 | 42,0 % | 15,7 % | 1,31 | 4,0 / 4 | 3/8 | 12,0 | 98,0 | 117,0 | 0,0 |
| lot2 | 15000 | 8/8 | 50,3 | 82,4 % | 1,382 | 1,34 | 54,7 % | 16,8 % | 1,28 | 4,0 / 6 | 2/8 | 6,0 | 98,0 | 113,5 | 0,0 |

#### `passif_auto_game`

| Variante | Pas/j | Finis | Jours méd. | Victoire | Conso méd. | Conso pool | 0–1 | Part défaites | Conso/défaite | Série méd./max | Runs ≤3 | Jours dérive | Stock fin | Rerolls | Fermes |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| baseline | 5000 | 8/8 | 157,9 | 67,8 % | 1,679 | 1,64 | 27,6 % | 30,3 % | 1,54 | 5,0 / 7 | 0/8 | 26,5 | 98,0 | 0,0 | 0,0 |
| baseline | 8000 | 8/8 | 98,4 | 69,4 % | 1,698 | 1,66 | 25,3 % | 28,8 % | 1,56 | 5,0 / 5 | 0/8 | 16,5 | 98,0 | 0,0 | 0,0 |
| baseline | 15000 | 8/8 | 52,9 | 67,8 % | 1,583 | 1,58 | 31,2 % | 29,7 % | 1,46 | 5,0 / 10 | 0/8 | 11,0 | 98,5 | 0,0 | 0,0 |
| lot1 | 5000 | 8/8 | 152,9 | 76,4 % | 1,593 | 1,61 | 27,4 % | 19,9 % | 1,36 | 4,0 / 5 | 0/8 | 26,5 | 98,0 | 0,0 | 0,0 |
| lot1 | 8000 | 8/8 | 95,9 | 78,3 % | 1,617 | 1,57 | 33,5 % | 19,3 % | 1,39 | 4,0 / 5 | 1/8 | 16,5 | 96,5 | 0,0 | 0,0 |
| lot1 | 15000 | 8/8 | 51,1 | 76,6 % | 1,635 | 1,62 | 27,9 % | 20,2 % | 1,40 | 4,0 / 6 | 0/8 | 9,5 | 97,5 | 0,0 | 0,0 |
| lot2 | 5000 | 8/8 | 152,1 | 77,9 % | 1,418 | 1,44 | 45,1 % | 21,0 % | 1,36 | 4,5 / 7 | 2/8 | 17,0 | 98,0 | 131,0 | 0,0 |
| lot2 | 8000 | 8/8 | 95,2 | 80,6 % | 1,490 | 1,47 | 43,1 % | 17,2 % | 1,31 | 3,0 / 5 | 5/8 | 13,5 | 98,0 | 129,0 | 0,0 |
| lot2 | 15000 | 8/8 | 50,6 | 81,8 % | 1,473 | 1,46 | 46,0 % | 16,7 % | 1,35 | 4,0 / 5 | 2/8 | 6,5 | 98,0 | 123,0 | 0,0 |

#### `normal`

| Variante | Pas/j | Finis | Jours méd. | Victoire | Conso méd. | Conso pool | 0–1 | Part défaites | Conso/défaite | Série méd./max | Runs ≤3 | Jours dérive | Stock fin | Rerolls | Fermes |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| baseline | 5000 | 8/8 | 163,9 | 59,0 % | 1,806 | 1,80 | 20,3 % | 41,3 % | 1,81 | 6,5 / 8 | 0/8 | 45,0 | 95,5 | 2,5 | 0,0 |
| baseline | 8000 | 8/8 | 102,4 | 59,6 % | 1,801 | 1,79 | 18,7 % | 40,1 % | 1,78 | 6,5 / 8 | 0/8 | 30,0 | 96,0 | 2,0 | 0,0 |
| baseline | 15000 | 8/8 | 54,7 | 60,5 % | 1,818 | 1,81 | 19,2 % | 39,9 % | 1,83 | 6,5 / 8 | 0/8 | 15,5 | 98,5 | 2,0 | 0,0 |
| lot1 | 5000 | 8/8 | 163,9 | 59,0 % | 1,806 | 1,80 | 20,3 % | 41,3 % | 1,81 | 6,5 / 8 | 0/8 | 45,0 | 95,5 | 2,5 | 0,0 |
| lot1 | 8000 | 8/8 | 102,4 | 59,6 % | 1,801 | 1,79 | 18,7 % | 40,1 % | 1,78 | 6,5 / 8 | 0/8 | 30,0 | 96,0 | 2,0 | 0,0 |
| lot1 | 15000 | 8/8 | 54,7 | 60,5 % | 1,818 | 1,81 | 19,2 % | 39,9 % | 1,83 | 6,5 / 8 | 0/8 | 15,5 | 98,5 | 2,0 | 0,0 |
| lot2 | 5000 | 8/8 | 161,9 | 62,5 % | 1,752 | 1,74 | 26,4 % | 38,3 % | 1,78 | 5,5 / 8 | 0/8 | 38,0 | 96,5 | 2,0 | 0,0 |
| lot2 | 8000 | 8/8 | 100,3 | 63,0 % | 1,766 | 1,77 | 23,9 % | 37,7 % | 1,80 | 6,5 / 7 | 0/8 | 27,5 | 97,0 | 2,0 | 0,0 |
| lot2 | 15000 | 8/8 | 54,8 | 60,6 % | 1,758 | 1,77 | 22,4 % | 39,8 % | 1,79 | 6,0 / 9 | 0/8 | 16,0 | 95,5 | 1,0 | 0,0 |

#### `optimise`

| Variante | Pas/j | Finis | Jours méd. | Victoire | Conso méd. | Conso pool | 0–1 | Part défaites | Conso/défaite | Série méd./max | Runs ≤3 | Jours dérive | Stock fin | Rerolls | Fermes |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| baseline | 5000 | 8/8 | 179,5 | 67,8 % | 1,740 | 1,72 | 31,2 % | 34,2 % | 1,82 | 5,0 / 7 | 0/8 | 41,0 | 97,0 | 0,5 | 68,5 |
| baseline | 8000 | 8/8 | 112,0 | 69,3 % | 1,731 | 1,72 | 31,0 % | 32,9 % | 1,84 | 5,0 / 6 | 0/8 | 26,5 | 97,0 | 0,0 | 70,5 |
| baseline | 15000 | 8/8 | 59,2 | 70,5 % | 1,696 | 1,70 | 32,8 % | 31,8 % | 1,83 | 5,0 / 6 | 0/8 | 13,0 | 97,0 | 0,0 | 66,5 |
| lot1 | 5000 | 8/8 | 173,9 | 72,5 % | 1,687 | 1,67 | 33,6 % | 29,6 % | 1,80 | 4,0 / 5 | 0/8 | 37,0 | 97,0 | 0,0 | 70,5 |
| lot1 | 8000 | 8/8 | 110,1 | 71,4 % | 1,696 | 1,69 | 32,6 % | 30,5 % | 1,81 | 5,0 / 6 | 1/8 | 24,5 | 97,0 | 0,0 | 66,0 |
| lot1 | 15000 | 8/8 | 58,1 | 72,7 % | 1,674 | 1,66 | 34,3 % | 29,4 % | 1,79 | 5,0 / 6 | 0/8 | 13,0 | 96,5 | 0,0 | 66,5 |
| lot2 | 5000 | 8/8 | 177,3 | 70,0 % | 1,630 | 1,62 | 38,6 % | 32,2 % | 1,74 | 5,0 / 6 | 0/8 | 37,5 | 97,0 | 0,0 | 66,0 |
| lot2 | 8000 | 8/8 | 109,0 | 75,0 % | 1,634 | 1,63 | 38,1 % | 27,3 % | 1,78 | 4,0 / 5 | 0/8 | 20,0 | 97,0 | 0,0 | 66,5 |
| lot2 | 15000 | 8/8 | 58,1 | 73,9 % | 1,655 | 1,65 | 35,9 % | 27,9 % | 1,77 | 4,5 / 5 | 0/8 | 11,5 | 97,5 | 0,0 | 65,0 |

#### `hyper`

| Variante | Pas/j | Finis | Jours méd. | Victoire | Conso méd. | Conso pool | 0–1 | Part défaites | Conso/défaite | Série méd./max | Runs ≤3 | Jours dérive | Stock fin | Rerolls | Fermes |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| baseline | 5000 | 8/8 | 203,8 | 70,9 % | 1,954 | 1,95 | 6,7 % | 29,8 % | 2,00 | 5,5 / 11 | 0/8 | 43,5 | 97,0 | 0,0 | 155,5 |
| baseline | 8000 | 8/8 | 128,6 | 66,8 % | 1,970 | 1,97 | 4,1 % | 33,6 % | 2,00 | 5,0 / 10 | 0/8 | 33,5 | 96,0 | 0,0 | 148,0 |
| baseline | 15000 | 8/8 | 68,6 | 67,5 % | 1,971 | 1,97 | 4,8 % | 33,0 % | 2,00 | 6,0 / 14 | 0/8 | 17,5 | 96,0 | 0,0 | 152,0 |
| lot1 | 5000 | 8/8 | 203,8 | 70,9 % | 1,954 | 1,95 | 6,7 % | 29,8 % | 2,00 | 5,5 / 11 | 0/8 | 43,5 | 97,0 | 0,0 | 155,5 |
| lot1 | 8000 | 8/8 | 128,6 | 66,8 % | 1,970 | 1,97 | 4,1 % | 33,6 % | 2,00 | 5,0 / 10 | 0/8 | 33,5 | 96,0 | 0,0 | 148,0 |
| lot1 | 15000 | 8/8 | 68,6 | 67,5 % | 1,971 | 1,97 | 4,8 % | 33,0 % | 2,00 | 6,0 / 14 | 0/8 | 17,5 | 96,0 | 0,0 | 152,0 |
| lot2 | 5000 | 8/8 | 203,6 | 66,9 % | 1,958 | 1,96 | 6,3 % | 33,7 % | 1,99 | 5,5 / 6 | 0/8 | 43,0 | 96,0 | 0,0 | 159,0 |
| lot2 | 8000 | 8/8 | 129,4 | 68,2 % | 1,944 | 1,95 | 7,3 % | 32,5 % | 1,99 | 6,0 / 7 | 0/8 | 31,5 | 96,0 | 0,0 | 154,5 |
| lot2 | 15000 | 8/8 | 67,5 | 68,0 % | 1,958 | 1,95 | 7,2 % | 32,7 % | 1,99 | 5,0 / 7 | 0/8 | 16,5 | 96,0 | 0,0 | 142,5 |

### 3.2 Synthèse des plages sur les trois cadences

| Profil | Conso méd. baseline → Lot 1 → Lot 2 | Victoires baseline → Lot 1 → Lot 2 | Série méd. baseline → Lot 1 → Lot 2 | 0–1 baseline → Lot 2 |
|---|---:|---:|---:|---:|
| `passif_plus` | 1,59–1,64 → 1,51–1,59 → 1,38–1,54 | 80,5–80,9 → 80,0–82,4 → 82,0–84,3 | 4,0–4,0 → 4,0–4,0 → 3,5–4,0 | 31,4–34,9 → 42,0–54,7 |
| `passif_auto_game` | 1,58–1,70 → 1,59–1,64 → 1,42–1,49 | 67,8–69,4 → 76,4–78,3 → 77,9–81,8 | 5,0–5,0 → 4,0–4,0 → 3,0–4,5 | 25,3–31,2 → 43,1–46,0 |
| `normal` | 1,80–1,82 → 1,80–1,82 → 1,75–1,77 | 59,0–60,5 → 59,0–60,5 → 60,6–63,0 | 6,5–6,5 → 6,5–6,5 → 5,5–6,5 | 18,7–20,3 → 22,4–26,4 |
| `optimise` | 1,70–1,74 → 1,67–1,70 → 1,63–1,66 | 67,8–70,5 → 71,4–72,7 → 70,0–75,0 | 5,0–5,0 → 4,0–5,0 → 4,0–5,0 | 31,0–32,8 → 35,9–38,6 |
| `hyper` | 1,95–1,97 → 1,95–1,97 → 1,94–1,96 | 66,8–70,9 → 66,8–70,9 → 66,9–68,2 | 5,0–6,0 → 5,0–6,0 → 5,0–6,0 | 4,1–6,7 → 6,3–7,3 |

### 3.3 Concentration des défaites par bande de paliers (part des défaites de gardien, %, tous runs confondus)

| Campagne | Profil | 1–100 | 101–200 | 201–300 | 301–400 | 401–500 |
|---|---|---:|---:|---:|---:|---:|
| baseline | `passif_plus` | 89,2 % | 3,3 % | 1,7 % | 2,2 % | 3,7 % |
| baseline | `passif_auto_game` | 76,4 % | 11,2 % | 4,8 % | 3,2 % | 4,4 % |
| baseline | `normal` | 54,6 % | 17,1 % | 9,1 % | 6,1 % | 13,1 % |
| baseline | `optimise` | 47,4 % | 12,8 % | 9,9 % | 11,7 % | 18,2 % |
| baseline | `hyper` | 64,0 % | 7,6 % | 9,3 % | 3,5 % | 15,6 % |
| lot1 | `passif_plus` | 86,1 % | 5,7 % | 2,6 % | 1,8 % | 3,8 % |
| lot1 | `passif_auto_game` | 76,9 % | 9,5 % | 4,4 % | 2,4 % | 6,8 % |
| lot1 | `normal` | 54,6 % | 17,1 % | 9,1 % | 6,1 % | 13,1 % |
| lot1 | `optimise` | 54,7 % | 12,2 % | 7,4 % | 8,9 % | 16,8 % |
| lot1 | `hyper` | 64,0 % | 7,6 % | 9,3 % | 3,5 % | 15,6 % |
| lot2 | `passif_plus` | 77,3 % | 9,6 % | 4,0 % | 2,5 % | 6,5 % |
| lot2 | `passif_auto_game` | 74,4 % | 10,5 % | 6,9 % | 3,7 % | 4,5 % |
| lot2 | `normal` | 54,7 % | 18,6 % | 7,2 % | 6,1 % | 13,4 % |
| lot2 | `optimise` | 49,2 % | 14,5 % | 9,6 % | 6,9 % | 19,8 % |
| lot2 | `hyper` | 56,3 % | 5,0 % | 10,4 % | 9,1 % | 19,3 % |

### 3.4 TTK de référence du simulateur (paliers réguliers 100–450 et boss final 500)

| Campagne | Profil | TTK médian régulier (plage des 3 cadences) | TTK boss final 500 (plage) |
|---|---|---:|---:|
| baseline | `passif_plus` | 14,4–14,8 s | 27,5–27,6 s |
| baseline | `passif_auto_game` | 15,3–17,2 s | 27,4–27,5 s |
| baseline | `normal` | 15,8–16,2 s | 27,2–27,5 s |
| baseline | `optimise` | 10,3–10,4 s | 17,3–17,3 s |
| baseline | `hyper` | 10,1–10,2 s | 17,3–17,4 s |
| lot1 | `passif_plus` | 14,7–15,4 s | 27,4–27,5 s |
| lot1 | `passif_auto_game` | 14,8–15,4 s | 27,4–27,5 s |
| lot1 | `normal` | 15,8–16,2 s | 27,2–27,5 s |
| lot1 | `optimise` | 10,5–10,9 s | 17,3–17,4 s |
| lot1 | `hyper` | 10,1–10,2 s | 17,3–17,4 s |
| lot2 | `passif_plus` | 14,5–14,9 s | 27,6–27,6 s |
| lot2 | `passif_auto_game` | 14,4–15,1 s | 27,6–27,6 s |
| lot2 | `normal` | 15,0–15,4 s | 27,1–27,2 s |
| lot2 | `optimise` | 10,3–10,6 s | 17,5–17,6 s |
| lot2 | `hyper` | 9,8–10,2 s | 17,5–18,4 s |

**Lecture et limites** : ces TTK sont produits par `ttk_table` à partir des snapshots médians de progression, avec `potion="atk"` appliqué à `optimise` et `hyper` ; ils ne sont pas directement comparables au temps de combat réel (les rapports téléphone font foi). Sur ces commits, `optimise` et `hyper` restent mesurés autour de 10 s dans ce tableau, en dessous de la cible 15–20 s ; c'est un signal de modèle à garder en tête pour l'interprétation, pas une mesure du temps de combat réel.

### 3.5 Faits saillants vérifiés sur les lots

- **Complétion** : 8/8 runs terminent 500 dans chacune des 45 cellules (3 variantes × 5 profils × 3 cadences) ; aucune erreur de simulation.
- **Témoins identiques baseline ↔ Lot 1** : `normal` et `hyper` ont des sorties strictement égales ; le Lot 1 n'a d'effet mesurable que sur `passif_plus`, `passif_auto_game` et `optimise`.
- **Effet Lot 1** : surtout une baisse des défaites et une hausse du taux de victoire pour `passif_auto_game` (+8,6 à +8,9 points), avec une consommation qui ne baisse que marginalement (souvent 2–5 %, sauf +3,3 % à 15k pour `passif_auto_game`) car les combats gagnés consomment encore beaucoup.
- **Effet Lot 2** : baisse nette pour les profils auto (`passif_plus` jusqu'à −15,5 %, `passif_auto_game` jusqu'à −15,5 % vs baseline) mais `normal` reste à 1,75–1,77, `optimise` à 1,63–1,66 et `hyper` à 1,94–1,96 ; la cible ≤1,30 n'est atteinte nulle part.
- **`hyper`** : la politique `potions=aggressive` consommait un buff offensif à chaque tentative puis un soin, d'où ~2,00 consommables par défaite et seulement 6–7 % de victoires 0–1 ; aucune baisse de difficulté ne pouvait suffire sans corriger cette politique.
- **`normal`** : 38–40 % des consommables partaient en défaite au Lot 2, séries médianes 5,5–6,5, 0/8 run sous ≤3 ; c'était le profil le plus éloigné de la cible.
- **Stock** : stock final médian 95–99 partout (plafond simulé 99), aucun run bloqué par pénurie ; l'achat automatique n'était pas mesurable dans le modèle agrégé (médiane 0 achat par run). Les jours de dérive restent 6–43 selon profil, ce qui a motivé le suivi du revenu brut et du solde 7 jours en 0.37.12.

## 4. Validation finale 0.37.12 — détails

Réglages effectifs : rampe pression et puissance **81/81**, pitié **7 %/défaite** (cap 25 %), politiques de consommation conditionnelles (`hyper` : buff seulement sur gardien à modificateur hors farm ; `normal`/`optimise` : buff seulement sur `RÉGÉNÉRANT`/`BERSERK` ; aucun buff/élixir sur farm ; reroll des mauvais modificateurs sous réserve d'or), instrumentation enrichie.

### 4.1 Performance par profil et cadence

| Profil | Pas/j | Finis | Jours méd. | Victoire | Conso méd. | Conso pool | 0–1 | Part défaites | Conso/défaite | Série méd./max | Runs ≤3 | Déficit 7 j | Jours dérive | Stock fin |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| `passif_plus` | 5000 | 8/8 | 145,5 | 97,4 % | 0,754 | 0,79 | 80,7 % | 5,1 % | 1,56 | 2,0 / 3 | 8/8 | 0 / max 0,0 | 5,5 | 98,0 |
| `passif_plus` | 8000 | 8/8 | 90,9 | 97,6 % | 0,657 | 0,72 | 83,6 % | 5,2 % | 1,58 | 2,0 / 3 | 8/8 | 0 / max 0,0 | 3,0 | 98,5 |
| `passif_plus` | 15000 | 8/8 | 48,9 | 97,6 % | 0,810 | 0,76 | 86,2 % | 5,2 % | 1,65 | 1,5 / 3 | 8/8 | 0 / max 0,0 | 1,0 | 99,0 |
| `passif_auto_game` | 5000 | 8/8 | 147,7 | 97,3 % | 1,183 | 1,14 | 70,7 % | 3,8 % | 1,62 | 1,0 / 3 | 8/8 | 0 / max 0,0 | 8,0 | 98,0 |
| `passif_auto_game` | 8000 | 8/8 | 90,9 | 97,6 % | 0,786 | 0,79 | 81,4 % | 4,8 % | 1,55 | 1,0 / 3 | 8/8 | 0 / max 0,0 | 3,0 | 98,5 |
| `passif_auto_game` | 15000 | 8/8 | 49,3 | 95,3 % | 0,856 | 0,92 | 75,2 % | 8,6 % | 1,69 | 2,0 / 3 | 8/8 | 0 / max 0,0 | 3,5 | 98,0 |
| `normal` | 5000 | 8/8 | 147,6 | 93,3 % | 1,232 | 1,25 | 62,7 % | 9,4 % | 1,76 | 2,0 / 3 | 8/8 | 0 / max 0,0 | 11,5 | 98,0 |
| `normal` | 8000 | 8/8 | 92,0 | 95,4 % | 1,156 | 1,18 | 67,8 % | 6,7 % | 1,74 | 2,0 / 3 | 8/8 | 0 / max 0,0 | 6,0 | 98,0 |
| `normal` | 15000 | 8/8 | 49,2 | 94,8 % | 1,160 | 1,17 | 65,7 % | 7,9 % | 1,77 | 2,5 / 3 | 8/8 | 0 / max 0,0 | 3,0 | 98,0 |
| `optimise` | 5000 | 8/8 | 162,8 | 98,4 % | 0,615 | 0,64 | 86,1 % | 3,4 % | 1,34 | 1,0 / 2 | 8/8 | 0 / max 0,0 | 4,5 | 98,0 |
| `optimise` | 8000 | 8/8 | 99,7 | 99,1 % | 0,500 | 0,52 | 91,2 % | 2,3 % | 1,39 | 1,0 / 3 | 8/8 | 0 / max 0,0 | 2,0 | 98,0 |
| `optimise` | 15000 | 8/8 | 53,5 | 98,5 % | 0,781 | 0,76 | 84,7 % | 2,9 % | 1,46 | 1,0 / 3 | 8/8 | 0 / max 0,0 | 2,0 | 98,0 |
| `hyper` | 5000 | 8/8 | 192,4 | 98,5 % | 0,843 | 0,86 | 67,8 % | 3,1 % | 1,70 | 1,5 / 3 | 8/8 | 0 / max 0,0 | 12,0 | 97,5 |
| `hyper` | 8000 | 8/8 | 119,8 | 98,6 % | 0,843 | 0,86 | 68,9 % | 2,9 % | 1,75 | 1,5 / 3 | 8/8 | 0 / max 0,0 | 7,5 | 97,5 |
| `hyper` | 15000 | 8/8 | 63,5 | 98,6 % | 0,768 | 0,79 | 69,9 % | 3,0 % | 1,65 | 2,0 / 3 | 8/8 | 0 / max 0,0 | 4,0 | 97,5 |

### 4.2 Ventilation cumulée des tentatives (24 runs par profil, 3 cadences)

| Profil | Tentatives | 0 conso | 1 conso | 2 conso | Soin / élixir / buff (par tentative) | Progression : tentatives / conso par tentative | Farm : tentatives (part) / conso par tentative | Rerolls méd./run | Fermes méd./run |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| `passif_plus` | 12301 | 41,7 % | 40,7 % | 17,6 % | 0,54 / 0,22 / 0,00 | 12301 / 0,76 | 0 (0,0 %) / — | 101,5 | 0,0 |
| `passif_auto_game` | 12406 | 30,5 % | 43,9 % | 25,6 % | 0,61 / 0,34 / 0,00 | 12406 / 0,95 | 0 (0,0 %) / — | 102,0 | 0,0 |
| `normal` | 12697 | 16,8 % | 46,3 % | 36,9 % | 0,77 / 0,37 / 0,06 | 12697 / 1,20 | 0 (0,0 %) / — | 28,5 | 0,0 |
| `optimise` | 13317 | 49,2 % | 37,7 % | 13,1 % | 0,47 / 0,14 / 0,03 | 12105 / 0,65 | 1212 (9,1 %) / 0,51 | 84,5 | 50,0 |
| `hyper` | 15742 | 47,9 % | 20,4 % | 31,7 % | 0,42 / 0,01 / 0,41 | 12176 / 1,01 | 3566 (22,7 %) / 0,25 | 128,5 | 148,0 |

### 4.3 Modificateurs finaux des gardiens (tentatives cumulées, 24 runs par profil)

| Profil | aucun | blinde | voleur | regenerant | rapide | berserk | Total |
|---|---:|---:|---:|---:|---:|---:|---:|
| `passif_plus` | 5768 (46,9 %) | 2912 (23,7 %) | 2890 (23,5 %) | 518 (4,2 %) | 191 (1,6 %) | 22 (0,2 %) | 12301 |
| `passif_auto_game` | 5867 (47,3 %) | 2921 (23,5 %) | 2881 (23,2 %) | 501 (4,0 %) | 213 (1,7 %) | 23 (0,2 %) | 12406 |
| `normal` | 5275 (41,5 %) | 2613 (20,6 %) | 2536 (20,0 %) | 2003 (15,8 %) | 185 (1,5 %) | 85 (0,7 %) | 12697 |
| `optimise` | 6031 (45,3 %) | 2998 (22,5 %) | 2980 (22,4 %) | 1107 (8,3 %) | 163 (1,2 %) | 38 (0,3 %) | 13317 |
| `hyper` | 7363 (46,8 %) | 3760 (23,9 %) | 3737 (23,7 %) | 630 (4,0 %) | 222 (1,4 %) | 30 (0,2 %) | 15742 |

### 4.4 Concentration des défaites et TTK de la validation finale

| Profil | Défaites 1–100 | 101–200 | 201–300 | 301–400 | 401–500 | TTK régulier (plage) | TTK boss 500 (plage) |
|---|---:|---:|---:|---:|---:|---:|---:|
| `passif_plus` | 95,7 % | 0,0 % | 0,0 % | 0,3 % | 4,0 % | 13,0–13,1 s | 31,0–31,2 s |
| `passif_auto_game` | 95,1 % | 1,5 % | 1,2 % | 0,2 % | 2,0 % | 13,0–14,7 s | 31,1–33,4 s |
| `normal` | 84,9 % | 7,9 % | 0,7 % | 0,4 % | 6,0 % | 16,1–16,6 s | 30,9–31,1 s |
| `optimise` | 73,0 % | 5,6 % | 0,6 % | 0,6 % | 20,2 % | 9,2–10,3 s | 21,6–21,8 s |
| `hyper` | 72,7 % | 0,9 % | 0,0 % | 2,6 % | 23,8 % | 9,2–9,3 s | 21,6–21,8 s |

### 4.5 Validation contre les critères

| Critère | Résultat 0.37.12 | Statut |
|---|---|---|
| 8/8 runs terminent 500 par cellule | 120/120 runs finis, 8/8 partout | OK |
| Moyenne ≤1,30 consommable/tentative sur tous les profils/cadences | 0,500–1,232 (médianes) | OK |
| ≤2 consommables par tentative | 0 tentative >2 (plafond de construction ; colonne 2 conso uniquement) | OK |
| Au moins ⅓ des victoires à 0–1 consommable | 62,7–91,2 % | OK |
| ≤3 défaites consécutives par gardien | pire série = 3 ; 24/24 runs par profil | OK |
| Temps de fin ≤+15 % vs baseline | jours 48,9–192,4 vs baseline 50,9–203,8 ; aucune dégradation | OK |
| Économie 7 jours | 0 fenêtre de déficit sur revenu brut, tous profils | OK (simulation) |
| TTK gardien 15–20 s | dépend du modèle `ttk_table` : `normal` 16,2–16,7 s ; `passif_*` 13,0–14,7 s ; `optimise`/`hyper` 9,2–10,4 s avec buff offensif dans le modèle | À confirmer sur téléphone (les rapports réels font foi) |
| Ressenti release réel 85–92 % / PV fin 15–35 % | non mesurable en simulation ; les profils auto simulés montent à 95–99 % du fait de la rampe précoce 1–80 | À tester sur téléphone le 17/12 |

## 5. Limites, pièges d'interprétation et traçabilité

- **Périmètre des lots distants** : baseline/Lot 1/Lot 2 portent sur les commits distants antérieurs aux réglages locaux 0.37.8–0.37.11 (pression 1,40/1,18, bursts 13/18 %, potions 40 %, TTK 19,5 s/plancher 12 s, etc.). La validation finale 0.37.12 inclut ces réglages plus la rampe 81/81, la pitié 7 % et les politiques de simulation. Comparer directement baseline et finale mélange donc ces évolutions : c'est voulu pour la validation finale, pas pour isoler un levier unique.
- **Stock agrégé** : le simulateur utilise un stock unique de consommables de combat (soins + buffs), plafonné à 99, avec stock initial de 3 non compté comme revenu. Les colonnes d'achat automatique ne sont donc pas interprétables directement ; la ventilation soin/élixir/buff est fournie pour diagnostic.
- **Déficit 7 jours** : la validation finale utilise le revenu brut avant plafond de stock ; les lots 0–2 n'avaient que `days_consumption_exceeds_income` (dépenses/gains de stock par jour), moins fiable quand le stock sature. Les deux indicateurs sont fournis séparément.
- **Taux de victoire finaux élevés** : la rampe 81/81 n'adoucit que les paliers 1–80 ; au-delà (dont 100 et 500), la pression et les caps sont inchangés. Les simulations repartent du palier 1 et bénéficient donc toutes de la baisse précoce, ce qui gonfle leur win rate global (95–99 %). Une sauvegarde avancée au palier ≥81 n'est pas concernée par cette baisse de pression ; le rapport réel sur la sauvegarde du téléphone reste la référence.
- **TTK** : `ttk_table` utilise des snapshots et applique une potion `atk` à `optimise` et `hyper`, ce qui minore leur TTK affiché ; les valeurs 0.37.12 ne valident donc pas à elles seules la bande 15–20 s. Les rapports téléphone réels (référence 0.37.9/0.37.11 : ~17 s) restent nécessaires.
- **Sauvegarde et publication** : sauvegarde v15 et télémétrie 7 inchangées ; seules les constantes de rampe/pitié et le modèle du simulateur ont changé. Le commit final `561ba8f` a été poussé sur `origin/analyse-equilibrage` ; aucune PR, release GitHub, tag ou publication Play n'a été créée.
- **Traçabilité Git** : l'ancien tip local pré-rebase `32c2df4` (0.37.11 avant sync) reste accessible via le reflog ; le rebase sur `origin/analyse-equilibrage` (`d2f1827`) a produit les commits `6c9c549`, `7ad59a8`, `f2a96f0`, `afee9b2` puis `723bd07` et enfin `561ba8f`.

## 6. Manifeste des fichiers de résultats bruts

Les fichiers JSON bruts contiennent les runs par graine, `floor_stats` par palier, les compteurs et les tableaux TTK. Ils sont copiés dans l'archive ZIP et dans le dossier de travail ignoré `tmp/`.

| Fichier (relatif à `tmp/`) | Runs | Taille (octets) | SHA-256 |
|---|---:|---:|---|
| `sim-lots-20261216/results/baseline/passif_plus.json` | 24 | 2945843 | `d489e3570b168964975f8ce694eca5bd3821aa7715220253d19a155353296ad7` |
| `sim-lots-20261216/results/baseline/passif_auto_game.json` | 24 | 2946488 | `05b7fb8c77327048d189d929909abe7c7564b39e6d19c54e45170295cd127189` |
| `sim-lots-20261216/results/baseline/normal.json` | 24 | 2946342 | `bfece6908b6e3e5e390837ecd98a97f6d472efce8d7704cef5e4f5d73e0ee7a4` |
| `sim-lots-20261216/results/baseline/optimise.json` | 24 | 2946641 | `41dacbf7146ed520ff89e210db17cfc00995ee7f6ef3ae176f42c1e809f0a3fd` |
| `sim-lots-20261216/results/baseline/hyper.json` | 24 | 2947858 | `d1cd1893e0734f4ee1f398258da8e33cb36c44d59dd2e445a14857f5de6e5149` |
| `sim-lots-20261216/results/lot1/passif_plus.json` | 24 | 2945767 | `486d3d0b4533832f3e11c0a1670c409abb95b3ca0cb63bc9561a39249e2c17f1` |
| `sim-lots-20261216/results/lot1/passif_auto_game.json` | 24 | 2946075 | `319524d9e645e08f8f8b52f8f55c975bef3a8bd6c1a40fa83e8d2a171b327de9` |
| `sim-lots-20261216/results/lot1/normal.json` | 24 | 2946342 | `bfece6908b6e3e5e390837ecd98a97f6d472efce8d7704cef5e4f5d73e0ee7a4` |
| `sim-lots-20261216/results/lot1/optimise.json` | 24 | 2946537 | `73c72ebca04f27e235d61836887dc4138e4800f7de93dbc38fc66042f1bb336f` |
| `sim-lots-20261216/results/lot1/hyper.json` | 24 | 2947858 | `d1cd1893e0734f4ee1f398258da8e33cb36c44d59dd2e445a14857f5de6e5149` |
| `sim-lots-20261216/results/lot2/passif_plus.json` | 24 | 2945714 | `a554b29e87e7772e95d7341eb367e67a17e65606e3a448328e125275d5bda5fa` |
| `sim-lots-20261216/results/lot2/passif_auto_game.json` | 24 | 2945959 | `b6ff3a19454261284f2df61295682c9c6c838cac43477c26dd55296a00584011` |
| `sim-lots-20261216/results/lot2/normal.json` | 24 | 2946243 | `593a59948ff3bcfcdef2d3ce50434fb87bb88f03daac231bfcb9b17820ce192f` |
| `sim-lots-20261216/results/lot2/optimise.json` | 24 | 2946430 | `3f2dd667d06844be30420e418ff0d7c6a326a54c69a77d0a58d8a68c78ff9b10` |
| `sim-lots-20261216/results/lot2/hyper.json` | 24 | 2947796 | `0debeb743f4af424ab8f672ecce037b41cdbe2523fdf7dc16ad6cea6808d8184` |
| `sim-final-0.37.12/results/passif_plus.json` | 24 | 2963675 | `9b839d13dec95bfc18919d24b5abdd2ed35bcf24c8741762e979d3ba26c44298` |
| `sim-final-0.37.12/results/passif_auto_game.json` | 24 | 2963792 | `9c83213006bc83b51df50eb562af62deaef2c860eb466bbc334ce13d1b2bd874` |
| `sim-final-0.37.12/results/normal.json` | 24 | 2963923 | `cc428320cbb483960d5db307cf4e165232bf2021618fcb6d8873923014e2cd4e` |
| `sim-final-0.37.12/results/optimise.json` | 24 | 2964035 | `fe038225bb51219d45e6527c2396cb94e3c6a7fdf68d002d338210f6753105e4` |
| `sim-final-0.37.12/results/hyper.json` | 24 | 2965371 | `9d96388db2a3efb8611cae41825d0e524906b36d72f9a7ed29a9d0edad4838c3` |

**Métriques agrégées historiques** : `tmp/sim-lots-20261216/analysis/metrics.json` (257 451 octets) ; **archive forensique** : `C:\Users\bruno\AppData\Local\Temp\opencode\forensic-simulations-2026-12-16.zip` (2 094 890 octets, SHA-256 `6E3448554E90E7F0089CF13F1745BA17B31D595804A823FF71470A3DAD53F914`).

### 6.1 Empreintes des scripts de simulation utilisés

| Variante | Fichier | SHA-256 |
|---|---|---|
| baseline | `progression_sim_500.py` | `4ef1d7e0c9f941709acd7e2348065e1195c06b5a24989ec8b98e2991894ef48e` |
| baseline | `balance_constants.py` | `04633119b137704c8b4f6b8402d169187eeb7a511e5e3c84ac8e5068003e5f02` |
| baseline | `balance_sim.py` | `ecf49eae229a213b29337357f403d042a6ae92469378731a91e364acb810bca2` |
| baseline | `combat_faithful.py` | `46ef1027730d46073ee80ea6e3764faf21faeac106c7c89e32af15632b5085f9` |
| lot1 | `progression_sim_500.py` | `33bf51df245ceaa261d56dd95a7001d956ac4d67b00947ec50b19c07804ad6b5` |
| lot1 | `balance_constants.py` | `04633119b137704c8b4f6b8402d169187eeb7a511e5e3c84ac8e5068003e5f02` |
| lot1 | `balance_sim.py` | `ecf49eae229a213b29337357f403d042a6ae92469378731a91e364acb810bca2` |
| lot1 | `combat_faithful.py` | `46ef1027730d46073ee80ea6e3764faf21faeac106c7c89e32af15632b5085f9` |
| lot2 | `progression_sim_500.py` | `ea01e8fe20382519e279e8f3468bf2e85e7dad06ce19262d3e55aa0b550f49a9` |
| lot2 | `balance_constants.py` | `135ead1fa6fb581a49d3e733df05dc88c4c89d3be0da3996c588d8993630cb3d` |
| lot2 | `balance_sim.py` | `7a790667149df273a39c630d534bfbf82386bea4004ce04b4af5ce68f5beca66` |
| lot2 | `combat_faithful.py` | `46ef1027730d46073ee80ea6e3764faf21faeac106c7c89e32af15632b5085f9` |
| final | `progression_sim_500.py` | `7fec543fd72a187eefa02a7d029951bae8564d66211a2c04e29358b60147e998` |
| final | `balance_constants.py` | `beb26f20efc9a18de72fbd50b77166643bb4fee827b5b84bb0fe266193493741` |
| final | `balance_sim.py` | `c04162d5f9d23ee7e5cd96b744878cb3166b86b6965feeacf79104527300312b` |
| final | `combat_faithful.py` | `5ef1d584043d420fd5884fd7783e688238b3cc8490fad590cfed7306224e84ca` |

## 7. Validation logicielle et artefacts 0.37.12

- **Tests unitaires** : 378 / 378 (20 suites de rapports XML), 0 échec, 0 erreur, 0 ignoré — log Gradle : `C:\Users\bruno\AppData\Local\Temp\opencode\gradle-build-0.37.12.log` ; commande `:app:testGithubDebugUnitTest :app:lintGithubDebug :app:assembleGithubDebug :app:assembleGithubRelease` avec JDK `jbr-21.0.11`.
- **Lint Android** : OK ; `check_encoding.py` OK ; `check_constants.py` 110/130 OK ; `check_hero_items.py` 315/315 OK ; `check_docs.py` version 0.37.12 alignée.
- **Artefacts APK** (copie `C:\Users\bruno\AppData\Local\Temp\opencode\release-0.37.12\`) :
  - release : `La-Marche-des-Ames-v0.37.12.apk` (138 036 530 octets, 131,6 Mo), SHA-256 `3615CD78168C58CA81BC8A87FC44B35519E1DE2E37DE8AE7F17134017E59C1A8` ;
  - debug : `La-Marche-des-Ames-v0.37.12-debug.apk` (147 985 304 octets, 141,1 Mo), SHA-256 `EDF736A7847604A7F47A8C848FB9792F2EB374DBE0B06D7EAE4F3C7CEBAC4300`.
- **Téléphone** : Pixel 7a `36091JEHN02009`, installation `adb install -r -d` des deux APK le 16/12/2026 à 21:32 ; release `versionCode 110` / `0.37.12`, debug `versionCode 110` / `0.37.12-debug` ; sauvegarde conservée. Aucun test de jeu réel n'a été réalisé avant le 17/12.
- **Push** : commit `561ba8f` poussé sur `origin/analyse-equilibrage` ; pas de release GitHub/Play.

## 8. Fichiers de travail associés

- `tmp/sim-lots-20261216/results/` : résultats bruts des 3 lots + `analysis/metrics.json` + `rapport.md` (copie de travail ignorée par Git).
- `tmp/sim-final-0.37.12/results/` : résultats bruts de la validation finale (copie de travail ignorée par Git).
- `C:\Users\bruno\AppData\Local\Temp\opencode\forensic-simulations-2026-12-16.zip` : archive autonome des JSON bruts, métriques et snapshots de scripts.
- `docs/plan-equilibrage-consommables.md` §3 ter et §6 : synthèse et journal de suivi.

