# Plan d'équilibrage — mode sans fin 101 → 500

> **Révision du 13/12/2026.** Analyse basée sur les rapports réels
> `marche-ames-rapport-equilibrage-release.json` (0.35.2, palier 165) et
> `marche-ames-rapport-equilibrage-debug.json` (0.35.1-debug, palier 25),
> complétés par le simulateur 1 → 500
> (`tools/equilibrage/progression_sim_500.py` + `combat_faithful.py`).
>
> **Objectif gardien : 15-20 s.** Cette cible remplace la proposition
> initiale à 10-14 s et s'aligne sur `docs/validation-equilibrage.md` §5.1
> (15-22 s). Le passage de 10-14 s à 15-20 s change la façon d'atteindre la
> cible : on allonge les PV du gardien, **sans augmenter son ATQ** (le nombre
> de coups encaissés triple déjà).

---

## 1. Contexte

Le jeu fini (1 → 100) a un vrai pic de difficulté au 99-100 : 4 défaites de
gardien, 29 potions, 2 tentatives au 100. Le mode sans fin (101 → 500), lui,
n'a plus de courbe : le rapport release montre **3 défaites sur 564 combats**
entre les paliers 101 et 165, **100/100** sur les 100 derniers combats,
**100 % de gardiens en 5,15 s** et **0 potion** sur 100 combats.

Le simulateur 1 → 500 reproduit la même forme : un mur précoce (26-75), une
récupération au 100, puis un effondrement après 200-300 (combats normaux à
0,0-0,1 s, gardiens à 4-5 s et 100 % de victoires, zéro repli).

Le problème n'est donc pas l'absence de difficulté : c'est sa **répartition**.
Il faut remettre de la tension dans le mode sans fin **sans toucher au début
de partie**, qui est déjà au mur (41-43 : ~58 % de PV perdus par combat,
45 farm kills par palier).

---

## 2. Diagnostic mesuré

### 2.1 Rapports réels

| Indicateur | Release (165) | Debug (25) |
|---|---:|---:|
| Niveau / palier | 116 / 165 | 51 / 25 |
| Win monstres normaux | 94,2 % | 99,5 % |
| Win gardiens | 88,8 % | 77,4 % |
| Win gardiens (20 derniers) | **100 %** | 76,9 % |
| TTK gardien moyen | **5,15 s** | 8,48 s |
| TTK monstre (100 derniers) | 1,9 s | 2,3 s |
| Coups portés / encaissés (normal) | 6,5 / 1,2 | 6,8 / 1,5 |
| Coups portés / encaissés (gardien) | 23,3 / 3,7 | 25,8 / 6,2 |
| PV perdus / combat normal | 8,5 % | 15,3 % |
| PV fin gardien (min / moyenne) | **40 % / 53 %** | **5 % / 43 %** |
| Potions (100 derniers combats) | **0** | 2 |
| Défaites (100 derniers combats) | **0** | 3 (gardiens 23-24) |
| Défaites 101-165 | **3 / 564 combats** | — |
| Rations/jour | 36 en moyenne, 1-26 récemment | 4,5 |

Deux bascules :

- **Mur 41-43** : 45 farm kills par palier, 15 défaites par palier, ~58 % de
  PV par combat réel.
- **Falaise 101-103** : ATQ 3 219 → 7 328 (+128 %), PV 11,7 k → 22 k (+88 %)
  en 3 niveaux ; durée de combat divisée par deux.

### 2.2 Simulateur 1 → 500

4 graines, 15 000 pas/jour :

| Profil | Jours | Niveau | Replis | Tentatives gardien |
|---|---:|---:|---:|---:|
| Normal | 61,6 | 187,5 | 796,5 | 955 |
| Optimisé | 59,9 | 189 | 284 | 730,5 |
| Hyper | 67,7 | 192 | 228 | 813 |

TTK du profil hyper :

| Palier | Monstre | Gardien | Win gardien |
|---:|---:|---:|---:|
| 100 | 2,1 s | 10,8 s | 89 % |
| 150 | 1,2 s | 7,9 s | 99 % |
| 200 | 0,5 s | 4,6 s | 100 % |
| 250 | 0,3 s | 4,3 s | 100 % |
| 300 | 0,1 s | 4,9 s | 100 % |
| 350-450 | 0,0 s | 4,6-5,1 s | 100 % |
| 500 | 0,0 s | 16,9 s (final) | 100 % |

Le win gardien par profil montre la courbe non monotone :

| Palier | Normal | Optimisé | Hyper |
|---:|---:|---:|---:|
| 100 | 0 % | 5 % | 89 % |
| 150 | 6 % | 7 % | 99 % |
| 200 | 31 % | 72 % | 100 % |
| 250 | 88 % | 82 % | 100 % |
| 300+ | 100 % | 95-100 % | 100 % |

### 2.3 Causes

1. **Référence linéaire vs puissance réelle en S.** `ATQ réf = 650 + 20 ×
   palier`, alors que l'ATQ réelle passe de 0,05× la référence au palier 1 à
   2,3-2,7× aux paliers 103-165. Le jeu est dur quand la courbe réelle est
   sous la droite, facile quand elle est au-dessus.
2. **Plafonds de gardien saturés.** `BOSS_POWER_HP_MAX = 1,60` et
   `BOSS_POWER_ATK_MAX = 1,80` contre des ratios réels de ~4,5-7× (DPS) et
   ~2,7× (EHP). Il reste 2,5-4× de puissance gratuite.
3. **Courbe des monstres normaux décélérante.** `mobHpScale` tend vers 1,0 au
   palier 322, `mobAtkScale` vers 1,0 au palier 296, alors que le héros
   accélère.
4. **Falaise du 101.** Arc +35 % d'un coup, butin jusqu'à `palier + 30`,
   ennemis seulement +15 → +35 % entre 81 et 500.
5. **Plafonds de stats atteints trop tôt.** Crit 75 dès le niveau ~20 (le
   stuff fournit 1 533 points), VIT 4,0 dès le palier 45 (+492 % de stuff).
6. **Niveau marginal et gap asymétrique.** Niveau 116 = 4,3 % de l'ATQ ;
   le sur-niveau est puni (+25 %), le sous-niveau est gratuit.
7. **Build non plafonné.** 5 sets = 0 bonus, ~70 niveaux d'amélioration
   disponibles, 24 éclats et 453 k d'or en réserve.
8. **Attrition morte.** Vol de vie 3 %/s = 845 PV/s, régén, combats de 1,9 s ;
   aucune potion nécessaire.

---

## 3. Objectifs chiffrés

