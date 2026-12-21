# Proposition — enrichir l’écran de fin du palier 500

> Maquette visuelle : [`docs/mockup-ecran-fin.html`](mockup-ecran-fin.html)
> (écran actuel, écran proposé, réglages, rejeu figé et écran plein écran Serments).
> Aucun code de jeu n’est modifié par cette proposition.
> Les décisions issues du grillage sont marquées **[validé]**.

## 1. Intention

L’écran actuel raconte déjà la fin (diorama, titre, épilogue, dossier du héros, télémétrie, gardiens 481–500, équipement, collections, exploits). La proposition transforme les données de la sauvegarde et de la télémétrie en un **bilan de fin plus personnel et plus lisible**, sans refaire le jeu.

Trois principes :

1. **Garder l’émotion d’abord** : scène, titre, sous-titre et épilogue inchangés ; le sprite générique du héros cède la place au **paper doll de Kaelen** avec son équipement de victoire.
2. **Raconter plutôt que diagnostiquer** : « 38 h 00 en combat », « 107 serments tenus », « 92 exploits atteints · 28 restants ».
3. **Ne rien perdre de l’existant** : l’équipement porté reste dans « Butin & reliques » ; les détails s’ouvrent en plein écran au-dessus de l’écran de fin et ramènent à celui-ci sans le fermer.

## 2. Structure de l’écran de fin proposé

| # | Bloc | Contenu | Statut |
|---|---|---|---|
| 1 | **Scène & titre** | Diorama avec paper doll de Kaelen, légende, eyebrow, titre, sous-titre, épilogue | Enrichi |
| 2 | **Dossier du héros** | Niveau, rang, jours, pas ; 6 stats ; rappel « 77 % des exploits · 5/12 grands objectifs » | Enrichi |
| 3 | **La grande traversée** | 6 indicateurs (paliers, biomes, ennemis, gardiens, pas, jours + série active) ; 3 barres de collection (créatures, gardiens au Codex, ensembles) | Fusion Progression + Collections |
| 4 | **Télémétrie de combat** | 3 barres existantes + « Premier essai », « Temps de combat », « Durée moyenne » ; **Carnet de route** (élites, coffres, chasses, rencontres, replis, or amassé) | Enrichi |
| 5 | **Serments** | Total tenus, journées parfaites, série active ; top 3 des serments les plus tenus (× N) ; répartition par famille ; bouton « Voir les 24 serments » | **Nouveau** |
| 6 | **Exploits** | Atteints / restants, progression globale, 6 catégories, **À deux doigts**, grands objectifs, derniers exploits débloqués, bouton « Voir tous les exploits » | Refondu |
| 7 | **Gardiens du Trône · 481–500** | Bandeau de synthèse (6/20 au premier essai, 3 essais pour L’Âme Première), liste compacte repliable | Compacté |
| 8 | **Butin & reliques** | Or gardé / gagné, éclats, rations, légendaires, fusion max, améliorations, camp + panneau **Kaelen au moment de la victoire** + **Équipement porté** en grille 2 colonnes | Fusion Économie + Équipement |
| 9 | **Jalons** | Les 3 jalons actuels | Inchangé |
| 10 | **Actions** | Continuer sans fin, exporter les stats HTML, note de confidentialité | Inchangé pour la première fin ; adapté pour le rejeu |

## 3. Navigation depuis l’écran de fin

### « Voir tous les exploits » **[validé]**

- Ouvre l’écran plein écran **Exploits** existant (`AchievementsOverlay`), rendu **au-dessus** de l’écran de fin.
- La croix ou le Retour ferment uniquement cet écran et reviennent à l’écran de fin, **à la même position de défilement**.
- Ouvert depuis un **rejeu**, l’écran montre **l’état figé de la victoire** (exploits débloqués, dates et progression verrouillée inclus), pas la progression du mode sans fin.
- Ouvrir ce détail ne doit jamais appeler `dismissEnding()` ni mettre `endingPending = false`.

### « Voir les 24 serments » **[validé]**

