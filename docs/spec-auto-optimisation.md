# Spec — Auto-optimisation par build et gestion des réserves (Lot 1)

> **Statut** : prête pour implémentation.
> **Références** : `GLOSSARY.md`, `docs/adr/0001-cible-ressenti-gardiens-et-budget-consommables.md`, `docs/plan-equilibrage-consommables.md`, `docs/spec-telemetrie-consommables.md`.
> **Périmètre** : comportement de l'auto-optimisation uniquement (`autoOptimize = true`). Aucun changement des statistiques d'objets, des fusions, des gardiens, des monstres ou des prix.

## 1. Objectif

Remplacer le choix d'équipement « meilleur score d'objet isolé par emplacement » par un choix fondé sur le **build résultant** :

- respecter les caps globaux et la valeur marginale réelle des stats (pas de critique ou de VIT gaspillée) ;
- arbitrer attaque, survie et soutien de façon lisible ;
- prendre en compte les effets et les sets dès 2 pièces ;
- sécuriser les réserves d'or/éclats et les pièces utiles lors des fusions ;
- acheter automatiquement des consommables de soin encadrés par une réserve d'or ;
- rester déterministe, idempotent et sans effet sur les parties où l'auto-optimisation est désactivée.

## 2. Modèle d'évaluation d'un build

### 2.1 État normalisé d'évaluation

Pour comparer des équipements, évaluer un **build candidat** (les 6 emplacements : arme, tête, corps, mains, pieds, talisman) dans un état normalisé :

- niveau, palier, améliorations de camp et ténacité courants ;
- biome et arc courants ;
- sets et effets calculés par les mêmes règles que `statsOf` ;
- **sans buffs temporaires de consommables** ;
- ferveur supposée à **100** pour le calcul d'intervalle (hypothèse conservatrice pour la valeur de VIT et stable pour les comparaisons) ;
- les caps globaux sont appliqués aux statistiques effectives : critique 75 %, VIT 4,0, réduction des dégâts 40 %, vol de vie 25 %, dégâts gardiens 50 %, dégâts critiques 100 %.

Les valeurs brutes avant cap servent uniquement au diagnostic de **stats gaspillées**, pas à gonfler le score.

### 2.2 Agrégats de combat

Pour un build candidat, calculer :

- **Intervalle d'attaque** : `interval_s = max(0,180 ; 1 / (VIT_eff × 1,4))` (en secondes).
- **DPS normal** : `ATQ_eff × (1 + critique_eff/100 × (0,6 + dégâts_critiques_eff)) / interval_s`.
- **DPS gardien** : `DPS normal × (1 + dégâts_gardiens_eff)`.
- **EHP** : `PV_eff / (1 − réduction_eff)`.
- **Soutien passif par seconde** : `min(PV_eff × 0,03 ; DPS gardien × vol_de_vie_eff) + PV_eff × 0,002 + max(0 ; régénération_eff − 0,6) / 3`. Le premier terme représente le budget de vol de vie plafonné à 3 % des PV max par seconde ; le second la régénération de combat de base ; le troisième la régénération additionnelle divisée par 3 en combat.
- **Survie sur un combat de gardien de référence (18 s)** : `survie = EHP + 18 × soutien passif`.

### 2.3 Utilité du build

`Utilité = racine carrée(DPS gardien × survie)`

Cette moyenne géométrique force l'équilibre : un gain de DPS qui effondre la survie, ou l'inverse, ne peut pas l'emporter sur un build plus équilibré. Les stats au-delà de leur cap n'augmentent ni le DPS ni la survie et sont donc naturellement ignorées.

Départage déterministe si deux builds ont une utilité égale à 0,1 % près : d'abord la survie la plus élevée, puis les PV max, puis le DPS gardien, puis le niveau d'objet total, puis l'identifiant d'objet par ordre lexicographique. Ne remplacer un objet que si le gain d'utilité est **strictement supérieur** à ce seuil de 0,1 % (évite les oscillations).

## 3. Algorithme d'équipement (`equipBest` / auto-optimisation)