| Type | TTK | Coups portés | Coups encaissés | PV perdus | Win attendu |
|---|---:|---:|---:|---:|---:|
| Monstre normal | 2,5-4 s | 12-18 | 2-3 | 15-20 % | 95-98 % |
| Élite | 5-7 s | 25-35 | 3-4 | 30-40 % | 85-95 % |
| **Gardien (stuff optimisé)** | **15-20 s** | 70-100 | **12-16** | **20-40 % ou défaite** | **70-85 %** |
| Gardien (stuff référence) | 16-20 s | 80-110 | 10-14 | 0-25 % | 40-60 % |
| Gardien (stuff très avancé) | 15-18 s | 70-100 | 10-14 | 30-50 % | 85-95 % |
| Potion | +10-20 pts de win | — | — | — | 80-95 % |

Garde-fous :

- aucun gardien gagné en **moins de 12 s** ni en **moins de 30 coups**,
  même avec le meilleur stuff ;
- **1-3 défaites par 10 paliers** (au lieu de 0,3) ;
- **1-2 retries de gardien par 10 paliers** ;
- **1 potion tous les 2-3 gardiens** ;
- rations : voir §4.8 (le stock doit osciller, pas rester au cap).

> **Pourquoi 15-20 s et pas 10-14 s ?** La cible du document de validation
> est 15-22 s. Elle a un avantage mécanique : à 15-20 s, le gardien porte
> **12-16 coups** au lieu de 3-4. C'est le nombre de coups — pas seulement les
> PV — qui crée la tension, l'usure des rations et l'utilité des potions.

---

## 4. Leviers

### L1 — Gardiens : verrouiller le TTK à 15-20 s

**Principe.** Remplacer le plafond dur `coerceIn(1.0, 1.60)` par un scaling
qui suit le DPS réel, avec un exposant légèrement inférieur à 1 pour garder un
petit reward de sur-stuff :

```text
ratioDps = playerDps / referenceDps(palier)
ratioEhp = playerEhp / referenceEhp(palier)

hpPower  = min(10.0, max(1.0, ratioDps ^ 0.95))
atkPower = min(1.80, max(1.0, ratioEhp))          // inchangé, plafond 1.80
```

Avec `BOSS_TARGET_TTK = 18 s`, le TTK obtenu est :

```text
TTK = 18 × hpPower / ratioDps ≈ 18 / ratioDps ^ 0.05
```

| ratioDps | hpPower | TTK théorique |
|---:|---:|---:|
| 1 | 1,00 | 18,0 s |
| 2 | 1,93 | 17,4 s |
| 4,5 | 4,18 | 16,7 s |
| 7 | 6,36 | 16,4 s |
| 10 | 8,91 | 16,0 s |

Le TTK reste dans **16-18 s** pour les ratios réels, avec un léger avantage
aux builds sur-stuffés. Si le simulateur montre un TTK trop court, passer
l'exposant à 1,0 (verrouillage complet à 18 s) ; s'il est trop long, descendre
à 0,90.

**Ne pas augmenter l'ATQ du gardien.** C'est le point qui change par rapport
au plan à 10-14 s. À 15-18 s, le gardien porte 12-16 attaques au lieu de 3-4 :
la pression (ATQ ×1,5 puis ×1,25) s'applique à beaucoup plus de coups. Avec
`atkPower = 1,80`, le gardien du palier 154 inflige déjà :

- 12-16 attaques × 1 505 ATQ × multiplicateur de pression moyen ~1,5 × 0,7
  (réduction) ≈ **19-25 k dégâts** ;
- plus les deux ondes de choc (15 % + 20 % PV max, DR à moitié) ≈ **8,3 k** ;
- soit **27-33 k** sur 28 k PV, avant soins.

Les soins (auto-ration 6,5 k, vol de vie ~3 k sous heal cut, une potion 8,4 k)
ramènent le joueur à **10-35 % de PV**. C'est exactement la cible. Monter
`atkPower` à 2,3 rendrait le combat létal dans la plupart des cas.

> **Bug d'unité corrigé (13/12/2026).** `playerDps` divisait par
> `heroIntervalMs` (millisecondes) alors que `referenceDps` divise par un
> intervalle en secondes : le ratio était **1 000× trop petit**, donc
> `hpPower` restait à 1,0 et le plafond 1,60 n'était **jamais atteint**.
> C'est la cause racine de la facilité des gardiens. Après correction, au
> palier 154, `hpPower ≈ 3,8-5,2` et le TTK passe de 5,1 s à **~18-20 s**.

**Phase finale optionnelle.** Si le win rate dépasse 90 % après mesure,
ajouter un troisième palier de pression à **12 s** : ATQ ×1,15, onde de 20 %
PV max, heal cut 80 %, une seule fois. Il ne s'applique qu'aux combats de
15 s et plus et crée un vrai « dernier round ». À valider au simulateur avant
de l'activer.

**Effet attendu au palier 154 :**

| Métrique | Avant | Après |
|---|---:|---:|
| TTK gardien | 5,1 s | **16-20 s** |
| Coups portés | 23 | **75-95** |
| Coups encaissés | 3,7 | **12-16** |
| Dégâts subis | 10-24 k | **20-30 k** |
| PV fin | 40-69 % | **10-35 %** |
| Win gardien | 100 % | **70-85 %** |
| Potions | 0 | **1 tous les 2-3 gardiens** |

### L2 — Monstres normaux : rendre l'attrition

Appliquer un scaling borné sur le ratio réel, **à partir du palier 60** :

```text
mobHp  *= clamp(ratioDps ^ 0.55, 1.0 ; 2.5)
mobAtk *= clamp(ratioEhp ^ 0.45, 1.0 ; 1.5)
```

Au palier 154 (ratioDps ~4,5-7, ratioEhp ~2,7) : PV ×2,1-2,5, ATQ ×1,5.
Résultat visé : **TTK 3-4 s**, **2-3 coups encaissés**, **15-20 % de PV par
combat**. Le debug (ratio 0,54) reste à ×1,0 : aucun impact sur le début de
partie.

Alternative sans ratio : monter `MOB_HP_TARGET_BASE` de 26 à ~50 et
`MOB_ATK_TARGET_BASE` de 9 à ~11, mais cela durcit aussi le début de partie.
Le scaling relatif est préférable.

### L3 — Arc 101+ : aligner héros et ennemis

Deux options :

1. **Structurelle (recommandée)** : appliquer le même multiplicateur d'arc aux
   ennemis (`+35 % PV/ATQ par arc`), ou remplacer `endgameEnemyMult` par
   l'arc. Au 165, l'ennemi prend +35 % au lieu de +19 % → **−12 % de marge
   nette** immédiate, et plus de falaise aux paliers 201/301/401.
