# DungeonStep - La Marche des Âmes v0.29.0

> 120 exploits à collectionner et 24 serments qui changent chaque jour.

## Exploits

- **120 hauts faits** répartis en six catégories : Marche, Combat, Butin, Exploration, Serments et Défis.
- Carte « derniers exploits » sur l'onglet Stats, avec total et progression globale.
- Popup complète : filtres par catégorie et par état, critères détaillés, progression et dates.
- **12 grands objectifs** (capstones) et six secrets masqués en `???` tant qu'ils ne sont pas découverts.
- Exploits **purement cosmétiques** : aucun bonus de puissance, aucun objet, aucun or.
- Les sauvegardes existantes sont rétro-remplies avec la mention **« acquis avant le suivi »**.
- Toast et entrée de journal à chaque déblocage.

## Serments du jour

- **24 serments** dans huit familles : marche, distance, gardiens, Chasse, coffres, forge, camp et rencontres.
- **3 serments tirés chaque jour**, dans trois familles différentes, dont au moins une marche ou un coffre.
- Cibles et récompenses figées pour la journée ; certains serments de marche et d'or s'adaptent au palier.
- Le trio de la veille n'est jamais répété exactement.
- Un serment de rencontre garantit une rencontre spéciale dans la journée.
- Progression et réclamation persistantes ; la carte de l'onglet Stats affiche les trois serments réels.

## Écran de fin et export

- Nouvelle carte **EXPLOITS** dans le bilan du palier 500 : total, pourcentage, catégories, grands objectifs, exploits débloqués et dates.
- Bouton pour ouvrir la popup complète depuis la fin.
- **Rapport HTML** enrichi : les 120 exploits, critères, dates, capstones et secrets masqués, en plus des statistiques existantes.

## Récompenses scalées

- L'or des coffres, l'XP de l'autel, les offrandes de la statue, les paris, le marchand errant, l'or des serments et des annexes suivent désormais le palier.
- Les plafonds d'éclats et de rations restent **inchangés** ; ces ressources ne servent pas de monnaie de scaling.
- Les consommables de coffre peuvent être plus rares et plus nombreux à haut palier.
- Le bonus plat de fusion suit le palier.

## Performances et interface

- La popup des exploits met le jeu en pause et utilise un instantané figé : plus de saccades au défilement.
- Le journal met en cache les noms de créatures et le filtre courant.
- Nouvelles **icônes pixel-art** pour les catégories d'exploits.
- Les clics ne traversent plus les popups Exploits, Codex, Onboarding et les transitions de biome.
- Nouvelle installation : la taille du texte est réglée par défaut sur **« Très grand »**. Les joueurs existants conservent leur réglage.

## Données et compatibilité

- **Sauvegarde v13** : migration automatique depuis la v12, sans perte des serments du jour déjà réclamés.
- Les anciens exploits remplis sont datés « acquis avant le suivi » ; les nouveaux reçoivent une date réelle.
- **281 tests** unitaires, lint Android OK.
- Manuel FR/EN et spécifications fonctionnelles mis à jour.

## Installation

- **APK** : `La-Marche-des-Ames-v0.29.0.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.29.0.aab` pour la distribution Play.
- SHA-256 APK : 519a4a8a55f9fc63b8fb63c4c8b00aded8c88727f2b81b50177c50b0e2df363a
- SHA-256 AAB : 91d3577d5e790d255c77b4d573706e7d064e179f66ef4fc6b05b1edfb7ffdea8
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## English summary

v0.29.0 adds 120 cosmetic feats with a filterable popup, progress, criteria and dates, plus 12 capstones and hidden secrets. Existing saves are backfilled with an “earned before tracking” label. Daily oaths now draw 3 of 24 definitions from 8 families, with deterministic selection, anti-repeat, floor-scaled targets and a guaranteed encounter when the encounter oath is drawn. The floor 500 summary and the HTML report include the feat collection. Save v13 migrates automatically. New installs default to the "Very large" text size; existing players keep their setting. Flat rewards now scale with floor (chest gold, altar XP, statue, bets, wandering merchant, oath and annex gold) while shard and ration caps stay unchanged. 281 unit tests, green lint. SHA-256 APK : 519a4a8a55f9fc63b8fb63c4c8b00aded8c88727f2b81b50177c50b0e2df363a.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
