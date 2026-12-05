# Phase 1 — Définitions des exploits et des serments

> Spécification validée pour l'implémentation. Aucun code.
> Référence : plan `docs/achievements.md`, décisions du 02/12/2026, finalisation du 03/12/2026.

## 1. Conventions

- **120 exploits** répartis en 6 catégories : 24 / 20 / 22 / 22 / 14 / 18.
- Identifiants stables en `snake_case`, préfixés `ach_`.
- Titres FR/EN validés ci-dessous ; les critères sont des conditions techniques, traduites par des gabarits en Phase 3.
- **6 icônes de catégorie** proposées, plus une variante capstone :
  - `ach/floor` — marche et paliers ;
  - `ach/combat` — gardiens et combat ;
  - `ach/loot` — butin et forge ;
  - `ach/explore` — exploration et Codex ;
  - `ach/oath` — serments et quotidien ;
  - `ach/secret` — défis et secrets ;
  - `ach/capstone` — variante dorée pour les 12 capstones.
- Les icônes finales seront produites en Phase 3 ; les clés ci-dessus sont le contrat.
- **6 secrets** : `ach_secret_chests_750`, `ach_secret_gold_300k`, `ach_secret_kills_15k`, `ach_secret_steps_1_2m`, `ach_secret_all_sets`, `ach_meta_100`. Ils s'affichent `???` avant déblocage ; leurs titres réels sont révélés après.
- Les 12 capstones sont marqués **★** dans les tableaux.

## 2. Compteurs et drapeaux à ajouter

| Besoin | Type | Utilisé par |
|---|---|---|
| `elitesKilled` | compteur total | élites |
| `floorsSinceRetreat` | compteur courant | sans repli |
| `totalSmites` | compteur total | Châtiments |
| `bossWinLowHp` | compteur | dernier souffle |
| `bossWinNoPotion` | compteur | sans potion |
| `bossWinNoRation` | compteur | sans ration |
| `bossWinNoConsumable` | compteur | sans soin |
| `bossWinUnderlevel` | compteur | défi de niveau |
| `bossWinUnder10s` | drapeau | exécution rapide |
| `bossWinNoWeapon` | drapeau | mains nues |
| `oneHpWin` | drapeau | un souffle |
| `raritiesSeen` | ensemble | raretés |
| `legendaryDrops` | compteur | légendaires |
| `shieldsFound` | ensemble | boucliers |
| `maxFusionLevel` | entier | fusions |
| `itemMaxLevelReached` | drapeau | pièce au maximum |
| `upgradesTotal` | compteur | améliorations |
| `legendaryEquipped` | calcul | équipement complet |
| `campLevels` | calcul | camp |
| `setsStarted` | calcul | sets entamés |
| `huntsCompleted` | compteur | proies |
| `specialsResolved` | compteur | rencontres |
| `specialTypesSeen` | ensemble | toutes les rencontres |
| `floorsNoPotion` | compteur courant | cent paliers sans potion |
| `floorsNoRation` | compteur courant | cent paliers sans ration |
| `oathsCompleted` | compteur total | serments |
| `perfectDays` | compteur total | journées parfaites |
| `weeklySteps` | existant | semaine |
| `endingSeen` | existant | fin |

Les compteurs journaliers nécessaires aux serments sont détaillés en section 9.

> `bestiary` peut contenir des gardiens dans les anciennes sauvegardes. Les
> exploits de créatures utilisent donc `firstSeen.size`, et ceux du Codex des
> gardiens `bossFirstSeen.size`. `bosses` reste le total des victoires et
> `bossKills` le total des gardiens uniques tués.

Les valeurs `biomesFound`, `setsComplete`, `legendaryEquipped`, `campLevels`, `setsStarted`, `maxDailySteps`, `bestWeeklySteps` et `otherAchievementsUnlocked` sont calculées à partir de l'état existant ou des définitions, sans être forcément stockées. Le détail des règles est en section 12.

## 3. Exploits — marche et paliers (24)

Icône de catégorie : `ach/floor`.

