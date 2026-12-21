# La Marche des Âmes — Glossaire

Vocabulaire partagé pour l'analyse de l'équilibrage et de l'interface du jeu.

## Langage

**Tentative de gardien** :
Chaque engagement contre un gardien, qu'il se termine par une victoire ou par une défaite.
_Avoid_: combat de gardien (pour parler du coût par essai)

**Défaite en chaîne** :
Suite de défaites consécutives contre le même gardien sans victoire intermédiaire.
_Avoid_: retry, boucle de repli

**Consommable** :
Objet utilisé en combat pour soigner ou se renforcer : potion, élixir, herbe ou buff.
_Avoid_: potion (pour désigner l'ensemble des consommables)

**Sort** :
Capacité de gardien payée en pas de marche (Givre, Brasier, Châtiment). Un **sort** est une alternative à l'usage de **consommables**, pas une taxe qui s'ajoute à leur budget.
_Avoid_: potion de pas

**Pression de consommables par tentative** :
Quantité de **consommables** utilisés lors d'une **tentative de gardien**, mesurée par tentative et non par victoire.
_Avoid_: puits à potions, coût en potions

**Budget de consommables** :
Cible de **pression de consommables par tentative** : au plus deux **consommables** par tentative, moyenne inférieure ou égale à 1,3, et au moins un tiers des victoires de gardien obtenues avec 0 ou 1 **consommable**.
_Avoid_: limite de potions (ce n'est pas un plafond dur en combat)

**Ressenti de référence** :
Niveau de challenge des gardiens de la partie release récente : environ 85 à 92 % de victoires, temps de combat de 15 à 20 secondes, 15 à 35 % de PV restants, défaites rares et **budget de consommables** respecté.
_Avoid_: cible simulateur 70–85 % (elle ne prime pas sur ce ressenti)

**Mur bloquant** :
Situation qui empêche la progression dans des conditions normales : plus de trois défaites consécutives contre un même gardien, plus de deux **consommables** utilisés de façon répétée par **tentative de gardien**, plus de 24 heures de blocage à 10 000 pas par jour, ou consommation de **consommables** supérieure à leur revenu sur 7 jours.
_Avoid_: difficulté (une difficulté surmontable n'est pas un mur)

**Stat gaspillée** :
Part d'une statistique d'équipement ou de set qui dépasse un cap global ou un plancher effectif et ne produit donc plus d'effet en combat.
_Avoid_: surcap, overcap

**Stuff équilibré** :
Équipement dont le résultat combine attaque, survie et soutien sans **stat gaspillée**, en tenant compte des effets, des sets et des caps globaux.
_Avoid_: meilleur objet par emplacement (ce n'est qu'un score local)

**Auto-optimisation** :
Mode automatique qui gère l'équipement, les fusions, les améliorations, le camp et les réserves du joueur à partir du build résultant.
_Avoid_: auto-equip (l'auto-optimisation couvre aussi les réserves et les achats)

**Auto-fusion** :
Mécanisme automatique de l'**Auto-optimisation** qui fusionne les doublons éligibles de l'**Inventaire** et du **Coffre de camp**.
_Avoid_: fusion automatique

## Interface

**Inventaire** :
Écran ou onglet de gestion complet regroupant l'**Équipement** et les **Consommables**, accessible dans le tableau de bord et en plein écran.
_Avoid_: sac (pour désigner l'inventaire complet)

**Équipement** :
Section de l'**Inventaire** regroupant les six emplacements équipés, les objets non équipés et le **Coffre de camp**.
_Avoid_: stuff (pour désigner la section), sac

**Coffre de camp** :
Réserve d'objets hors de l'**Inventaire**, alimentée par les débordements de butin et les envois du joueur.
_Avoid_: stash, entrepôt, banque

**Valorisation du coffre** :
Ensemble des actions manuelles qui transforment les objets du **Coffre de camp** en valeur exploitable : fusion des doublons, vente et démontage.
_Avoid_: vider le coffre (pour l'ensemble fusion + vente + démontage), trier le coffre

**Doublon de set** :
Pièce d'ensemble qui partage son ensemble et son emplacement avec une autre pièce du même ensemble ; une seule pièce par couple (ensemble, emplacement) est conservée.
_Avoid_: doublon d'ensemble, pièce en double

**Sac** :
Accès rapide du HUD aux **Consommables**, qui ouvre l'**Inventaire** directement sur l'onglet Consommables.
_Avoid_: inventaire (pour désigner le bouton SAC)

**Onboarding** :
Parcours de premier lancement qui présente la boucle et les grandes décisions avant l'entrée dans le jeu. Il ne se termine que par son action finale ou par Passer.
_Avoid_: tutoriel, intro

**Capsule contextuelle** :
Aide courte et interruptive affichée à la première occurrence d'une mécanique dans une partie active sur l'appareil, une seule fois par mécanique et par partie ; une nouvelle partie ou un import réinitialise ce suivi. Tant qu'elle est affichée, elle bloque les interactions avec l'écran sous-jacent et gèle la simulation jusqu'à validation.
_Avoid_: popup tutoriel, astuce

**Invitation à revoir l'onboarding** :
Proposition unique et non bloquante, faite une seule fois à un joueur existant au lancement qui suit une mise à jour, de suivre le nouvel **Onboarding**. Refusée, elle ne revient plus.
_Avoid_: relance d'onboarding, tutoriel forcé

**Mode révision** :
Déroulé de l'**Onboarding** demandé par un joueur qui l'a déjà terminé, sans modification de sa partie ni réactivation des **Capsules contextuelles**.
_Avoid_: rejeu, replay
