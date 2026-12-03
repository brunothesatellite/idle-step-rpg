# Exploits et serments du jour — analyse et plan

> Document de conception. Aucun code n'est modifié par ce document.
> Version de référence : 0.28.2.
> **Décisions validées le 02/12/2026 : 120 exploits, 24 serments, récompenses cosmétiques, backfill des anciens exploits, sauvegarde v13.**
> **Finalisation du 03/12/2026 : définitions techniques, capstones et seuils des secrets validés dans [`docs/achievements-spec.md`](achievements-spec.md).**

## 1. Objectif

Deux évolutions :

1. **Exploits** : passer de 5 conditions codées en dur à un vrai système de hauts faits, avec :
   - davantage d'exploits ;
   - les **derniers exploits réalisés** visibles sur le tableau de bord ;
   - une **popup scrollable** listant les exploits achevés et tous les exploits disponibles avec leurs critères.
2. **Serments du jour** : passer de 3 serments fixes à **3 serments tirés au hasard chaque jour** dans un pool plus large, avec assez de variété sans imposer des choix différents tous les jours.

## 2. État actuel

### 2.1 Exploits

- `AchievementsCard` dans `Dashboard.kt` affiche **5 conditions** calculées à la volée :
  - premier gardien vaincu ;
  - 10 coffres ouverts ;
  - palier 10 ;
  - 50 000 pas ;
  - série de 7 jours.
- Aucune persistance, aucun horodatage, aucune catégorie, aucun secret.
- Le compteur `x / 5` est dérivé à chaque recomposition.
- Impossible d'afficher « dernier réalisé » ou « réalisé le … » de façon fiable : la date de déblocage n'existe pas.
- Aucune notification quand un exploit est accompli.

### 2.2 Serments du jour

- `OathsState` contient trois booléens (`stepsClaimed`, `bossesClaimed`, `chestsClaimed`) et trois cibles.
- `oathsFor(date)` choisit des cibles selon le jour de l'année :
  - pas : 2 500 à 4 000 ;
  - gardiens : 1 ou 2 ;
  - coffres : 1 ou 2.
- L'interface `OathsCard` affiche toujours les **mêmes trois lignes**, dans le même ordre.
- Les progrès viennent de `stepsToday`, `bossesToday`, `chestsToday`.
- Il n'existe pas de compteurs quotidiens pour les kills, fusions, chasses, rencontres, or gagné ou repos.
- Le tirage est déterministe par date, mais il n'y a pas de vrai pool : ce sont trois familles fixes avec des cibles variables.

## 3. Proposition — Exploits

### 3.1 Nombre total retenu

**120 exploits.**

Justification :

- Le jeu complet représente **500 paliers**, soit au minimum **500 000 pas** (100 m × 10 pas/m), et 48 biomes, 195 gardiens, 430 créatures.
- À 8 000–10 000 pas/jour, une partie complète dure **50 à 70 jours** ; avec le farm, les annexes et la Chasse, plutôt **2 à 3 mois**.
- 120 exploits donnent environ **2 exploits par jour** en moyenne, avec des grappes aux jalons et des objectifs longs pour la fin.
- 100 serait un peu court pour occuper les 2 derniers mois ; 150 risque de devenir une liste de grind. **120 est le bon compromis.**

Variante : 100 si l'on veut un challenge plus léger, 150 si l'on accepte plus de grind. La structure doit rester **par paliers**, pas un exploit par créature ou par gardien (430 + 195 entrées seraient ingérables).

### 3.2 Répartition proposée

| Catégorie | Nombre | Exemples de critères |
|---|---:|---|
| Marche et paliers | 24 | palier 10/50/100/250/500, 8/24/48 biomes, 100k/500k/1M pas |
| Gardiens et combat | 20 | 1/25/100/195 gardiens, 100/1k/10k kills, 50 paliers sans défaite |
| Butin et forge | 22 | premier épique, premier légendaire, 1/5/10 sets complets, 9 boucliers, Fusion II/III/V |
| Exploration et Codex | 22 | 10/50/250 coffres, 8 annexes, 20 proies, 50/150/300/430 créatures |
| Serments et quotidien | 14 | série 7/30/60 jours, 10/50/100/250 serments, journée parfaite |
| Défis et secrets | 18 | finir le palier 500, gardien sous-level, victoire à 1 PV, secrets |
| **Total** | **120** | |

### 3.3 Exemples par catégorie

**Marche et paliers**

