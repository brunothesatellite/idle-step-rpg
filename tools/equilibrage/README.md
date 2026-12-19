# Simulateur d’équilibrage

Outil autonome pour rejouer les combats de **La Marche des Âmes** avec les courbes actuelles ou proposées, sans Android et sans modifier le jeu.

- Script : `tools/equilibrage/balance_sim.py`
- Python 3.10+, **aucune dépendance externe**.
- Les formules sont recopiées depuis `GameEngine.kt` / `Model.kt` ; elles doivent rester synchronisées avec le code.

> **Référence de courbe** : `docs/règles.md` et `docs/forensic-simulations-2026-12-16.md`. Les résultats chiffrés des sections historiques ci-dessous ne servent plus de cible.

## Source de vérité

- Constantes Kotlin : `android/app/src/main/java/com/brunothesatellite/idlesteprpg/engine/Balance.kt`.
- Miroir Python : `tools/equilibrage/balance_constants.py`.
- Vérification : `python tools/equilibrage/check_constants.py` (lancée par la CI Android).

Toute modification de constante doit être répercutée dans les deux fichiers, puis vérifiée avant une simulation.

## Utilisation

```bash
# Courbe du code 0.21.0 (référence pour la calibration)
python tools/equilibrage/balance_sim.py --curve code --build reference,reference_high,under \
  --floors 36,50,75,100 --runs 500 --modifier auto

# Pitié après 3 défaites (3 %)
python tools/equilibrage/balance_sim.py --curve code --build reference \
  --floors 36,50,75,100 --runs 300 --modifier auto --pity 0.03

# Courbe cible de design (TTK constant) et courbe actuelle historique
python tools/equilibrage/balance_sim.py --curve target --build reference --floors 36,100 --runs 300
python tools/equilibrage/balance_sim.py --curve current --build player36 --floors 30,36 --runs 300

# Courbes d’XP et de pas
python tools/equilibrage/balance_sim.py --xp
```

### Analyser une sauvegarde réelle

`save_import.py` reconstruit les statistiques d’une sauvegarde JSON avec les formules de `statsOf()`. `earlygame_experiment.py` l’utilise pour tester la courbe ennemie early game, l’écart de niveau et le rythme d’XP sans modifier le jeu :

```bash
python tools/equilibrage/earlygame_experiment.py \
  --save C:/chemin/lowlevel.json --runs 800

# Écrit aussi la matrice complète :
python tools/equilibrage/earlygame_experiment.py \
  --save C:/chemin/lowlevel.json --runs 800 \
  --out tmp/analyse-earlygame-data.md
```

Les sauvegardes ne sont pas versionnées dans le dépôt. Le rapport inclut le stuff figé, le stuff nivelé et le stuff attendu (rareté +1, +5 niveaux de forge) ; il est écrit dans le fichier `--out` (par défaut dans `tmp/`).

Sur Windows, avec le venv du projet :

```powershell
& .\video_promo\.venv\Scripts\python.exe tools\equilibrage\balance_sim.py --curve proposed --build all --floors 36,50,75,100
```

## Presets de builds

| Preset | ATQ | PV | VIT | Particularité |
|---|---:|---:|---:|---|
| `player36` | 1 349 | 3 699 | 2,27 | Capture réelle du joueur au palier 36 |
| `reference_low` | 500 + 16×palier | 1 500 + 40×palier | 1,65 + 0,015×palier | Stuff faible |
| `reference` | 650 + 20×palier | 1 800 + 55×palier | 1,80 + 0,020×palier | Stuff attendu |
| `reference_high` | 800 + 24×palier | 2 200 + 70×palier | 1,90 + 0,022×palier | Stuff avancé |
| `under` | 0,93×reference | 0,93×reference | — | Stuff légèrement insuffisant |
| `tank` | 0,8×reference | 1,4×reference | — | Régén + réduction |
| `crit` | 0,9×reference | reference | — | 60 % crit |
| `lifesteal` | 0,9×reference | 0,9×reference | — | 12 % vol de vie |
| `endgame` | 6 000 | 15 000 | 3,5 | Cible fin de jeu |