| ID | Titre FR | Titre EN | Condition | Cible |
|---|---|---|---|---|
| `ach_floor_02` | Premier palier franchi | First floor cleared | `floor` | ≥ 2 |
| `ach_floor_10` | Palier 10 | Floor 10 | `floor` | ≥ 10 |
| `ach_floor_25` | Palier 25 | Floor 25 | `floor` | ≥ 25 |
| `ach_floor_50` | Palier 50 | Floor 50 | `floor` | ≥ 50 |
| `ach_floor_100` | Palier 100 | Floor 100 | `floor` | ≥ 100 |
| `ach_floor_150` | Palier 150 | Floor 150 | `floor` | ≥ 150 |
| `ach_floor_200` | Palier 200 | Floor 200 | `floor` | ≥ 200 |
| `ach_floor_250` | Palier 250 | Floor 250 | `floor` | ≥ 250 |
| `ach_floor_300` | Palier 300 | Floor 300 | `floor` | ≥ 300 |
| `ach_floor_350` | Palier 350 | Floor 350 | `floor` | ≥ 350 |
| `ach_floor_400` | Palier 400 | Floor 400 | `floor` | ≥ 400 |
| `ach_floor_450` | Palier 450 | Floor 450 | `floor` | ≥ 450 |
| `ach_floor_500` ★ | Palier 500 | Floor 500 | `floor` | ≥ 500 |
| `ach_biome_08` | Huit biomes | Eight biomes | `biomesFound` | ≥ 8 |
| `ach_biome_16` | Seize biomes | Sixteen biomes | `biomesFound` | ≥ 16 |
| `ach_biome_24` | Vingt-quatre biomes | Twenty-four biomes | `biomesFound` | ≥ 24 |
| `ach_biome_32` | Trente-deux biomes | Thirty-two biomes | `biomesFound` | ≥ 32 |
| `ach_biome_40` | Quarante biomes | Forty biomes | `biomesFound` | ≥ 40 |
| `ach_biome_48` ★ | Tous les biomes | All biomes | `biomesFound` | ≥ 48 |
| `ach_steps_50k` | 50 000 pas | 50,000 steps | `totalSteps` | ≥ 50 000 |
| `ach_steps_100k` | 100 000 pas | 100,000 steps | `totalSteps` | ≥ 100 000 |
| `ach_steps_250k` | 250 000 pas | 250,000 steps | `totalSteps` | ≥ 250 000 |
| `ach_steps_500k` | 500 000 pas | 500,000 steps | `totalSteps` | ≥ 500 000 |
| `ach_steps_1m` ★ | Un million de pas | One million steps | `totalSteps` | ≥ 1 000 000 |

## 4. Exploits — gardiens et combat (20)

Icône de catégorie : `ach/combat`.

| ID | Titre FR | Titre EN | Condition | Cible |
|---|---|---|---|---|
| `ach_boss_01` | Premier gardien vaincu | First guardian defeated | `bosses` | ≥ 1 |
| `ach_boss_10` | Dix gardiens vaincus | Ten guardians defeated | `bosses` | ≥ 10 |
| `ach_boss_25` | Vingt-cinq gardiens vaincus | Twenty-five guardians defeated | `bosses` | ≥ 25 |
| `ach_boss_50` | Cinquante gardiens vaincus | Fifty guardians defeated | `bosses` | ≥ 50 |
| `ach_boss_100` | Cent gardiens vaincus | One hundred guardians defeated | `bosses` | ≥ 100 |
| `ach_boss_150` | Cent cinquante gardiens vaincus | One hundred fifty guardians defeated | `bosses` | ≥ 150 |
| `ach_boss_195` | 195 gardiens vaincus | 195 guardians defeated | `bosses` | ≥ 195 |
| `ach_kills_100` | Cent créatures | One hundred creatures | `kills` | ≥ 100 |
| `ach_kills_1000` | Mille créatures | One thousand creatures | `kills` | ≥ 1 000 |
| `ach_kills_5000` | Cinq mille créatures | Five thousand creatures | `kills` | ≥ 5 000 |
| `ach_kills_10000` ★ | Dix mille créatures | Ten thousand creatures | `kills` | ≥ 10 000 |
| `ach_elites_25` | Vingt-cinq élites | Twenty-five elites | `elitesKilled` | ≥ 25 |
| `ach_elites_100` | Cent élites | One hundred elites | `elitesKilled` | ≥ 100 |
| `ach_no_retreat_50` | Cinquante paliers sans repli | Fifty floors without retreat | `floorsSinceRetreat` | ≥ 50 |
| `ach_boss_low_hp` | Dernier souffle | Last breath | `bossWinLowHp` | ≥ 1 |
| `ach_boss_no_potion` | Sans potion | No potion | `bossWinNoPotion` | ≥ 1 |
| `ach_boss_underlevel` | Défi de niveau | Underleveled | `bossWinUnderlevel` | ≥ 1 |
| `ach_tenacity_max` | Ténacité maximale | Max tenacity | `telemetry.tenacityMax` | ≥ 5 |
| `ach_smite_10` | Dix châtiments | Ten smites | `totalSmites` | ≥ 10 |
| `ach_boss_speed` | Exécution rapide | Quick kill | `bossWinUnder10s` | vrai |