- Premier palier, palier 10, 25, 50, 100, 250, 500.
- 8, 16, 24, 32, 40 et 48 biomes découverts.
- 50 000, 250 000, 500 000 et 1 000 000 de pas cumulés.
- 10 000 m parcourus, 100 000 m parcourus.

**Gardiens et combat**

- Premier gardien, 25, 100 et 195 gardiens vaincus.
- 100, 1 000, 5 000 et 10 000 créatures vaincues.
- 50 paliers consécutifs sans défaite.
- Vaincre un gardien avec moins de 5 % de PV.
- Vaincre un gardien sans potion.
- Utiliser 10 Châtiments.

**Butin et forge**

- Premier objet inhabituel, rare, épique, légendaire.
- 10 et 50 objets légendaires.
- 1, 5 et 10 sets complets.
- 3 et 9 boucliers.
- Première fusion, Fusion II, Fusion III, Fusion V.
- Améliorer une pièce à son niveau maximum.
- Équiper un objet dans chacun des six emplacements.

**Exploration et Codex**

- 10, 50, 100 et 250 coffres ouverts.
- 10, 25 et 50 rencontres spéciales résolues.
- 1, 10 et 20 proies de Chasse.
- 1, 4 et 8 annexes.
- 50, 150, 300 et 430 créatures découvertes.
- 25, 75, 150 et 195 gardiens découverts.
- Les 48 biomes du Codex.

**Serments et quotidien**

- Série de 3, 7, 14, 30 et 60 jours.
- 10, 50, 100 et 250 serments accomplis.
- Une journée parfaite (3 serments sur 3).
- 10 journées parfaites.
- 10 000 pas en un jour.

**Défis et secrets**

- Terminer le palier 500 et l'histoire.
- Vaincre un gardien avec un niveau inférieur de 5 au sien.
- Gagner un combat à 1 PV.
- Finir un palier sans utiliser de ration.
- Secrets : 6 exploits cachés, affichés « ??? » avant déblocage.

### 3.4 Capstones

Douze exploits doivent servir de grands objectifs de complétion :

1. Palier 500.
2. Les 48 biomes.
3. Les 195 gardiens uniques (Codex).
4. Les 430 créatures.
5. Tous les sets.
6. 1 000 000 de pas.
7. 100 000 or gagné.
8. 10 000 créatures vaincues.
9. Fusion V.
10. Les 8 annexes.
11. Fin de l'histoire.
12. 100 % des exploits (méta-exploit, éventuellement caché).

### 3.5 Persistance et calcul

- Ajouter une définition data-driven par exploit :
  - identifiant stable ;
  - catégorie ;
  - icône ;
  - titre FR/EN ;
  - critère FR/EN ;
  - cible numérique ou condition binaire ;
  - caractère caché ;
  - ordre d'affichage.
- Stocker dans la sauvegarde une **correspondance identifiant → date de déblocage**.
- Les progrès numériques se calculent depuis les compteurs existants (`totalSteps`, `bosses`, `kills`, `chestsOpened`, `bestiary`, `discoveredItems`, etc.).
- Les conditions binaires (victoire à 1 PV, gardien sous-level, sans potion) nécessitent un petit indicateur d'événement persisté, ou un drapeau dans la télémétrie.
- Migration : les 5 exploits actuels deviennent les 5 premières définitions. Les joueurs existants reçoivent un **backfill silencieux** de ce qui est déjà vrai, avec une date inconnue affichée « acquis avant le suivi » plutôt qu'une fausse date du jour.
- Pas de bump de sauvegarde obligatoire pour les exploits seuls : un champ avec valeur par défaut suffit. Si les serments passent en liste, le bump v13 peut être mutualisé.

### 3.6 Interface

**Carte du tableau de bord**