2. **Douce** : remplacer le step `+35 % au 101` par une rampe
   `+0,35 %/palier de 101 à 200`, puis idem 201-300. Même total aux bornes,
   mais +22,75 % au 165 au lieu de +35 %, et pas de double saut au 201.

Dans les deux cas, plafonner le niveau de butin à `palier + 10` (au lieu de
`palier + 10` puis `+20/+27` d'amélioration) ou l'amélioration à
`palier + 10`, pour éviter le spike d'un seul objet au 101.

### L4 — Recalibrer la référence et le simulateur

1. **Corriger `fuse_items`** dans `progression_sim_500.py` : autoriser la
   fusion des légendaires (`legendaire → legendaire`, `fusionLevel + 1`).
   C'est la cause principale de l'écart entre le sim et le réel : au palier
   150, le sim hyper a 3 767 ATQ, le rapport réel 8 706 au même niveau. Le
   stuff réel (arme légendaire `fusionLevel 5`, 4 388 ATQ) vaut plus que
   l'ATQ totale de référence au 154 (3 730).
2. **Recaler `referenceDps`/`referenceEhp`** sur le stuff réel attendu au
   palier (épique/légendaire, fusions, camp, sets). La référence actuelle est
   une droite de 650 + 20 × palier, très en dessous du stuff réel dès le 100.
3. Rejouer le 1 → 500 après correction : les profils `normal`/`optimise`
   doivent sortir des murs 100-150, et le `hyper` doit être plus trivial
   qu'aujourd'hui, ce qui confirmera le diagnostic.

### L5 — Plancher de la courbe des monstres normaux

`mobHpScale` et `mobAtkScale` ne doivent pas tendre vers 1,0. Plancher la
cible à **6-8 PV** et **2,5-3 ATQ**, ou dériver les PV normaux de
`referenceDps × 3-4 s` et l'ATQ de `referenceEhp / 12`, comme les gardiens.
Objectif : TTK normal stable de 1 à 500, au lieu de 5,7 s → 0,0 s.

### L6 — Niveau et gap

- Donner au niveau une contribution réelle : **+0,5 à +1 % ATQ/PV par
  niveau** (composé), ou une stat « puissance » qui scale les deux. Aujourd'hui,
  49 niveaux d'écart valent 4 % d'ATQ.
- **Supprimer la pénalité de sur-niveau** (`levelGapMultiplier`) : elle punit
  le farm, qui est le cœur de l'idle. La remplacer par le ratio de puissance
  (L1/L2), qui traite les deux directions.
- Si le gap est conservé, le rendre symétrique : sous-niveau > 4 → +1 %/niveau
  aux ennemis, cap +15 %.

### L7 — Itemisation

- **Crit** : convertir l'excédent en dégâts critiques (1 point au-delà de 75
  → +0,25 % crit damage, cap +50 %), ou diviser les rolls crit par ~10 et
  redistribuer en ATQ/PV.
- **VIT** : retirer la VIT du butin post-100, ou la convertir en réduction
  d'intervalle avec rendements décroissants. Le cap 4,0 est atteint au 45.
- **Sets** : 5 sets différents = 0 bonus. Réduire les familles par biome
  (3-4 au lieu de 11) ou ajouter des paliers « 2 pièces de n'importe quel
  set ». Le pity « set tous les 10 gardiens » ne suffit pas.
- **Top slot** : 43 % des PV viennent du corps ; étaler les PV ou ajouter du
  % PV sur d'autres slots.
- **Lisibilité** : corriger les suffixes d'objet qui ne correspondent pas à
  l'effet (`CHASSE` → `frenesie`, `VAMPIRISME` → `chasse`, `PRÉCISION` →
  `rempart`).

### L8 — Économie et consommables

- Avec des gardiens de 15-20 s et 15-20 % de PV par monstre, le budget par
  palier devient : 9 monstres × ~17 % + 1 gardien × ~80 % ≈ **230 % de PV**,
  soit **~5 rations/palier**. À 5 paliers/jour, c'est 25 rations/jour : le
  stock doit osciller, pas rester au cap. Vérifier que les drops (20 % par
  monstre, +3 par gardien, +3 par coffre) suivent ; sinon ajuster les drops
  ou le taux de PV perdu.
- **Potions** : 1 tous les 2-3 gardiens. Le heal cut des potions reste
  plafonné à −50 %.
- **Or/éclats** : ajouter des sinks (reroll de modificateur, fabrication de
  potions, camp au-delà de 60). 453 k d'or et 24 éclats au cap = aucune
  décision.
- **Auto-ration** : garder 40 %/45 %, 30 % sous pression. Une seule fois par
  combat.

### L9 — Télémétrie

Ajouter au rapport :

- `normalTtkAvg`, `normalHpLossPct`, `potionsPer100`, `rationsPerDay`,
  `bossRetriesLast20`, `avgHpEndBossPct` ;
- alertes : `guardianTtkAvg < 12`, `guardianWinRate20 > 0,90`,
  `normalTtkAvg < 2,5`, `normalHpLossPct < 0,12`, `potionsPer100 == 0`.

Le prochain rapport doit dire tout seul s'il est trop facile.

---

## 5. Courbe cible par bande

| Bande | Monstre normal | Gardien | Consommables | Signal de réussite |
|---|---|---|---|---|
| 101-150 | 2,5-4 s, 15-20 % PV | 15-20 s, 70-85 % | 1 potion / 2-3 gardiens | 2-4 défaites / 10 paliers |
| 151-250 | 2,5-4 s, 15-20 % PV | 15-20 s, 70-85 % | 1 potion / 2-3 gardiens | 1-3 défaites / 10 paliers |
| 251-400 | 2,5-4 s, 15-20 % PV | 15-20 s, 70-85 % | 1 potion / 3 gardiens | 1-3 défaites / 10 paliers |
| 401-500 | 2,5-4 s, 15-20 % PV | 15-20 s, 60-80 % | 1 potion / 2 gardiens | 2-4 défaites / 10 paliers |
| Boss 500 | — | 20-30 s, 2-3 phases | élixir + potions | 50-75 %, pas 100 % |

