# Analyse de progression 0.25.1 — cinq profils, paliers 1 → 101

> **Analyse historique.** Produite avec l'ancien palier de **900 pas** (portail à 90 m).
> Depuis le passage à **1 000 pas** (portail à 100 m), elle conserve sa valeur de
> comparaison mais ne décrit plus le palier courant.

> 5 graines par profil × rythme · médianes · le run s’arrête au début du palier 101.

## 1. Méthode

- **Profils** : passif minimal (auto-optimisation **désactivée**, aucun coffre/fusion/forge/camp/soin), passif optimisé (auto-optimisation + coffres + soins), normal, optimisé, hyper-optimisé.
- **Pas** : 10 pas = 1 m, 100 m par palier, 8 combats normaux (**10 à 80 m**), portail à 90 m, gardien à 100 m.
- **Tiers** : `easy` sous 50 m, `mid` de 50 à 79 m, `hard` à **80 m** — le combat de 80 m est donc le seul combat coriace, comme dans le jeu depuis 0.25.1.
- **Loot** : butin adapté au niveau, pity rare tous les 5 monstres, coffres, fusions non-set pour l’auto, forge et camp avec réserves.
- **Combat** : monstres analytiques ; gardiens simulés avec `balance_sim.py` (capacités, modificateurs, enrage, pity, potions).
- **Gardien final** : PV adaptés au DPS, phases 66 %/33 %, capacité accélérée ; le simulateur approxime les phases par une ATQ ×1,08 et une période de 6 s.
- **Économie** : relance du modificateur (une fois par approche, si l’estimation de victoire est < 85 %, avec 25/75/100 % de chances selon le profil), marchand de camp (achat de potions si l’inventaire passe sous 1/2/3) et respec (optimisé et hyper au palier 30, remboursement de 70 %, réallocation VIT > ATQ > PV).

## 2. Jours pour terminer

| Profil | 5 000 pas/j | 8 000 pas/j | 15 000 pas/j | Palier final | Niv. héros |
|---|---:|---:|---:|---:|---:|
| **Passif minimal (auto off)** | non fini<br>(mur p.30) | non fini<br>(mur p.30) | non fini<br>(mur p.30) | 30 / 101 | 105 |
| **Passif optimisé (auto on)** | 30,5 j (5/5) | 21,0 j (5/5) | 12,4 j (5/5) | 101 / 101 | 96 |
| **Normal** | 31,2 j (5/5) | 19,7 j (5/5) | 11,1 j (5/5) | 101 / 101 | 96 |
| **Optimisé** | 29,5 j (5/5) | 20,3 j (5/5) | 10,9 j (5/5) | 101 / 101 | 97 |
| **Hyper-optimisé** | 36,6 j (5/5) | 22,4 j (5/5) | 12,3 j (5/5) | 101 / 101 | 98 |

Le **passif minimal ne termine pas** : il atteint le palier 30, niveau 100–105, puis reste bloqué. Le **passif optimisé** termine 5/5 à tous les rythmes.

### Pourquoi l’hyper-optimisé met plus de jours que l’optimisé

Ce n’est pas une anomalie : **« jours » = pas totaux ÷ pas par jour**. Or l’hyper-optimisé est défini comme un joueur **prudent**, pas comme un joueur pressé :

- il n’engage un gardien qu’à partir de **75 %** de chances estimées (optimisé 55 %, normal 35 %) ;
- il farme **15 monstres** avant le gardien si la marge est insuffisante (10 / 5) ;
- il refait jusqu’à **3 fois** chaque gardien des paliers 10, 20, … 100 (1 fois / 0).

Chaque farm de gardien = un palier complet re-marché, soit **~900 pas**. En médiane, l’hyper en fait **jusqu’à 30** (3 par gardien), l’optimisé **10** (1 par gardien) et le normal **0**.

| Profil | Jours 5k | Replis 5k | Farms gardien 5k | Jours 15k | Replis 15k | Farms gardien 15k |
|---|---:|---:|---:|---:|---:|---:|
| Passif optimisé | 30,5 | 123 | 0 | 12,4 | 222 | 0 |
| Normal | 31,2 | 78 | 0 | 11,1 | 164 | 0 |
| Optimisé | 29,5 | 48 | 10 | 10,9 | 97 | 10 |
| Hyper-optimisé | 36,6 | 22 | 29 | 12,3 | 47 | 30 |