- **Plein écran** : nouvel écran **Serments**, rendu au-dessus de l’écran de fin.
- Contenu :
  1. **3 indicateurs** : serments tenus, journées parfaites, série active.
  2. **Les plus souvent tenus** : top 3 avec compteurs `× N`.
  3. **Les 24 serments groupés par les 8 familles** (3 par famille), avec compteur individuel `× N` et total de la famille.
  4. Pas de taux de réussite ni de « ratés » : les serments proposés ne sont pas suivis.
- Croix ou Retour → retour à l’écran de fin, scroll conservé.
- Ouvert depuis un rejeu → même écran alimenté par l’instantané figé.

### Point d’attention sur les couches et le Retour **[validé]**

Dans le code actuel, `RouteKind.Achievements` est placé **avant** `RouteKind.Ending` et `RouteKind.EndingPreview` dans l’ordre de rendu. Depuis l’écran de fin, ouvrir les exploits risque donc de les afficher **derrière** l’écran de fin.

À corriger dans l’implémentation :

- rendre les overlays **Exploits** et **Serments** au-dessus de `Ending` / `EndingPreview` (ou en faire des modales rendues après les couches de fin) ;
- donner à ces overlays leur propre gestion du Retour (le `BackHandler` actuel de `EndingOverlay` ne doit pas intercepter le Retour quand un détail est ouvert) ;
- ne fermer l’écran de fin que sur « Continuer sans fin » ou Retour depuis l’écran de fin lui-même.

## 4. Instantané figé et rejeu depuis les réglages

### Principe **[validé]**

Au moment de la victoire sur L’Âme Première, capturer un **instantané complet** du bilan, puis le conserver dans la sauvegarde. Le bouton des réglages rouvre l’écran de fin avec cet instantané, jamais avec l’état courant.

- **Moment de capture** : juste après la résolution complète de la victoire au palier 500 (butin, niveau, serments validés, PV plafonnés), pour correspondre exactement à ce que voit le joueur à la première fin.
- **Périmètre figé** : tout le contenu variable de l’écran de fin et de l’export HTML — héros, stats, jours, télémétrie, carnet de route, collections, économie, équipement copié + paper doll, gardiens 481–500, exploits (y compris le détail nécessaire à l’écran plein écran), serments par famille/serment, date de victoire.
- Le mode sans fin peut modifier l’équipement, les exploits ou les compteurs : le bilan rejoué ne change pas.
- **Détails figés** : Exploits et Serments ouverts depuis un rejeu lisent eux aussi l’instantané.
- **Date** : dans le rejeu, l’en-tête du dossier affiche « Bilan figé · [date] » au lieu de « Sauvegarde v15 ».

### Contenu minimal de l’instantané

Objet sérialisé `endingSnapshot` (ou `EndingSnapshot`) dans `GameState`, versionné, avec par exemple :

- `version`, `capturedAt` (date/heure de la victoire) ;
- héros : niveau, rang, jours figés, pas, stats (`maxHp`, `atk`, `vit`, `crit`, `regen`, `ferveur`) ;
- télémétrie : combats normaux / gardiens, vainqueurs du palier 500, premier essai, temps de combat, durée moyenne, carnet de route ;
- collections : créatures, gardiens au Codex, ensembles ;
- économie et butin : or, or gagné, éclats, rations, légendaires, fusion max, améliorations, camp ;
- **équipement porté copié** (les 6 `Item` au moment de la victoire), utilisé pour la liste ET le paper doll ;
- gardiens 481–500 : palier, nom, victoires, tentatives ;
- exploits : identifiants débloqués + dates, progression verrouillée non secrète, compteurs par catégorie, capstones, presque atteints, derniers débloqués — assez pour rendre l’écran Exploits figé ;
- serments : total, journées parfaites, série, compteurs par serment, et assez pour rendre l’écran Serments figé.

### Boutons de l’écran rejoué **[validé]**

- Bouton principal : **« RETOUR AUX RÉGLAGES »**.
- Bouton secondaire : **« EXPORTER LES STATS · HTML »** — exporte le rapport du bilan figé.
- Croix / Retour Android → retour aux réglages.
- Pas de bouton « Continuer sans fin » : le rejeu ne modifie ni la partie ni `endingPending`.