Le build `player36` est le même à tous les paliers : il sert à montrer ce qui arrive **sans progression de stuff**.

## Paramètres de la courbe

La courbe `code` lit les constantes réelles de `Balance.kt` (miroir `balance_constants.py`). Les options `--pity`, `--modifier`, `--ability` et `--potion` permettent les balayages de la porte D. Pour la courbe `target`/`proposed`, les paramètres historiques restent modifiables :

```bash
python tools/equilibrage/balance_sim.py --curve proposed --build reference,reference_high \
  --floors 75,100 --runs 500 \
  --hp-exp 1.11 --hp-cap 30 \
  --atk-exp 1.04 --atk-cap 6 \
  --boss-hp-mult 3 --boss-atk-mult 1.3 --boss-hp-cap 20 \
  --shield-reduction 0.4 --shield-duration 3 --shield-period 8
```

## Ce que le simulateur modélise

- Attaques du héros : intervalle `1 / (VIT × (1 + 0,004 × ferveur))`, minimum **0,18 s** (`Target.HERO_MIN_INTERVAL_MS`, plafond VIT 4,0).
- Dégâts : `ATQ × U(0,9–1,1)`, critique `1,6 + critDamage`, bonus gardien, bouclier.
- Nombre de coups portés / encaissés (pour vérifier qu’un gardien ne tombe pas en 2-3 coups).
- Potions simulées : `--potion atk` (+40 % ATQ, +40 % dégâts subis), `--potion rage` (+50 %/+50 %), `--potion atk_pure` (+40 % sans risque, hypothèse), `--potion crit`, `--potion mixed`.
- Attaques ennemies : intervalle, `ATQ × U(0,9–1,0)`, réduction de dégâts.
- Ration automatique sous **40 %** des PV, soin de **45 %**, une fois par combat.
- Régénération de combat réelle (`0,6 % PV max/s / 3` + bonus), vol de vie.
- **Toutes les capacités** : bouclier, frappe, souffle, drain, régénération, racines, acide, pression, rupture (dégâts, soins, vulnérabilité, VIT, ferveur).
- **Modificateurs** : RAPIDE, BLINDÉ, BERSERK, RÉGÉNÉRANT, VOLEUR, avec le budget de menace (pas de RAPIDE/BERSERK sur une capacité lourde, BERSERK exclu avec RACINES) et `--modifier auto`.
- **Pitié** de gardien (`--pity 0…0,25`) appliquée aux PV et à l’ATQ.
- Règles de biome exactes (PV/ATQ/intervalle ennemis, bonus héros ATQ/PV/VIT/crit/DR/régén/boss).
- Trône brisé (81-100) : rampe +15 % → +35 %, gardiens +10 % PV/+5 % ATQ, boss final ×1,40 PV/×1,15 ATQ.
- Courbe `code` : reproduit `makeMob`/`makeBoss` (courbe cible de 18 s, ATQ par capacité, bouclier, enrage, pitié, modificateurs).
- Élites, XP et pas (`--xp`).

## Modèle de combat fidèle pour la progression 500

Depuis le lot Gardiens 2.0, `progression_sim_500.py` utilise
`tools/equilibrage/combat_faithful.py` pour les combats de gardien. Ce module
ajoute au modèle historique :

- pression à deux paliers (2/3 PV puis 50 % PV) : ATQ ×1,40 puis ×1,18,
  heal cut 50 % puis 75 % sur le vol de vie et la régénération ;
- ondes de choc télégraphiées (13 % puis 18 % des PV max, DR appliquée à
  moitié) et heal lock de 3 s après capacité/onde ;
- auto-ration à 40 % / 45 % des PV (seuil **30 %** au palier 81 et plus),
  réduite sous pression jusqu'à ×0,75 à pleine pression (33,75 % PV), une
  fois par combat ;
- potions de soin avec cooldown global de 3 s, élixir à 15 s, heal cut des
  soins manuels plafonné à 40 % ;
- phases du gardien 100 (+15 % ATQ à 66 % et 33 %) et du boss final 500
  (+8 %/+12 % ATQ, capacités plus rapides) ;
