# Règles de La Marche des Âmes

> Version de référence : **0.35.0**. Ce document décrit le comportement réel du moteur : formules, seuils, probabilités et règles de progression.
> Les valeurs sont arrondies comme dans le jeu ; `round` désigne l'arrondi au plus proche, `floor` l'arrondi vers le bas.

## 1. Unités et boucle de jeu

| Élément | Valeur |
|---|---:|
| Pas → distance | **10 pas = 1 mètre** |
| Palier | **100 mètres = 1 000 pas** |
| Portail du gardien | **100 mètres** |
| Dernier palier | **500** |
| Pas par seconde en marche | 60 si la réserve > 600, sinon 30 |
| Pas par seconde pendant un coffre | 55 |
| Combat normal | tous les 10 m |
| Rencontre spéciale | 8 % à chaque point de combat, hors portail |

La boucle : les pas synchronisés alimentent la réserve, la réserve fait avancer Kaelen, la distance déclenche les combats, les paliers et le portail. Après le palier 500, le jeu continue en mode sans fin.

### Modes

| Mode | Comportement |
|---|---|
| `walk` | marche, consommation de la réserve, combats toutes les 10 m |
| `fight` | combat normal ou farm |
| `boss` | combat de gardien |
| `gate` | portail à 100 m, aucun pas consommé, régénération bloquée |
| `chest` | progression du coffre forcé |
| `camp` | écran de camp, simulation en pause |
| `special` | rencontre spéciale en attente |
| `hunt` | Chasse |
| `farmWait` | attente de 0,8 à 0,9 s entre deux combats de farm |

## 2. Pas, journée et ferveur

### 2.1 Synchronisation des pas

- Une journée est plafonnée à **60 000 pas**.
- Une synchronisation n'accepte que **250 pas par minute** écoulée depuis la dernière synchronisation, avec un minimum de **5 000 pas** autorisés par synchronisation.
- La première synchronisation d'une source ne récupère que **le jour en cours** ; les jours antérieurs ne sont pas réimportés.
- Le registre `stepLedger` rend les imports idempotents : un même jour ne peut pas être compté deux fois.
- Le solde de pas (`stepBank`) n'est jamais perdu : il est consommé par la marche, les coffres et les sorts.

### 2.2 Générosité quotidienne

Pour les pas acceptés dans la journée :

- **Rations générées** : `min(30, pas du jour / 200)`, versées par différence avec les rations déjà générées.
- **Éclats générés** : `min(12, pas du jour / 500)`, versés par différence.
- Plafonds : **30 rations**, **24 éclats**.
- Chaque pas accepté donne de la ferveur : `+ceil(pas / 50)`, plafonnée à **100**.

### 2.3 Ferveur

| Effet | Formule |
|---|---|
| Gain | `ceil(pas acceptés / 50)` |
| Plafond | 100 |
| Dégradation | 1 point toutes les **3 minutes**, après **2 heures** sans nouveau pas |
| Critique | `+0,02 %` de chance de critique par point |
| Vitesse d'attaque | `+0,4 %` par point dans l'intervalle d'attaque |
| Régénération | `+0,8 %` par point dans la formule de régénération |
| Repos au feu | `+0,2 %` de soin par point |

La ferveur décroît en **temps réel** (y compris pendant la pause, les overlays, l'arrière-plan et l'absence), avec rattrapage au premier tick suivant la reprise. Elle est remise à **0** au changement de jour.

### 2.4 Jour, série et semaine

- Le premier jour d'une sauvegarde soigne le héros à ses PV maximum et initialise la série à 1.
- À chaque nouveau jour : remise à zéro des compteurs journaliers, ferveur à 0, rencontres et serments renouvelés.
- La série augmente si le dernier jour actif est la veille ; sinon elle repart à 1.
- Les pas de la semaine sont remis à zéro au changement de semaine ISO ; le record hebdomadaire est conservé.

### 2.5 Or

- Or de monstre : `(6 + 3 × niveau) × (1,6 si élite) × min(6, √profondeur)`.
- Gain final : `or × (1 + 0,05 × floor(palier / 10))`.
- Les récompenses plates (coffres, serments, événements, hors pari du coffre scellé indexé sur l'or d'un monstre normal) utilisent :

`rewardScale(palier) = min(12, max(1 + 0,05 × floor(palier/10), 1 + 0,03 × max(0, palier − 50)))`

`flatReward(base, palier) = max(1, round(base × rewardScale))`.

## 3. Personnage et statistiques

### 3.1 Statistiques de base

Pour un niveau `N` et un palier `P` :

- `milestone = floor(P / 10)`
- ATQ de base = `18 + 3 × (N − 1) + 2 × milestone`
- PV de base = `150 + 18 × (N − 1) + 12 × milestone`
- VIT de base = `1,0 + 0,01 × (N − 1)`
- Critique de base = **10 %**

Les améliorations de camp sont appliquées **avant** l'équipement :

- ATQ = `base × (1 + 0,015 × niveau Lame)`
- PV = `base × (1 + 0,015 × niveau Souffle)`
- VIT = `base × (1 + 0,01 × niveau Pas vifs)`

### 3.2 Équipement

Chaque pièce ajoute :

- ATQ et PV plats ;
- VIT en pourcentage ;
- critique en pourcentage ;
- régénération ;
- un effet éventuel.

Effets d'objet :

| Effet | Bonus |
|---|---|
| Vampirisme | +8 % de vol de vie |
| Rempart | +10 % de réduction des dégâts |
| Frénésie | +40 % de dégâts critiques |
| Chasse | +25 % de dégâts contre les gardiens |
| Vitalité | +1,2 PV/s de régénération |
| Précision | +5 % de critique |

### 3.3 Ensembles

Un ensemble s'active dès **2 pièces** équipées. Le rang dépend du nombre de pièces :

| Pièces | Rang | Multiplicateur |
|---:|---:|---:|
| 2–3 | 1 | ×1 |
| 4–5 | 2 | ×2 |
| 6 | 3 | ×3 |

Les 26 ensembles et leurs bonus par rang :

| Ensemble | Bonus au rang 1 |
|---|---|
| veilleur | +4 % ATQ, +4 % PV |
| braise | +3 % critique, +5 % vol de vie |
| givre | +5 % VIT, +0,3 PV/s |
| os | +4 % ATQ, +4 % PV |
| toile | +3 % VIT, +2 % critique |
| cendre | +4 % ATQ, +2 % critique |
| forge | +4 % PV, +3 % réduction |
| serment | +4 % ATQ, +8 % dégâts gardiens |
| bois | +4 % VIT, +0,35 PV/s |
| abysse | +4 % PV, +4 % vol de vie |
| trone | +4 % ATQ, +15 % dégâts critiques |
| marais | +4 % ATQ, +4 % PV |
| profondeurs | +4 % ATQ, +4 % PV |
| ruche | +3 % VIT, +2 % critique |
| jungle | +4 % VIT, +0,35 PV/s |
| glace | +5 % VIT, +2 % réduction |
| cristal | +3 % critique, +10 % dégâts critiques |
| machine | +4 % PV, +3 % réduction |
| enfer | +5 % ATQ, +6 % dégâts gardiens |
| vide | +2 % critique, +4 % vol de vie |
| aube | +4 % PV, +0,3 PV/s |
| mangrove | +4 % VIT |
| maree | +4 % PV |
| prisme | +2 % critique |
| zenith | +4 % ATQ |
| eternite | +4 % ATQ, +4 % PV |

Chaque bonus est multiplié par le rang (1, 2 ou 3).

### 3.4 Buffs et malus

| Type | Effet |
|---|---|
| `atk` | ATQ × (1 + magnitude) |
| `vit` | VIT × (1 + magnitude) |
| `crit` | critique + magnitude × 100 |
| `def` | réduction des dégâts + magnitude |
| `lifesteal` | vol de vie + magnitude |
| `regen` | régénération + magnitude |
| `vulnerable` | dégâts subis × (1 + magnitude) |
| Racines | VIT × 0,75 pendant 5 s |
| Givre | gardien gelé 4 s |
| Brasier | dégâts directs de 20 % des PV max du gardien |