## 5. Exploits — butin et forge (22)

Icône de catégorie : `ach/loot`.

| ID | Titre FR | Titre EN | Condition | Cible |
|---|---|---|---|---|
| `ach_rarity_uncommon` | Premier inhabituel | First uncommon | `raritiesSeen` | ≥ inhabituel |
| `ach_rarity_rare` | Premier rare | First rare | `raritiesSeen` | ≥ rare |
| `ach_rarity_epic` | Premier épique | First epic | `raritiesSeen` | ≥ épique |
| `ach_rarity_legendary` | Premier légendaire | First legendary | `raritiesSeen` | ≥ légendaire |
| `ach_legendary_10` | Dix légendaires | Ten legendaries | `legendaryDrops` | ≥ 10 |
| `ach_legendary_50` | Cinquante légendaires | Fifty legendaries | `legendaryDrops` | ≥ 50 |
| `ach_sets_complete_1` | Premier set complet | First complete set | `setsComplete` | ≥ 1 |
| `ach_sets_complete_5` | Cinq sets complets | Five complete sets | `setsComplete` | ≥ 5 |
| `ach_sets_complete_10` | Dix sets complets | Ten complete sets | `setsComplete` | ≥ 10 |
| `ach_shields_3` | Trois boucliers | Three shields | `shieldsFound` | ≥ 3 |
| `ach_shields_9` | Neuf boucliers | Nine shields | `shieldsFound` | ≥ 9 |
| `ach_fusion_1` | Première fusion | First fusion | `maxFusionLevel` | ≥ 1 |
| `ach_fusion_2` | Fusion II | Fusion II | `maxFusionLevel` | ≥ 2 |
| `ach_fusion_3` | Fusion III | Fusion III | `maxFusionLevel` | ≥ 3 |
| `ach_fusion_5` ★ | Fusion V | Fusion V | `maxFusionLevel` | ≥ 5 |
| `ach_upgrade_max` | Pièce au maximum | Maxed item | `itemMaxLevelReached` | vrai |
| `ach_upgrades_50` | Cinquante améliorations | Fifty upgrades | `upgradesTotal` | ≥ 50 |
| `ach_gold_10k` | 10 000 or gagné | 10,000 gold earned | `goldEarned` | ≥ 10 000 |
| `ach_gold_100k` ★ | 100 000 or gagné | 100,000 gold earned | `goldEarned` | ≥ 100 000 |
| `ach_full_legendary` | Équipement légendaire complet | Full legendary gear | `legendaryEquipped` | = 6 |
| `ach_camp_10` | Camp : 10 niveaux | Camp: 10 levels | `campLevels` | ≥ 10 |
| `ach_sets_started_10` | Dix sets entamés | Ten sets started | `setsStarted` | ≥ 10 |

## 6. Exploits — exploration et Codex (22)

Icône de catégorie : `ach/explore`.

