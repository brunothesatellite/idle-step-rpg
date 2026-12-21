# Spec — Valorisation manuelle du coffre

> **Statut** : implémentée et couverte par les tests unitaires.
> **Références** : `GLOSSARY.md`, `docs/règles.md` (§7.3, §7.5), `docs/spec-auto-optimisation.md`.
> **Périmètre** : joueur manuel (`autoOptimize = false`), **Coffre de camp** et lisibilité de l'**Inventaire**. Aucun changement de règles de fusion, de butin, de prix, de sauvegarde v15 ni de télémétrie.

## 1. Objectif

Permettre à un joueur manuel de tirer parti du **Coffre de camp** sans activer l'**Auto-optimisation** :

- lire et trier le coffre comme l'inventaire ;
- **fusionner les doublons** depuis l'inventaire et le coffre, avec les mêmes protections que l'**Auto-fusion** ;
- **vendre / démonter** les objets affichés du coffre avec un aperçu chiffré et les garde-fous d'éclats ;
- traiter les **Doublons de set** dans une action dédiée, sans toucher aux pièces uniques.

## 2. Vocabulaire

- **Coffre de camp** : réserve d'objets hors de l'**Inventaire**.
- **Valorisation du coffre** : actions manuelles qui transforment les objets du coffre en valeur exploitable : fusion des doublons, vente, démontage.
- **Doublon de set** : pièce d'ensemble qui partage son ensemble et son emplacement avec une autre pièce du même ensemble ; une seule pièce par couple (ensemble, emplacement) est conservée.
- **Auto-fusion** : mécanisme automatique de l'**Auto-optimisation** ; il reste inchangé et n'est pas activable seul dans ce lot.

## 3. Lisibilité du coffre

Dans le panneau **Coffre de camp** (onglet Inventaire et Inventaire plein écran) :

- **Badges** sur les lignes du coffre :
  - `Fusionnable ×N` si le groupe de fusion du pool **Inventaire + Coffre de camp** (même emplacement, même rareté, même type bouclier, identifiés, non verrouillés, non équipés) permet `N = taille du groupe / 3` trios ;
  - nom d'ensemble pour une pièce de set ;
  - `VERROU`, `NON IDENTIFIÉ`, `Protégé` (EN : `LOCKED`, `UNIDENTIFIED`, `Protected`).
- **Tri** : les chips Score / Rareté / Niveau / Nom / Ensemble s'appliquent aussi à la liste du coffre.
- **Filtre « Fusion »** : utilise le pool Inventaire + Coffre de camp, pas seulement l'inventaire.
- **Pistes de performance** : la liste du coffre est affichée par blocs de 30 objets avec un bouton **« Afficher plus (N restants) »**, afin d'éviter de composer les 250+ lignes du coffre à l'ouverture.
- **En-tête synthèse** : nombre d'objets, sets, hors set, fusions possibles (fusion enchaînée hors sets du coffre seul), valeur de vente du coffre. Exemple sur la sauvegarde de référence : `259 objets · 63 sets · 196 hors set · 81 fusions possibles · 302 674 or de vente`.

## 4. Action « Fusionner les doublons »

- **Emplacement** : rangée d'actions du panneau Coffre de camp ouvert, au-dessus de la liste.
- **Pool** : Inventaire + Coffre de camp.
- **Éligibilité** : identique à l'**Auto-fusion** : identifié, non verrouillé, non équipé, hors ensemble, rareté commune à épique. Même emplacement + rareté + type bouclier pour former un trio.
- **Protections** : comme l'Auto-fusion ; la meilleure pièce d'un groupe de plus de 3 est protégée.
- **Exécution** : tous les trios disponibles enchaînés en une action (raretés intermédiaires comprises), sans quota de 8. Une fusion dont les **3 pièces viennent du coffre** produit son résultat **au coffre** ; une fusion impliquant au moins une pièce de l'inventaire produit son résultat dans l'inventaire. Les déplacements temporaires nécessaires à l'inventaire plein sont restaurés en fin de fusion. L'inventaire ne dépasse jamais 24 objets et n'est pas remplacé par les résultats issus du coffre.
- **Fusion unitaire depuis une fiche d'objet** : utilise le même pool Inventaire + Coffre (même emplacement, rareté, type bouclier, identifiés, non verrouillés, non équipés) ; l'objet ouvert fait partie du trio, complété par les 2 meilleurs autres objets du pool. L'inventaire plein est géré par déplacement temporaire puis restauration.
- **Filtres** : ignorés. La confirmation l'indique explicitement.
- **Aperçu avant confirmation** : nombre de fusions, légendaires produits, ventilation des raretés produites, objets restants (inventaire et coffre), valeur gagnée. Pas de liste exhaustive des objets.
- **Effet** : mutation réelle uniquement après confirmation ; une seule entrée de journal groupée (`Fusion groupée · …`) + toast.
- **Sauvegarde** : la collection, les compteurs de fusion (`maxFusionLevel`, `fusionsToday`) et les règles de `fuseChosen` restent inchangés.

## 5. Action « Vendre / démonter »