### Emplacement dans les réglages **[validé]**

Nouvelle section **« Bilan de la Marche »** placée **entre « Inventaire » et « Sauvegarde »**, visible uniquement si `endingSnapshot != null` :

- carte : « Palier 500 · L’Âme Première », date de victoire, « statistiques figées » ;
- bouton : **« REVOIR L’ÉCRAN DE FIN »** ;
- le clic ouvre directement le rejeu ; au retour, on retrouve les réglages à la même position ;
- l’« Aperçu de la fin (debug) » existant reste réservé aux builds debug et ne remplace pas ce bouton.

### Anciennes sauvegardes

- Palier 500 vaincu avant la mise à jour : pas d’instantané rétroactif fiable → section « Bilan de la Marche » masquée.
- Effacer la progression remet l’instantané à zéro.

## 5. Détail des blocs clés

### Serments et anciennes sauvegardes **[validé]**

- **Toujours disponible aujourd’hui** : `state.oathsCompleted`, `state.perfectDays`, `state.streak`, et les exploits de la catégorie `OATH`.
- **À ajouter** : `oathsCompletedById: Map<String, Int>` dans `GameState` (ou la télémétrie), incrémenté dans `GameEngine.checkOaths()` au même moment que `state.oathsCompleted++`.
- **Anciennes sauvegardes** : le total historique, les journées parfaites et la série sont conservés. Le détail par serment ne compte que les réussites **suivies depuis la mise à jour**, avec une note claire.
  - Tant que la map est vide, l’écran plein écran affiche l’historique global et un message explicatif au lieu de 24 lignes à 0.
  - Dès qu’elle contient des entrées, les compteurs par serment sont présentés comme « suivis depuis la mise à jour » ; les totaux de famille affichés sont ceux de cette période suivie.
- **Optionnel** : `oathsOfferedById` pour un taux de réussite par serment. Non nécessaire pour « combien de fois ».

### Exploits atteints / restants

Tout est calculable avec l’existant : `state.achievements`, `Achievements.ALL`, `Achievements.progress(def, state)` et `def.target`.

- **Atteints / restants** : `92 atteints · 28 restants` sur 120, pourcentage global.
- **Par catégorie** : Marche, Combat, Butin, Exploration, Serments, Défis — compteur et barre.
- **À deux doigts** : les 3 exploits restants non secrets ayant le meilleur ratio `progress / target`.
- **Grands objectifs** : les 12 capstones, avec ✓ / ◇ ; les secrets non débloqués restent `???`.
- **Derniers exploits débloqués** : 3 plus récents avec date relative, puis bouton « Voir tous les exploits ».
- Les 28 verrous ne sont pas listés sur l’écran de fin ; le détail complet reste dans l’écran Exploits.

### Télémétrie de combat, premier essai et carnet de route

- Existant : `normalWins/Fights`, `bossWins/Fights`, `bossAttempts[500]`, `bossWinsByFloor[500]`, `combatMs`, `combatCount`.
- **Premier essai [validé]** : définir comme « victoire obtenue sans défaite préalable sur ce palier ».
  - Ajouter un suivi explicite au moment de la première victoire (par ex. `bossFirstTryFloors`) : il reste vrai même si le joueur farme ensuite ce gardien, ce que `bossAttempts[floor] == 1` ne garantit pas.
  - Anciennes sauvegardes : repli approximatif sur `bossAttempts[floor] == 1 && bossWinsByFloor[floor] > 0`, avec la note « repli approximatif sur anciennes sauvegardes ».
- **Temps de combat total** : `combatMs` ; **durée moyenne** : `combatMs / combatCount`.
- **Carnet de route** : `elitesKilled`, `chestsOpened`, `huntsCompleted`, `specialsResolved`, `retreats`, `goldEarned`.
- Données locales, hors farm, sans réseau.

### Équipement porté et paper doll de Kaelen