- scaling du gardien sur la puissance effective du héros : courbe PV à deux
  pentes (genou 2,0 ; 0,90 puis 0,60), cible TTK 19,5 s, plancher 12 s, ATQ
  plafonnée à ×1,40, comme `GameEngine.makeBoss`.

Hypothèses encore simplifiées : ferveur initiale à 100, une potion de soin =
30 % PV max, un élixir = 100 % PV max, pas de buffs de consommables
(ATQ/VIT/crit/vol de vie/défense), et une politique de soin simple (élixir
sous 28 %, potion sous 40 %, cooldowns respectés). Depuis le lot 0 de la
télémétrie des consommables, les profils de progression utilisent un **stock
unique de consommables de combat** (soins et buffs agrégés) : stock initial
de 3 (équivalent 2 potions de soin + 1 herbe de lune), gains sur les gardiens
(1–2), coffres (1–3), monstres (18 %) et achats au camp ; chaque tentative de
gardien consomme au plus **2 consommables** prélevés sur le stock réel. Le JSON
de sortie expose consommation, gains (dont revenu brut avant plafond), stock
final, moyenne par tentative et par victoire, et suite maximale de défaites
contre un même gardien. Il expose aussi l'histogramme 0/1/2 consommables par
tentative, la ventilation soin/élixir/buff, les modificateurs finaux, les
tentatives de progression et de farm séparées, et le solde glissant 7 jours.
Depuis le lot 1, les modes d'équipement `smart` et `build` (`passif_auto`,
`passif_auto_heal`, `passif_plus`, `passif_auto_game`, `optimise`) utilisent
le score de build du jeu (DPS gardien, EHP, soutien sur 18 s, moyenne
géométrique) ; `greedy` et `oracle` restent les heuristiques historiques.
La politique de consommation du simulateur est conditionnelle : `hyper`
n'utilise son buff offensif que sur un gardien à modificateur hors farm, et
les profils situationnels (`normal`, `optimise`) seulement face à
`RÉGÉNÉRANT` ou `BERSERK` ; les tentatives de farm optionnelles ne consomment
ni buff ni élixir. Le taux de reroll d'un profil s'applique aussi aux mauvais
modificateurs (`RÉGÉNÉRANT`, `BERSERK`) sous réserve d'or.

Pour produire une référence **avant Pack A+B** avec les mêmes systèmes
d'extension, lancer `progression_sim_500.py --legacy-boss` : pression, ondes,
heal cut, cooldowns, phase du 100 et scaling de puissance du gardien sont
désactivés.

Le scaling gardien plafonne l'ATQ à ×1,40 jusqu'à un ratio EHP de 3,5, puis
reprend une pente douce jusqu'à ×2,0 à ratio 4,0 aux paliers 81-499 (le boss
final 500 garde son plafond ×2,50). Le drapeau `--max-fusion-level` permet de
tester les fusions au-delà du niveau 5 (par exemple `--max-fusion-level 8`).

Pour tester une montée progressive de la pression et/ou du scaling :

```bash
python tools/equilibrage/progression_sim_500.py --seeds 8 \
  --profiles normal,optimise,hyper --steps 15000 \
  --pressure-ramp-end 81 --power-ramp-end 81
```

`0` conserve le plein effet partout ; `31`, `51` ou `81` font monter
linéairement l'effet jusqu'à ce palier. Le défaut du script est **81/81**,
comme le jeu depuis 0.37.12 : il retarde la pression pleine au palier 81
pour adoucir la progression précoce, sans changer le palier 100 ni le boss
final 500. La pitié par défaut est de **7 % par défaite** (cap 25 %).

`balance_sim.py` reste le modèle historique pour la CLI de calibration et les
comparaisons individuelles ; il ne reçoit la pression que via
`progression_sim_500.py`. Résultats détaillés :
[`docs/forensic-simulations-2026-12-16.md`](../../docs/forensic-simulations-2026-12-16.md).

## Ce qu’il ne modélise pas encore