À 15 000 pas/j, l’écart hyper/optimisé tombe à **1,4 jour** (12,3 vs 10,9) : le coût fixe du farm est dilué et l’hyper compte **50 replis de moins** (47 contre 97). À 5 000 pas/j, l’écart reste de **7,1 jours** (36,6 vs 29,5) et l’optimisé ne meurt que 48 fois, donc le farm de l’hyper n’est pas entièrement rentabilisé en pas.

**Lecture** : « plus optimisé » ne veut pas dire « plus rapide » dans ce tableau. L’hyper optimise la **puissance et la sécurité** (22–123 replis à 5k), pas le temps de calendrier. Le normal reste proche de l’optimisé (31,2 vs 29,5 à 5k ; 11,1 vs 10,9 à 15k) mais avec plus de replis (78 vs 48 ; 164 vs 97). Pour mesurer la vitesse pure, il faudrait un profil « speedrun » sans farm de gardien.

## 3. 0.24 → 0.25 : ce qui change

Les règles de butin et de gardiens intermédiaires sont **inchangées** depuis 0.24. Les sinks économiques déplacent légèrement les trajectoires (relance, respec), et 0.25.1 rend le combat de 80 m réellement coriace. Trois changements structurent cette version :

- **Nouveau profil par défaut** : l’auto-optimisation étant désactivée par défaut, le « passif » de 0.24 devient le **passif optimisé** (auto on), et le **passif minimal** (auto off) apparaît comme le vrai profil subi. Il ne termine pas.
- **Gardien final rallongé** : la cible passe de « 10–15 s » à **20–30 s** avec des PV adaptatifs et trois phases.
- **Économie simulée** : relance du modificateur, marchand de camp et respec sont maintenant dans le simulateur (voir § 8).

| Profil | TTK final 0.24 (8 000 pas/j) | TTK final 0.25.1 (8 000 pas/j) | Victoire 0.25.1 |
|---|---:|---:|---:|
| Passif (0.24, auto on) → Passif optimisé | 12,8 s | 31,3 s | 78 % |
| Normal | 15,1 s | 33,1 s | 81 % |
| Optimisé | 8,4 s | 21,7 s | 96 % |
| Hyper-optimisé | 6,0 s | 19,3 s | 100 % |

Le combat final est donc passé d’un **pic de 6–15 s** à un combat de **19,3–33,1 s**. La cible 20–30 s est tenue pour l’optimisé et l’hyper (**19,3–21,7 s**), le normal est à **33,1 s** et le passif optimisé à **31,3 s** (voir § 6).

## 4. Statistiques de run

| Profil | Pas/j | Jours | Pas totaux | Niv. | Replis | Tentatives gardien | Farm récup. | Coffres | Or | Rations |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Passif minimal (auto off) | 5000 | 189,6 | 948 100 | 105 | 5221 | 1609 | 15663 | 0 | 1 807 781 | 5852 |
| Passif minimal (auto off) | 8000 | 86,5 | 692 100 | 100 | 3846 | 1121 | 11538 | 0 | 1 256 356 | 3509 |
| Passif minimal (auto off) | 15000 | 58,8 | 882 300 | 103 | 5177 | 1336 | 15531 | 0 | 1 411 851 | 2960 |
| Passif optimisé (auto on) | 5000 | 30,5 | 152 000 | 95 | 123 | 145 | 369 | 144 | 2 309 711 | 1189 |
| Passif optimisé (auto on) | 8000 | 21,0 | 167 400 | 96 | 148 | 157 | 444 | 162 | 2 404 122 | 1224 |
| Passif optimisé (auto on) | 15000 | 12,4 | 185 600 | 96 | 222 | 153 | 666 | 163 | 2 444 289 | 1153 |
| Normal | 5000 | 31,2 | 155 850 | 95 | 78 | 124 | 234 | 150 | 2 342 012 | 1316 |
| Normal | 8000 | 19,7 | 157 500 | 95 | 106 | 118 | 318 | 155 | 2 362 707 | 1163 |
| Normal | 15000 | 11,1 | 166 750 | 96 | 164 | 125 | 492 | 157 | 2 430 858 | 1008 |
| Optimisé | 5000 | 29,5 | 146 500 | 96 | 48 | 125 | 144 | 142 | 2 567 560 | 1078 |
| Optimisé | 8000 | 20,3 | 161 600 | 96 | 68 | 120 | 204 | 165 | 2 614 653 | 1153 |
| Optimisé | 15000 | 10,9 | 162 800 | 97 | 97 | 115 | 291 | 156 | 2 644 640 | 1013 |
| Hyper-optimisé | 5000 | 36,6 | 182 350 | 97 | 22 | 139 | 66 | 188 | 3 061 377 | 1037 |
| Hyper-optimisé | 8000 | 22,4 | 178 350 | 98 | 11 | 136 | 33 | 191 | 3 078 151 | 1060 |
| Hyper-optimisé | 15000 | 12,3 | 183 500 | 98 | 47 | 137 | 141 | 188 | 3 085 768 | 976 |