- L’équipement porté reste dans la carte **« Butin & reliques »**, sous le sous-titre « Équipement porté », avec les 6 emplacements en grille 2 colonnes.
- **Paper doll** : Kaelen est affiché avec son équipement de victoire :
  1. **Dans la scène de fin** : le paper doll remplace le sprite générique `hero/human.png` dans l’aura dorée.
  2. **Dans « Butin & reliques »** : panneau « Kaelen au moment de la victoire » avec le paper doll en plus grand et la mention « Paper doll figé · 6 pièces portées ».
- Le rendu réutilise le pipeline existant `heroLookLayersNew` : base `hero/human_m.png`, puis corps, pieds, tête, mains (masquées si arme à deux mains ou bouclier), arme, talisman ; 315 sprites `hero/items/` déjà présents.
- **À adapter** : extraire une variante `heroLookLayersFor(equipment: List<Item>)` pour rendre depuis l’équipement de l’instantané, pas depuis `state.equipment` courant.
- Si l’instantané est absent ou vide, repli sur le sprite de base.

## 6. Ce qui existe déjà / ce qui serait à ajouter

| Besoin | Source | Statut |
|---|---|---|
| Taux de victoire normaux / gardiens | `telemetry.normal*`, `telemetry.boss*` | Existant |
| Tentatives et victoires du palier 500 | `bossAttempts`, `bossWinsByFloor` | Existant |
| Temps de combat, durée moyenne | `combatMs`, `combatCount` | Existant |
| Premier essai exact | `bossFirstTryFloors` (ou compteur équivalent) + repli `bossAttempts == 1` | **À ajouter**, rétrocompatible |
| Carnet de route | compteurs `GameState` | Existant |
| Collections | `bestiary`, `bossKills`, `setPiecesDiscovered` | Existant |
| Exploits atteints / restants / presque atteints | `achievements`, `Achievements.progress()` | Existant |
| Total serments, journées parfaites, série | `oathsCompleted`, `perfectDays`, `streak` | Existant |
| Nombre de réussites par serment | `oathsCompletedById` | **À ajouter** |
| Taux de réussite par serment (option) | `oathsOfferedById` | **À ajouter, optionnel** |
| Paper doll de Kaelen | `heroLookLayersNew()`, `heroItemSprite()`, sprites `hero/items/` | Existant, à brancher sur l’équipement figé |
| Écran plein écran Serments | nouvelle route + overlay au-dessus de `Ending`, détails figés | **À ajouter** |
| Exploits visibles au-dessus de l’écran de fin | ordre des couches + BackHandler propre | **À corriger** |
| Rejeu figé depuis les réglages | `endingSnapshot` complet + route de rejeu + section « Bilan de la Marche » | **À ajouter** |
| Export HTML du bilan figé | réutiliser `endingReportHtml` sur l’instantané | **À adapter** |

## 7. Libellés et micro-copie validés

- « 92 / 120 · 28 restants » plutôt que « 28 ratés ».
- « À deux doigts » pour les presque atteints.
- « Journées parfaites (3/3) ».
- « 6 / 20 au premier essai » avec la note « Premier essai = victoire sans défaite préalable sur ce palier ».
- « L’Âme Première : 3 essais ».
- Dans les réglages : section « Bilan de la Marche », bouton « REVOIR L’ÉCRAN DE FIN ».
- Dans le rejeu : « Bilan figé · [date] », « RETOUR AUX RÉGLAGES », « EXPORTER LES STATS · HTML ».
- Écran Serments : « Serments tenus », « Journées parfaites », « Série active », « Les plus souvent tenus », « Par famille ».
- Anciennes sauvegardes : « Détail par serment suivi depuis la mise à jour ».
- Secrets non débloqués : `???` conservé.

## 8. Hors périmètre

- Aucun nouvel envoi réseau.
- Aucune modification de l’équilibrage, du combat, des récompenses ou des définitions d’exploits / serments.
- Aucune statistique « à vie » qui n’est pas déjà mesurée : les agrégats limités à 60 jours ou aux 100 derniers combats ne sont pas présentés comme des totaux de partie.