- La ferveur qui décroît après 2 h.
- Les buffs de consommables autres que les potions d'ATQ/crit, les bénédictions.
- La simulation hors ligne, les coffres, les serments, l'économie réelle de farm.
- Les profils de progression utilisent le modèle d'objet du jeu : les affixes
  en pourcentage (critique, VIT) suivent leurs courbes dédiées et sont
  plafonnés par rareté au butin, à la fusion et à la forge, au lieu de subir
  l'échelle des stats plates.
- Le vol d'or du VOLEUR (sans effet sur le combat).

## Calibration 0.21.1 — courbe `code`

`--curve code --modifier auto --runs 500` :

| Palier | `reference` | TTK | `reference_high` | `under` |
|---:|---:|---:|---:|---:|
| 36 | 57 % | 18,3 s | 100 % | 37 % |
| 50 | 44 % | 17,8 s | 100 % | 1 % |
| 75 | 60 % | 16,3 s | 100 % | 21 % |
| 100 | 57 % | 20,3 s | 100 % | 2 % |

- `reference` tient la bande 35–65 % et 16–20 s, avec 55–110 coups portés.
- `reference_high` gagne à 100 % : sur-stuff assumé (récompense).
- `under` (0,93×) reste instable à cause du seuil de combat : 1–37 %.
- Pitié 3 % (cap) : `reference` 56–79 %. Potions à risque : 58–78 %. Aucun ne rend le combat automatique.

## Premiers résultats (0.19.1)

### Courbe actuelle

- `player36` gagne le palier 30, perd le **palier 36** : monstre en ~3,8 s (0 % de victoires) et gardien en ~7,5 s (0 %).
- `reference` perd aussi le gardien du 36 (~1 % de victoires) et tous les paliers ≥ 40.
- Le simulateur **reproduit le blocage observé**.

### Courbe proposée (`3× PV`, `1,3× ATQ`, bouclier 40 % / 3 s / 8 s)

- `player36` gagne le **palier 36** : monstre 4,2 s, gardien 6,4 s, sans ration.
- `reference_high` gagne 75 et 100. Au 100 : **18,2 s**, **62 coups portés**, 14 coups encaissés, **83 %** de victoires.
- Avec une potion d’ATQ, le gardien 100 passe à **12,5 s / 43 coups / 100 %** pour le build avancé : la potion accélère, mais le gardien reste très loin d’un combat en 2-3 coups.
- `reference` (stuff moyen) perd encore les gardiens 75 et 100 : il faut du stuff avancé ou du farm.
- Conclusion : la proposition **débloque le palier 36** et atteint la cible « gardien ~18 s, beaucoup de coups » pour le build avancé au 100 ; les gardiens 75/100 restent à calibrer pour le stuff moyen. C’est exactement le rôle du plan de validation.

### Courbe `target` (TTK constant)

La courbe `target` dérive les PV/ATQ ennemis du build de référence pour viser **monstre ~5 s** et **gardien ~18 s** à tous les paliers :

- `reference_high` : gardiens 36/50/75/100 en **17-19 s**, **57-65 coups portés**, 100 % de victoires.
- `reference` (stuff moyen) : **100 % au 36**, **98 % au 50**, puis **~0-1 % aux 75/100** sans potion.
- `player36` (build réel) : **59 % au 36** sans potion, **100 % avec potion** (16,9 s / 55 coups).
- `player36` aux paliers 50+ : 0 %, il faut d’abord du stuff/farm.

Aucun gardien ne tombe en 2-3 coups : le combat dure 17-23 s et demande 55-75 coups. La courbe `target` (ATQ gardien ~EHP/19, enrage après 15 s) débloque le 36 pour le build réel, tout en gardant 75-100 comme objectif de stuff. Les monstres normaux infligent 10 % de moins, mais les PV **ne sont pas restaurés** après victoire : l'attrition est conservée et les potions/rations restent utiles.

## Prochaines étapes

1. Calibrer les profils `reference_*` sur une sauvegarde réelle et sur le barème de butin proposé.
2. Ajouter les sets, les capacités de boss et les consommables au simulateur.
3. Utiliser `docs/plan-equilibrage-consommables.md` et `docs/forensic-simulations-2026-12-16.md` pour les critères et le protocole.