La colonne **Farm récup.** compte les combats de récupération après un repli (**3 par défaite**), pas le farm volontaire de gardiens. Les pas totaux incluent tout : marche, combats, replis et farm.

## 5. TTK par palier — 8 000 pas/j

Un tiret dans une colonne TTK signifie qu’aucun combat n’a été gagné sur les simulations, pas une donnée manquante. Les win rates sont mesurés à l’arrivée au palier, pas après le farm.

#### Passif minimal (auto off)

| Palier | Niv. | ATQ | PV | VIT | Crit | Camp A/S/V | TTK facile | TTK moyen | TTK coriace | TTK élite | TTK gardien | Victoire gardien | PV perdus | Rations |
|---:|---:|---:|---:|---:|---:|---|---:|---:|---:|---:|---:|---:|---:|---:|
| 10 | 33 | 163 | 1032 | 1,47 | 34 | 0/0/0 | 2,1 | 2,4 | 2,5 | 4,4 | 14,6 | 0 % | 1032 | 1,00 |
| 20 | 50 | 234 | 1288 | 1,77 | 33 | 0/0/0 | 2,9 | 3,0 | 3,2 | 5,2 | 11,8 | 26 % | 1257 | 1,00 |
| 30 | 91 | 521 | 2282 | 2,17 | 66 | 0/0/0 | 9,8 | 9,9 | — | — | — | 0 % | — | 1,00 |

#### Passif optimisé (auto on)

| Palier | Niv. | ATQ | PV | VIT | Crit | Camp A/S/V | TTK facile | TTK moyen | TTK coriace | TTK élite | TTK gardien | Victoire gardien | PV perdus | Rations |
|---:|---:|---:|---:|---:|---:|---|---:|---:|---:|---:|---:|---:|---:|---:|
| 10 | 28 | 235 | 870 | 1,49 | 45 | 2/2/0 | 0,9 | 1,1 | 1,1 | 2,2 | 7,2 | 100 % | 464 | 0,56 |
| 20 | 44 | 491 | 1739 | 1,87 | 75 | 7/7/1 | 0,8 | 0,9 | 0,9 | 1,6 | 3,8 | 100 % | 323 | 0,00 |
| 30 | 59 | 878 | 2735 | 2,13 | 75 | 8/8/3 | 3,5 | 3,6 | 3,7 | 5,7 | 11,5 | 82 % | 2063 | 1,00 |
| 40 | 69 | 1166 | 4587 | 2,44 | 75 | 9/10/4 | 5,9 | 6,0 | 6,1 | 9,3 | 13,2 | 100 % | 1637 | 0,00 |
| 50 | 74 | 1395 | 5665 | 3,07 | 75 | 21/18/8 | 5,4 | 5,6 | 5,7 | 8,5 | 16,1 | 100 % | 3095 | 0,04 |
| 60 | 79 | 1449 | 6361 | 3,11 | 75 | 29/29/20 | 5,7 | 5,8 | 5,9 | 8,9 | 19,0 | 100 % | 2484 | 0,29 |
| 70 | 84 | 1655 | 6207 | 3,28 | 75 | 30/30/26 | 4,8 | 4,9 | 5,0 | 7,4 | 17,5 | 100 % | 2495 | 0,71 |
| 80 | 88 | 1498 | 7159 | 3,38 | 75 | 30/30/29 | 6,3 | 6,4 | 6,4 | 9,5 | 18,5 | 100 % | 4872 | 1,00 |
| 90 | 92 | 1754 | 11125 | 2,93 | 75 | 30/30/30 | 7,0 | 7,1 | 7,1 | 10,6 | 19,6 | 100 % | 3338 | 1,00 |
| 100 | 95 | 2890 | 11221 | 2,97 | 75 | 30/30/30 | 4,8 | 4,9 | 4,9 | 7,3 | 31,3 | 78 % | 6959 | 1,00 |