| ID | Titre FR | Titre EN | Condition | Cible |
|---|---|---|---|---|
| `ach_chests_10` | Dix coffres | Ten chests | `chestsOpened` | ≥ 10 |
| `ach_chests_50` | Cinquante coffres | Fifty chests | `chestsOpened` | ≥ 50 |
| `ach_chests_100` | Cent coffres | One hundred chests | `chestsOpened` | ≥ 100 |
| `ach_chests_250` | Deux cent cinquante coffres | Two hundred fifty chests | `chestsOpened` | ≥ 250 |
| `ach_chests_500` | Cinq cents coffres | Five hundred chests | `chestsOpened` | ≥ 500 |
| `ach_specials_10` | Dix rencontres | Ten encounters | `specialsResolved` | ≥ 10 |
| `ach_specials_25` | Vingt-cinq rencontres | Twenty-five encounters | `specialsResolved` | ≥ 25 |
| `ach_specials_50` | Cinquante rencontres | Fifty encounters | `specialsResolved` | ≥ 50 |
| `ach_hunts_1` | Première proie | First prey | `huntsCompleted` | ≥ 1 |
| `ach_hunts_10` | Dix proies | Ten prey | `huntsCompleted` | ≥ 10 |
| `ach_hunts_20` | Vingt proies | Twenty prey | `huntsCompleted` | ≥ 20 |
| `ach_annex_1` | Première annexe | First annex | `annexCleared.size` | ≥ 1 |
| `ach_annex_4` | Quatre annexes | Four annexes | `annexCleared.size` | ≥ 4 |
| `ach_annex_8` ★ | Huit annexes | Eight annexes | `annexCleared.size` | ≥ 8 |
| `ach_creatures_50` | 50 créatures | 50 creatures | `firstSeen.size` | ≥ 50 |
| `ach_creatures_150` | 150 créatures | 150 creatures | `firstSeen.size` | ≥ 150 |
| `ach_creatures_300` | 300 créatures | 300 creatures | `firstSeen.size` | ≥ 300 |
| `ach_creatures_430` ★ | Toutes les créatures | All creatures | `firstSeen.size` | ≥ 438 |
| `ach_codex_guardians_25` | 25 gardiens au Codex | 25 guardians in the Codex | `bossFirstSeen.size` | ≥ 25 |
| `ach_codex_guardians_75` | 75 gardiens au Codex | 75 guardians in the Codex | `bossFirstSeen.size` | ≥ 75 |
| `ach_codex_guardians_150` | 150 gardiens au Codex | 150 guardians in the Codex | `bossFirstSeen.size` | ≥ 150 |
| `ach_codex_guardians_195` ★ | Tous les gardiens | All guardians | `bossFirstSeen.size` | ≥ 201 |

## 7. Exploits — serments et quotidien (14)

Icône de catégorie : `ach/oath`.

| ID | Titre FR | Titre EN | Condition | Cible |
|---|---|---|---|---|
| `ach_streak_3` | Série de 3 jours | 3-day streak | `streak` | ≥ 3 |
| `ach_streak_7` | Série de 7 jours | 7-day streak | `streak` | ≥ 7 |
| `ach_streak_14` | Série de 14 jours | 14-day streak | `streak` | ≥ 14 |
| `ach_streak_30` | Série de 30 jours | 30-day streak | `streak` | ≥ 30 |
| `ach_streak_60` | Série de 60 jours | 60-day streak | `streak` | ≥ 60 |
| `ach_oaths_10` | Dix serments | Ten oaths | `oathsCompleted` | ≥ 10 |
| `ach_oaths_50` | Cinquante serments | Fifty oaths | `oathsCompleted` | ≥ 50 |
| `ach_oaths_100` | Cent serments | One hundred oaths | `oathsCompleted` | ≥ 100 |
| `ach_oaths_250` | Deux cent cinquante serments | Two hundred fifty oaths | `oathsCompleted` | ≥ 250 |
| `ach_perfect_1` | Journée parfaite | Perfect day | `perfectDays` | ≥ 1 |
| `ach_perfect_10` | Dix journées parfaites | Ten perfect days | `perfectDays` | ≥ 10 |
| `ach_steps_day_10k` | 10 000 pas en un jour | 10,000 steps in a day | `maxDailySteps` | ≥ 10 000 |
| `ach_steps_day_20k` | 20 000 pas en un jour | 20,000 steps in a day | `maxDailySteps` | ≥ 20 000 |
| `ach_weekly_70k` | 70 000 pas en une semaine | 70,000 steps in a week | `bestWeeklySteps` | ≥ 70 000 |

## 8. Exploits — défis et secrets (18)

Icône de catégorie : `ach/secret`.

