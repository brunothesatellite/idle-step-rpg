# Analyse de progression 500 paliers — 48 biomes, 8 annexes, 20 proies

> **Mise à jour Gardiens 2.0** : le modèle de combat fidèle (pression, ondes,
> heal cut, cooldowns, extension) est dans
> [`analyse-progression-500-faithful.md`](analyse-progression-500-faithful.md).

> Simulation étendue du projet « 500 paliers » : 8 biomes actuels (1-100), 40 nouveaux biomes (101-500), 8 annexes optionnelles et 20 proies errantes.
> Outil : `tools/equilibrage/progression_sim_500.py` (courbes actuelles) et `progression_sim_500_tuned.py` (courbe d'extension validée).
> **Statut : Lot 1 implémenté** dans `Balance.kt`, `Model.kt` et `GameEngine.kt` (multiplicateurs d'arc, caps, XP après 100). Le contenu des paliers 101-500 reste à brancher (Lot 2).

## 1. Structure simulée

- 48 biomes principaux : 8 actuels (Cryptes → Trône, avec les durées inégales actuelles) + 40 nouveaux de 10 paliers.
- 8 annexes optionnelles de 5 paliers (96 sprites de la réserve).
- 20 proies errantes pour la Chasse (20 sprites restants).
- Codex : **744 entrées**.
- Fin : **palier 500**, L'Âme Première.

## 2. Courbes actuelles étendues telles quelles

8 000 pas/jour, 1 graine :

| Profil | Finis | Palier max | Jours | Niveau | Replis |
|---|---:|---:|---:|---:|---:|
| Passif + auto | 0/1 | 473 | 301,5 | 181 | 9 942 |
| Normal | 0/1 | 411 | 295,7 | 170 | 2 909 |
| Optimisé | 0/1 | 458 | 572,6 | 185 | 13 015 |
| Hyper-optimisé | **1/1** | **501** | 243,9 | 167 | 824 |

**Lecture :** le stuff et le camp saturent vers le palier 100. La courbe de gardien continue de monter, donc seuls les profils qui farment, relancent et optimisent au maximum atteignent 500. Les autres se murrent entre 411 et 473.

## 3. Courbe d'extension validée

Modifications testées :

- **+35 % ATQ/PV par arc de 100 paliers** et **+5 % VIT par arc** ;
- camp max **30 → 60** ;
- cap d'échelle du butin **6 → 12** ;
- niveaux d'item max **20 → 40** ;
- croissance XP **1,09 → 1,045** après le niveau 100.

### 8 000 pas/jour — 3 graines

| Profil | Finis | Jours | Niveau | Replis |
|---|---:|---:|---:|---:|
| Passif + auto | 3/3 | 62,3 | 185 | 245 |
| Normal | 3/3 | 84,8 | 185 | 155 |
| Optimisé | 3/3 | 91,0 | 187 | 48 |
| Hyper-optimisé | 3/3 | 107,7 | 191 | 28 |

### 5 000 et 15 000 pas/jour — 1 graine

| Profil | 5 000 pas/j | 15 000 pas/j |
|---|---:|---:|
| Passif + auto | 102,8 j | 35,4 j |
| Normal | 136,2 j | 47,9 j |
| Optimisé | 149,1 j | 49,6 j |
| Hyper-optimisé | 171,6 j | 57,6 j |

**Tous les profils terminent 500**, avec une fin atteignable entre 35 et 172 jours selon le rythme et le profil.

## 4. Pourquoi l'hyper est plus lent en jours

L'hyper ne va pas plus vite : il sécurise. Il farme davantage, relance les modificateurs et attend une marge élevée avant chaque gardien. En jours calendaires, il termine après le normal et l'optimisé, mais avec beaucoup moins de replis (28 contre 155 et 48).

## 5. Implications d'implémentation

1. **Constantes** : ajouter les multiplicateurs d'arc, relever les caps camp/butin/items, brancher la courbe XP après 100.
2. **Données** : 40 biomes, 40 pools (8+4), 40 règles, 10 sets, décorations, musiques.
3. **Fin de jeu** : `ENDGAME_FINAL_FLOOR = 500`, rampe `ENDGAME_RAMP_START = 81` → 500, boss final adaptatif au palier 500.
4. **Sauvegarde** : nouvelle version (v10) pour les annexes, les proies errantes et les compteurs d'arc.
5. **Annexes** : 8 fosses de 5 paliers, accès camp aux paliers 100/200/300/400.
6. **Chasse** : rotation quotidienne des 20 proies, sans butin/XP/palier, dégâts conservés.
7. **Manuels** : 48 biomes, 8 annexes, 20 proies, 744 entrées de Codex.

## 6. Limites de l'analyse

- Les courbes actuelles n'ont été testées qu'à 8 000 pas/jour et sur 1 graine.
- La courbe d'extension est une **proposition**, pas encore branchée dans le jeu.
- Les 40 nouveaux biomes sont modélisés par les règles existantes/endgame ; leurs règles définitives peuvent déplacer les résultats de quelques jours.
- Les annexes et la Chasse ne sont pas encore simulées comme sources de puissance ; elles sont optionnelles par design.