#### Normal

| Palier | Niv. | ATQ | PV | VIT | Crit | Camp A/S/V | TTK facile | TTK moyen | TTK coriace | TTK élite | TTK gardien | Victoire gardien | PV perdus | Rations |
|---:|---:|---:|---:|---:|---:|---|---:|---:|---:|---:|---:|---:|---:|---:|
| 10 | 28 | 174 | 972 | 1,50 | 51 | 2/3/0 | 1,8 | 2,0 | 2,2 | 3,9 | 10,9 | 100 % | 390 | 1,00 |
| 20 | 44 | 362 | 2465 | 2,25 | 75 | 5/5/1 | 1,1 | 1,2 | 1,2 | 2,1 | 4,8 | 100 % | 482 | 0,00 |
| 30 | 57 | 831 | 2944 | 2,62 | 75 | 12/10/3 | 3,6 | 3,8 | 3,9 | 5,9 | 16,0 | 6 % | 2932 | 1,00 |
| 40 | 67 | 875 | 5120 | 2,97 | 75 | 12/12/12 | 8,2 | 8,4 | 8,6 | 12,8 | 22,8 | 100 % | 2742 | 1,00 |
| 50 | 74 | 1123 | 5184 | 3,78 | 75 | 12/12/12 | 5,5 | 5,6 | 5,8 | 8,6 | 18,5 | 100 % | 2237 | 1,00 |
| 60 | 80 | 1365 | 5354 | 4,00 | 75 | 12/12/12 | 4,7 | 4,8 | 4,9 | 7,3 | 20,3 | 70 % | 4443 | 1,00 |
| 70 | 84 | 1719 | 5180 | 4,00 | 75 | 12/12/12 | 3,8 | 3,9 | 3,9 | 5,9 | 19,4 | 100 % | 3965 | 1,00 |
| 80 | 88 | 1552 | 5757 | 4,00 | 75 | 12/12/12 | 5,2 | 5,2 | 5,3 | 7,9 | 19,1 | 100 % | 2453 | 0,58 |
| 90 | 92 | 1968 | 8245 | 3,46 | 75 | 12/12/12 | 4,9 | 4,9 | 5,0 | 7,4 | 15,3 | 100 % | 3627 | 0,00 |
| 100 | 95 | 1906 | 8983 | 3,49 | 75 | 12/12/12 | 5,8 | 5,9 | 5,9 | 8,8 | 33,1 | 81 % | 4731 | 0,41 |

#### Optimisé

| Palier | Niv. | ATQ | PV | VIT | Crit | Camp A/S/V | TTK facile | TTK moyen | TTK coriace | TTK élite | TTK gardien | Victoire gardien | PV perdus | Rations |
|---:|---:|---:|---:|---:|---:|---|---:|---:|---:|---:|---:|---:|---:|---:|
| 10 | 26 | 166 | 1006 | 1,40 | 39 | 2/1/0 | 1,4 | 1,4 | 1,7 | 2,9 | 9,9 | 100 % | 566 | 0,98 |
| 20 | 44 | 488 | 1791 | 2,17 | 71 | 5/4/1 | 0,4 | 0,4 | 0,4 | 0,8 | 1,5 | 100 % | 182 | 0,00 |
| 30 | 60 | 621 | 2888 | 2,98 | 75 | 3/1/6 | 3,0 | 3,2 | 3,3 | 4,3 | 9,2 | 36 % | 2815 | 1,00 |
| 40 | 68 | 661 | 4494 | 3,45 | 75 | 21/20/17 | 4,4 | 4,5 | 4,6 | 6,7 | 11,8 | 100 % | 2789 | 1,00 |
| 50 | 74 | 1369 | 4534 | 3,90 | 75 | 25/25/22 | 2,5 | 2,6 | 2,7 | 4,1 | 9,0 | 100 % | 1434 | 0,88 |
| 60 | 79 | 1448 | 4764 | 4,00 | 75 | 25/25/25 | 2,2 | 2,2 | 2,3 | 3,5 | 8,1 | 100 % | 2012 | 0,45 |
| 70 | 84 | 1670 | 6504 | 4,00 | 75 | 25/25/25 | 2,3 | 2,4 | 2,4 | 3,5 | 8,3 | 100 % | 2549 | 0,76 |
| 80 | 88 | 1511 | 6409 | 4,00 | 75 | 25/25/25 | 3,1 | 3,2 | 3,2 | 4,8 | 8,9 | 100 % | 2418 | 0,98 |
| 90 | 92 | 1530 | 7087 | 4,00 | 75 | 25/25/25 | 3,5 | 3,5 | 3,6 | 5,3 | 9,4 | 100 % | 2130 | 1,00 |
| 100 | 95 | 1725 | 8298 | 3,88 | 75 | 25/25/25 | 3,7 | 3,7 | 3,7 | 5,6 | 21,7 | 96 % | 5268 | 1,00 |