- L'auto-optimisation est seule à utiliser ce score de build. L'équipement manuel, l'affichage « puissance » et les tris d'inventaire conservent leur comportement actuel sauf mention contraire dans un lot ultérieur.
- **Candidats** : objets identifiés et non verrouillés de l'inventaire (et de l'équipement), hors boucliers. Les boucliers restent un choix manuel : l'auto ne les équipe pas, ne remplace pas un bouclier équipé et ne les compare pas dans le score de build.
- **Recherche** :
  1. évaluer le build courant ;
  2. évaluer chaque remplacement direct d'un emplacement par un objet candidat de même emplacement ;
  3. évaluer en plus les paires de candidats qui complètent un set (deux pièces du même set absentes ou une pièce équipée + une pièce manquante d'un set dès 2 pièces), afin de ne pas refuser la première pièce d'un set utile faute de bonus immédiat ;
  4. retenir le meilleur gain positif d'utilité, appliquer le remplacement, puis recommencer jusqu'à aucun gain positif ou 12 remplacements maximum.
- **Stabilité** : un second appel sans changement d'état ne doit rien remplacer (idempotence).
- **Boucliers** : les candidats boucliers sont exclus ; la logique existante « déjà un bouclier équipé → l'auto ne touche pas mains » est conservée.
- **Objets non identifiés / verrouillés** : jamais candidats. L'identification reste dans la limite de la réserve d'éclats existante.
- **Coffre de camp (stash)** : le retrait global du coffre en début de passage est conservé (sortie du coffre si tout le coffre tient dans l'inventaire libre). En plus, `autoFuseWithStash` calcule les plans de fusion sur le pool **inventaire + coffre** (objets identifiés, non verrouillés, hors set, raretés commune à épique), avec chaînage et un quota de **8 fusions par passage**. Pour compléter un trio, il reprend les objets nécessaires depuis le coffre ; si l'inventaire est plein, il déplace d'abord au coffre le strict minimum d'objets non protégés (identifiés, non verrouillés, non communs, hors trio, hors meilleure pièce de leur emplacement et hors meilleure pièce d'un groupe de plus de 3). En fin de passage, les objets déplacés par la passe sont restaurés en inventaire selon les places disponibles. Les transferts automatiques de l'auto-fusion vers le coffre s'arrêtent quand celui-ci atteint **500 objets**. `AutoOptimizeResult` expose les compteurs `stashOut`, `stashIn` et `stashRestored`. La sauvegarde v15 et la télémétrie schéma 8 sont inchangées.
- **Statistiques de rapport** : après l'optimisation, les champs `statCapsOverflow` du rapport doivent refléter le build équipé (voir `docs/spec-telemetrie-consommables.md`).

## 4. Journal et lisibilité

- À chaque remplacement, écrire une entrée de journal concise et compréhensible : emplacement, nom de l'objet remplacé et du nouveau, et l'écart principal (par exemple « +8 % vol de vie, +6 % survie, −2 % DPS gardien »). Les pourcentages affichés doivent être les variations relatives d'utilité/DPS/survie entre l'ancien et le nouveau build.
- Regrouper les remplacements d'une même passe en une entrée si nécessaire, sans masquer les objets échangés.
- L'objectif est que le joueur en mode manuel comme en mode auto comprenne pourquoi une pièce a été préférée à une autre.

## 5. Fusions et protection des pièces utiles

- Conserver les règles de fusion existantes (3 objets identiques en emplacement et rareté, identifiés, non verrouillés, 90 % de la somme, etc.).
- **Ne jamais fusionner** : un objet équipé, un objet verrouillé, une pièce avec `setName` non vide (règle existante conservée), ni la meilleure pièce de l'emplacement selon l'utilité de build si elle n'est pas du même niveau/rareté que le trio fusionné.
- Lors du choix du trio à fusionner dans un groupe de doublons hors set, protéger la meilleure pièce du groupe (au sens de l'utilité de build pour son emplacement) et faire porter la fusion sur les trois autres si possible. Si le groupe n'en contient que trois, appliquer le comportement existant.
- La protection des sets reste prioritaire sur la fusion automatique ; une pièce de set ne doit jamais être consommée par l'auto.

## 6. Améliorations, camp et réserves

- L'ordre global existant de `autoOptimize` est conservé : retrait du stash → identification → fusions (avec mouvements internes au coffre : reprise du trio, déplacements au coffre puis restauration des objets déplacés en fin de passe) → améliorations des objets équipés → achats de camp → équipement par build → soins automatiques → ouverture de coffre.
- Les réserves existantes (`reserveShards`, `reserveGold`, règle des 3× coût pour le camp) sont conservées.
- L'auto-optimisation ne doit jamais dépenser sous la réserve d'éclats ou d'or existante. Le nouvel achat de consommables est soumis à sa propre réserve définie en 6.1.

### 6.1 Achat automatique de consommables de soin

- **Activation** : uniquement si `autoOptimize = true` **et** `autoHeal = true` (l'achat de soins est une extension du comportement de soin automatique ; il ne modifie pas les profils qui laisseraient `autoHeal` désactivé).
- **Produits et cibles** : `potion_soin` jusqu'à un stock cible de 5 ; `elixir_veilleur` jusqu'à un stock cible de 2. Ne pas acheter d'autres consommables (les buffs offensifs ne sont jamais achetés automatiquement).
- **Prix** : utiliser les prix existants du camp (`campConsumablePrice`) ; aucun changement de prix.
- **Réserve d'or** : n'acheter que si `or − prix ≥ réserve`, avec `réserve = max(policy.reserveGold, 3 × coût de la prochaine amélioration de camp la moins chère non au maximum)`. Si aucun achat de camp n'est possible (niveaux max), utiliser `policy.reserveGold` seul.
- **Rythme** : au plus un achat par type de consommable par passe d'auto-optimisation ; ne pas vider le stock cible en une seule passe si le joueur est en combat (l'auto ne tourne déjà pas en combat de gardien/combat). Ne jamais acheter si le stock est déjà au-dessus de la cible.
- **Comptabilité** : ajouter l'achat au stock de consommables, au journal (« Achat auto · Potion de soin ×1 · −X or »), au compteur `autoConsumableBuys` et aux flux de jour (`consumablesAcquired`, `goldSpentConsumables`) définis dans `docs/spec-telemetrie-consommables.md`.
- **Télémétrie** : `AutoOptimizeResult` expose un champ `consumableBuys` et `BalanceReport.autoConsumableBuys` reflète le cumul.

## 7. Alignement du simulateur

La validation du Lot 1 doit être reproductible dans le simulateur :

- Les profils `passif_auto`, `passif_auto_heal`, `passif_plus`, `passif_auto_game` et `optimise` (mode `smart`) doivent utiliser le même modèle de score de build que celui décrit en 2, ou une approximation explicitement documentée, afin que la simulation mesure bien l'effet du Lot 1 et non l'ancien score isolé.
- `passif_auto_game` reste le profil de référence du ressenti **debug** ; `optimise` reste le témoin **release**.
- Le modèle de coûts de consommables est celui de `docs/spec-telemetrie-consommables.md` (plafond 2 par tentative, stock/revenus).

## 8. Cas de test et critères d'acceptation

1. **Critique gaspillé** : dans un build avec critique déjà au cap 75 %, un objet à +300 % critique sans autre apport ne bat pas un objet à PV/réduction/vol de vie apportant une meilleure utilité de build.
2. **VIT gaspillée** : une paire de bottes donnant +99 % VIT au-delà du plafond effectif perd contre des bottes équivalentes apportant du PV ou de la réduction, si son apport marginal est nul.
3. **Cap atteint** : un objet qui pousse la réduction des dégâts de 30 % à 30 % (au-delà de 40 % max) ne reçoit aucune valeur pour la partie gaspillée.
4. **Set** : avec une pièce d'un set à bonus utile et une seconde pièce du même set dans l'inventaire, l'auto équipe la paire si l'utilité du build augmente, même si la seconde pièce a un score isolé inférieur.
5. **Bouclier** : un bouclier dans l'inventaire n'est jamais équipé par l'auto ; un bouclier déjà équipé n'est jamais remplacé par l'auto.
6. **Déterminisme / idempotence** : deux exécutions consécutives sur le même état donnent le même équipement et la seconde ne produit aucun remplacement.
7. **Fusion** : aucune pièce de set, aucun objet équipé/verrouillé et aucune meilleure pièce protégée n'est consommé par une fusion automatique.
8. **Achat de potions** : avec `autoOptimize=true` et `autoHeal=true`, l'auto achète jusqu'aux cibles uniquement au-dessus de la réserve ; avec `autoHeal=false`, aucun achat ; avec or insuffisant, aucun achat ; les compteurs de flux et le journal sont corrects.
9. **Auto désactivée** : aucune modification d'équipement, de fusion, d'achat ou de journal dans une partie `autoOptimize=false`.
10. **Non-régression** : les profils `passif`, `passif_strict`, `passif_auto`, `passif_auto_heal`, `passif_plus`, `passif_auto_game`, `normal`, `optimise`, `hyper` sont relancés sur la matrice 5k/8k/15k et les résultats sont comparés à la baseline Lot 0 ; aucun profil garanti ne doit régresser en taux de complétion, et les critères du plan (`≤2 consommables`, moyenne `≤1,3`, `≤3` défaites consécutives) sont vérifiés.

## 9. Hors périmètre

- Pas de changement des caps, des formules de stats, des tables de loot, des prix ou des règles de fusion.
- Pas de changement de l'affichage de puissance ni du tri manuel d'inventaire dans ce lot (le brancher sur le score de build pourra être un lot d'interface ultérieur).
- Pas de changement des gardiens, modificateurs, rations ou sorts.