| ID | Titre FR | Titre EN | Condition | Cible |
|---|---|---|---|---|
| `ach_story_end` ★ | La fin du chemin | The end of the road | `endingSeen` | vrai |
| `ach_no_retreat_100` | Cent paliers sans repli | One hundred floors without retreat | `floorsSinceRetreat` | ≥ 100 |
| `ach_no_retreat_200` | Deux cents paliers sans repli | Two hundred floors without retreat | `floorsSinceRetreat` | ≥ 200 |
| `ach_one_hp_win` | À un souffle | One breath left | `oneHpWin` | vrai |
| `ach_boss_no_ration` | Sans ration | No ration | `bossWinNoRation` | ≥ 1 |
| `ach_boss_no_consumable_10` | Dix gardiens sans soin | Ten guardians without healing | `bossWinNoConsumable` | ≥ 10 |
| `ach_boss_low_hp_10` | Dix victoires à un souffle | Ten last-breath wins | `bossWinLowHp` | ≥ 10 |
| `ach_no_potion_100` | Cent paliers sans potion | One hundred floors without potions | `floorsNoPotion` | ≥ 100 |
| `ach_no_ration_100` | Cent paliers sans ration | One hundred floors without rations | `floorsNoRation` | ≥ 100 |
| `ach_retreat_10` | Dix replis | Ten retreats | `retreats` | ≥ 10 |
| `ach_special_types` | Les cinq rencontres | All five encounters | `specialTypesSeen` | = 5 |
| `ach_boss_no_weapon` | Mains nues | Bare hands | `bossWinNoWeapon` | vrai |
| `ach_secret_chests_750` | Le gardien des coffres | The chest keeper | `chestsOpened` | ≥ 750 |
| `ach_secret_gold_300k` | Fortune de la Marche | Fortune of the March | `goldEarned` | ≥ 300 000 |
| `ach_secret_kills_15k` | Moissonneur d'âmes | Soul harvester | `kills` | ≥ 15 000 |
| `ach_secret_steps_1_2m` | Marcheur d'éternité | Eternal walker | `totalSteps` | ≥ 1 200 000 |
| `ach_secret_all_sets` ★ | Maître des ensembles | Master of sets | `setsComplete` | ≥ 26 |
| `ach_meta_100` ★ | Légende de la Marche | Legend of the March | `otherAchievementsUnlocked` | ≥ 119 |

## 9. Serments — 24 définitions

### 9.1 Familles et cibles

| ID | Famille | Titre FR | Titre EN | Cible de base | Échelle |
|---|---|---|---|---|---|
| `oath_steps_3k` | Marche | 3 000 pas | 3,000 steps | 3 000 pas | +25 % max selon palier |
| `oath_steps_5k` | Marche | 5 000 pas | 5,000 steps | 5 000 pas | +25 % max |
| `oath_steps_8k` | Marche | 8 000 pas | 8,000 steps | 8 000 pas | +25 % max |
| `oath_floor_1` | Distance | Gagner 1 palier | Gain 1 floor | 1 palier | fixe |
| `oath_floor_2` | Distance | Gagner 2 paliers | Gain 2 floors | 2 paliers | fixe |
| `oath_floor_3` | Distance | Gagner 3 paliers | Gain 3 floors | 3 paliers | fixe |
| `oath_boss_1` | Gardiens | Vaincre 1 gardien | Defeat 1 guardian | 1 gardien | fixe |
| `oath_boss_2` | Gardiens | Vaincre 2 gardiens | Defeat 2 guardians | 2 gardiens | fixe |
| `oath_boss_3` | Gardiens | Vaincre 3 gardiens | Defeat 3 guardians | 3 gardiens | fixe |
| `oath_hunt_1` | Chasse | Réussir 1 Chasse | Complete 1 Hunt | 1 Chasse | fixe |
| `oath_elite_3` | Chasse | Vaincre 3 élites | Defeat 3 elites | 3 élites | fixe |
| `oath_elite_5` | Chasse | Vaincre 5 élites | Defeat 5 elites | 5 élites | fixe |
| `oath_chest_1` | Coffres | Ouvrir 1 coffre | Open 1 chest | 1 coffre | fixe |
| `oath_chest_2` | Coffres | Ouvrir 2 coffres | Open 2 chests | 2 coffres | fixe |
| `oath_chest_3` | Coffres | Ouvrir 3 coffres | Open 3 chests | 3 coffres | fixe |
| `oath_fusion_1` | Forge | Fusionner 1 objet | Fuse 1 item | 1 fusion | fixe |
| `oath_fusion_2` | Forge | Fusionner 2 objets | Fuse 2 items | 2 fusions | fixe |
| `oath_upgrade_1` | Forge | Améliorer 1 pièce | Upgrade 1 item | 1 amélioration | fixe |
| `oath_rest_1` | Camp | Se reposer 1 fois | Rest once | 1 repos | fixe |
| `oath_gold_500` | Camp | Gagner 500 or | Earn 500 gold | 500 or | ×1,0 → ×2,5 selon palier |
| `oath_gold_spend_300` | Camp | Dépenser 300 or | Spend 300 gold | 300 or | ×1,0 → ×2,5 selon palier |
| `oath_special_1` | Rencontres | Résoudre 1 rencontre | Resolve 1 encounter | 1 rencontre | fixe |
| `oath_creature_1` | Rencontres | Découvrir 1 créature | Discover 1 creature | 1 créature | fixe |
| `oath_set_1` | Rencontres | Trouver 1 pièce de set | Find 1 set piece | 1 pièce | fixe |