### 3.5 Biome, ténacité, arcs et plafonds

- Le biome applique ses modificateurs au héros et aux ennemis (voir section 5.3).
- Ténacité : `+5 % ATQ et PV par stack`, maximum **5 stacks** (+25 %). Les stacks se gagnent à chaque défaite au même palier et se perdent à la victoire contre le gardien.
- Arc : à partir du palier 101, chaque tranche de 100 paliers donne **+35 % ATQ**, **+35 % PV** et **+5 % VIT** au héros.
- Plafonds : VIT **4,0**, critique **75 %**, vol de vie **25 %**, dégâts critiques **+100 %**, dégâts gardiens **+50 %**, réduction des dégâts **40 %**.

### 3.6 Puissance affichée

`Puissance = round(ATQ × 2 + PV / 4 + VIT × 20 + critique + régénération × 10)`.

### 3.7 Améliorations du camp

| Amélioration | Effet par niveau | Plafond paliers 1–100 | Plafond paliers 101+ | Coût de base | Multiplicateur |
|---|---:|---:|---:|---:|---:|
| Lame affûtée | +1,5 % ATQ de base | 30 | 60 | 45 | ×1,20 |
| Souffle ancien | +1,5 % PV de base | 30 | 60 | 40 | ×1,18 |
| Pas vifs | +1 % VIT de base | 30 | 60 | 70 | ×1,24 |

Coût d'un niveau :

`ceil(base × multiplicateur^niveau × (1 + 0,04 × max(0, palier − 1)) / 5) × 5`

Le respec rembourse **70 %** de l'or investi et remet les trois améliorations à zéro.

## 4. Combat

### 4.1 Attaques du héros