- **Portée** : objets **affichés** du coffre selon les filtres actifs (sans filtre = tout le coffre). L'action de confirmation utilise les identifiants affichés au moment de l'ouverture.
- **Protections** : pièces d'ensemble, objets verrouillés, objets non identifiés (exclus de la vente et du démontage en lot).
- **Règle des éclats** : si `shards >= 24`, aucun démontage : tout est vendu. Sinon, choisir un sous-ensemble d'objets à démonter qui **maximise les éclats réellement encaissés après plafond**, puis **minimise l'or de vente sacrifié** ; les autres objets éligibles sont vendus. Cas limite : un objet qui dépasse le plafond est choisi seulement s'il reste la meilleure option ; l'optimisation porte sur les éclats réellement encaissés.
- **Garde-fou fusion** : si la sélection contient des fusions possibles (même calcul que l'en-tête sur les objets affichés), l'aperçu affiche un avertissement et propose **« Fusionner d'abord »** (annule la purge et ouvre la confirmation de fusion), **« Continuer la purge »** ou Annuler.
- **Aperçu avant confirmation** : objets ciblés / éligibles, protégés (sets, verrouillés, non identifiés), ventes et démontages avec ventilation par rareté, or gagné, éclats avant → après, stock au plafond signalé, rappel d'irréversibilité.
- **Effet** : mutation réelle uniquement après confirmation ; une seule entrée de journal groupée (`Coffre purgé · …`) + toast.

## 6. Action « Doublons de sets »

- **Définition** : même ensemble + même emplacement, toutes raretés et noms de base confondus.
- **Meilleure pièce conservée** par couple (ensemble, emplacement) parmi **équipement + inventaire + coffre**, au **score de build** (même évaluation que l'**Auto-optimisation**), départagée par le score de tri puis l'identifiant.
- **Action dédiée** distincte des deux actions globales, qui restent strictement hors sets.
- **Enchaînement** :
  1. fusionner les trios de doublons de sets identifiés, non verrouillés, non équipés, sur le pool Inventaire + Coffre de camp, en protégeant la meilleure pièce de chaque couple ; les règles de fusion existantes s'appliquent (même emplacement, rareté, type bouclier ; le set est conservé par la copie de l'objet) ;
  2. recalculer la meilleure pièce par couple après fusion (une pièce fusionnée participe à la comparaison ; si elle se trouve dans le coffre et n'est pas la meilleure, elle peut être revendue/démontée dans la même action) ;
  3. vendre / démonter les doublons restants **du coffre uniquement**, avec la règle éclats / vente du §5. Les doublons de l'inventaire ne sont pas purgés.
- **Filtres** : ignorés, avec message explicite dans la confirmation.
- **Aperçu avant confirmation** : fusions, raretés produites, valeur gagnée, doublons vendus / démontés, or, éclats avant → après, rappel d'irréversibilité.
- **Effet** : mutation réelle uniquement après confirmation ; une seule entrée de journal groupée (`Doublons de sets · …`) + toast.

## 7. Compatibilité

- Sauvegarde v15 inchangée.
- Télémétrie schéma 8 inchangée.
- Les actions manuelles n'écrivent pas dans les compteurs `auto*` et ne modifient pas les réglages `autoOptimize`.
- Les textes de journal bruts restent en français ; `ContentText` les traduit en anglais à l'affichage.

## 8. Cas de test et critères d'acceptation

1. **Fusion manuelle** : pool inventaire + coffre ; exclut sets, verrouillés, équipés, non identifiés et légendaires ; enchaîne rare → épique → légendaire ; protège la meilleure pièce d'un groupe > 3 ; gère un inventaire plein sans jamais dépasser 24 objets ni remplacer l'inventaire par les résultats du coffre (une fusion 100 % coffre reste au coffre) ; aucune mutation en aperçu ; une seule entrée de journal groupée.
   - **Fusion unitaire** : l'objet ouvert dans la fiche fait partie du trio complété depuis le pool inventaire + coffre, avec restauration des déplacements si l'inventaire est plein.
2. **Purge** : respecte les identifiants affichés ; protège sets / verrouillés / non identifiés ; à 24/24 aucun démontage ; sous le plafond, choisit les objets maximisant les éclats réellement encaissés puis minimisant l'or perdu (y compris dépassement de plafond) ; vend le reste ; journal groupé unique.
3. **Garde-fou fusion** : la purge signale les fusions possibles restantes et un état/action « Fusionner d'abord » est disponible.
4. **Doublons de sets** : même ensemble + emplacement toutes raretés ; protège la meilleure pièce au score de build (départage score de tri puis id) ; fusionne les trios de sets ; ne purge que le coffre ; ne purge pas les doublons de l'inventaire et ne touche pas l'équipement ; la pièce fusionnée participe à la comparaison ; journal groupé unique.
5. **Lisibilité** : badges, tri du coffre, filtre Fusion pool, en-tête synthèse (sur la sauvegarde release : 259 objets, 63 sets, 196 hors set, 81 fusions possibles, 302 674 or).
6. **Non-régression** : les tests existants Auto-fusion / Auto-optimisation / sauvegarde / contenu passent.

## 9. Hors périmètre

- Équipement direct depuis le coffre (échange avec l'équipé) : reporté.
- Case d'auto-fusion indépendante de l'Auto-optimisation : non incluse.
- Écran dédié aux ensembles et gestion des doublons hors coffre : non inclus au-delà de l'action §6.
- Modification des formules de fusion, des valeurs de vente, du plafond d'éclats, des prix ou de l'équilibrage.