- Titre « EXPLOITS ».
- Compteur `x / 120`.
- Les **3 derniers exploits réalisés**, avec titre et date relative (« aujourd'hui », « hier », « il y a 3 j »).
- Si aucun exploit récent : « Aucun exploit récent ».
- Toute la carte est cliquable et ouvre la popup.

**Popup**

- Plein écran ou grande feuille scrollable, fermable par Back, croix ou tap extérieur.
- En-tête : `x / 120`, barre de progression globale.
- Filtres :
  - **Récents** : triés par date de déblocage décroissante ;
  - **Tous** : liste complète par catégorie ;
  - **À faire** : uniquement les non débloqués ;
  - éventuellement un filtre par catégorie.
- Chaque ligne :
  - icône, titre, catégorie ;
  - critère complet ;
  - progression `37 / 50` pour les exploits numériques ;
  - coche et date pour les exploits acquis ;
  - « ??? » et critère masqué pour les secrets non débloqués.
- Les listes de 120 entrées doivent utiliser une liste paresseuse pour rester fluides.

**Notification**

- À chaque déblocage : toast discret + entrée de journal.
- Pas de popup bloquante.
- Si plusieurs exploits tombent en même temps : un seul message groupé (« 3 exploits débloqués »).

### 3.7 Récompenses

**Décision : purement cosmétique.** Aucune puissance permanente, aucun objet, aucun or lié aux exploits. Le compteur, les titres et la collection suffisent ; l'équilibrage reste intact.

## 4. Proposition — Serments du jour

### 4.1 Nombre total retenu

**24 serments dans le pool, 3 tirés par jour.**

Justification :

- 3 serments/jour sur 60 à 80 jours = **180 à 240 tirages**.
- Avec 24 serments, un serment donné revient environ **toutes les 8 journées** : assez de variété, sans devoir apprendre 30 ou 40 règles.
- Un pool de 18 donnerait un cycle de 6 jours, trop répétitif.
- Un pool de 30 donnerait un cycle de 10 jours, mais certains serments deviendraient rares et la validation serait plus difficile à équilibrer.
- **24 = 8 familles × 3 serments**, ce qui garantit une bonne diversité de catégories.

### 4.2 Familles et exemples

| Famille | Exemples de serments |
|---|---|
| Marche | 3 000 / 5 000 / 8 000 pas aujourd'hui |
| Distance | gagner 1 / 2 / 3 paliers |
| Gardiens | vaincre 1 / 2 / 3 gardiens |
| Chasse et élites | réussir 1 Chasse, vaincre 3 / 5 élites |
| Coffres | ouvrir 1 / 2 / 3 coffres |
| Forge et butin | fusionner 1 / 2 objets, améliorer 1 pièce |
| Camp et économie | se reposer 1 fois, dépenser 300 → 750 or, gagner 500 → 1 250 or selon palier |
| Rencontres et Codex | résoudre 1 rencontre, découvrir 1 créature, trouver 1 pièce de set |

Les cibles exactes sont **scalées selon la bande de palier** (marche et or) ou
fixes (autres familles), et figées au moment du tirage.

### 4.3 Règles de tirage

- **Trois serments distincts** par jour.
- **Une seule famille par jour** pour chaque serment : pas deux serments « coffres » le même jour.
- **Au moins un serment accessible** chaque jour (marche ou coffres), pour éviter une journée impossible.
- **Pas de doublon** avec la veille sur le trio exact ; les répétitions individuelles restent possibles.
- **Tirage déterministe** à partir de la date : le même jour donne le même trio, même après redémarrage.
- **Pas de reroll par changement d'heure** : le jour est verrouillé par `ensureDay`, comme aujourd'hui.
- **Éligibilité** : un serment n'entre dans le pool que si sa fonction est débloquée (Chasse, sets, etc.).
- Si le pool éligible contient moins de 3 serments, compléter avec les serments universels marche/coffres.

### 4.4 Progression et récompenses

- Chaque serment a sa propre progression quotidienne, calculée depuis des compteurs journaliers.
- Les compteurs à ajouter : kills, élites, fusions, améliorations, chasses, rencontres, or gagné, repos, paliers gagnés.
- Les cibles sont figées pour la journée ; changer de palier ne change pas l'objectif.
- Récompenses actuelles conservées : or, éclats, parfois un objet.
- Acclamation automatique à la complétion, comme aujourd'hui.
- Option : bonus si les 3 serments sont accomplis, mais à équilibrer pour ne pas rendre les serments obligatoires.

### 4.5 Pourquoi ne pas changer les 3 serments chaque jour ?

Le joueur demande de la variété, pas une obligation de nouveauté.

- Avec 24 serments et 3 places, le trio change naturellement presque chaque jour.
- Les serments individuels reviennent tous les 8 jours environ : le joueur peut les reconnaître et progresser.
- On évite l'effet « je dois réapprendre 3 règles inédites chaque matin ».
- On garde une base stable : au moins un objectif de marche/coffres, toujours réalisable.

## 5. Modèle de données proposé

### 5.1 Exploits

- Définition immuable : identifiant, catégorie, icône, clés de texte, type de critère, cible, caché, ordre.
- État sauvegardé : identifiant → horodatage de déblocage.
- État technique : indicateur de backfill effectué.
- Les progrès ne sont pas stockés : ils se recalculent depuis les compteurs, sauf pour les événements ponctuels qui nécessitent un drapeau.

### 5.2 Serments

- Définition immuable : identifiant, famille, icône, clés de texte, type de cible, cible de base, facteur d'échelle, palier minimal, récompense.
- État sauvegardé :
  - date du jour ;
  - liste des 3 serments sélectionnés ;
  - pour chacun : cible figée, progression, état réclamé ;
  - `previousOathIds` (3 identifiants de la veille) pour l'anti-répétition ;
  - `perfectDayCounted` pour ne compter la journée parfaite qu'une fois.
- Migration : reprendre les trois anciens serments du jour comme sélection initiale, puis basculer sur le nouveau modèle. Un bump de sauvegarde **v13** est retenu pour cette partie, mutualisé avec le champ des exploits.

## 6. Plan d'implémentation

### Phase 1 — Spécification et définitions

**État : terminée.** La spécification détaillée est dans [`docs/achievements-spec.md`](achievements-spec.md).

- [x] Liste des 120 exploits : identifiants, catégories, titres FR/EN, conditions, cibles.
- [x] Liste des 24 serments : familles, cibles, échelle, éligibilité, récompenses.
- [x] Règles de tirage quotidien et de diversité.
- [x] Compteurs et drapeaux à ajouter.
- [x] 7 clés d'icônes proposées (`ach/floor`, `ach/combat`, `ach/loot`, `ach/explore`, `ach/oath`, `ach/secret`, `ach/capstone`).
- [x] Validation éditoriale finale des textes FR/EN.
- [x] Production des icônes finales (`assets/ach/*.png`).

### Phase 2 — Moteur des exploits

**État : terminée (03/12/2026).**

- Ajouter les définitions et l'état persisté.
- Implémenter l'évaluation centralisée et le backfill.
- Ajouter les drapeaux d'événements ponctuels.
- Ajouter le toast et l'entrée de journal.

### Phase 3 — Interface des exploits

**État : terminée (03/12/2026).**

- Remplacer la carte actuelle par la carte « derniers exploits ».
- Créer la popup scrollable avec filtres et progression.
- Ajouter les états vides, les secrets et l'accessibilité.
- Vérifier les performances avec 120 lignes.

### Phase 4 — Moteur des serments

**État : terminée (03/12/2026).**

- Remplacer les trois champs fixes par une liste de serments sélectionnés.
- Ajouter les compteurs journaliers manquants.
- Implémenter le tirage déterministe, la diversité et l'anti-répétition.
- Adapter `checkOaths` et les récompenses.

Implémentation : `engine/OathEngine.kt` (24 définitions, 8 familles, éligibilité,
échelle par bande, tirage déterministe, anti-répétition), compteurs journaliers
dans `GameState`, récompenses et rencontre garantie dans `GameEngine`.

### Phase 5 — Interface des serments

**État : terminée (03/12/2026).**

- Rendre `OathsCard` dynamique : trois lignes issues de la sélection du jour.
- Afficher famille, cible, progression et récompense.
- Vérifier les jours où le pool éligible est réduit.

### Phase 6 — Écran de fin (palier 500)

**État : terminée (03/12/2026).**

**Objectif** : intégrer les exploits au bilan final, à côté des statistiques de fin de jeu, sans dupliquer la logique de déblocage.

**Données**

- Étendre `EndingSummary` avec :
  - total d'exploits débloqués et total disponible (120) ;
  - pourcentage de complétion ;
  - compteurs par catégorie (`x / y`) ;
  - liste des exploits débloqués avec leur date, ou la mention « acquis avant le suivi » pour les backfills ;
  - liste des 12 capstones et de leur état.
- Réutiliser les définitions et l'état persisté des exploits ; l'écran de fin ne recalcule pas les critères à sa façon.
- Les statistiques existantes restent la base du bilan : jours, pas, paliers, ennemis, gardiens, or, éclats, rations, sets, créatures et gardiens découverts.

**Écran de fin**

- Ajouter une carte **EXPLOITS** après les collections et les jalons, comme dernier chapitre du bilan.
- En-tête : `x / 120`, pourcentage et barre de progression globale.
- Répartition par catégorie : nom, `x / y`, mini-barre.
- Capstones : les 12 grands objectifs, avec coche ou cadenas.
- Liste des exploits **débloqués**, groupés par catégorie, en lignes compactes : icône, titre, date ou « acquis avant le suivi ».
- Les exploits non débloqués ne sont pas listés en entier sur l'écran final : un compteur par catégorie suffit. Un bouton **« Voir tous les exploits »** ouvre la popup complète avec critères et progression.
- Si aucun exploit n'est débloqué : « Aucun exploit pour l'instant ».
- Garder le scroll vertical existant ; ne pas imbriquer une seconde liste scrollable dans l'écran.
- Les secrets non débloqués restent `???` sur l'écran final.

**Export HTML**

- Ajouter une section **Exploits** au rapport HTML exporté :
  - résumé `x / 120` et pourcentage ;
  - tableau par catégorie ;
  - liste complète des exploits, débloqués avec date et non débloqués avec critère ;
  - capstones ;
  - secrets non débloqués masqués en `???`.
- L'export est le document complet : il peut contenir les 120 lignes, contrairement à l'écran qui reste synthétique.
- Vérifier l'échappement HTML des titres, critères et dates.
- Conserver les statistiques de fin de jeu existantes dans le même rapport.

**Cas limites**

- Écran de fin rouvert depuis le journal ou après une fin de partie : les dates et le total restent stables.
- Backfill : les anciens exploits ne doivent pas être présentés comme débloqués le jour de la mise à jour.
- 0 / 120 et 120 / 120 doivent avoir un rendu propre.
- Noms longs FR/EN : retour à la ligne sans casser les lignes de statistiques.
- Les 120 lignes de l'export HTML doivent rester lisibles à l'impression.

**Tests**

- `EndingSummary` : total, pourcentage, somme des catégories = 120.
- Rapport HTML : présence du total, des titres débloqués, des critères verrouillés, des dates et des capstones.
- Échappement HTML et caractères accentués.
- FR/EN.
- Backfill affiché « acquis avant le suivi ».
- Secrets masqués sur l'écran et dans l'export.
- Cas 0 / 120 et 120 / 120.
- Vérification visuelle de la carte sur un écran de téléphone.

### Phase 7 — Migration et tests

**État : terminée (03/12/2026).**

- Migration des anciens serments et backfill des exploits.
- Tests unitaires : déblocage unique, dates, backfill, secrets, progression.
- Tests des serments : 3 distincts, diversité, déterminisme, anti-répétition, éligibilité.
- Simulation de 60 jours : distribution des serments, aucun jour impossible, courbe de complétion des exploits.
- Tests de l'écran de fin et de l'export HTML.
- Mise à jour du manuel et du guide si les écrans changent.

Couverture : `OathEngineTest` (24 définitions, déterminisme, diversité,
anti-répétition, échelle, éligibilité, migration JSON v12, simulation 60 jours),
`AchievementsTest` (déblocage, backfill, secrets, dates, journées parfaites),
`EndingTest` (totaux, catégories, capstones, lignes HTML et échappement).
Manuel FR/EN et spécifications fonctionnelles mis à jour.

Les **7 visuels d'icônes** (`ach/floor`, `ach/combat`, `ach/loot`, `ach/explore`,
`ach/oath`, `ach/secret`, `ach/capstone`) sont produits dans
`assets/ach/*.png` et affichés dans la popup des exploits et le bilan de fin.

