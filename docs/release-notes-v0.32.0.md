# DungeonStep - La Marche des Âmes v0.32.0

> Le coffre et l'inventaire passent aux filtres au doigt, et le Trône reçoit cinq ensembles hauts niveaux jusqu'au 500.

## Filtres sans clavier

- Suppression des deux champs texte : plus de clavier dans l'inventaire ni dans le sélecteur d'ensembles.
- **Filtres de rareté** : Commun, Inhabituel, Rare, Épique, Légendaire.
- **Filtres d'emplacement** : Arme, Tête, Torse, Mains, Bottes, Talisman.
- **Tri par nom** et **tri par ensemble**, en plus de Score, Rareté et Niveau.
- **Sélecteur d'ensemble** unique, groupé en **Base 1–100** et **Extension 101–500**, avec compteurs `découvertes / possédées`.
- Les filtres s'appliquent **à l'inventaire et au coffre de camp**.
- `PRENDRE LES OBJETS AFFICHÉS (N)` ne prend que les objets visibles.

## Coffre de camp

- Le **nom complet de l'ensemble** apparaît sous la rareté : `RARE · BOIS DES ÂMES`.
- Compteur total / affiché quand un filtre est actif.
- État vide clair avec `TOUT AFFICHER`.
- Le bouton de reprise en bloc s'adapte aux objets filtrés.

## Codex des ensembles

- Quatre états distincts : **équipé**, **possédé**, **trouvé puis absent**, **jamais trouvé**.
- Badge **rond rouge barré** sur une pièce découverte mais vendue, démontée ou fusionnée.
- Compteurs par set : `Collection x/6 · Possédées y/6 · Équipées z/6`.
- Légende explicite dans l'onglet Ensembles.

## Cinq sets 101–500

| Set | Bande | Bonus 6 pièces |
|---|---|---|
| **Mangrove** | 101–160 | +12 % VIT, +0,8 PV/s, −4 % dégâts subis |
| **Marée noire** | 161–240 | +12 % PV, +8 % vol de vie, +0,4 PV/s |
| **Prisme** | 241–320 | +6 % crit., +24 % dégâts crit., +4 % ATQ |
| **Zénith** | 321–400 | +12 % ATQ, +16 % dégâts gardiens, +4 % VIT |
| **Éternité** | 401–500 | +12 % ATQ, +12 % PV, +4 % réduction, +6 % dégâts crit. |

Répartition des drops :

- Mangrove : Fosses de vase, Cavernes fongiques
- Marée noire : Hauts-fonds, Cathédrale des marées
- Prisme : Cavernes de cristal, Laboratoire interdit
- Zénith : Ziggurat, Désert de verre
- Éternité : Trône brisé, Trône de l'Ultra

Les bonus restent dans le budget des sets existants : aucun set ne domine strictement un autre, ils changent la forme de la puissance.

## Codex et exploits

- **26 ensembles** au total : 11 de base et 15 d'extension.
- L'exploit secret **« Maître des ensembles »** passe à **26 sets**.
- **438 créatures** et **201 gardiens** restent les cibles du Codex.

## Données et compatibilité

- **Sauvegarde v13 inchangée**, aucune migration.
- Les anciennes découvertes de sets sont conservées ; les nouvelles pièces s'ajoutent à la collection.
- **307 tests** unitaires, lint Android OK, CI et Pages vertes.

## Installation

- **APK GitHub** : `La-Marche-des-Ames-v0.32.0.apk` (Android 14+).
- **AAB Play** : `La-Marche-des-Ames-v0.32.0.aab`.
- SHA-256 APK : `a8180af7345c0f493be1fb15004fefb77ced8960b541fbe74cc9af26764d1c3f`
- SHA-256 AAB : `53cb101759dbe5a823f85e3ae5e93f4b7f363676d27c46fa29707b4c6d3eea60`
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## English summary

v0.32.0 removes the text fields from the inventory and set selector, replacing them with rarity chips, slot filters, Name/Set sorting and a grouped set picker. Filters now apply to both the bag and the camp stash, and the filtered bulk action only takes visible items. The camp stash shows the full set name under rarity. The Sets Codex distinguishes equipped, owned, discovered-but-absent and unknown pieces, with a red slashed badge for pieces sold, dismantled or fused. Five new sets cover floors 101–500: Mangrove, Black Tide, Prism, Zenith and Eternity, with sidegrade bonuses and new drop mappings. The secret "Master of sets" now requires 26 sets. Save v13 is unchanged. 307 unit tests, green lint. SHA-256 APK: `a8180af7345c0f493be1fb15004fefb77ced8960b541fbe74cc9af26764d1c3f`.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