### 9.2 Échelle des serments de marche et d'or

La cible est figée au tirage. Le facteur dépend de la bande de palier :

| Bande | Facteur | 3 000 → | 5 000 → | 8 000 → |
|---|---:|---:|---:|---:|
| 1–49 | ×1,00 | 3 000 | 5 000 | 8 000 |
| 50–199 | ×1,10 | 3 300 | 5 500 | 8 800 |
| 200–399 | ×1,20 | 3 600 | 6 000 | 9 600 |
| 400–500 | ×1,25 | 3 750 | 6 250 | 10 000 |

Les serments d'or suivent la même logique, avec une échelle plus rapide que
les pas (l'or gagné augmente fortement avec le palier) :

| Bande | Facteur | Gagner 500 → | Dépenser 300 → |
|---|---:|---:|---:|
| 1–49 | ×1,00 | 500 | 300 |
| 50–199 | ×1,50 | 750 | 450 |
| 200–399 | ×2,00 | 1 000 | 600 |
| 400–500 | ×2,50 | 1 250 | 750 |

Les identifiants et les titres gardent la cible de base ; l'interface affiche
la cible scalée du jour.

Les autres familles ne sont pas scalées : leurs cibles restent fixes et l'éligibilité filtre les paliers où elles restent raisonnables.

### 9.3 Éligibilité

| Serment | Conditions d'entrée dans le pool |
|---|---|
| Distance | `floor + cible <= 500` |
| Chasse | Chasse débloquée |
| Élites | Élites disponibles au palier courant |
| Fusion | Au moins 3 objets fusionnables pour `oath_fusion_1`, 6 pour `oath_fusion_2` |
| Amélioration | Or suffisant **et** au moins une pièce non maxée |
| Repos | Repos gratuit disponible ou or suffisant pour un repos payant |
| Gain d'or | Toujours éligible (les combats, coffres et gardiens rapportent de l'or) |
| Dépense | `gold >= cible` (300 → 750) **et** au moins un achat possible (camp, marchand, forge, relance, consommables) |
| Rencontre | Rencontres spéciales disponibles ; si `oath_special_1` est tiré, une rencontre est garantie dans la journée |
| Créature | Bestiaire incomplet **et** créature inconnue accessible (biome courant ou Chasse disponible) |
| Pièce de set | Set incomplet avec une pièce disponible dans le biome courant ou le butin |
| Marche, gardiens, coffres | Toujours éligibles |

### 9.4 Récompenses

| Famille | Or | Éclats | Objet |
|---|---:|---:|---|
| Marche | 120 | 1 | — |
| Distance | 150 | 1 | — |
| Gardiens | 220 | 2 | — |
| Chasse et élites | 200 | 2 | — |
| Coffres | 140 | 1 | 25 % inhabituel+ |
| Forge | 150 | 1 | 20 % inhabituel+ |
| Camp et économie | 100 | 1 | — |
| Rencontres et Codex | 180 | 1 | 20 % inhabituel+ |

Les récompenses restent dans l'économie existante ; aucun bonus de puissance permanent.

### 9.5 Tirage quotidien

- Trois serments **distincts**, trois **familles différentes**.
- Au moins un serment parmi **Marche** ou **Coffres**.
- Aucune répétition du **trio exact** de la veille ; le trio précédent est stocké dans `previousOathIds`.
- Tirage **déterministe** à partir de la date et d'une version du pool ; même trio après redémarrage.
- Si `oath_special_1` est tiré, une rencontre spéciale est **garantie** dans la journée.
- Si moins de 3 serments éligibles : compléter avec les serments universels `oath_steps_3k`, `oath_chest_1`, `oath_boss_1`.
- Cibles figées à la sélection ; progression et réclamation persistent toute la journée.
- Les trois serments sont renouvelés par `ensureDay`, jamais par un simple redémarrage.