## 7. Décisions validées

1. **120 exploits.**
2. **24 serments** dans le pool, 3 tirés par jour.
3. Exploits **purement cosmétiques** : aucun bonus de puissance, aucun objet, aucun or. Le compteur, les titres et la collection suffisent.
4. **Backfill des exploits** pour les sauvegardes existantes : oui. Les exploits déjà remplis sont débloqués silencieusement avec la mention « acquis avant le suivi » ; les nouveaux reçoivent une date réelle.
5. **Sauvegarde v13** : oui, pour les serments en liste et le suivi des exploits.
6. **Méta-exploit « 100 % des exploits »** : inclus par défaut comme capstone caché. Il peut être retiré si la frustration des derniers exploits manquants est jugée trop forte.

## 8. Critères de réussite

- Le joueur voit immédiatement ses 3 derniers exploits et son total.
- La popup permet de comprendre un exploit non réalisé et sa progression.
- Un exploit ne se débloque qu'une fois et sa date reste stable.
- Les 3 serments du jour sont variés, distincts, réalisables et ne se rerollent pas.
- L'écran de fin du palier 500 affiche le total, la répartition par catégorie et les exploits acquis à côté des statistiques de fin de jeu.
- L'export HTML contient la liste complète des exploits, y compris les critères des non débloqués, avec les dates fiables.
- Un joueur qui joue 2 mois rencontre une bonne partie des serments et progresse vers 120 exploits sans que la liste devienne un mur de grind.