- Intervalle : `max(180 ms, 1000 / (VIT × (1 + 0,004 × ferveur)))`.
- Dégâts : `ATQ × U(0,9 ; 1,1)`.
- Contre un gardien : dégâts × `(1 + dégâts gardiens)`.
- Critique : chance `min(75 %, (critique + 0,02 × ferveur) / 100)`.
- Dégâts critiques : `× (1,6 + dégâts critiques)`.
- Bouclier du gardien : dégâts × `(1 − 0,35)` pendant 3 s.
- Vol de vie : soin = `min(dégâts × vol de vie, budget)` ; le budget se recharge à **3 % des PV max par seconde**.
- Pression du gardien (sous **2/3 PV**) : les soins de vol de vie et de régénération sont **réduits de 50 %** (puis **75 %** à 50 % PV) ; l'auto-ration est **réduite d'un quart** (33,75 % PV) et son seuil passe de **40 % à 30 %** à partir du palier 81, et les soins passifs sont **verrouillés 3 s** après chaque capacité. Une onde de choc de **13 %** (puis **18 %**) des PV max frappe après **1,2 s**, avec la réduction de dégâts appliquée à moitié. Les potions manuelles restent utilisables : leur heal cut est **plafonné à 40 %** (18 % PV au palier 2, 60 % pour l'élixir). Ces valeurs sont **pleines à partir du palier 81** : pression et caps de puissance montent progressivement depuis le palier 1 (environ 30 % au palier 25). Le boss final 500 reçoit la pression pleine : palier 2 avec heal cut, auto-ration et onde de 18 % des PV max, mais sans le bonus d'ATQ +18 %.

### 4.2 Attaques ennemies

`dégâts = ATQ ennemie × enrage × U(0,9 ; 1,0) × (1 − réduction) × (1 + vulnérabilité)`

Le modificateur VOLEUR retire en plus 50 % des dégâts en or.

### 4.3 Régénération

Hors combat :

`PV/s = 0,006 × PV max × (1 + 0,008 × ferveur) + max(0, régénération − 0,6)`

En combat, ce montant est divisé par **3**. Sur le portail, la régénération est **nulle**. Elle est aussi nulle dans les modes où le moteur est en pause (camp, menus). Sous **pression**, la régénération de combat est réduite de **50 %** (puis **75 %** à 50 % PV) et **verrouillée 3 s** après chaque capacité.

### 4.4 Rations automatiques

- Déclenchement si PV < **40 %** des PV max, ou < **30 %** à partir du palier 81 (pression pleine), une fois par combat.
- Soin : **45 %** des PV max, **33,75 %** à pleine pression (facteur 0,75 interpolé par la rampe 1 → 81).
- Impossible pendant un combat de farm.
- Toute utilisation remet `floorsNoRation` à zéro.

### 4.4 bis Horloge de jeu et pause

- Les **buffs de consommables** et les **cooldowns de soin** (soin et élixir) utilisent une **horloge de jeu** logique (`gameClockMs`).
- La **pause**, le **camp**, les **réglages**, les **overlays bloquants** (dont l'écran **INVENTAIRE**) et l'**arrière-plan** gèlent cette horloge : ces timers ne s'écoulent plus. L'onglet **Inventaire** du dashboard ne stoppe pas la simulation.
- La **simulation d'absence** fait avancer l'horloge du **temps simulé**, pas du temps réel.
- La **ferveur**, les **coffres** et le **reset quotidien** restent en **temps réel** : la ferveur décroît même en pause ou application fermée, avec rattrapage au premier tick après reprise.
- Le **camp est interdit pendant un combat de gardien**.
- Les **potions** restent utilisables pendant la pause : leurs effets et recharges démarrent sur l'horloge figée.

### 4.5 Défaite, ténacité et farm

- Recul de **20 m**, arrondi au multiple de 10 inférieur.
- XP de consolation : **25 %** de l'XP du combat.
- PV restaurés à **60 %** des PV max.
- +1 ténacité (maximum 5).
- Pitié : **7 % par défaite** contre un gardien, cumulable jusqu'à **-25 %** de PV/ATQ ; remise à zéro à la victoire.
- Passage en `farmWait`, puis **3 combats de farm** avant de reprendre la marche.
- Farm : niveau `max(1, palier − 2)`, PV × **0,65**, ATQ × **0,60**, XP × **0,50** ; chaque victoire soigne **10 %** des PV max.
- En farm, une défaite ne fait pas reculer : les PV sont ramenés à 1.

### 4.6 Élites

- Chance : **6 %** par combat normal.
- PV × **1,45**, ATQ × **1,05**, niveau +1, intervalle **1,1 s**.
- Récompense : 1 ration garantie, 20 % de chance d'un éclat, or ×1,6.

### 4.7 Victoire

- Monstre normal : or, XP, butin éventuel, 18 % de chance de coffre, 25 % de chance de ration, pity rare après 5 victoires.
- Gardien : 3 éclats, 2 rations, butin, plafond de PV à **65 %** après le combat.
- Jalon tous les 10 paliers : **8 éclats** + or plat.
- Farm de gardien : 1 éclat et 1 ration, dans la limite de **5 gardiens récompensés par jour**.
- Châtiment : progression conservée, mais aucun butin, éclat ou ration de gardien.

### 4.8 XP et niveaux

- XP pour atteindre le niveau suivant :
  `round(120 × 1,09^(min(niveau, 100) − 1) × 1,045^max(0, niveau − 100))`.
- XP d'un monstre : `(12 + 5 × niveau ennemi) × (1,8 si élite) × (1 + 0,12 × (palier − 1)) × (1,25 si niveau héros < palier − 4)`.
- XP d'un gardien : **×10** par rapport à un monstre de même niveau.
- XP de farm : **×0,5**.
- XP de défaite : **25 %** de l'XP du combat perdu.
- Chaque niveau atteint soigne de **25 %** des PV max ; la boucle peut monter plusieurs niveaux, dans la limite de 8 par gain d'XP.

## 5. Ennemis et gardiens

### 5.1 Génération d'un monstre

- Palier de position : `easy` sous 50 m, `mid` de 50 à 79 m, `hard` à partir de 80 m.
- Niveau : `palier − 1` sous 30 m, `palier` de 30 à 69 m, `palier + 1` à partir de 70 m ; +1 si élite ; minimum 1.
- PV de base : `55 + 34 × (niveau − 1)`.
- ATQ de base : `6 + 2,2 × (niveau − 1)`.
- Intervalle : **1,25 s** (1,1 s pour une élite), modulé par le biome.
- PV et ATQ sont ensuite multipliés par l'échelle de profondeur, le modificateur de biome, l'écart de niveau et la courbe early game.

### 5.2 Échelles de difficulté

- Profondeur : à partir du palier 10, `1,12^(palier−10)` pour les monstres et `1,08^(palier−10)` pour les gardiens, plafonnée à **40**.
- Cible de PV monstre : `max(1, 26 − 0,08 × (palier−10))`.
- Cible d'ATQ monstre : `max(1, 9 − 0,028 × (palier−10))`.
- Cible de PV gardien : `max(1, 72 − 0,20 × (palier−10))`.
- Cible d'ATQ gardien : `max(1, 3,6 − 0,012 × (palier−10))`.
- Le poids de la cible monte linéairement de **0 au palier 20** à **1 au palier 35** ; l'échelle réelle est une interpolation entre la profondeur et la cible.
- Early game : multiplicateur de PV jusqu'à **×3** et d'ATQ jusqu'à **×2,5**, avec un pic entre les paliers 6 et 8, retour à ×1 au palier 20.
- Écart de niveau : si `niveau héros > palier + 4`, PV et ATQ ennemis à `(1 + 0,02 × écart)`, plafond **1,15 au palier 20**, montée linéaire jusqu'à **1,25 au palier 100**.
- Soulagement d'attrition : du palier 25 au 50, PV ×0,60 et ATQ ×0,55 ; montée douce depuis le palier 20, fondu jusqu'au palier 70.
- Fin de jeu : de 1,15 au palier 81 à 1,35 au palier 500 pour les PV et l'ATQ ennemis ; gardiens ×1,10 PV et ×1,05 ATQ ; boss final ×1,35 PV et ×0,70 ATQ, avec adaptation aux PV du héros.

### 5.3 Modificateurs de biome

| Biome | Effet héros | Effet ennemis |
|---|---|---|
| Cryptes | +3 % critique | PV ×0,95 |
| Catacombes | +6 % VIT | intervalle ×1,05 |
| Cendres | +10 % ATQ, régénération −0,15 | ATQ ×1,10, PV ×0,95 |
| Forge | −6 % dégâts subis | PV ×1,10, ATQ ×0,95 |
| Cimes | +8 % VIT, −5 % PV max | intervalle ×0,90 |
| Bois | +0,5 PV/s | PV ×0,95, ATQ ×1,05 |
| Abîme | +12 % ATQ, −5 % PV max | PV ×0,90, ATQ ×1,10 |
| Trône (71–80) | +12 % dégâts gardiens, −8 % PV max | PV ×1,10, ATQ ×1,10 |
| Trône — Échos (81–90) | +6 % ATQ | PV et ATQ de fin de jeu, PV ennemis +6 % |
| Trône — Le Seuil (91–100) | +6 % PV max | PV et ATQ de fin de jeu, ATQ ennemis +6 % |

À partir du palier 101, le biome étendu applique le multiplicateur de fin de jeu (+15 % à +35 % PV/ATQ) et les gardiens ×1,10 PV / ×1,05 ATQ.

#### Le Trône des Âmes (71–100)

- **30 paliers**, découpés en trois actes : **71–80 Les Marches**, **81–90 Le Trône brisé — Échos**, **91–100 Le Seuil**.
- **20 monstres** : 6 faciles, 7 moyens, 7 difficiles. Huit sont des **échos** de biomes précédents (Goule du Trône, Araignée de braise, Golem de scories, Tréant noirci, Horreur du Trône, Éfrit du Trône, Ogre du Trône, Griffon des cimes). Leurs multiplicateurs de PV/ATQ/intervalle sont des échanges légers, à moyenne quasi neutre par strate.
- **Boss** : Mère des Abysses au 75, Héraut du Trône au 80, pool du Trône au 85 et 95, Vice-roi déchu au 90, Asmodée au 100.
- **Capacités** : Héraut = Blindage + Pression réduits ; Vice-roi = Drain + Rupture réduits ; Asmodée = Frappe → Pression → Rupture selon les phases (sans bonus de puissance au 100).
- **Cap du 100** : récompense de jalon habituelle, légende et transition cosmétique vers le Chapitre II. Aucun bonus de puissance supplémentaire.
- **Présentation** : cartes narratives d'acte et de première rencontre (une seule fois par sauvegarde), palettes, particules et musiques par acte. Les cartes n'ont aucun effet mécanique et suspendent la marche et le combat pendant leur lecture.

### 5.4 Génération d'un gardien

- Niveau : `palier + 1`.
- PV et ATQ de base : mêmes formules que les monstres.
- PV cible : `DPS de référence × 19,5 s × facteur bouclier / multiplicateur PV`.
- ATQ cible : `EHP de référence / diviseur de capacité / multiplicateur ATQ`.
- Interpolation entre la courbe de profondeur et la cible avec le poids de palier.
- DPS de référence : `ATQ réf × (1 + critique réf / 100 × 0,6) / intervalle réf`.
- EHP de référence : `PV réf × 1,35 / (1 − réduction)`.
- ATQ réf : `650 + 20 × palier` ; PV réf : `1800 + 55 × palier`.
- Intervalle réf : `max(0,18 ; 1 / (VIT réf × 1,4))` avec `VIT réf = (1,8 + 0,02 × palier)`.
- Diviseurs d'ATQ : bouclier 14,5 ; souffle 19 ; pression 16 ; rupture 20,5 ; frappe 17,5 ; drain 18 ; racines 18 ; acide 17,5 ; régénération 17 ; défaut 18.
- Le boss final adapte ses PV au DPS réel du héros : ratio ×0,90 borné entre **0,40 et 9,00**.

### 5.5 Capacités des gardiens

| Capacité | Effet |
|---|---|
| Frappe lourde | dégâts ×2,4 |
| Drain d'âme | dégâts ×1,5 et soin ennemi de 80 % des dégâts |
| Régénération | +7 % PV max |
| Blindage | −35 % dégâts subis pendant 3 s, toutes les 8 s |
| Souffle | dégâts ×2,0 et vulnérabilité +15 % pendant 6 s |
| Racines | dégâts ×1,2 et VIT −25 % pendant 5 s |
| Acide | dégâts ×1,4 et vulnérabilité +15 % pendant 6 s |
| Pression | dégâts ×1,65 et ferveur −10 |
| Rupture du Trône | dégâts ×2,3, ferveur −20 et soin ennemi de 3 % |
| Édit du Trône | bouclier 2,5 s, dégâts ×0,9 et ferveur −6 |
| Serment brisé | dégâts ×1,5, soin de 50 % des dégâts +1 % PV max, ferveur −8 |
| Jugement du Seuil | phase 1 : Frappe ×2,0 ; phase 2 : Pression ×1,5 et ferveur −8 ; phase 3 : Rupture ×1,8, ferveur −12 et soin 1,5 % |
| Verdict du Trône | même séquence que le Jugement du Seuil ; boss du palier 100, sans bonus de puissance |

Première capacité à **6,5 s**, puis toutes les **7 s** ; le blindage revient toutes les 8 s. Le boss de chapitre (100) change de phase sans gagner d’ATQ ; le boss final (500) accélère à 6,5 s puis 5,8 s selon sa phase.

### 5.6 Modificateurs de gardien

| Modificateur | Effet |
|---|---|
| Blindé | PV ×1,25 |
| Berserk | ATQ ×1,30 |
| Régénérant | PV ×1,12 et régénération de 0,5 % PV max/s |
| Voleur | ATQ ×1,10 et vol de 50 % des dégâts en or |
| Rapide | intervalle 900 ms |

Le tirage contient deux entrées vides et les cinq modificateurs. Rapide et Berserk sont exclus pour les capacités lourdes (frappe, souffle, drain, pression, rupture).

### 5.7 Phases, enrage, pitié et relance

- Enrage après **25 s** : +15 % ATQ toutes les 5 s, plafond **+60 %**.
- Pression (gardiens **y compris le 100 et le boss final 500**) : palier 1 à **2/3 PV** (+40 % ATQ, soins -50 %, auto-ration 33,75 % PV, onde 13 %, soins passifs verrouillés 3 s) ; palier 2 à **50 % PV** (soins -75 %, auto-ration 33,75 % PV, onde 18 %). L'ATQ +18 % du palier 2 s'applique aux gardiens sauf au boss final 500, qui reçoit le heal cut et l'onde de 18 % mais pas ce bonus d'ATQ. Tags `PRESSION` / `ONDE DE CHOC`. Les potions manuelles sont plafonnées à -40 % de heal cut. Pression et caps de puissance montent de 0 à 100 % entre le palier 1 et le **81** ; ils sont pleins ensuite. L'auto-ration attend **30 %** de PV à partir du palier 81 (40 % avant).
- Puissance : les PV et l'ATQ du gardien sont multipliés par la puissance effective du héros par rapport au build de référence. PV : jusqu'à un ratio de **2,0**, `ratio^0,90` ; au-delà, `2,0^0,90 × (ratio / 2,0)^0,60` ; plafonné à **×10** et plancher de TTK **12 s** (le facteur de PV ne peut pas descendre sous `ratio × 12 / 19,5 × (1 + dégâts gardiens) / (1 + 0,5 × dégâts gardiens)`). ATQ : `EHP / EHP réf`, plafonné à **×1,40**. Les caps montent de 1,0 à leur maximum entre le palier 1 et le **81**, puis restent pleins. Au-delà d'un ratio EHP de **3,5** (paliers 81-499 uniquement), l'ATQ gardien reprend une pente douce jusqu'à **×2,0** à ratio 4,0 ; les paliers ≤80, la zone normale (debug incluse) et le boss final 500 ne changent pas. L'arc +35 % du palier 101 est absorbé.
- Boss 100 : phases à 66 % et 33 % avec **+15 % ATQ** à chaque palier, en plus de la pression. Boss final 500 : PV `ratio DPS ×0,90` borné 0,40-9,00 ; ATQ **×0,70 × ratio EHP** plafonné à **×2,50** ; phases à 66 % et 33 % (+8 % puis +12 % ATQ), pression paliers 1 et 2 (palier 2 avec onde de 18 %, sans ATQ supplémentaire).
- Pitié : **7 % par défaite** contre un gardien, cumulable jusqu'à **-25 %** ; réduit PV et ATQ du gardien et se remet à zéro à la victoire.
- Relance du modificateur : **200 + 30 × palier or**, une fois par portail.

### 5.8 Portail du gardien

- Le portail s'ouvre à **100 m** ; il ne consomme plus de pas et ne régénère plus les PV.
- Hors farm, trois choix : **ENGAGER** (combat de gardien), **FARMER** (verrouille le palier et repart au début) ou **CAMPER** (ouvre le camp).
- Farm actif : le portail compact propose **ENGAGER ET AVANCER** (coupe le farm et fait progresser), **ENGAGER (FARM)** (garde le palier et donne les récompenses de gardien) ou **CONTINUER LE FARM**.
- Farmer depuis le portail met `holdFloor` à vrai : le palier ne progresse plus, mais les gardiens de farm peuvent encore donner leurs récompenses limitées à 5 par jour.
- Le portail affiche aussi les PV sans adaptation, le facteur d'adaptation, le DPS effectif retenu et le TTK estimé.
- Le modificateur du gardien peut être relancé une fois par portail, avant l'engagement.
- Hors ligne, un combat de gardien déjà engagé est terminé à la reprise sans consommer de pas. Le combat du gardien final (palier 500) n'est jamais simulé : le portail est restauré avec le même gardien à PV pleins, sans récompense ni défaite (voir 13.1).

## 6. Sorts de gardien

Disponibles uniquement pendant un combat de gardien, hors Chasse et farm.

| Sort | Coût | Effet | Limite |
|---|---:|---|---|
| Givre | `100 + 2 × palier` pas | gel 4 s | 1 fois par combat |
| Brasier | `250 + 3 × palier` pas | 20 % des PV max du gardien | 1 fois par combat |
| Châtiment | `2 500 + 10 × palier` pas | victoire instantanée | 1 fois par jour, interdit aux paliers multiples de 10, au 25 et au 500 ; aucun butin |

Le Châtiment conserve la progression, l'or et l'XP, mais ne donne ni objet, ni éclat, ni ration de gardien.

## 7. Butin, objets et forge

### 7.1 Raretés

| Rareté | Multiplicateur de statistiques |
|---|---:|
| Commun | ×1 |
| Inhabituel | ×1,15 |
| Rare | ×1,50 |
| Épique | ×1,90 |
| Légendaire | ×2,40 |

### 7.2 Génération d'un objet

- Palier de butin : `min(palier + 10, max(palier, niveau − 10))`.
- Niveau maximal d'un objet frais : `min(niveau + plafond de forge, palier + max(25, plafond de forge))`.
- Échelle de palier (stats plates) : `min(plafond, 1 + 0,055 × (palier de butin - 1))` ; plafond **16**.
- Chaque statistique plate (ATQ, PV, valeur) : `max(1, round(base × rareté × échelle))`.
- Affixes en pourcentage (**critique**, **VIT**) : `0` reste `0`, sinon `max(1, round(base × rareté × échelle dédiée))`, plafonné par pièce. Échelle critique : `min(1,6, 1 + 0,006 × (palier de butin - 1))` ; échelle VIT : `min(5,0, 1 + 0,06 × (palier de butin - 1))`. Plafond par pièce, toutes raretés : **23** critique et **100 %** VIT (la montée en rareté et la fusion passent par la valeur calculée avant plafond).
- Rare → légendaire : **3 %** ; épique → légendaire : **12 %**.
- Effet : légendaire garanti ; rare/épique **35 %**.
- Ensemble : rare et plus, **30 %** ; pool du biome.
- Bouclier : **10 %** des butins ; bandes 1–30 rondaches, 31–60 rondaches et boucliers, 61+ boucliers et pavois.
- Objet non identifié : **10 %** sur rare et plus, avec identification garantie après 9 butins sans non-identifié. Identifier coûte **1 éclat**.
- Pity set : après **10 gardiens** sans pièce de set, la prochaine pièce est forcée.
- Pity rare : après **5 victoires** sans rare, un objet rare est garanti.

### 7.3 Fusion

- Il faut **3 objets** identiques en emplacement et rareté, identifiés et non verrouillés.
- La fusion est **gratuite** : aucun éclat ni or, seuls les 3 objets sont consommés.
- Gants et boucliers ne se mélangent jamais.
- L'objet ouvert fait toujours partie du trio.
- La rareté augmente d'un cran ; au-delà de légendaire, elle reste légendaire.
- Chaque statistique vaut **90 %** de la somme des trois ; critique et VIT sont en plus plafonnés au plafond par pièce (23 / 100 % VIT).
- Niveau = niveau maximal des trois ; niveau maximal = `min(niveau + plafond de forge, palier + max(25, plafond de forge))`.
- Nom de base conservé ; rang `Fusion I`, `Fusion II`, etc.
- Effet : légendaire aléatoire, sinon premier effet disponible.
- Valeur = somme des valeurs + `flatReward(120, palier)`.
- Auto-fusion (hors sets et légendaires, 8 fusions max par passage) : puise aussi dans le coffre de camp les objets identifiés, non verrouillés et sans set nécessaires à un trio, en déplaçant d'abord au coffre le strict minimum d'objets non protégés (jamais verrouillés, communs, ni la meilleure pièce d'inventaire pour leur emplacement ou d'un groupe de fusion de plus de 3 pièces) ; les objets déplacés par le passage sont restaurés en fin de passage s'il reste de la place ; les transferts de l'auto-fusion vers le coffre s'arrêtent quand le coffre atteint 500 objets.
- Fusion unitaire manuelle (fiche d'objet) : l'objet ouvert et les deux meilleurs autres objets éligibles du pool **Inventaire + Coffre de camp** (même emplacement, rareté et type bouclier, identifiés, non verrouillés, non équipés) ; l'objet ouvert fait partie du trio. Un inventaire plein est géré par déplacement temporaire puis restauration.
- Fusionner les doublons (action manuelle du coffre) : tous les trios éligibles enchaînés du pool **Inventaire + Coffre de camp**, hors ensembles, légendaires, verrouillés, équipés et non identifiés, sans quota de 8 ; la meilleure pièce d'un groupe de plus de 3 est protégée comme en auto-fusion. Une fusion dont les 3 pièces viennent du coffre produit son résultat au coffre ; une fusion impliquant au moins une pièce de l'inventaire produit son résultat dans l'inventaire. L'inventaire ne dépasse jamais 24 objets et les déplacements temporaires sont restaurés. L'action ignore les filtres.

### 7.4 Forge

- Coût : `30 × niveau de l'objet + 20` or + **1 éclat**.
- Chaque statistique non nulle augmente de `max(1, round(base × 0,04))` ; critique et VIT sont plafonnés au plafond par pièce (23 / 100 % VIT).
- Régénération : +0,1 PV/s.
- Valeur : ×1,2.
- Niveau maximal : `min(40, 20 + round(0,04 × (palier - 1)))` ; 20 au palier 1, 24 au palier 100, 40 au palier 500 ; les objets anciens utilisent leur `maxLevel`.
- Reroll d'effet : 1 éclat, 25 % de chance de n'avoir aucun effet.

### 7.5 Vente, démontage et inventaire

- Vente : valeur de l'objet en or.
- Démontage : 1 éclat (commun), 2 (inhabituel), 3 (rare), 6 (épique), 10 (légendaire), plafonné par le stock.
- Inventaire : **24 objets**. En cas de dépassement, le pire objet non verrouillé part au coffre de camp ; s'il est verrouillé, l'objet reste dans l'inventaire.
- Objets verrouillés : jamais vendus, fusionnés ou démontés. Un objet équipé verrouillé protège son emplacement : il n'est jamais remplacé par l'optimisation automatique ni par « Équiper le meilleur ». Le remplacer manuellement par un autre objet demande une confirmation ; l'ancien objet retourne dans l'inventaire, toujours verrouillé. Dans l'onglet Inventaire, un emplacement équipé verrouillé affiche `VERROU` (EN : `LOCKED`) et une bordure orangée.
- Coffre de camp : la fusion manuelle (unitaire ou en lot) porte sur le pool **Inventaire + Coffre de camp** ; la vente / démontage porte sur les objets affichés du coffre. Le panneau affiche une synthèse (objets, sets, hors set, fusions possibles hors sets du coffre, valeur de vente), des badges `Fusionnable ×N` (N = taille du groupe de fusion / 3), nom de l'ensemble, `VERROU`, `NON IDENTIFIÉ` et `Protégé` (EN : `LOCKED`, `UNIDENTIFIED`, `Protected`), le tri partagé avec l'inventaire et un filtre `Fusion` sur le pool Inventaire + Coffre. La liste est affichée par blocs de 30 avec `AFFICHER PLUS`.
- Vendre / démonter (action manuelle du coffre) : porte sur les objets affichés du coffre (filtres actifs ; tout le coffre sans filtre) ; protège les ensembles, verrouillés et non identifiés. Si le stock d'éclats est à 24/24, tout est vendu ; sinon, choisit le sous-ensemble à démonter qui maximise les éclats réellement encaissés après plafond, puis minimise l'or de vente sacrifié ; le reste est vendu. Si des fusions restent possibles dans la sélection, l'aperçu avertit et propose `FUSIONNER D'ABORD`, `CONTINUER LA PURGE` ou Annuler.
- Doublons de sets (action manuelle dédiée) : même ensemble et même emplacement, toutes raretés et noms de base confondus. Conserve la meilleure pièce par couple (ensemble, emplacement) parmi équipement + inventaire + coffre au score de build (même évaluation que l'auto-optimisation, départage : score de tri puis identifiant), fusionne les trios de doublons éligibles identifiés, non verrouillés et non équipés du pool Inventaire + Coffre en protégeant la meilleure pièce, recalcule la meilleure pièce après fusion, puis vend ou démonte les doublons restants **du coffre uniquement** avec la règle éclats / vente ci-dessus. Les doublons de l'inventaire ne sont pas purgés ; les filtres sont ignorés.

## 8. Coffres et rencontres

### 8.1 Coffres

| Coffre | Coût en pas | Or de base | Rareté | Consommables |
|---|---:|---:|---|---:|
| Bois | 150 | 40–80 | inhabituel | 1 |
| Fer | 400 | 130–220 | rare | 1–2 |
| Runique | 900 | 380–550 | épique | 2–3 |

- Apparition : **18 %** après une victoire normale ; 60 % bois, 30 % fer, 10 % runique.
- Maximum **2 coffres en attente**.
- Durée de vie : **24 h**.
- Récompenses fixes : **3 rations**, **2 éclats**, 1 objet, or × `flatReward`, consommables.
- Un coffre forcé consomme la réserve à **55 pas/s** et ne fait pas avancer la marche.

### 8.2 Rencontres spéciales

Une rencontre spéciale peut remplacer le combat normal à chaque point de combat : **8 %** de chance, hors portail. Une seule rencontre peut être en attente. Le serment de rencontre (`oath_special_1`) force la suivante.

| Rencontre | Coût | Résultat |
|---|---|---|
| **Autel de braise** (offrande) | **2 éclats** | XP = `max(ancienne valeur ; 12 % de xpNext(niveau) ; 2 × XP d'un monstre normal)` |
| **Source claire** | **1 ration** | PV complets |
| **Marchand errant** | `max(60 + 2 × palier ; 1,5 × valeur)` or | 1 objet rare ou épique (30 % épique) |
| **Statue du serment** (offrande) | `flatReward(100)` or | +15 ferveur, +1 éclat, XP = `max(ancienne valeur ; 6 % de xpNext(niveau) ; 1 × XP d'un monstre normal)` |
| **Coffre scellé** (pari) | `max(100 ; 0,5 × or d'un monstre normal)` or | 45 % : gain de **3 × la mise** ; sinon mise perdue |

- `flatReward(base)` applique le facteur de palier : `round(base × P(palier))`. `P` vaut le facteur milestone actuel jusqu'au palier 50, puis augmente de 3 % par palier, plafonné à ×12.
- L'**Autel de braise** et la **Statue du serment** affichent uniquement leurs gains (par exemple `+1,2 k XP` ou `+15 ferveur, +1 éclat, +1,2 k XP`), sans part du niveau. L'ancienne récompense reste un plancher pour préserver le début de partie.
- Pour le pari, la mise vaut `max(100 ; round(0,5 × or d'un monstre normal au palier))` (l'or d'un monstre normal est celui du palier courant, hors élite) et le gain affiché vaut `3 × mise`.
- Refuser ne coûte rien. Accepter sans la ressource requise est impossible.
- Une rencontre en attente met la marche en pause (`mode special`).

### 8.3 Autres événements de marche

| Événement | Déclenchement | Détail |
|---|---|---|
| **Coffre** | 18 % après une victoire normale | Voir 8.1 ; maximum 2 en attente, expiration 24 h |
| **Portail du gardien** | 100 m dans le palier | Voir 5.8 ; aucun pas consommé, régénération bloquée |
| **Changement de biome** | Nouveau biome, environ tous les 10 paliers | Transition visuelle, nouvelle table de butin et règle de biome |
| **Chasse** | Volontaire depuis le Codex | Voir 10.1 ; pas de butin, d'XP ni de progression |
| **Proie errante** | Une créature tirée chaque jour | Voir 10.1 ; relancée au changement de jour |
| **Rencontre forcée** | Serment `oath_special_1` tiré | La prochaine rencontre spéciale est garantie |

## 9. Camp et consommables

### 9.1 Repos

- Repos gratuit : **3 fois par jour**, **25 %** des PV max par utilisation.
- Repos au feu : consomme **1 ration**, soigne **40 %** des PV max × `(1 + 0,002 × ferveur)`.
- Éclat d'âme : consomme **1 éclat**, soin complet.
- Le portail ne régénère pas les PV ; le camp reste le point de soin.

### 9.2 Consommables

| Objet | Effet | Contexte |
|---|---|---|
| Potion de soin | 30 % PV max | camp et combat |
| Herbe de lune | 12 % PV max + 6 ferveur | camp et combat |
| Champignon de braise | +20 ferveur | camp et combat |
| Élixir du veilleur | PV complets | camp et combat |
| Pain de route | 20 % PV max + 1 ration | camp et combat |
| Viande séchée | 25 % PV max + 1 ration | camp et combat |
| Fiole de rage | ATQ +50 %, dégâts subis +30 %, 20 s | combat |
| Écorce de fer | dégâts subis −40 %, 20 s | combat |
| Poudre d'assaut | VIT +60 % (ou ATQ +12 % si VIT au maximum), 15 s | combat |
| Bombe de feu | 12 % des PV max de l'ennemi, minimum 2× votre ATQ | combat |
| Élixir de vampire | 20 % vol de vie, 30 s | combat |
| Parchemin critique | dégâts critiques +30 %, 15 s | combat |
| Champignon berserk | ATQ +80 %, dégâts subis +30 %, 15 s | combat |
| Potion d'assaut | VIT +60 % (ou ATQ +15 % si VIT au maximum), 20 s | combat |
| Potion de force | ATQ +40 %, dégâts subis +20 %, 20 s | combat |
| Potion de régénération | régénération 1,5 % PV max/s, 20 s | combat |

- **Aucune limite de nombre** par combat.
- **Cooldown global de soin : 3 s** ; **élixir du veilleur : 15 s** ; les **buffs n'ont pas de cooldown**.
- Sous pression, le heal cut s'applique aux potions mais est plafonné à 40 % ; l'auto-ration est réduite d'un quart à pleine pression (33,75 % PV) et attend **30 %** de PV au palier 81+ (40 % avant).

### 9.3 Achats du camp

Prix : `ceil(max(base, part × or d'un monstre normal) / 5) × 5`.

L'or d'un monstre normal est celui du palier courant, hors élite. Le prix suit
donc l'économie réelle : la base sert de plancher, la part évite que les
consommables deviennent gratuits en haut palier.

| Objet | Base | Part |
|---|---:|---:|
| Potion de soin | 60 | 0,15 |
| Écorce de fer | 90 | 0,20 |
| Potion de force | 120 | 0,25 |
| Élixir du veilleur | 200 | 0,40 |

## 10. Chasse et annexes

### 10.1 Chasse

- Cible : une créature inconnue d'un biome déjà débloqué, ou la proie errante du jour.
- Conditions : mode marche, aucun combat, aucune rencontre, aucun portail en attente.
- Le combat utilise le niveau et le biome actuels, avec le tier d'origine ; aucun butin, aucune XP, aucune progression de palier.
- Une défaite ou un abandon conserve les blessures déjà subies.
- La Chasse ne survit pas à la mise en arrière-plan : elle est annulée en conservant les PV.
- Une victoire découvre la créature dans le Codex et incrémente les compteurs de Chasse.
- Proie errante : une créature tirée par le jour de l'année, relancée chaque jour.

### 10.2 Annexes

Huit annexes, débloquées par palier :

| Palier | Annexes |
|---:|---|
| 100 | Bazar des ombres, Arène des damnés |
| 200 | Ménagerie de verre, Peste rose |
| 300 | Aube du néant, Serre des fées |
| 400 | Forge des scories, Nid du Ver |

Une annexe enchaîne **4 monstres** (facile, facile, moyen, difficile) puis **1 boss**. Une défaite annule l'annexe. La victoire finale donne `flatReward(300, palier) + palier de déblocage` or et **2 éclats**. Les annexes ne comptent pas comme des Chasses.

Comme la Chasse, une annexe ne survit pas à la mise en arrière-plan ni à la simulation d'absence : elle est annulée proprement, les blessures déjà subies restent et l'annexe redevient lançable. Une entrée de journal « Annexe interrompue — les blessures restent » est écrite. Une sauvegarde orpheline (annexe active sans Chasse ni combat au chargement) est réparée de la même façon.

## 11. Serments du jour

### 11.1 Les 24 serments

| ID | Famille | Cible de base |
|---|---|---:|
| `oath_steps_3k` | Marche | 3 000 pas |
| `oath_steps_5k` | Marche | 5 000 pas |
| `oath_steps_8k` | Marche | 8 000 pas |
| `oath_floor_1` | Distance | 1 palier |
| `oath_floor_2` | Distance | 2 paliers |
| `oath_floor_3` | Distance | 3 paliers |
| `oath_boss_1` | Gardiens | 1 gardien |
| `oath_boss_2` | Gardiens | 2 gardiens |
| `oath_boss_3` | Gardiens | 3 gardiens |
| `oath_hunt_1` | Chasse | 1 Chasse |
| `oath_elite_3` | Chasse | 3 élites |
| `oath_elite_5` | Chasse | 5 élites |
| `oath_chest_1` | Coffres | 1 coffre |
| `oath_chest_2` | Coffres | 2 coffres |
| `oath_chest_3` | Coffres | 3 coffres |
| `oath_fusion_1` | Forge | 1 fusion |
| `oath_fusion_2` | Forge | 2 fusions |
| `oath_upgrade_1` | Forge | 1 amélioration |
| `oath_rest_1` | Camp | 1 repos |
| `oath_gold_500` | Camp | 500 or gagné |
| `oath_gold_spend_300` | Camp | 300 or dépensé |
| `oath_special_1` | Rencontres | 1 rencontre |
| `oath_creature_1` | Rencontres | 1 créature découverte |
| `oath_set_1` | Rencontres | 1 pièce de set |

### 11.2 Tirage

- Trois serments **distincts**, trois familles différentes.
- Au moins un serment de **Marche** ou de **Coffres**.
- Pas de répétition du trio exact de la veille.
- Tirage déterministe : `seed = jour epoch × 1000 + 1`.
- Si moins de trois familles éligibles, les serments universels complètent : `oath_steps_3k`, `oath_chest_1`, `oath_boss_1`.
- Les cibles sont figées au tirage ; la progression et les réclamations persistent toute la journée.
- Un serment de rencontre force la prochaine rencontre spéciale.

### 11.3 Échelle et éligibilité

- Pas : ×1,00 (1–49), ×1,10 (50–199), ×1,20 (200–399), ×1,25 (400+).
- Or : ×1,00, ×1,50, ×2,00, ×2,50 sur les mêmes bandes.
- Distance : `palier + cible ≤ 500` et pas en farm.
- Chasse : une proie inconnue accessible.
- Fusion : 3 objets pour `fusion_1`, 6 pour `fusion_2`.
- Amélioration : un objet améliorable et assez d'or/éclats.
- Repos : repos gratuit disponible ou or suffisant.
- Créature : bestiaire incomplet et créature accessible.
- Set : set incomplet dans le biome courant.

### 11.4 Récompenses

| Famille | Or de base | Éclats | Objet |
|---|---:|---:|---|
| Marche | 120 | 1 | — |
| Distance | 150 | 1 | — |
| Gardiens | 220 | 2 | — |
| Chasse | 200 | 2 | — |
| Coffres | 140 | 1 | 25 % inhabituel+ |
| Forge | 150 | 1 | 20 % inhabituel+ |
| Camp | 100 | 1 | — |
| Rencontres | 180 | 1 | 20 % inhabituel+ |

L'or est multiplié par `flatReward` selon le palier. Chaque serment donne aussi de l'XP : `max(flatReward(or de base, palier) ; 6 % de xpNext(niveau) ; XP d'un monstre normal du palier courant)`. L'ancienne XP égale à l'or reçu reste le plancher de début de partie ; un serment vaut ≈ 6 % du niveau courant (trois serments ≈ 18 % par jour). Les trois serments accomplis dans la journée donnent une **journée parfaite**.

### 11.5 Suivi par serment et écran Serments

- Les réussites sont comptées par serment dans `oathsCompletedById` depuis la sauvegarde **v16** : chaque serment coché incrémente le total historique `oathsCompleted` et l'entrée correspondante (`GameEngine.kt`).
- Les sauvegardes antérieures ne conservent que le total `oathsCompleted` : le détail par serment est affiché comme « suivi depuis la mise à jour » et n'est pas reconstitué. Dès que des compteurs existent, la vue signale un historique partiel (`oathsPartialHistory`) ; tant qu'aucun n'est suivi, elle affiche « Détail par serment disponible après la mise à jour » sans lignes `24 × 0`. Aucun taux de réussite ni compteur de serments ratés n'est calculé.
- Depuis l'écran de fin (ou son rejeu), le bouton **VOIR LES 24 SERMENTS** ouvre l'écran plein écran **Serments — Les 24 serments de la Marche** : trois indicateurs (serments tenus, journées parfaites, série active), top 3 « Les plus souvent tenus » avec `× N`, puis les 24 serments groupés par les 8 familles (3 par famille) avec `× N` par serment et total par famille. Le retour ou la croix referme l'écran sur le bilan de fin.

## 12. Exploits

### 12.1 Structure

**120 exploits** en six catégories :

| Catégorie | Nombre |
|---|---:|
| Marche et paliers | 24 |
| Gardiens et combat | 20 |
| Butin et forge | 22 |
| Exploration et Codex | 22 |
| Serments et quotidien | 14 |
| Défis et secrets | 18 |

### 12.2 Conditions

**Marche (24)** : paliers 2, 10, 25, 50, 100, 150, 200, 250, 300, 350, 400, 450, 500 ; biomes 8, 16, 24, 32, 40, 48 ; pas 50 000, 100 000, 250 000, 500 000, 1 000 000.

**Combat (20)** : gardiens 1, 10, 25, 50, 100, 150, 195 (seuil de victoires ; 201 uniques au Codex) ; créatures 100, 1 000, 5 000, 10 000 ; élites 25, 100 ; 50 paliers sans repli ; 1 victoire à moins de 5 % PV ; 1 gardien sans potion ; 1 gardien sous-level ; ténacité 5 ; 10 Châtiments ; 1 gardien en moins de 10 s.

**Butin (22)** : rareté 2/3/4/5 ; 10 et 50 légendaires ; 1, 5 et 10 sets complets ; 3 et 9 boucliers ; Fusion I, II, III, V ; 1 pièce au niveau maximum ; 50 améliorations ; 10 000 et 100 000 or gagnés ; 6 pièces légendaires équipées ; 10 niveaux de camp ; 10 sets entamés.

**Exploration (22)** : coffres 10, 50, 100, 250, 500 ; rencontres 10, 25, 50 ; proies 1, 10, 20 ; annexes 1, 4, 8 ; créatures 50, 150, 300, 438 ; gardiens au Codex 25, 75, 150, 201.

**Quotidien (14)** : séries 3, 7, 14, 30, 60 ; serments 10, 50, 100, 250 ; journées parfaites 1, 10 ; 10 000 et 20 000 pas en un jour ; 70 000 pas en une semaine.

**Défis et secrets (18)** : fin de l'histoire ; 100 et 200 paliers sans repli ; victoire à 1 PV ; gardien sans ration ; 10 gardiens sans soin ; 10 gardiens à moins de 5 % PV ; 100 paliers sans potion ; 100 paliers sans ration ; 10 replis ; les 5 types de rencontres ; gardien sans arme ; secrets à 750 coffres, 300 000 or, 15 000 créatures, 1 200 000 pas, 26 sets et 119 autres exploits.

### 12.3 Déblocage

- Un exploit est acquis une seule fois et reçoit un horodatage.
- Les sauvegardes existantes reçoivent un backfill silencieux avec la date sentinelle « acquis avant le suivi ».
- Le méta-exploit « Légende de la Marche » exige les 119 autres exploits.
- Les 6 secrets restent `???` avant déblocage.
- Un déblocage écrit une entrée de journal et un toast groupé.

### 12.4 Affichage

- Carte **EXPLOITS** sur le tableau de bord : total `x / 120` et trois derniers exploits avec leur date.
- Popup scrollable : filtres Récents, Tous, À faire ; titre, critère, progression et date ; secrets masqués en `???`.
- Un nouvel exploit écrit une entrée de journal et déclenche un toast groupé.

### 12.5 Écran de fin

L'écran du palier 500 affiche une carte **Exploits** construite depuis l'instantané de victoire (voir §14) :

- total des exploits atteints et restants (`x / 120`) avec pourcentage et barre de progression globale ;
- compteurs par catégorie et compteurs de grands objectifs (capstones) ;
- « À deux doigts » : les trois exploits verrouillés visibles les plus proches de leur cible, avec progression ;
- « Derniers exploits débloqués » : les trois plus récents avec leur date ;
- bouton **VOIR TOUS LES EXPLOITS · 120** ouvrant l'écran complet des exploits (filtres Récents, Tous, À faire et catégories).

Ouvert depuis un rejeu de l'écran de fin, l'écran des exploits lit la vue figée de l'instantané : exploits débloqués et progression verrouillée au moment de la victoire. Le retour ou la croix ramène à l'écran de fin sans le fermer. Le rapport HTML reprend le total, la complétion, les catégories, les capstones et la liste complète des 120 exploits avec leur état.

## 13. Absence et sauvegarde

### 13.1 Simulation hors ligne

- Budget par défaut : **30 %** des pas du jour, plafonné à 30 % ; mode alternatif : pas fixes, 1 000 par défaut, 5 000 maximum.
- Budget restant = budget de la politique − pas déjà simulés aujourd'hui.
- Simulation par pas de **500 ms**, plafonnée à **4 minutes** de temps simulé.
- Arrêt sur portail, rencontre spéciale, camp, coffre ou fin de budget.
- Tout combat actif hors gardien final (normal, farm ou combat de gardien) est terminé à la reprise sans consommer de pas, même si la réserve est vide ou que le budget hors ligne est nul ou épuisé ; son issue (victoire, butin ou défaite) compte dans le rapport.
- Le combat du gardien final (L'Âme Première, palier 500) n'est jamais simulé hors ligne : au retour, le portail est restauré avec le même gardien (même nom, modificateur, capacité) à PV pleins, sans récompense ni défaite, et l'état du héros (PV, ferveur, horloge) est conservé. Le rapport indique l'arrêt au portail. Une synchronisation de fond (Garmin/Santé Connect) qui simule des pas ne touche pas non plus à ce combat en cours (aucun tick, aucun butin, aucune défaite).
- Si un gardien a été vaincu hors ligne, son résumé de victoire est mis en file et son écran de butin s'affiche après la fermeture du rapport d'absence, et après le journal si celui-ci a été ouvert depuis le rapport ; le rapport d'absence et le journal le masquent tant qu'ils sont ouverts.
- Au retour, le rapport d'absence s'affiche seul en premier : aucun popup de rencontre spéciale ou d'autre événement de marche ne le recouvre. Une fois fermé, les popups en attente s'affichent une par une, de la plus ancienne à la plus récente ; le résultat d'une rencontre reste immédiat après le choix du joueur.
- Les Chasses et les annexes ne sont jamais simulées : elles sont annulées en conservant les blessures déjà subies et l'annexe redevient lançable.
- Le rapport d'absence détaille pas consommés, combats, gardiens, or, paliers, niveaux, coffres, butin, consommables, rations, éclats, rencontres spéciales et défaites. Le rapport de synchronisation (Garmin/Santé Connect) reprend jours, pas, distance, combats, victimes, or, paliers, butin, rencontres spéciales et défaites.

### 13.2 Sauvegarde

- Version actuelle : **v16**.
- Champs v16 : `endingSnapshot` (bilan figé de la victoire, `null` par défaut sur les sauvegardes antérieures) et `oathsCompletedById` (compteur par serment, vide par défaut ; le total historique `oathsCompleted` reste conservé). Les anciennes sauvegardes migrent vers `SAVE_VERSION` sans rétro-créer l'instantané ni le détail des serments.
- Télémétrie **schéma 9** (`TELEMETRY_SCHEMA = 9`) : nouveau champ `bossFirstTryFloors` (ensemble des paliers gagnés au premier essai, vide par défaut sur les anciennes sauvegardes).
- La migration d'horloge v14→v15 ne s'applique qu'aux sauvegardes dont `version == 14` (elle ne vise plus les versions 14 à `SAVE_VERSION`).
- Une copie `game_state.pre_migration_vN.json` est créée avant migration.
- Les imports de pas sont idempotents par jour ; un retour d'horloge ne rejoue pas le reset quotidien.
- Les anciens noms fusionnés sont normalisés au chargement.
- Les critiques et VIT des objets existants sont nettoyés des affixes impossibles pour leur emplacement puis plafonnés au chargement (23 critique, 120 % VIT legacy) ; migration idempotente, sans changer la version de sauvegarde.

## 14. Écran de fin et statistiques

### Instantané figé

- Le bilan de fin est un instantané (`EndingSnapshot`, `engine/EndingSnapshot.kt`) capturé **une seule fois** par `EndingSnapshotBuilder.captureIfNeeded` au moment où `endingPending` devient vrai (au chargement, au tick et après les actions, y compris après une simulation d'absence). Il n'est plus recalculé : il reste figé après **CONTINUER SANS FIN**, même si la progression sans fin continue.
- Il copie l'état au moment de la victoire : statistiques du héros, jours, paliers, biomes, ennemis, gardiens, série, télémétrie, carnet de route, collections, économie, équipement porté (copie de la liste d'objets), gardiens 481–500, exploits avec leur progression, serments (totaux et détail par serment) et date de capture.
- Les sauvegardes vaincues avant la v16 n'ont pas d'instantané (`endingSnapshot == null`) et la migration ne le rétro-crée pas : elles n'ont ni carte de rejeu dans les réglages ni bilan figé.

### Contenu de l'écran enrichi

- **Scène et titre** : paper doll de Kaelen à la victoire avec l'équipement figé, légende, titre, sous-titre et épilogue.
- **Carte héros** : niveau, rang, jours, pas, PV max, ATQ, VIT (vitesse avec ferveur), critique, régénération et ferveur au moment de la victoire ; mention « Sauvegarde vN » sur l'écran de victoire, remplacée en rejeu par l'en-tête « Bilan figé · <date> ».
- **La grande traversée** : paliers, biomes, ennemis, gardiens, pas, jours et série active ; trois barres de collections (créatures découvertes, gardiens au Codex, ensembles complétés).
- **Télémétrie et carnet de route** : combats et victoires normaux, combats et victoires de gardiens, tentatives et victoires du gardien final 500, taux de **Premier essai**, temps de combat total et nombre de combats, durée moyenne, élites vaincues, coffres ouverts, Chasses, rencontres spéciales, replis et or gagné.
- **Premier essai** : un palier est compté au premier essai quand sa première victoire survient sans défaite préalable sur ce palier (`bossAttempts[palier] == 1`), ce que `bossFirstTryFloors` enregistre à la victoire ; le compteur exact reste vrai même si le palier est farmé ensuite. Sur les anciennes sauvegardes sans `bossFirstTryFloors`, le repli approximatif retient `bossAttempts[palier] == 1 && bossWinsByFloor[palier] > 0`. L'écran affiche `x / y` gardiens et un pourcentage.
- **Serments** : serments tenus, journées parfaites, série active, jauge « Journées parfaites (3/3) » (`x / y` jours et pourcentage), top 3 « Les plus souvent tenus » avec `× N`, répartition par famille, total `x / 24 serments tenus au moins une fois` et bouton **VOIR LES 24 SERMENTS** ouvrant l'écran plein écran Serments (voir §11.5). Anciennes sauvegardes : total historique, journées parfaites et série restent affichés, mais le détail par serment est marqué « suivi depuis la mise à jour » (ou « Détail par serment disponible après la mise à jour » sans compteurs) sans lignes `24 × 0`.
- **Exploits** : atteints et restants, progression globale, compteurs par catégorie et grands objectifs (capstones), « À deux doigts », derniers exploits débloqués et bouton **VOIR TOUS LES EXPLOITS · 120** ouvrant l'écran complet.
- **Gardiens du Trône 481–500** : récapitulatif des premiers essais (`x / 20 au premier essai`), « L'Âme Première : N essais », liste compacte des 20 gardiens avec victoires/essais, dépliable via **VOIR LES 20 GARDIENS** / **REPLIER LES 20 GARDIENS** (dépliée par défaut).
- **Butin & reliques** : or gardé et gagné, éclats `/24`, rations `/30`, légendaires, fusion maximale, améliorations et niveaux de camp ; panneau « Kaelen au moment de la victoire » avec paper doll figé et nombre de pièces portées, équipement porté figé, et note indiquant que l'équipement gagné ensuite en mode sans fin n'apparaît pas.
- **Jalons** : jalon du palier 100, chute de L'Âme Première et passage au mode sans fin au palier 501.
- **Boutons principaux** : **CONTINUER SANS FIN** à la première fin, **RETOUR AUX RÉGLAGES** en rejeu, et dans les deux cas **EXPORTER LES STATS · HTML**.

### Détails par-dessus l'écran de fin

- Le bouton des exploits ouvre l'écran **Exploits** au-dessus de l'écran de fin ; ouvert depuis un rejeu, il lit la vue figée de l'instantané. Retour ou croix rend l'écran de fin sans le fermer.
- Le bouton des serments ouvre l'écran plein écran **Serments** décrit au §11.5, alimenté par l'instantané (ou la vue figée du rejeu).

### Rejeu depuis les réglages

- La carte **Bilan de la Marche** des réglages (entre les réglages d'inventaire et la carte Sauvegarde) n'est visible que si `endingSnapshot != null`, donc absente des sauvegardes vaincues avant la v16. Elle affiche « Palier 500 · L'Âme Première », « Victoire enregistrée le <date> · statistiques figées », le bouton **REVOIR L'ÉCRAN DE FIN** et la note « Rejoue le bilan tel qu'il était au moment de la victoire. La progression sans fin n'est pas affectée. ».
- **REVOIR L'ÉCRAN DE FIN** ouvre la route `EndingReplay` avec l'instantané figé ; le rejeu ne modifie ni la partie ni `endingPending`. Les écrans Exploits et Serments y lisent aussi l'instantané.

### Export HTML

- Depuis l'écran de fin ou son rejeu, **EXPORTER LES STATS · HTML** génère `marche-fin-palier-500.html` à partir du bilan figé : héros, traversée, télémétrie (dont Premier essai), serments par famille et détail `× N`, butin et équipement, 20 gardiens, collections, catégories, capstones et liste complète des 120 exploits. En rejeu, le rapport exporté reste celui de l'instantané de victoire.

## 15. Plafonds et valeurs de référence

| Élément | Valeur |
|---|---:|
| Pas par jour | 60 000 |
| Import maximal | 250 pas/minute, minimum 5 000 par synchronisation |
| Rations | 30 |
| Éclats | 24 |
| Inventaire | 24 objets |
| Coffres en attente | 2 |
| Durée d'un coffre | 24 h |
| VIT maximale | 4,0 |
| Critique maximal | 75 % |
| Vol de vie maximal | 25 % |
| Dégâts critiques maximaux | +100 % |
| Dégâts gardiens maximaux | +50 % |
| Réduction des dégâts maximale | 40 % |
| Ténacité | 5 stacks, +25 % ATQ/PV |
| Pitié de gardien | 25 % |
| Farm de gardien récompensé | 5 par jour |
| Sorts | Givre/Brasier 1 par combat ; Châtiment 1 par jour |
| Amplitude de fusion | 90 % de la somme |
| Plafond de forge | 20 au palier 1 → 40 au palier 500 (continu) |
| Exploits | 120 |
| Serments | 24, trois par jour |