### 9.6 Compteurs journaliers

| Compteur | Usage |
|---|---|
| `stepsToday` | marche |
| `bossesToday` | gardiens |
| `chestsToday` | coffres |
| `killsToday` | créatures |
| `elitesToday` | élites |
| `fusionsToday` | forge |
| `upgradesToday` | forge |
| `huntsToday` | Chasse |
| `specialsToday` | rencontres |
| `goldEarnedToday` | économie |
| `goldSpentToday` | économie |
| `restsToday` | camp |
| `floorsGainedToday` | distance |
| `creaturesDiscoveredToday` | Codex |
| `setPiecesFoundToday` | sets |
| `oathsCompleted` | total, pour les exploits |
| `perfectDays` | total, pour les exploits |
| `maxDailySteps` | record journalier, pour les exploits |
| `bestWeeklySteps` | record hebdomadaire, pour les exploits |

Tous sont remis à zéro par `ensureDay`, sauf les totaux et les records. Les
records `maxDailySteps` et `bestWeeklySteps` sont mis à jour **avant** le reset
du jour ou de la semaine.

### 9.7 État persistant des serments

- date du jour ;
- `selected: List<OathProgress>` : identifiant, cible figée, progression, réclamé ;
- `previousOathIds: List<String>` pour l'anti-répétition ;
- `perfectDayCounted: Boolean` pour ne compter la journée parfaite qu'une fois ;
- totaux `oathsCompleted` et `perfectDays` ;
- records `maxDailySteps` et `bestWeeklySteps`.

## 10. Contrôles de cohérence

- Total exploits : 24 + 20 + 22 + 22 + 14 + 18 = **120**.
- Total serments : 8 familles × 3 = **24**.
- Aucun identifiant dupliqué.
- Chaque condition utilise un compteur ou un drapeau listé en section 2.
- Les 12 capstones sont présents : palier 500, 48 biomes, 201 gardiens au Codex (uniques), 10 000 créatures, 1 M de pas, 100 000 or, Fusion V, 8 annexes, 438 créatures, fin, tous les sets, méta 100 %.
- Les 6 secrets : 750 coffres, 300 000 or, 15 000 kills, 1 200 000 pas, 26 sets, 119 exploits.
- Vérifié dans le code et les données : 438 créatures, 201 gardiens, 48 biomes, 26 sets, 9 boucliers, 5 types de rencontres, ténacité max 5.
- Les textes FR/EN sont fournis pour les 120 exploits et les 24 serments.

## 11. Validation avant Phase 2

- [x] Relire les 120 titres FR/EN (ton, longueur, cohérence).
- [x] Valider les 7 clés d'icônes ; production des visuels en Phase 3.
- [x] Vérifier que chaque exploit est atteignable sans dépendre d'un événement aléatoire unique.
- [x] Vérifier qu'aucun serment n'est impossible au palier 1 ou au palier 500.
- [x] Confirmer les récompenses des serments.
- [x] Trancher les points de la section 13.

## 12. Définitions techniques validées

### 12.1 Sources et calculs

| Donnée | Règle |
|---|---|
| `setsStarted` | Nombre de sets avec au moins un slot dans `setPiecesDiscovered` (26 sets). |
| `setsComplete` | Nombre de sets dont tous les slots sont dans `setPiecesDiscovered`. |
| `campLevels` | `upgrades.blade + upgrades.breath + upgrades.swift`. |
| `legendaryEquipped` | Nombre de slots d'équipement (6) contenant un objet légendaire. |
| `maxFusionLevel` | Plus haut `fusionLevelOf(item)` jamais atteint ; ne redescend jamais. |
| `itemMaxLevelReached` | Drapeau permanent dès qu'une amélioration atteint `isMaxLevel(item)`. |
| `upgradesTotal` | Nombre cumulé d'améliorations d'objet réussies (manuelles ou auto). |
| `raritiesSeen` | Ensemble des raretés obtenues ; `rarityRank` sert aux seuils. Une rareté supérieure satisfait les seuils inférieurs. |
| `legendaryDrops` | Nombre cumulé d'objets légendaires obtenus (butin, coffre, achat, récompense). |
| `shieldsFound` | Ensemble des IDs de boucliers obtenus (9 boucliers). |
| `specialTypesSeen` | Ensemble des `SpecialData.type` résolus (5 types). |
| `biomesFound` | `BIOMES.count { it.fromFloor <= floor }`. |
| `otherAchievementsUnlocked` | Nombre d'exploits débloqués hors méta. |
| `huntsCompleted` | Chasses gagnées uniquement. |
| `specialsResolved` | Rencontres acceptées ou refusées. |
| `oathsCompleted` | +1 par serment réclamé. |
| `perfectDays` | +1 quand les 3 serments du jour sont réclamés, une fois par jour. |
| `maxDailySteps` | Record de `stepsToday`, mis à jour en cours de journée et avant reset. |
| `bestWeeklySteps` | Record de `weeklySteps`, mis à jour avant le reset hebdomadaire. |
| `floorsSinceRetreat` | +1 par palier gagné ; 0 au moindre repli/défaite. |
| `floorsNoPotion` / `floorsNoRation` | +1 par palier gagné ; 0 dès qu'une potion/ration est utilisée. |
| `totalSmites` | Nombre cumulé de Châtiments lancés. |
| `elitesKilled` | Nombre cumulé d'élites vaincues. |

