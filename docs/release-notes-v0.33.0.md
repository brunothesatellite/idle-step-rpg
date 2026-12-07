# DungeonStep - La Marche des Âmes v0.33.0

> L'interface s'adapte enfin à la taille du texte : scène, onglets, grilles et dialogues restent lisibles jusqu'au réglage Maximal.

## Taille du texte réétalonnée

- **Petit 1,15 · Normal 1,35 · Grand 1,6 · Maximal 2,0**, avec un plancher typographique de **6 sp**.
- **Normal** redevient la référence de conception : il ne réduit plus toute l'interface de 37 %.
- Les anciens réglages sont conservés et ramenés dans les nouvelles bornes ; une nouvelle installation démarre à **1,35**.

## Scène adaptative

- Le HUD passe en **empilement en flux** : plus de chevauchement entre l'en-tête de progression, les boutons, les bannières et les plaques.
- Les **boutons de sort** grandissent et ne coupent plus leur coût ni leur statut.
- Les **plaques de héros et d'ennemi** s'élargissent avec le texte au lieu de tronquer les noms.
- Mode compact au-delà de 1,8 : les libellés secondaires s'effacent, l'essentiel reste.

## Onglets, grilles et boutons

- Onglets Dashboard et Codex sur **deux lignes**, avec ellipse de secours.
- Inventaire en **deux colonnes** au-delà de 1,6 ; ligne rareté/ensemble jamais coupée sans ellipse.
- Équipement sur une ligne compacte à toutes les tailles ; abréviation du talisman.
- Filtres d'inventaire en rangée défilante, sans champ texte ni clavier.

## Dialogues et cartes

- Conteneur commun **borné et défilant** pour le coffre, le portail, l'événement spécial, la chasse, la mise à jour et la carte de biome.
- Le fond et la bordure ne défilent plus avec le contenu des fiches d'objet.
- La carte de biome laisse le bouton **Continuer** atteignable en paysage comme en portrait.

## Finitions de lisibilité

- Encadré « Amélioration appliquée » sur deux lignes, sans hauteur figée.
- Badge **MAX** de la VIT rendu à part : la valeur plafonnée n'est plus élippée.
- Compteurs `×N` des consommables insécables ; le nom s'élide, jamais le compteur.
- Récapitulatif d'absence : `PAS CONSOMMÉS` sur deux lignes.
- Widget **3×1 historique** restauré, aligné sur la police système.

## Marchand de camp

- L'**élixir du veilleur** rejoint les achats du camp.
- Prix indexés sur l'**or d'un monstre normal** du palier, avec la base comme plancher : les consommables ne deviennent plus gratuits en haut palier.
- Formule mise à jour dans les règles : `ceil(max(base, part × or d'un monstre normal) / 5) × 5`.

## Données et compatibilité

- **Sauvegarde v13 inchangée**, aucune migration.
- **307 tests** unitaires, lint Android OK, encodage propre.

## Installation

- **APK** : `La-Marche-des-Ames-v0.33.0.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.33.0.aab` pour Play.
- SHA-256 APK : 16ceaf8ba36a6c444a75565d99babfb27fdb6251b82851db0b6da77276da8f07
- SHA-256 AAB : 1ba965f2e7a1693e88c25ba26145c0dd7567062eeee1163d09214777ad3f39f8
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## English summary

v0.33.0 makes the whole interface scale-aware. The text scale is recalibrated to Small 1.15, Normal 1.35, Large 1.6 and Maximum 2.0, with Normal restored as the design reference and a 6 sp typographic floor. The scene uses a flow-based HUD with no overlaps, growing spell buttons and unit plates, plus a compact mode above 1.8. Dashboard and Codex tabs wrap to two lines, the inventory switches to two columns above 1.6, and equipment stays on one compact row. Chest, guardian portal, special event, hunt, update and biome cards share a bounded scrollable dialog, and the biome card keeps its button reachable in landscape. The upgrade box, capped VIT badge, consumable counters and absence recap no longer truncate. The historical 3×1 widget is restored. The camp merchant now sells the Watcher's Elixir, with prices indexed on normal-mob gold. Save v13 is unchanged. 307 unit tests, green lint. SHA-256 APK : 16ceaf8ba36a6c444a75565d99babfb27fdb6251b82851db0b6da77276da8f07.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
