# Propositions — améliorations de camp à haut niveau

> Analyse au 8 décembre 2026, version 0.34.2.
> Aucune de ces propositions n'est implémentée à ce jour.

## Contexte

Le camp propose trois améliorations :

- **Lame affûtée** : +1,5 % ATQ par niveau ;
- **Souffle ancien** : +1,5 % PV par niveau ;
- **Pas vifs** : +1 % VIT par niveau.

Plafonds actuels :

- 30 niveaux jusqu'au palier 100 ;
- 60 niveaux à partir du palier 101.

Le problème vient de `Pas vifs` : la VIT est plafonnée à **4,00** dans `statsOf()`. Au-delà, les niveaux n'ont plus aucun effet. L'intervalle d'attaque est lui aussi plafonné à **180 ms** à 100 ferveur, ce qui rend la VIT supplémentaire inutile dans les combats à haute ferveur.

Le correctif du choix 1 est déjà appliqué (commit `5ca5c3d`) :

- `maxUsefulSwift(state)` calcule le dernier niveau utile ;
- `campUpgradeMaxLevel(state, key)` centralise le plafond réel ;
- l'interface affiche **MAX VIT** ;
- les barres de progression sont proportionnelles au plafond réel ;
- les niveaux déjà achetés sont conservés, sans remboursement automatique.

## Ce que disent les simulations

Avec `tools/equilibrage/progression_sim_500.py` :

| Profil | Camp final au palier 500 | ATQ | PV | VIT | Crit | Dégâts crit. | Dégâts gardiens | DR |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| Normal | 12 / 12 / 12 | 12 872 | 46 057 | 4,00 | 75 % | 80 % | 50 % | 20 % |
| Optimisé | 25 / 25 / 25 | 11 876 | 43 493 | 4,00 | 75 % | 100 % | 50 % | 13 % |
| Hyper-optimisé | 53 / 59 / 43 | 25 205 | 42 774 | 4,00 | 75 % | 100 % | 50 % | 0 % |

Constats :

- le plafond de camp 60 n'est **pas atteint** par le profil hyper au palier 500 ;
- la critique, les dégâts critiques et les dégâts gardiens sont déjà aux plafonds ;
- la réduction de dégâts garde de la marge (max 40 %) ;
- le facteur limitant des niveaux de camp tardifs est **l'or**, pas le plafond.

## Propositions

### 1. Entretien du camp — priorité recommandée

**Effet :** réduit le coût des améliorations de camp.

```text
coût effectif = coût normal × (1 − 0,005 × niveau Entretien)
```

- **Plafond :** −20 % (40 niveaux).
- **Déblocage :** palier 101, éventuellement palier 201.
- **Risque :** faible.
- **Pourquoi :** ne donne aucune statistique de combat directe ; rend les niveaux 31–60 réellement atteignables malgré la montée du facteur de palier (`0,04 × palier`).
- **À vérifier :** ne raccourcit pas trop la course au camp 60. Comparer les jours de progression et le camp final avec et sans.

### 2. Garde du veilleur — recyclage de `Pas vifs`

**Effet :** après le plafond VIT utile, chaque niveau de `Pas vifs` donne de la réduction de dégâts.

- **Bonus :** +0,2 % DR par niveau au-delà du cap VIT.
- **Plafond :** +8 % DR.
- **Risque :** modéré.
- **Pourquoi :** la DR a de la marge (0–20 % observés, plafond 40 %), et la VIT ne peut plus progresser.
- **À vérifier :** les gardiens 100/500 et la pression ; une DR trop élevée peut annuler une partie du pack Gardiens 2.0.

### 3. Bourse du pèlerin

**Effet :** augmente l'or gagné.

- **Bonus :** +1 % or par niveau.
- **Plafond :** +20 %.
- **Risque :** faible à modéré.
- **Pourquoi :** l'or est le vrai frein des achats de camp tardifs.
- **À vérifier :** l'inflation d'or profite aussi aux coffres, fusions et rerolls ; mesurer l'effet sur les jours de progression.

### 4. Mémoire des âmes

**Effet :** augmente l'XP gagnée.

- **Bonus :** +0,5 % XP par niveau.
- **Plafond :** +10 %.
- **Risque :** faible.
- **Pourquoi :** adoucit la courbe de niveau après 100 sans toucher aux combats.
- **À vérifier :** le niveau médian au 500 (actuellement 186–191) et le niveau 100 atteint plus tôt.

### 5. Coffre du camp

**Effet :** améliore la qualité du butin des coffres.

- **Bonus :** +0,5 % de chance de rareté supérieure par niveau.
- **Plafond :** +5 %.
- **Risque :** faible.
- **Pourquoi :** améliore la progression de l'équipement sans modifier les statistiques du héros.
- **À vérifier :** la fréquence des épiques/légendaires et l'effet sur les fusions.

### 6. Élan du veilleur

**Effet :** le premier coup de chaque combat inflige plus de dégâts.

- **Bonus :** +1 % dégâts du premier coup par niveau.
- **Plafond :** +10 %.
- **Risque :** modéré.
- **Pourquoi :** créatif et lisible, sans augmentation continue de la puissance.
- **À vérifier :** les combats courts et les gardiens ; un bonus de premier coup peut raccourcir artificiellement les murs.

### 7. Seconde chance

**Effet :** une fois par jour, le héros survit à un coup fatal avec 1 PV.

- **Plafond :** 1 fois par jour.
- **Risque :** élevé.
- **Pourquoi :** très satisfaisant pour un joueur, mais peut trivialiser un gardien difficile.
- **À vérifier :** ne pas cumuler avec les potions ou l'élixir ; limiter aux combats normaux, ou exclure les gardiens.

## Recommandation

1. **Entretien du camp** en premier : il répond directement au problème « améliorations possibles à haut niveau » sans ajouter de puissance de combat.
2. **Garde du veilleur** ensuite, si tu veux que `Pas vifs` reste une troisième carte active : plafond +8 % DR.
3. **Bourse** ou **Mémoire** en troisième option, selon que tu veux accélérer l'or ou l'XP.

## À éviter

- **Monter `VIT_CAP`** : la VIT 4,00 touche déjà le plancher d'intervalle de 180 ms à 100 ferveur.
- **Ajouter critique / dégâts critiques / dégâts gardiens** : déjà aux plafonds dans les simulations.
- **Ajouter de l'ATQ/PV bruts** : le plafond 60 n'est déjà pas atteint au palier 500 ; ce serait du power creep inutile.
- **Cumuler plusieurs propositions** sans simulation : l'effet combiné peut dépasser le budget de puissance.

## Méthode de validation

Pour chaque proposition :

1. ajouter un paramètre temporaire dans `progression_sim_500.py` ;
2. comparer les profils normal / optimisé / hyper à 5 000, 8 000 et 15 000 pas/jour ;
3. vérifier le nombre de runs terminés, les jours médians, les replis et le camp final ;
4. vérifier les gardiens 100 et 500 ;
5. ne retenir que les changements qui gardent les profils actifs faisables sans supprimer les murs structurants.