#### Hyper-optimisé

| Palier | Niv. | ATQ | PV | VIT | Crit | Camp A/S/V | TTK facile | TTK moyen | TTK coriace | TTK élite | TTK gardien | Victoire gardien | PV perdus | Rations |
|---:|---:|---:|---:|---:|---:|---|---:|---:|---:|---:|---:|---:|---:|---:|
| 10 | 28 | 209 | 981 | 1,39 | 54 | 4/4/0 | 0,9 | 0,9 | 1,2 | 2,0 | 8,8 | 100 % | 644 | 0,98 |
| 20 | 45 | 472 | 1806 | 2,22 | 75 | 6/7/2 | 0,6 | 0,6 | 0,6 | 1,0 | 2,5 | 100 % | 270 | 0,00 |
| 30 | 58 | 767 | 2310 | 2,56 | 75 | 3/1/5 | 2,7 | 2,8 | 2,9 | 4,3 | — | 0 % | — | 1,00 |
| 40 | 68 | 1244 | 4396 | 2,83 | 75 | 6/6/5 | 2,5 | 2,6 | 2,7 | 4,1 | 6,4 | 100 % | 1566 | 0,41 |
| 50 | 74 | 1464 | 5833 | 4,00 | 75 | 20/18/19 | 2,4 | 2,4 | 2,4 | 3,7 | 6,9 | 100 % | 2246 | 0,15 |
| 60 | 80 | 1361 | 6954 | 4,00 | 75 | 28/29/22 | 2,4 | 2,4 | 2,5 | 3,7 | 7,0 | 100 % | 2642 | 0,00 |
| 70 | 85 | 1561 | 6770 | 4,00 | 75 | 30/30/27 | 2,1 | 2,2 | 2,2 | 3,3 | 7,7 | 100 % | 3279 | 0,30 |
| 80 | 89 | 1414 | 6669 | 4,00 | 75 | 30/30/30 | 2,9 | 2,9 | 2,9 | 4,5 | 8,2 | 100 % | 2865 | 0,65 |
| 90 | 93 | 2600 | 9007 | 4,00 | 75 | 30/30/30 | 1,7 | 1,7 | 1,7 | 2,6 | 5,6 | 100 % | 1903 | 0,00 |
| 100 | 96 | 2952 | 8642 | 4,00 | 75 | 30/30/30 | 1,6 | 1,7 | 1,7 | 2,5 | 19,3 | 100 % | 3038 | 0,82 |

## 6. Gardien final — 20–30 s ?

| Profil | 5 000 pas/j | 8 000 pas/j | 15 000 pas/j |
|---|---:|---:|---:|
| Passif minimal (auto off) | non atteint | non atteint | non atteint |
| Passif optimisé (auto on) | 27,3 s · 60 % | 31,3 s · 78 % | 27,1 s · 66 % |
| Normal | 38,1 s · 98 % | 33,1 s · 81 % | 31,3 s · 78 % |
| Optimisé | 20,0 s · 100 % | 21,7 s · 96 % | 20,2 s · 100 % |
| Hyper-optimisé | 19,3 s · 100 % | 19,3 s · 100 % | 19,4 s · 100 % |

