# DungeonStep - La Marche des Âmes v0.28.1

> Retour fiable, Garmin tolérant et journal de synchronisation lisible.

## Navigation et Retour

- **Pile de navigation** : les écrans sont désormais empilés (`Route`/`NavState`) ; Retour ferme toujours l'écran visible, jamais un écran caché.
- **Réglages → Garmin** : Retour ferme Garmin et les réglages d'un seul coup.
- **Portail du gardien** : Retour affiche un rappel ; un second appui rapproché quitte le jeu. Camper puis revenir ramène bien au portail.
- **Fiches et overlays** : camp, journal, potions, coffre, fiche d'objet, Codex et rencontres se ferment dans le bon ordre.
- **Chasse** : Retour ferme d'abord les écrans ouverts ; l'abandon n'est proposé qu'une fois revenu au jeu.

## Garmin

- **Jour sans pas** : une réponse avec `totalSteps: null` pour le jour en cours n'invalide plus les autres jours.
- **Décodage jour par jour** : un jour illisible est ignoré sans perdre les autres.
- **Pas du jour** : le premier import d'une nouvelle source reste une base et n'écrase pas les pas déjà comptés.

## Journal de synchronisation

- **Horodatage ISO** lisible (`2026-12-02 11:01`) au lieu d'un format dépendant de la langue.
- **Détail multiligne** : message, HTTP, type de contenu, taille et début de réponse sont séparés.
- **Premier journal** : une entrée multiligne n'est plus relue comme plusieurs entrées.

## Données et compatibilité

- Pas de changement de sauvegarde (v12) ; migration inchangée.
- **239 tests** unitaires, lint Android OK.

## Installation

- **APK** : `La-Marche-des-Ames-v0.28.1.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.28.1.aab` pour la distribution Play.
- **SHA-256 APK** : `5458fd192c3296ee0386ece8fb5556f9bb71123fbe87d978e7c3a85d33a778f0`
- **SHA-256 AAB** : `14d0b03bee48ebaa8b996add6c9b4a277f397ef9f88fcd06c4ff68f3664af2bf`
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## English summary

v0.28.1 fixes Back navigation with a real screen stack, so Back always closes the visible screen and never reopens a hidden one. Settings and the Garmin screen close together, the guardian gate asks for confirmation before exiting, and camps, journals, consumables, chests, item sheets, the Codex and encounters close in the right order. Garmin now accepts a day with `totalSteps: null` without losing the other days, decodes day by day, and keeps today's steps when a new source is first imported. The sync log uses readable ISO timestamps and multi-line HTTP details. Save v12, 239 unit tests, green lint. SHA-256 APK: `5458fd192c3296ee0386ece8fb5556f9bb71123fbe87d978e7c3a85d33a778f0`.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
