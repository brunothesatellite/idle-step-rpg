# Spec — Télémétrie des consommables et modèle de test (Lot 0)

> **Statut** : prête pour implémentation.
> **Références** : `GLOSSARY.md`, `docs/adr/0001-cible-ressenti-gardiens-et-budget-consommables.md`, `docs/plan-equilibrage-consommables.md`.
> **Périmètre** : Lot 0 uniquement. Aucun changement de gameplay, de combat, de butin, de prix ou d'équilibrage.

## 1. Objectif

Rendre mesurables, dans le rapport d'équilibrage local et dans le simulateur, les notions qui manquent aujourd'hui :

- **pression de consommables par tentative** de gardien (soins, élixirs, herbes, buffs) ;
- **stock** réel de consommables et **flux** revenus/dépenses sur 7 jours ;
- **sorts** utilisés pendant les combats de gardien ;
- **stats gaspillées** du build courant (critique, VIT, réduction, vol de vie, dégâts gardiens, dégâts critiques) ;
- coût des défaites en consommables et comportement de l'auto-optimisation sur les réserves.

Toutes les données restent locales : aucun envoi réseau, aucune permission supplémentaire.

## 2. Vocabulaire de mesure

- **Consommable** : tout id de `CONSUMABLES` utilisé en combat (`potion_soin`, `herbe_lune`, `elixir_veilleur`, `bombe_feu`, etc.).
- **Consommable de soin** : `potion_soin`, `herbe_lune`, `elixir_veilleur`, `pain_route`, `viande_sechee`.
- **Buff de combat** : tout autre consommable de `CONSUMABLES`.
- **Sort** : `ice` (Givre), `fire` (Brasier), `smite` (Châtiment). Un sort n'est jamais compté dans la **pression de consommables par tentative** ; il est suivi séparément.
- **Tentative de gardien** : un `FightSample` de `kind = "boss"`, gagné ou perdu.

## 3. Schéma de télémétrie et compatibilité

