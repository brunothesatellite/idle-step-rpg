# Consommables — La Marche des Âmes

Les consommables se ramassent sur les monstres et dans les coffres. Ils s'utilisent
depuis l'onglet **Consommables** de l'**Inventaire** (tableau de bord ou écran
plein écran **INVENTAIRE**), ou directement avec le bouton **SAC** du HUD, qui
ouvre l'inventaire sur l'onglet Consommables. Au camp, le bouton **POTIONS**
ouvre aussi l'inventaire sur l'onglet Consommables, par-dessus le camp.

## Soins et ferveur (camp et exploration)

| Icône | Nom | Rareté | Effet | Valeur |
|---|---|---|---|---|
| Potion rouge | **Potion de soin** | Commun | Rend 30 % des PV max. | 30 or |
| Herbe | **Herbe de lune** | Commun | Rend 12 % des PV et 6 ferveur. | 35 or |
| Champignon orange | **Champignon de braise** | Inhabituel | Rend 20 ferveur. | 40 or |
| Fiole bleue | **Élixir du veilleur** | Rare | Restaure tous les PV. | 120 or |
| Pain | **Pain de route** | Commun | Rend 20 % des PV et 1 ration. | 25 or |
| Viande | **Viande séchée** | Commun | Rend 25 % des PV et 1 ration. | 30 or |

## Combat (uniquement pendant un combat)

| Icône | Nom | Rareté | Effet | Valeur |
|---|---|---|---|---|
| Orbe rouge | **Fiole de rage** | Inhabituel | ATQ +50 %, dégâts subis +30 % pendant 20 s. | 60 or |
| Bouclier | **Écorce de fer** | Inhabituel | Dégâts subis −40 % pendant 20 s. | 65 or |
| Éclair | **Poudre d'assaut** | Inhabituel | VIT +60 % (ou ATQ +12 % si VIT au maximum) pendant 15 s. | 60 or |
| Bombe | **Bombe de feu** | Rare | Inflige 12 % des PV max de l'ennemi (minimum 2× votre ATQ). | 150 or |
| Potion violette | **Élixir de vampire** | Rare | 20 % des dégâts rendus en PV pendant 30 s. | 110 or |
| Parchemin | **Parchemin critique** | Rare | Dégâts critiques +30 % pendant 15 s. | 95 or |
| Champignon rouge | **Champignon berserk** | Rare | ATQ +80 %, mais dégâts subis +30 % pendant 15 s. | 100 or |
| Potion | **Potion d'assaut** | Rare | VIT +60 % (ou ATQ +15 % si VIT au maximum) pendant 20 s. | 75 or |
| Potion | **Potion de force** | Inhabituel | ATQ +40 %, mais dégâts subis +20 % pendant 20 s. | 65 or |
| Potion | **Potion de régénération** | Rare | Régénération 1,5 % PV max/s pendant 20 s. | 90 or |

## Recharges et pression

- **Soins instantanés** (Potion de soin, Herbe de lune, Élixir du veilleur,
  Pain de route, Viande séchée) : recharge globale de **3 s**.
- **Élixir du veilleur** : recharge de **15 s**.
- **Buffs** (rage, écorce, VIT, critique, vol de vie, régénération) : **aucune
  recharge**, mais ils ne se cumulent pas ; un second usage rafraîchit la durée.
- **Horloge de jeu** : les durées des buffs et les recharges de soin suivent
  l'horloge de jeu (gelées pendant la pause, le camp, l'inventaire, les
  réglages, les overlays et l'arrière-plan ; avancées du temps simulé en
  absence). Voir `règles.md` section 4.4 bis.
- Sous **pression** de gardien, le heal cut passif peut monter à 75 %, mais le
  soin des potions manuelles est **plafonné à -40 %** : une Potion de soin rend
  **18 %** des PV max au palier 2, l'Élixir **60 %**. Les soins passifs peuvent
  être verrouillés 3 s après une capacité ou une onde.

## Où les trouver

- **Monstres normaux** : 18 % de chance, 1 objet.
- **Gardiens** : 1 à 2 objets garantis, meilleure chance de rareté.
- **Coffres** : 1 objet (bois), 1 à 2 (fer), 2 à 3 (runique).
- **Départ** : 2 potions de soin et 1 herbe de lune.

## Affichage

- Les **rations** sont visibles dans la carte **RESSOURCES** de l'onglet Stats
  (`RATIONS 3 / 24`), dans l'en-tête et dans le camp.
- Les **buffs actifs** apparaissent à droite de la scène avec leur compte à rebours
  (`RAGE 18s`, `ÉCORCE 12s`).
- Le bouton **SAC** du HUD affiche le nombre total de consommables (`×N`, ou
  « vide » s'il n'y en a pas) ; l'onglet **Consommables** de l'inventaire reprend
  ce total (`Consommables (N)`) et l'écran plein écran affiche le nombre d'objets
  et d'effets actifs.

## Fichiers

Icônes : `assets/item/cons_*.png` et `android/app/src/main/assets/item/cons_*.png`.
Génération : `tools/generate_consumable_icons.ps1`.