Le boss 500 est maintenant un vrai final : pression paliers 1 et 2 (le
palier 2 ne donne que le heal cut au final, pas l'ATQ), ATQ 0,70 × scaling
d'EHP cap 2,50, PV `ratio × 0,90` (plancher 0,40, plafond 9,0). Au
simulateur : **60-63 %** de victoires, **17-28 s**. Les builds sur-stuffés
passent légèrement sous la cible 20-30 s, mais le win rate est dans la cible
50-75 %.

---

## 6. Validation

### 6.1 Simulateur

1. Corriger la fusion légendaire et recaler la référence (L4).
2. Lancer 8 graines × 15 000 pas pour `normal`, `optimise`, `hyper`.
3. Cibles :
   - `hyper` 8/8, **60-75 jours**, **400-600 replis répartis sur 1-500** ;
   - **TTK gardien 15-20 s à tous les paliers** ;
   - **TTK normal 2,5-4 s** ;
   - **win gardien 70-85 %** pour `hyper`, 40-60 % pour `optimise` aux
     paliers 100-200 ;
   - **0 repli par 25 paliers uniquement après 450**, pas dès 300.
4. Vérifier que `--boss-ttk`/les caps ne sont plus le seul levier : le TTK
   doit rester 15-20 s même quand le ratio monte.

### 6.2 Playtest réel

- 20 paliers (165 → 185) avec le même style d'optimisation.
- Cibles : **2-5 défaites**, **2-4 retries de gardien**, **5-10 potions**,
  **8-20 rations/jour**, **PV fin gardien 10-35 %**, **TTK 15-20 s**.

### 6.3 Régression bas niveau

- Rejouer le debug 1-30 : pertes, TTK et rations doivent rester identiques.
- Le scaling one-sided (plancher 1,0) doit garantir zéro impact sur le début
  de partie.

### 6.4 Migration

- Les objets existants gardent leurs stats ; le stuff fusionné 129+ du
  rapport reste tel quel.
- Les nouveaux plafonds ne s'appliquent qu'aux nouveaux drops/fusions.

---

## 7. Risques

- **Murs précoces** : le début de partie est déjà au mur (41-43, 58 % de
  PV/combat). Ne pas buffer les ennemis en flat ; utiliser le scaling relatif.
- **Sacs à PV** : allonger les gardiens à 15-20 s sans pression suffisante
  créerait des combats longs et mous. La pression à 2 paliers + les ondes
  existent ; vérifier qu'elles tombent bien dans la fenêtre (à 15 s, la
  pression arrive vers 5 s et 7,5 s).
- **ATQ trop haute** : à 15-20 s, le nombre de coups encaissés triple. Ne pas
  monter `atkPower` à 2,3 comme dans le plan 10-14 s.
- **Économie** : 5 rations/palier peut vider le stock. Surveiller les drops.
- **Sur-correction** : le `--gear-scaling` existant (0/4 runs normal/optimisé,
  1 084 replis hyper) montre qu'un ratio mal borné crée un mur 100-250. La
  pente 0,95 et le plafond 10 sont à valider.
- **Migration** : ne pas recalculer les objets existants.
- **Boss 500** : ne pas le rendre infaisable ; il doit rester un final
  mémorable, pas un mur.

---

## 8. Décisions actées (13/12/2026)