- Incrémenter la version de télémétrie de +1 par rapport au schéma courant (le dépôt est à `TELEMETRY_SCHEMA = 6` ; les rapports téléphone 0.37.11 sont en schéma 7 — l'implémentation part du code courant et incrémente de 1).
- Tous les nouveaux champs sont optionnels avec valeurs par défaut (`emptyMap()`, `0`, `0.0`). Les anciennes sauvegardes et anciens rapports restent lisibles.
- Aucune migration de sauvegarde n'est requise si les valeurs par défaut sont fournies à la désérialisation. La version de sauvegarde reste inchangée.
- Les limites de rétention existantes s'appliquent : 100 derniers combats détaillés, 60 jours agrégés, 200 événements de niveau, 200 paliers. Les nouveaux agrégats par jour sont bornés à 60 entrées × 16 identifiants de consommables au maximum.

## 4. Rapport d'équilibrage — nouveaux champs

### 4.1 Racine du rapport

| Champ | Type | Sémantique |
|---|---|---|
| `consumableStock` | `Map<String, Int>` | Stock de chaque consommable à l'export (ids de `CONSUMABLES`, seules les valeurs > 0 ou map vide). |
| `healConsumableStock` | `Int` | Somme des stocks des **consommables de soin**. |
| `combatBuffStock` | `Int` | Somme des stocks des **buffs de combat**. |
| `consumablesAcquired7d` | `Map<String, Int>` | Somme des consommables gagnés sur les 7 derniers jours agrégés disponibles (drops, coffres, achats au camp, événements). |
| `consumablesUsedCombat7d` | `Map<String, Int>` | Somme des consommables utilisés en combat sur les mêmes jours. |
| `consumablesUsedOther7d` | `Map<String, Int>` | Somme des consommables utilisés hors combat (camp, repos, événements) sur les mêmes jours. |
| `consumablesDaysCovered` | `Int` | Nombre de jours agrégés effectivement pris en compte (0 à 7). |
| `guardianAttemptsRecent` | `Int` | Nombre de tentatives de gardien dans les `recentFights` (≤ 100 derniers combats). |
| `guardianConsumablesPerAttemptRecent` | `Double` | Moyenne des consommables utilisés par tentative de gardien sur les `recentFights` (0 si aucune tentative). |
| `guardianConsumablesPerWinRecent` | `Double` | Moyenne des consommables utilisés par victoire de gardien sur les `recentFights` (0 si aucune victoire). |
| `guardianAttemptsOver2Recent` | `Int` | Nombre de tentatives de gardien ayant utilisé strictement plus de 2 consommables. |
| `guardianWins0to1ConsumablesRecent` | `Int` | Nombre de victoires de gardien avec au plus 1 consommable. |
| `guardianDefeatConsumablesRecent` | `Int` | Nombre de consommables utilisés lors des tentatives perdues. |
| `guardianWinConsumablesRecent` | `Int` | Nombre de consommables utilisés lors des tentatives gagnées. |
| `spellsCastRecent` | `Map<String, Int>` | Nombre de lancers par sort (`ice`, `fire`, `smite`) sur les `recentFights`. |
| `statCapsOverflow` | `Map<String, Double>` | Dépassement des caps effectifs pour le build courant : clés `crit`, `vit`, `damageReduction`, `lifesteal`, `bossDamage`, `critDamage`. Valeur = montant avant clamp − montant après clamp, jamais négative. |
| `autoConsumableBuys` | `Int` | Total des consommables achetés automatiquement par l'auto-optimisation (cumul de sauvegarde, comme `autoHeals`). |

Précisions :

- `consumablesAcquired7d` inclut les achats au camp ; le champ séparé des achats auto est cumulatif et informatif.
- `guardianConsumablesPer*` se calcule sur `consumableUses` (voir 4.2), pas sur la liste tronquée `potions`.
- `statCapsOverflow` est calculé sur les contributions cumulées (équipement + sets + effets + buffs actifs au moment de l'export, avant application des caps). Pour `vit`, utiliser le plafond effectif du build : `min(VIT_CAP, 1000 / (HERO_MIN_INTERVAL_MS × (1 + 0,004 × ferveur)))`, et signaler aussi le dépassement au-dessus du plafond effectif. Pour les autres, utiliser les caps globaux (`CRIT_CAP`, `DAMAGE_REDUCTION_CAP`, `LIFESTEAL_CAP`, `BOSS_DAMAGE_CAP`, `CRIT_DAMAGE_CAP`).
- Les champs existants (`potionsPer100`, `guardianWinRate20`, `avgHpEndBossPct`, etc.) conservent leur sémantique.

### 4.2 `FightSample` (100 derniers combats)

Ajouter, sans retirer les champs existants :

| Champ | Type | Sémantique |
|---|---|---|
| `consumableUses` | `Map<String, Int>` | Nombre exact d'utilisations par id de consommable pendant ce combat. **Ne doit pas être tronqué** à 6 entrées. |
| `consumableTotal` | `Int` | Somme de `consumableUses` (tous consommables du combat). |
| `consumableHealCount` | `Int` | Parmi `consumableTotal`, nombre de **consommables de soin** utilisés. |
| `consumableBuffCount` | `Int` | Parmi `consumableTotal`, nombre de **buffs de combat** utilisés. |
| `spellsUsed` | `List<String>` | Sorts réellement lancés pendant ce combat (`ice`, `fire`, `smite`), dans l'ordre ou en liste dédupliquée comptée ; préférer `Map<String, Int>` ou liste complète. |
| `consecutiveLossesOnFloor` | `Int` | Pour un combat de gardien : nombre de défaites consécutives déjà subies sur ce palier avant cette tentative (0 pour la première tentative après une victoire ou un changement de palier). |

Précisions :

- Le stockage interne actuel `potionsUsed` fait `takeLast(6)` : il peut être conservé pour compatibilité d'affichage, mais les nouveaux compteurs doivent être alimentés par un compteur complet par id, afin qu'une tentative à 7 consommables soit comptée 7 et non 6.
- `potions` (liste d'ids, compatibilité) reste renseigné comme aujourd'hui.
- Les champs existants `healPotion`, `healRation`, `rations`, `potions` restent inchangés.

### 4.3 Agrégats par jour (`DayTelemetry`)

Ajouter :

| Champ | Type | Sémantique |
|---|---|---|
| `consumablesAcquired` | `Map<String, Int>` | Consommables ajoutés au stock ce jour (toutes sources : drops, coffres, achats camp, événements). |
| `consumablesUsedCombat` | `Map<String, Int>` | Consommables consommés en combat ce jour. |
| `consumablesUsedOther` | `Map<String, Int>` | Consommables consommés hors combat ce jour. |
| `goldSpentConsumables` | `Int` | Or dépensé au camp pour acheter des consommables ce jour. |
| `spellsCast` | `Map<String, Int>` | Sorts lancés ce jour (`ice`, `fire`, `smite`). |

Les valeurs doivent être alimentées aux mêmes points que les compteurs existants `rations` / `potions` (utilisation de consommable, gain via drop/coffre/achat/événement, achat au camp).

## 5. Alertes du rapport

Modifier `challengeAlerts` comme suit (les autres alertes existantes restent inchangées) :

| Alerte | Condition |
|---|---|
| `gardiens trop faciles : X %` | `bossRecentCount >= 5` et `guardianWinRate20 > 0.95`. **Ne doit pas se déclencher** pour le profil release récent (92 %, 1,5 consommable/tentative). |
| `gardiens sans pression : X %` | `bossRecentCount >= 5`, `guardianWinRate20 > 0.90` et `guardianConsumablesPerAttemptRecent < 0.8`. Information, pas un défaut automatique. |
| `gardiens trop courts : X s` | Inchangé (`bossTtk < 12` et `floor >= 100`). |
| `gardiens trop durs : X %` | Inchangé (`bossRecentCount >= 5` et `guardianWinRate20 < 0.50`). |
| `retries gardiens élevés : X / Y` | `bossRetriesLast20 >= 3` ; `Y = bossRecentCount` (dénominateur réel des tentatives de gardien récentes, pas 20 fixe). |
| `pression consommables élevée : X,XX/tentative` | `bossRecentCount >= 5` et au moins une des conditions : (a) `guardianConsumablesPerAttemptRecent > 1.3` ; (b) `guardianAttemptsOver2Recent / bossRecentCount > 0.25` ; (c) `guardianAttemptsOver2Recent >= 1` et `guardianDefeatConsumablesRecent / totalConsommablesGardien > 0.40`. |
| `défaites coûteuses : X consommables` | `bossRecentCount >= 5` et `guardianDefeatConsumablesRecent > guardianWinConsumablesRecent` (optionnel, information). |
| `dérive consommables : dépenses > revenus (7 j)` | `consumablesDaysCovered >= 3` et somme de `consumablesUsedCombat` sur les jours couverts > somme de `consumablesAcquired` sur les mêmes jours. |
| `consommables de soin épuisés` | `healConsumableStock == 0` (en plus de l'alerte existante `rations épuisées`). |
| `auto-optimisation : stats gaspillées` | `autoOptimize == true` et au moins un dépassement significatif dans `statCapsOverflow` : `crit > 5` points, `vit > 0.25`, `damageReduction > 0.05`, `lifesteal > 0.05`, `bossDamage > 0.05` ou `critDamage > 0.10`. |

Précisions :

- L'alerte `consommables inutilisés : 0 potion sur N combats` existante peut être conservée, mais elle ne doit pas se déclencher si des **sorts** ont été utilisés récemment à la place (utiliser `spellsCastRecent`).
- Les chaînes doivent rester en français, avec format décimal français à virgule comme les alertes actuelles.

## 6. Simulateur (`tools/equilibrage/progression_sim_500.py`)

### 6.1 Budget de consommables par tentative

- Pour les profils de la matrice de garantie (`passif_plus`, `passif_auto_game`, `normal`, `optimise`, `hyper`) et les profils diagnostiques (`passif_auto`, `passif_auto_heal`, `passif_heal`), le nombre **total** de consommables pouvant être utilisés lors d'une tentative de gardien est plafonné à **2** : soins (potions/élixirs) et potion offensive de buff comprises. `passif_strict` et `passif` restent à 0.
- Le plafond est un maximum, pas un dû : si le stock ou la politique du profil n'en fournit qu'un ou zéro, la tentative se fait avec ce qui est disponible.
- Les profils concernés ne doivent plus recevoir un loadout gratuit rechargé à chaque tentative indépendamment de leur stock.

### 6.2 Modèle de stock et de flux

Le simulateur doit unifier le stock de consommables de combat autour d'un stock approvisionné et dépensé :

- **Stock** : un stock de consommables de combat (au minimum : potions de soin, élixirs, potions offensives) par héros, initialisé à 0 ou à une valeur de départ documentée (cohérente avec les 2 potions + 1 herbe par défaut du jeu ; l'écart doit être documenté dans la spec d'implémentation ou le README du simulateur).
- **Gains** : reprendre les taux du jeu documentés dans `docs/règles.md` : victoire de gardien 1–2 consommables (déjà modélisé), coffre 1–3 consommables, monstre normal 18 % de chance d'un consommable, achat au camp possible avec l'or du héros et les prix du camp. Un premier lot peut modéliser un stock unique « consommables de combat » mais doit alors préciser que la répartition soin/buff est agrégée.
- **Dépenses** : chaque consommable effectivement utilisé en combat est déduit du stock **avant** le combat simulé ; une défaite ne rend rien.
- **Contrainte par tentative** : la tentative reçoit au plus `min(2, stock disponible)` consommables de combat (répartis selon la politique du profil : soins prioritaires, puis élixir, puis buff offensif si le profil en utilise).
- **Achat avant gardien** : les profils qui achetaient des potions (`merchant > 0`) continuent d'acheter avant la tentative dans la limite de leur réserve d'or et de leur cible, mais le stock acheté est ensuite soumis au plafond de 2 par tentative et au stock réel.

### 6.3 Nouvelles métriques de sortie (par run et en résumé)

Ajouter aux runs et au résumé JSON :

| Métrique | Sémantique |
|---|---|
| `consumables_used_total` | Total des consommables utilisés en tentative de gardien. |
| `consumables_gained_total` | Total gagnés (drops + coffres + achats). |
| `consumables_stock_end` | Stock restant en fin de run. |
| `consumables_per_attempt` | Moyenne par tentative de gardien. |
| `consumables_per_win` | Moyenne par victoire de gardien. |
| `attempts_over_2_consumables` | Nombre de tentatives ayant utilisé >2 consommables (doit être 0 par construction). |
| `wins_0_1_consumables` | Nombre/part de victoires de gardien avec 0–1 consommable. |
| `defeat_consumables` | Consommables brûlés sur les tentatives perdues. |
| `max_loss_streak_guardian` | Plus longue suite de défaites consécutives sur un même gardien dans le run. |
| `days_consumption_exceeds_income` | Nombre de jours où la consommation de combat dépasse les gains du jour (ou indicateur dérivé). |

Les critères d'acceptation de la matrice (8/8 runs, ≤3 défaites consécutives, moyenne ≤1,3, temps ≤+15 %) peuvent être calculés à partir de ces champs ; si un rapport de validation agrégé est ajouté, il doit réutiliser ces noms.

### 6.4 Non-régression du simulateur

- Les mécaniques de combat, de scaling, de butin d'équipement et de progression autres que les consommables restent identiques.
- Les graines et les profils non concernés (`passif_strict`, `passif`) doivent produire les mêmes résultats qu'avant.
- La baseline avant/après Lot 0 est documentée (mêmes runs, mêmes graines) pour isoler l'effet du nouveau modèle de consommables.

## 7. Cas de test et critères d'acceptation

1. **Compatibilité** : un rapport ancien (sans les nouveaux champs) et une sauvegarde ancienne se chargent sans erreur ; les nouveaux champs ont leurs valeurs par défaut.
2. **Comptage exact** : une tentative de gardien utilisant 7 consommables produit `consumableTotal = 7`, `consumableUses` complet, et non 6.
3. **Séparation** : un sort `ice` ou `fire` n'incrémente jamais `consumableTotal` ni `guardianConsumablesPerAttemptRecent` ; il apparaît dans `spellsUsed` et `spellsCastRecent`.
4. **Alertes release-like** : win 11/12, 18 consommables/12, PV fin 38 %, aucune alerte `gardiens trop faciles`, `pression consommables élevée`, ni `dérive consommables` (si revenus suffisants).
5. **Alertes debug-like** : win 9/14, 23 consommables/14, 3 tentatives >2, 5 pertes → `pression consommables élevée`, `défaites coûteuses` et `retries gardiens élevés` ; pas de `gardiens trop faciles`.
6. **Stats gaspillées** : un build avec critique au-delà du cap et VIT au-delà du plafond effectif remplit `statCapsOverflow` et déclenche l'alerte seulement si `autoOptimize = true`.
7. **Flux 7 jours** : les totaux `consumablesAcquired7d` / `consumablesUsedCombat7d` correspondent à la somme des jours couverts ; `consumablesDaysCovered` est exact.
8. **Simulateur** : un run avec plafond 2 ne produit jamais `attempts_over_2_consumables > 0` ; `consumables_stock_end >= 0` ; aucune tentative ne consomme plus que le stock disponible.
9. **Baseline** : les runs de référence sont relancés avant/après et les écarts sont expliqués uniquement par le nouveau modèle de consommables.

## 8. Hors périmètre

- Aucune modification du score de build de l'auto-optimisation (voir `docs/spec-auto-optimisation.md`).
- Aucun réglage de gardien, de modificateur, de potion ou de sort.
- Aucune modification des limites de stock, des prix ou des taux de drop.