Le gardien final est dans la cible basse pour l’optimisé et l’hyper (**19,3–21,7 s**) ; le normal est au-dessus de la cible haute (**31,3–38,1 s**), mais avec une forte variance : sur le build médian **à l’arrivée** au palier, le normal gagne **78–98 %** et l’optimisé **96–100 %**. Ces taux sont mesurés avant le farm et la ténacité, pas sur l’état exact du combat. Le **passif optimisé** est dans la cible mais déborde (**27,1–31,3 s**, 60–78 %) : son DPS plus faible déclenche le plancher de PV et allonge le combat.

Un tiret signifie qu’aucune des 200 simulations n’a gagné avec le build médian à l’arrivée, pas que le profil ne finit pas le jeu.

## 7. Analyse par profil

### Passif minimal — le vrai « ne rien faire »

- **0/5** à tous les rythmes, mur au palier **30**.
- **3846–5221 replis**, **11538–15663 combats de farm de récupération**, niveau 100–105.
- Il progresse plus loin qu’en 0.23 (mur 21), grâce à la ténacité, au butin adapté et aux élites adoucies, mais il finit par bloquer.
- Ce mur coïncide avec des paliers où le profil ne gagne plus le combat coriace de 80 m (TTK coriace « — ») : il enchaîne les replis et n’atteint presque plus le gardien.
- C’est le profil par défaut depuis que l’auto-optimisation est désactivée. Il faut donc un **signal clair** pour l’activer, sinon le joueur passif abandonne.

### Passif optimisé — la version idle jouable

- **5/5** à 5 000, 8 000 et 15 000 pas/j.
- **30,5 / 21,0 / 12,4 jours**, **123 / 148 / 222 replis**.
- Les replis restent autour de **1,2–2,2 par palier** : c’est mieux que 0.23 (4 177), mais encore loin de « quelques replis ».
- Le stuff suit mieux le rythme : à 15 000 pas/j, il termine sans mur.
- Le gardien final est son point faible : **27,1–31,3 s**, 60–78 % de victoire, donc long et peu tendu.

### Normal — finissable, encore irrégulier

- **31,2 / 19,7 / 11,1 jours**, **78 / 106 / 164 replis**.
- Le rythme rapide reste le plus irrégulier : **164 replis** à 15 000, contre 97 pour l’optimisé. La relance et la pitié limitent la casse.
- Le gardien final est **31,3–38,1 s** avec **78–98 %** de victoire à l’arrivée : le build médian ne gagne pas toujours, mais les runs finissent via le farm et la ténacité. C’est le final le plus tendu des profils finisseurs.
- Les pics de gardiens restent 12, 20–21, 26, 30 et 50–70 ; la ténacité/pitié les rendent finissables.

### Optimisé — le profil récompensé

- **29,5 / 20,3 / 10,9 jours**, **48 / 68 / 97 replis**.
- Le gardien final est à **20,0–21,7 s**, **96–100 %** à l’arrivée : rapide mais lisible, avec les phases.
- La relance et le respec au palier 30 sont utilisés, mais restent marginaux dans l’économie actuelle.
- Les décisions de stuff, sets et forge paient. Le milieu de partie reste le plus intéressant.

### Hyper-optimisé — facile, avec un vrai final

- **36,6 / 22,4 / 12,3 jours**, **22 / 11 / 47 replis**.
- Le farm de gardiens explique le **36,6 jours** à 5 000 pas/j : il prend du temps pour sécuriser le stuff.
- Le gardien final est à **19,3–19,4 s**, 100 %, avec un minimum de tension grâce aux phases.
- C’est le profil le plus confortable ; le jeu reste relativement facile comme demandé.

## 8. Économie — relance, marchand, respec

Les trois sinks sont maintenant simulés avec des politiques par profil :

| Profil | Relances 5k / 8k / 15k | Potions achetées | Respecs | Or remboursé (respec) |
|---|---:|---:|---:|---:|
| Passif minimal (auto off) | 0 / 0 / 0 | 0 | 0 | 0 |
| Passif optimisé (auto on) | 0 / 0 / 0 | 0 | 0 | 0 |
| Normal | 2 / 2 / 1 | 0 | 0 | 0 |
| Optimisé | 1 / 0 / 0 | 0 | 1 | 1 564 / 1 666 / 1 474 |
| Hyper-optimisé | 0 / 0 / 0 | 0 | 1 | 1 708 / 1 848 / 1 960 |