1. **L1/L3** : arc symétrique (l'arc est appliqué aux ennemis) ; `hpPower =
   min(10, ratioDps^0.95)` ; `atkPower` laissé à 1,80.
2. **L4** : fusion légendaire du simulateur corrigée + cap `fusionLevel 5` ;
   recalibrage fin de la référence encore à faire.
3. **L6** : on **conserve** `levelGapMultiplier` tel quel ; le debug doit son
   challenge au +25 %.
4. **L7** : on **laisse le crit** au-delà du cap ; seuls les suffixes
   d'objet sont corrigés. Le rework crit/VIT/sets est différé.
5. **L8** : télémétrie économie ajoutée ; les prix et sinks existants
   (marchand, reroll, camp) sont conservés, à valider au playtest.
6. **Boss 500** : vrai défi visé (50-75 %), implémenté avec pression
   palier 1+2 et scaling d'ATQ dédié.

---

## 8 bis. État d'implémentation (13/12/2026)

| Levier | État | Détail |
|---|---|---|
| **L1** gardiens 15-20 s | **ajusté après playtest** | `hpPower = min(10 ; ratioDps^0,90)` avec rampe 1→51 ; `atkPower` plafonné à **1,65** ; `bossDamage` exclu **à moitié** du ratio pour que `chasse` garde +25 % d'avantage effectif ; arc explicite sur les PV/ATQ. **Bug d'unité `playerDps` corrigé (ms → s)**. Pitié **−5 %/défaite, cap −25 %**. |
| **L2** attrition des monstres | **implémenté** | Rampe 50→70, `hp ×= clamp(ratio^0,55 ; 1 ; 2,5)`, `atk ×= clamp(ratio^0,45 ; 1 ; 1,5)`, ratio hors arc. |
| **L3** arc 101+ | **implémenté** | `biomeRuleFor` utilise l'arc à partir du 101 (remplace `endgameEnemyMult`) ; l'arc est aussi appliqué aux gardiens. |
| **L5** plancher des monstres | **implémenté** | Cibles plancher 6,0 PV / 2,5 ATQ. |
| **Boss 500** | **implémenté** | Pression paliers 1 et 2 (le palier 2 ne donne que le heal cut au final, pas l'ATQ), ATQ 0,70 × scaling EHP cap 2,50, PV `ratio × 0,90` (plancher 0,40, plafond 9,0). Sim : **60-63 %** de victoires, **17-28 s**. |
| **L4** simulateur | **partiel** | Fusion légendaire autorisée + cap `fusionLevel 5` ; `boss_power_multipliers` aligné sur L1 ; L2/L3/L5 et boss 500 mirrorés. Recalibrage fin de `referenceDps`/`referenceEhp` encore à faire. |
| L6 niveau/gap | **conservé** | Décision : on garde `levelGapMultiplier` tel quel ; le debug doit son challenge au +25 %. À revoir après playtest. |
| L7 itemisation | **partiel** | Suffixes corrigés (`itemNameWithEffect`, migration, fusion, reroll). Crit/VIT/sets laissés inchangés (décision). |
| L8 économie | **télémétrie** | `rationsPerDay`, `potionsPer100` ajoutés. Les sinks existent déjà (marchand de camp, reroll de portail, camp indexé). Aucun prix changé ; à valider après playtest. |
| L9 télémétrie | **implémenté** | Schéma 6 ; `normalTtkAvg`, `normalHpLossPct`, `potionsPer100`, `rationsPerDay`, `bossRetriesLast20`, `avgHpEndBossPct`, `challengeAlerts`. |

### Vérifications

- `:app:testGithubDebugUnitTest` : **OK** (tous les tests unitaires passent).
- `:app:lintGithubDebug` : **OK**.
- `python tools/equilibrage/check_constants.py` : **OK** (110 constantes
  courantes, 119 cibles alignées).
- Simulateur 1 → 500, 1 graine, 15 000 pas/jour (après le retour playtest) :
  - normal : **55,0 jours**, **320 replis**, TTK gardien **15-17,5 s**,
    win **74-100 %** au 100-450 ;
  - optimisé : **56,7 jours**, **152 replis**, TTK gardien **10,5-10,8 s**,
    win **90-100 %** ;
  - hyper : **66,8 jours**, **166 replis**, TTK gardien **9,7-10,7 s**,
    win **100 %**.
- Boss 500 (1 graine) : normal **27,5 s / 60 %**, optimisé **17,4 s / 59 %**,
  hyper **17,7 s / 63 %**. Les builds sur-stuffés passent sous la cible
  20-30 s, mais le win rate 59-63 % est dans la cible 50-75 %.
- Le build réel glass cannon au 168 (chasse +50 %, ferveur 0) devrait tomber
  autour de **11-12 s** et **65-80 %** ; à confirmer au prochain rapport.

### Reste à faire

- Recalibrer `referenceDps`/`referenceEhp` sur le stuff réel (le sim hyper
  reste ~1,5× plus fort que la sauvegarde réelle au même palier).
- Playtest réel 165 → 185 : cibles 15-20 s, 2-5 défaites, 5-10 potions,
  8-20 rations/jour.
- Crit/VIT/sets : décision de design différée.
- Valider le profil `normal` du sim (320 replis) : il finit, mais c'est le
  profil le plus faible ; à confronter au playtest.

---

## 8 ter. Retour playtest du 13/12 (palier 168)

Rapport `marche-ames-rapport-equilibrage (11).json`, schéma 6, 99 combats :

- **40 %** de victoires gardiens (20 derniers), **9 retries**, TTK 13,5 s ;
- **9 défaites** sur 99 combats, toutes sur des gardiens ;
- murs **F166 reine fourmi** (4 défaites puis victoire à 16,3 s / 25 % PV)
  et **F168 ouvrière fourmi** (0/5, dernière défaite à −807 PV) ;
- 22 potions / 100 combats, 15,9 rations/jour ; pitié à 0,15 (cap) ;
- build glass cannon : ATQ 16 967 (doublée), **0 vol de vie**, 20 % DR,
  **ferveur 0** (353 pas en 99 combats) ;
- l'ATQ doublée a fait doubler les PV des gardiens (1,56 M → 2,5-2,9 M) :
  le verrou 0,95 annulait les gains offensifs, y compris `chasse` et ferveur.

Décisions appliquées :

- exposant **0,95 → 0,90** ;
- **`bossDamage` exclu à moitié du ratio `hpPower`** : `chasse` redevient un
  avantage réel (+25 % effectif) ;
- ATQ gardien **1,80 → 1,65** ;
- pitié **−5 %/défaite, cap −25 %** ;
- alertes « gardiens trop durs », « retries élevés » et « pitié saturée » ;
- version **0.36.0 (versionCode 97)**.

Effet attendu sur le mur 168 : TTK ~11-12 s, dégâts subis −20 à −30 %,
win gardien ~65-80 %, potions réduites de 30-40 %. À valider au prochain
rapport.

---

## 8 quater. Lot consommables (0.37.0)

Rapport `(12)` 0.36.0, palier 171 : les **nouveaux combats** sont à
**3/6 = 50 %** (F168 gagné 19,3 s / 6 % PV ; F169 1/3 ; F170 1/2) ; le 29 %
de l'alerte inclut encore les défaites 0.35.2. Build : 13 176 ATQ, 8 % vol
de vie, ferveur 0 ; normaux 2,65 s / 14,3 % ; 35 potions/100. Le joueur a
perdu F170 avec `potion_force` (57 k dégâts) et gagné avec `écorce de fer`
(38 k dégâts) : le risque de la potion ATQ est trop élevé. La bombe (2× ATQ)
a fait ~3 % des PV du gardien ; le parchemin critique et les potions de VIT
sont morts aux caps (75 % crit, 4,0 VIT).

Décisions :

- **Bombe de feu** : `max(2× ATQ ; 12 % PV max ennemi)`, valeur 150 ;
- **Potion de force** : +40 % ATQ / **+20 %** dégâts subis ;
- **Fiole de rage** : +50 % ATQ / **+30 %** dégâts subis ;
- **Champignon berserk** : +80 % ATQ / **+30 %** dégâts subis ;
- **Parchemin critique** : **+30 % dégâts critiques** (au lieu de +50 % crit) ;
- **Potion de hâte** → **Potion d'assaut** : **+15 % ATQ** ;
- **Poudre d'éclair** → **Poudre d'assaut** : **+12 % ATQ** ;
- **Potion de régénération** : **1,5 % PV max/s pendant 20 s** ;
- version **0.37.0 (versionCode 98)**.

Effet attendu : bombe ~1,5-2 s de burst sur un gardien ; potions ATQ avec un
net de dégâts subis ~0,85-0,87 (au lieu de ~1,0) ; parchemin ~+13 % DPS ;
les 10 consommables « morts » sur 100 combats redeviennent utiles.

---

## 8 quinquies. Retour 0.37.0 (13/12, palier 171)

Rapport `(13)` 0.37.0 : le joueur a refait F169/F170 avec les nouveaux
consommables.

- **F169** : 1/2, victoire **13,9 s / 29 % PV** (bombe + écorce de fer +
  parchemin) ; la défaite à 7,7 s utilisait 2 bombes + élixir vampire sur un
  gardien `RÉGÉNÉRANT`.
- **F170** : 1/2, victoire **11,8 s / 16 % PV** (régénération + force +
  assaut + bombe) ; la défaite à 10 s (force + assaut + parchemin + bombe).
- Les victoires sont **plus rapides** qu'avant (14,2 → 13,9 s et
  15,4 → 11,8 s) ; les potions utilisées : 9 bombes, 6 parchemins,
  4 potions d'assaut, 2 force, 2 régénération, 1 rage.
- `guardianWinRate20` 31 % : l'alerte inclut encore les défaites 0.35.2 ;
  les nouveaux combats sont à 2/4 = 50 %, avec des victoires à 16-29 % PV.
- `potionsPer100` 39, `avgHpEndBossPct` 27 %, `normalTtk` 2,64 s,
  `normalHpLoss` 14,2 %.
- **Ressenti joueur : bon** ; les consommables sont enfin utiles.

Correction d'interface : le toast d'export du rapport disait « Sauvegarde
exportée. ». Ajout de `toast_report_export_ok` / `toast_report_export_fail`
(« Rapport d'équilibrage exporté. » / « Export du rapport impossible. ») et
utilisation dans `exportBalanceReportTo`. Version **0.37.1 (versionCode 99)**.

---

## 8 sexies. Popups d'événement et clic extérieur (0.37.2)

Cas analysés :

- **`SpecialDialog`** (`autel`, `source`/prier, `marchand`, `statue`,
  `risque`) : le clic hors du cadre et le bouton Retour appelaient
  `onDecline`, donc **refusaient l'événement** et perdaient l'offre. C'est
  le seul popup où un clic extérieur a un coût.
- **`GuardianGateDialog`** : plein écran, pas de `Dialog` ; les clics
  extérieurs ne refusent pas le portail.
- `ChestDialog`, `SpecialResultDialog`, `HuntResultDialog`, `OfflineOverlay`,
  `ResumeOverlay` : le clic extérieur ferme un résultat déjà appliqué, sans
  perte.
- `ItemDialog`, `StashItemDialog`, `ImportPreviewDialog`, confirmations
  vendre/démonter/reforger/effacer : le clic extérieur annule une action non
  encore effectuée ; pas de perte de ressource.

Correction :

- `SpecialDialog` : `onDismissRequest = {}`, `dismissOnClickOutside = false`,
  `dismissOnBackPress = false` ; seuls les boutons explicites acceptent ou
  refusent.
- Garde d'entrée de **350 ms** avant d'armer Accepter/Refuser, pour éviter
  qu'un tap déjà en cours ne tombe sur « PASSER ».
- Version **0.37.2 (versionCode 100)**.

---

## 8 septies. Retour debug 0.37.2 (palier 29)

Rapport `(14)` 0.37.2-debug, auto-optimisation, niveau 57 :

- **Normaux : 4,86 s et 68,2 % PV/combat** (cible 15-20 %), **0 ration** à
  l'export, 12,8 rations/jour, 62 sur la journée ;
- **Gardiens : 11,3 s, 50 %** de victoires, 144,7 % de PV perdus en moyenne,
  24,3 % de PV fin sur les victoires, 6 retries ;
- Build auto : 1 118 ATQ, 3 639 PV, **0 rempart de base**, **0 vol de vie** ;
  les 40 % de DR affichés sont l'`écorce de fer` active, et le
  `damageTaken: 0,2` un berserk actif à l'export ;
- Comparaison debug précédent (palier 25) : normaux 2,3 s / 15,3 %, gardiens
  8,5 s / 77 %, 4,5 rations/jour.

Diagnostic :

1. **Les potions VIT → ATK sont le suspect principal.** À ce niveau, la VIT
   n'est pas capée (2,98) ; l'ancien +60 % VIT était un gros gain de vitesse,
   le nouveau +15 % ATK est bien plus faible. Le TTK normal double, les PV
   perdus quadruplent.
2. **La bombe n'est pas la cause** du TTK gardien court : le debug précédent
   était déjà à 8,5 s avec l'ancienne bombe. Le 11,3 s actuel est plus long.
   La bombe reste un rare borné à 12 %, à usage unique ; **on n'y touche pas**.
3. Le build auto est glass (pas de rempart/vol de vie de base) et le gap de
   niveau +25 % (57 vs 29) amplifie l'attrition. Les 62 rations/jour et le
   stock à 0 sont la conséquence directe des 68 % par combat.

Décisions 0.37.3 :

- **Potions VIT/ATK conditionnelles** : +60 % VIT si VIT < 4,0, sinon
  +15 % / +12 % ATK ;
- **Alertes** : attrition > 30 %, monstres > 4 s, rations épuisées ;
  « gardiens trop courts » seulement à partir du palier 100 ;
- **Score d'objet survie** : critique plafonné à 30 points dans le score,
  bonus rempart 48 / vampirisme 42 / vitalité 38, pour que l'auto-optimisation
  ne préfère plus un objet crit déjà au cap à un objet de survie ;
- **Bombe inchangée** ;
- version **0.37.3 (versionCode 101)**.

À valider au prochain rapport debug. Si l'attrition normale reste > 30 %
après le retour VIT, on adjustera l'ATQ des monstres bas niveau ou les
rations - pas la bombe.

---

## 8 octies. Retour debug 0.37.3 (palier 30) et lot 0.37.4

Rapport `(15)` 0.37.3-debug, auto-optimisation, niveau 59, palier 30 :

- **21 replis** ; sur les 100 derniers combats, 58 normaux dont 12 défaites ;
- **Normaux : 4,79 s et 73,6 % PV/combat** (médiane 81 %), 0 ration à
  l'export, 13,2 rations/jour, 64 sur la journée ;
- Les combats normaux **gagnés en partant à 100 % de PV perdent encore
  78 %** : ce n'est donc pas seulement l'entrée à bas PV, c'est le coût
  intrinsèque du combat ;
- Un monstre normal frappe pour **20,5 % des PV max** et touche **3,4 fois**
  par combat, contre **10,2 %** et **1,8 fois** au palier 166 ;
- **F30 : 6 défaites**, dont 5 en entrant à 6-30 % de PV, sans ration ;
- Gardiens : 13,4 s, 50 %, 4 retries.

Diagnostic : à bas palier, le héros est **sous la courbe de référence**
(3 025 PV contre 5 200 EHP de référence au palier 29) alors qu'il est
**au-dessus** au palier 166 (28 853 PV contre 17 300). Le gap de niveau
+25 % (59 vs 30) amplifie encore les dégâts. Les 73,6 % par combat vident
les rations puis provoquent des morts en chaîne à bas PV.

Décisions 0.37.4 (sans toucher à la bombe) :

- **Soulagement d'attrition des monstres normaux** : ATQ ×0,55 et PV ×0,60
  du palier 25 au palier 50, avec montée douce depuis le palier 20 et fondu
  jusqu'au palier 70. Attendu : ~25 % de PV par combat, 2-3 coups subis et
  un TTK normal autour de 3,5 s ;
- **Gap de niveau adouci** : plafond **1,15** au palier 20, montée linéaire
  jusqu'à **1,25** au palier 100, pour ne plus punir un début de partie où
  le héros monte plus vite que le sentier ;
- **Récupération** : **3 veillées gratuites** par jour à **25 %** (au lieu
  de 2 × 20 %), **25 %** de chance de ration sur un monstre normal (au lieu
  de 20 %) ;
- **Auto-soin** : l'auto-optimisation utilise désormais les trois veillées
  gratuites avant de puiser dans les rations ;
- **Bombe de feu inchangée** ;
- version **0.37.4 (versionCode 102)**.

À valider au prochain rapport debug : l'alerte « attrition trop forte » doit
disparaître si les normaux repassent sous 30 %. Si le TTK normal reste > 4 s
ou si les gardiens deviennent trop faciles, on ajustera le relief ou la
courbe des gardiens, jamais la bombe.

---

## 9. Portail compact en farm (0.37.5)

Retour playtest : en farm actif, le portail complet redemandait le choix à
chaque tour de 100 m, alors que le palier était déjà verrouillé.

Correction :

- si `holdFloor` est actif, le portail affiche seulement **ENGAGER** et
  **CONTINUER LE FARM**, avec un badge **FARM ACTIF** ;
- les boutons **Camper** et **Relancer le modificateur** restent disponibles
  dans le portail complet quand le farm est inactif ;
- le bouton **ACTIVER** de l'onglet Stats continue de verrouiller le palier
  sans répondre au portail ; c'est le portail compact qui sert de choix ;
- aucun changement de sauvegarde ni de combat ;
- version **0.37.5 (versionCode 103)**.

---

## 10. Engager et avancer en farm (0.37.6)

Retour playtest : en farm, le bouton **ENGAGER** ne disait pas s'il faisait
progresser le palier ou s'il servait à farmer le gardien.

Correction :

- le portail compact propose désormais **ENGAGER ET AVANCER**, **ENGAGER
  (FARM)** et **CONTINUER LE FARM** ;
- **ENGAGER ET AVANCER** coupe `holdFloor` avant le combat : la victoire fait
  avancer le palier ;
- **ENGAGER (FARM)** garde `holdFloor` : la victoire conserve le palier et
  donne les récompenses de gardien (butin, +1 éclat, +1 ration, 5/jour) ;
- **CONTINUER LE FARM** reste le retour immédiat à 0 m ;
- un test verrouille les deux chemins (`engageBoss` vs `engageBoss(advance =
  true)`) ;
- version **0.37.6 (versionCode 104)**.

---

## 11. Pause réelle, camp et filtre (0.37.7)

Décisions playtest :

- **Pause** : horloge de jeu `gameClockMs`, avancée par les ticks et la
  simulation d'absence. Buffs et cooldowns de soin (soin/élixir) figés pendant
  la pause, le camp, l'inventaire, les réglages, les overlays et l'arrière-plan.
  Potions utilisables pendant la pause, avec timers figés. La ferveur reste en
  temps réel (décroissance même en pause ou application fermée, rattrapage au
  premier tick), comme les coffres et le reset quotidien. **SAVE_VERSION 15**
  (conversion des timbres de ferveur v14).
- **Camp** : interdit pendant un combat de gardien ; bouton grisé + message
  « Impossible pendant un combat de gardien. ». Aucun reset de combat.
  Comportement inchangé hors combat de gardien.
- **Filtre** : `NON IDENTIFIÉ` comme 7e valeur de rareté, libellé `NON ID.`
  au-delà de 1,6 de scale. Appliqué à l'inventaire et au coffre. En mode non
  identifié, les filtres emplacement/ensemble/fusion sont ignorés, et
  « PRENDRE LES OBJETS AFFICHÉS » ne prend que les non identifiés visibles.
- Tests : **348 / 348**, lint OK, validation émulateur (pause, cooldowns,
  camp bloqué, filtre).
- version **0.37.7 (versionCode 105)**.

---

## 12. Lot 1 haut niveau : létalité des gardiens et potions (0.37.8)

Rapports 0.37.7 du 14/12 :

- **Release F176** : normaux 2,55 s / 13,3 % PV ; gardiens 14,4 s, **46,7 %**
  de victoires (7/15, 8 retries), 42 % PV fin ; **61 potions / 100 combats**
  dont 59 sur les 15 gardiens (3,9 par tentative, 4,7 par victoire) ; rations
  30, 14,3/jour.
- **Debug F42** : normaux 2,33 s / 8,3 % PV (alerte attrition faible) ;
  gardiens 16,8 s, 75 % de victoires (9/12, 3 retries), 33,9 % PV fin ;
  28 potions / 100 combats (2,3 par gardien).
- Diagnostic : les gardiens hauts niveaux sont trop létaux sans être trop
  longs ; la pression et les capacités lourdes créent des pics qui poussent à
  empiler les potions. Les PV des gardiens ne doivent pas augmenter.

Décisions lot 1 (sans toucher à la bombe de feu) :

- **ATQ adaptative plafonnée** : `BOSS_POWER_ATK_MAX` 1,65 → **1,50**.
- **Pression adoucie** : `BOSS_PRESSURE_ATK_MULT` 1,50 → **1,40** ;
  `BOSS_PRESSURE_STAGE2_ATK_MULT` 1,25 → **1,18** ; ondes de choc
  `BOSS_PRESSURE_BURST_1/2` 15/20 % → **13/18 %** ; capacité `pressure`
  ×1,8 → **×1,65**.
- **Soins manuels sous pression** : `POTION_HEAL_CUT_CAP` 50 % → **40 %**
  (potion de soin 18 % PV, élixir 60 % au palier 2).
- **Modificateurs** : `BLINDÉ` PV ×1,30 → **×1,25** ;
  `RÉGÉNÉRANT` régénération 0,8 → **0,6 % PV max/s** (PV ×1,15 inchangé).
- Aucun changement de PV de gardien, de `BOSS_TARGET_TTK`, de pitié, de
  rations, de drops ni de sauvegarde (`SAVE_VERSION` 15).
- Version **0.37.8 (versionCode 106)**.
- À valider au playtest : cible **1–2 potions par gardien vaincu** sur build
  normal, **≤ 1** sur build optimisé, TTK 15–20 s, win 70–85 %.

---

## 13. Lots 1 et 2 : transparence et récompense de l'ATQ (0.37.9)

Rapport 0.37.8 du 15/12 (release F184, niveau 124) :

- Gardiens F176–F183 : **8/11 = 72,7 %**, TTK **16,6 s**, **31,7 % PV fin**
  sur les victoires, **2,0 potions par victoire** (1,8 par tentative) :
  le lot 1 a réduit la létalité et les potions.
- Le joueur a remplacé les mains par une pièce niveau 198 : +5 058 PV
  (+16 %) mais seulement **+45 ATQ (+0,35 %)** ; l'arme reste niveau 162.
- Diagnostic confirmé : la formule `ratio^0,90` absorbait **90 % de l'ATQ**
  dans les PV du gardien (+20 % ATQ → +17,8 % PV, TTK −1,8 % seulement).
  Le facteur d'adaptation caché valait ×2,2–3,0 et les caps rendaient
  `PRÉCISION` ou une 3e pièce `CHASSE` sans effet visible.

Décisions 0.37.9 :

- **Lot 1 — transparence** :
  - portail : PV sans adaptation, facteur d'adaptation, DPS effectif, TTK estimé ;
  - comparaison d'objets : TTK gardien avant/après, delta EHP, effets réels
    après caps, alertes de stats au cap ;
  - télémétrie **schéma 7** : `baseStats` vs `stats`, champs `bossDpsRatio`,
    `bossHpPower`, `bossAtkPower`, `bossBaseHp`, `bossEstimatedTtk`,
    `guardianDpsRatioAvg`, `guardianHpPowerAvg`, `guardianEffectiveDpsGainPct`,
    `bossRecentCount` ; libellé des retries avec le vrai dénominateur.
- **Lot 2 — formule d'adaptation** :
  - courbe à deux pentes : `ratio^0,90` jusqu'au genou **2,0**, puis
    `2,0^0,90 × (ratio / 2,0)^0,60` ;
  - `BOSS_TARGET_TTK` 18 → **19,5 s** ; plancher de TTK **12 s** ;
  - `bossDamage × 0,5` conservé ; ATQ gardien toujours plafonnée à ×1,50 ;
  - la référence des monstres normaux n'est pas modifiée : le genou 2,0 sert
    d'ancrage sans changer `referenceDps`/`referenceEhp` ; le recalibrage
    complet de la droite de référence reste au backlog, à faire avec des
    mesures multi-paliers.
- Version **0.37.9 (versionCode 107)**, sauvegarde v15, schéma télémétrie 7.
- Tests : **357 / 357**, lint Android OK (PR #11 incluse après rebase).
- À valider au prochain rapport : +20 % d'ATQ doit donner ~−7 % de TTK
  au-dessus du genou, TTK gardien 15–20 s (normal) / 13–16 s (optimisé),
  plancher 12 s, win 70–85 %, potions 1–2 / ≤1, monstres normaux inchangés.

---

## 14. Événements rares : XP de la Statue et de l'Autel (0.37.10)

Constat au palier 189, niveau 126 : la Statue du Serment donnait 258 XP
(0,014 % du niveau) et l'Autel de braise 3 182 XP (0,17 %), malgré leur rareté
(8 % de rencontre spéciale × 1/5 par type, soit ~1,6 % par combat normal).

Décisions « wow » pour deux événements rares :

- **Statue du Serment** : `max(flatReward(50, palier), 6 % de xpNext(niveau),
  XP d'un monstre normal au palier)`.
- **Autel de braise** : `max(ancien altarXp(palier), 12 % de xpNext(niveau),
  2 × XP d'un monstre normal au palier)`.
- L'ancienne récompense reste un plancher pour ne pas modifier le début de
  partie.
- Le popup affiche l'XP et la part approximative du niveau
  (`≈6 % du niveau` / `≈12 % du niveau`), et le message de résolution reprend
  la même information.
- Exemple F189 / niveau 126 : statue **~114 700 XP** (6 %), autel
  **~229 400 XP** (12 %), contre 258 et 3 182 XP avant.
- Version **0.37.10 (versionCode 108)**, sauvegarde v15, schéma télémétrie 7.
- Tests : **358 / 358**, lint Android OK.

---

## 15. Gardiens : marge pour des victoires sans potion (0.37.11)

Rapport 0.37.9 F190 / niveau 126, 8 tentatives après la 0.37.9 :

- 6 victoires / 2 défaites (75 %), TTK 17,4 s, 1,83 potion par victoire,
  aucune victoire sans consommable ; 2 victoires sans soin mais avec un buff
  (`poudre d'assaut`, `écorce de fer`).
- Sur les victoires : 135 % de dégâts subis en moyenne, 30 % de soin de ration,
  17,4 % de vol de vie, 3,1 % de régénération, 40 % de soin de potion.
  Sans potion, le solde moyen tomberait vers 5 % de PV, d'où l'impression de
  « toujours limite ».

Décision : **`BOSS_POWER_ATK_MAX` 1,50 → 1,40**, soit **−6,7 % d'ATQ** pour
les builds au plafond (le cas actuel), appliqué aussi aux capacités et à la
pression. Aucun changement de PV, de TTK, de pression ou de modificateurs.

Attendu : les combats à modificateur favorable (`VOLEUR`, sans modificateur)
deviennent des candidats crédibles à une fin sans potion autour de 5–20 % PV ;
`RÉGÉNÉRANT` et `BLINDÉ` restent des combats à potion. Garde-fous : win rate
70–85 %, TTK 15–20 s, potions ≤1 par victoire sur build optimisé.

Version **0.37.11 (versionCode 109)**, sauvegarde v15, télémétrie 7.
Tests : 358 / 358, lint Android OK.

---

## Annexe A - Données mesurées (rapports)

### Release 0.35.2, palier 165

| Palier | Combats | Win % | Gardiens | Farm | Durée moy. | Dégâts / combat réel |
|---|---:|---:|---:|---:|---:|---:|
| 1-25 | 272 | 95,2 % | 25/35 (71 %) | 39 | 3,5 s | 508 |
| 26-50 | 561 | 87,7 % | 26/29 (90 %) | 207 | 3,9 s | 2 719 |
| 51-75 | 269 | 95,2 % | 25/26 (96 %) | 39 | 5,3 s | 3 698 |
| 76-100 | 246 | 98,0 % | 26/30 (87 %) | 15 | 5,7 s | 4 764 |
| 101-125 | 207 | 99,5 % | 25/26 (96 %) | 3 | 2,6 s | 3 395 |
| 126-150 | 226 | 99,1 % | 25/27 (93 %) | 6 | 2,7 s | 3 869 |
| 151-165 | 131 | 100 % | 14/14 (100 %) | 0 | 2,4 s | 3 130 |

Faits marquants :

- 99-100 : 4 défaites de gardien, 29 potions.
- 101-165 : 3 défaites / 564 combats.
- 100 derniers combats : 100/100, 0 potion, 9 rations (toutes sur gardien).
- Gardiens : PV fin 40-69 %, moyenne 53 %.
- Build : 5 sets différents (0 bonus), ~70 niveaux d'amélioration disponibles,
  24 éclats, 453 k d'or.

### Debug 0.35.1, palier 25

- 97,2 % global, 77,4 % gardiens, 3 défaites sur 13 gardiens récents.
- PV fin des victoires de gardien : 5 %, 6 %, 35 %...
- 15,3 % de PV par combat normal (max 67,8 %).
- 4,5 rations/jour, 13 potions.
- Niveau 51 pour le palier 25 : +25 % de stats ennemies (cap du gap).

---

## Annexe B — Contrôles simulateur

| Run | Replis (méd.) | Jours | Lecture |
|---|---:|---:|---|
| Base 18 s, hyper | 228 | 67,7 | référence |
| `--boss-ttk 24` | 422,5 | 72,8 | +85 % de replis, mais 100 % et 5 s au 250+ |
| `--gear-scaling` | 1 084,5 (hyper) | 87,7 | 0/4 normal et optimisé, 100 % au 300+, 62 % au 500 |

Conclusion : le TTK cible seul ne suffit pas (le cap 1,6 sature), et le
`gear_scale` existant sur-corrige. Le bon levier est un scaling de PV presque
linéaire au ratio (exposant 0,95), avec l'ATQ laissée à 1,80.
