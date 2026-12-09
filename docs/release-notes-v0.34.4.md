# DungeonStep - La Marche des Âmes v0.34.4

> Le bandeau de scène passe à trois slots : les tags de statut ne glissent plus sous les chips SAC et COFFRE, quelle que soit la taille du texte.

## Bandeau de scène

- Le bandeau haut est désormais une **rangée à trois slots** : boutons à gauche, statut au centre, chips `SAC` et `COFFRE` à droite. Les trois groupes ne se partagent plus la même surface.
- Les tags de statut (`PRESSION`, `RÉCUPÉRATION`, `FORÇAGE DU COFFRE`, phases de gardien…) sont **centrés et contraints à la largeur libre** : plus de texte sous les chips, en portrait comme en paysage.
- Les tags courts restent sur une ligne, les plus longs passent à 2–3 lignes avec une ellipse seulement en dernier recours.
- Les chips `SAC` et `COFFRE` ont un fond **opaque** : le contenu de la scène ne transparaît plus derrière le libellé, le compteur ou le minuteur.
- La barre de progression du coffre passe à **40 dp** en mode compact pour laisser la place aux textes.

## Bandeaux de gardien

- Le bandeau de gardien utilise toute la largeur utile et accepte **deux lignes**, au lieu d'être tronqué.
- Le bandeau compact du paysage n'est plus plafonné à 200 dp ; les noms longs ne sont plus coupés.
- La hauteur du HUD augmente quand deux tags sont empilés ou passent sur plusieurs lignes ; la zone de jeu reste sous le bandeau.

## Données et compatibilité

- **Sauvegarde v13 inchangée**, aucune migration.
- **323 tests** unitaires, lint Android OK, encodage propre.
- Aucun changement de règles, d'équilibrage ou de comportement de jeu : le correctif est limité au HUD.
- Validation sur appareil (Pixel 7a) : **19 captures**, tailles Petit/Normal/Grand/Maximal, FR et EN, portrait et paysage, sans recouvrement.

## Installation

- **APK** : `La-Marche-des-Ames-v0.34.4.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.34.4.aab` pour Play.
- SHA-256 APK : 81048820B1D195B6AED41789F2E32F257BE8DAE41AA66BFA4A85E1BC814A3B7E
- SHA-256 AAB : DBB22EA97B9C6DD4962ED3CDD1E0201BFDAD52707F6B0898D4F34F758618D3CC
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## Statistiques du projet

- [Page de statistiques](https://brunothesatellite.github.io/idle-step-rpg/stats.html)

## English summary

v0.34.4 moves the scene header to a three-slot row: buttons on the left, status tags in the centre and the `BAG`/`CHEST` chips on the right, so status text no longer slides under the chips at any text size, in portrait or landscape. Tags are centred, wrap to 2–3 lines and ellipsize only as a last resort; the bag and chest chips are now opaque, and the chest progress bar is 40 dp in compact mode. Guardian banners span the full usable width over up to two lines. Save v13 is unchanged, no gameplay or balance change, 323 unit tests, green Android lint. SHA-256 APK : 81048820B1D195B6AED41789F2E32F257BE8DAE41AA66BFA4A85E1BC814A3B7E.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