- **Relance** : utilisée seulement si l’estimation de victoire est < 85 %, avec 25/75/100 % de chances. Les profils forts (hyper) ne relancent presque jamais, ce qui est rationnel : ils n’en ont pas besoin. Coût 200 + 30 × palier, négligeable face aux millions d’or gagnés.
- **Marchand** : aucune potion achetée. L’inventaire moyen avant un gardien est très supérieur à la consommation : les coffres et les gardiens en donnent bien plus que nécessaire. Le marchand est donc un sink sans rareté.
- **Respec** : utilisé une fois au palier 30 par l’optimisé et l’hyper ; le remboursement de 70 % ne représente que quelques milliers d’or, et le camp est reconstruit aussitôt. Effet combat nul ou dans le bruit des graines.

**Conclusion** : les trois sinks sont **modélisés**, mais restent **marginaux** dans l’économie actuelle. Pour qu’ils pèsent, il faut soit réduire l’or gagné, soit augmenter les coûts, soit rendre les potions plus rares/plus utiles (ou proposer des offres de marchand plus fortes). C’est le prochain chantier économique.

## 9. Points à corriger

1. **Passif minimal non finissable** : l’auto-optimisation est off par défaut et le profil bloque au palier 30. Ajouter une **suggestion au premier lancement** ou un rappel quand le joueur atteint un mur, sans réactiver le mode automatiquement.
2. **Gardien final des builds faibles** : passif optimisé à 27,1–31,3 s (60–78 %), normal à 31,3–38,1 s (78–98 % à l’arrivée) — au-dessus de la cible. L’optimisé est à 20,0–21,7 s (96–100 %), dans la cible. Baisser le plancher de PV final de **0,75 à 0,55** pour les builds à faible DPS, ou cibler 24 s.
3. **Rythme rapide du normal** : encore **164 replis** à 15 000, contre 97 pour l’optimisé. Le butin adapté a réduit le problème (1 234 en 0.23), mais un catch-up de stuff ou un adoucissement des élites 40–70 reste utile.
4. **Économie marginale** : relances 0–2 par run, **0 potion achetée**, respec une fois pour quelques milliers d’or remboursés. Les sinks sont modélisés mais ne pèsent pas ; calibrer l’or, les coûts ou la rareté des potions.
5. **Pics 40–70** : encore irréguliers pour le normal et le passif optimisé ; la ténacité/pitié évitent le mur, mais le ressenti reste en dents de scie.

## 10. Conclusion — ressenti attendu

- **Passif minimal** : frustration au palier 30, après beaucoup de temps. Priorité : lui proposer l’auto-optimisation.
- **Passif optimisé** : expérience idle crédible, 12,4–30,5 jours, mais encore trop de replis et un final trop long à haut rythme.
- **Normal** : bon challenge, final tendu et variable (78–98 % à l’arrivée), rythme rapide encore irrégulier.
- **Optimisé** : le meilleur équilibre ; le final est court mais les phases et la pitié gardent un intérêt.
- **Hyper** : relativement facile, final réussi, farm de gardiens assumé ; le minimum de challenge est là.

## 11. Limites

- 5 graines, combats de monstres analytiques, phases du gardien final approximées.
- L’auto-optimisation simulée est une politique modèle (gloutonne, non-set) ; le jeu réel peut différer.
- Les politiques d’économie sont simplifiées : relance si l’estimation < 85 %, marchand si l’inventaire est bas, respec au palier 30. Le marchand n’est pas utilisé car les potions sont abondantes.
- Les taux du gardien final sont mesurés sur le build médian à l’arrivée au palier, avant le farm et la ténacité ; le combat réel peut différer.
- Le test de partie fraîche reste la référence pour le ressenti.

## 12. Reproductibilité

```bash
python tools/equilibrage/progression_sim.py --seeds 5 \
  --profiles passif,passif_auto_game,normal,optimise,hyper \
  --steps 5000,8000,15000 \
  --out progression_025_econ_full.json

python tools/equilibrage/report_progression_025.py \
  --data progression_025_econ_full.json \
  --out docs/analyse-progression-025.md
```