### 12.2 Seuils d'événements

- `bossWinLowHp` : victoire avec **< 5 %** des PV max.
- `oneHpWin` : victoire avec **≤ 1 PV**.
- `bossWinUnderlevel` : héros **≤ niveau du gardien − 5**.
- `bossWinUnder10s` : combat **< 10 s**.
- `bossWinNoWeapon` : arme vide pendant tout le combat.
- `bossWinNoPotion` / `NoRation` / `NoConsumable` : aucune utilisation correspondante **pendant le combat**.
- `perfectDays` : 3 serments sur 3 réclamés.
- `oath_special_1` : rencontre spéciale garantie si le serment est tiré.
- `oath_creature_1` : éligible seulement si le bestiaire est incomplet et qu'une créature inconnue est accessible (biome courant ou Chasse).
- `oath_set_1` : éligible seulement si un set incomplet a une pièce disponible dans le biome courant ou le butin.
- `oath_gold_spend_300` : éligible seulement si `gold >= cible` et qu'au moins un achat est possible (camp, marchand, forge, relance, consommables).

### 12.3 Backfill des sauvegardes existantes

- Les exploits déclenchés par des compteurs existants sont débloqués silencieusement avec la date sentinelle `0` (affichée « acquis avant le suivi »).
- Ordre : tous les exploits non-méta, puis `ach_meta_100`.
- Les secrets ne sont débloqués que si leur condition est vraie ; sinon ils restent `???`.
- Sources de backfill :
  - `totalSteps`, `bosses`, `kills`, `chestsOpened`, `retreats`, `streak`, `goldEarned` : champs existants ;
  - `firstSeen.size`, `bossFirstSeen.size` : collections existantes ;
  - `setsStarted`, `setsComplete` : `setPiecesDiscovered` ;
  - `legendaryEquipped` : équipement courant ;
  - `campLevels` : somme des trois améliorations ;
  - `maxFusionLevel` : max des objets possédés ;
  - `itemMaxLevelReached` : un objet courant au maximum ;
  - `huntsCompleted` : entrées `firstSeen` de source `hunt` ;
  - `maxDailySteps` : `stepsToday` courant ;
  - `bestWeeklySteps` : `weeklySteps` courant ;
  - `raritiesSeen`, `legendaryDrops`, `shieldsFound` : `discoveredItems` + objets possédés + catalogue.
- Les compteurs d'événements sans historique (`elitesKilled`, `bossWin*`, `oneHpWin`, `totalSmites`, `specialsResolved`, `specialTypesSeen`, `floors*`, `oathsCompleted`, `perfectDays`) démarrent à 0.
- `upgradesTotal` démarre à 0 (pas d'historique fiable).

## 13. Décisions finales du 03/12/2026

1. `ach_boss_195` = total des victoires ; `ach_codex_guardians_195` = gardiens uniques et capstone « Tous les gardiens ».
2. Les serments d'or sont scalés par bande de palier (500 → 1 250 / 300 → 750).
3. Un serment garanti marche/coffres ; `oath_special_1` garantit une rencontre ; `oath_creature_1` et `oath_set_1` sont filtrés si la collection est complète ou inaccessible.
4. `oath_gold_spend_300` exige un achat possible.
5. Backfill : voir section 12.3.
6. Seuils des secrets abaissés : 750 coffres, 300 000 or, 15 000 kills, 1 200 000 pas.
