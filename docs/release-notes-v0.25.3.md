# DungeonStep - La Marche des Âmes v0.25.3

> Réglages plus clairs, chapitre de biome à l'entrée, manuel du joueur sans spoil et Codex complet en annexe du guide.

## Réglages

- **« Ouvrir les coffres automatiquement »** et **« Soins automatiques »** sont désormais **grisés et non cliquables** quand **« Optimisation automatique »** est désactivée.
- La mention « Nécessite l'optimisation automatique » explique l'état : ces deux options sont des sous-options de l'auto-optimisation.
- Plus de doute sur un réglage inactif : l'interface montre directement ce qui dépend de quoi.

## Chapitre de biome

- Une carte plein écran s'affiche à la **nouvelle partie**, à l'**import** et à **chaque changement de biome** : nom, phrase d'ambiance, règle du biome et progression `BIOME n / 8`.
- La marche reste **suspendue** jusqu'à **COMMENCER** (premier biome) ou **CONTINUER** ; **Retour** ferme aussi la carte, et **aucune fermeture automatique** n'est imposée.
- Chime discret à l'ouverture, tap à la fermeture ; les points de progression sont conservés.

## Manuels

- Nouveau **manuel du joueur**, volontairement **sans spoil**, en **français** et en **anglais** : démarrage, boucle quotidienne, décisions, combat, butin, Codex/Chasse, sauvegarde et dépannage.
- Il ne décrit **pas** les biomes (seulement leur nombre), ni les gardiens, ni le bestiaire, ni la fin : tout cela se découvre en marchant.
- Le prologue lore reste visible ; l'histoire complète n'est plus dans le manuel du joueur.
- Les captures sont **uniquement des écrans d'interface**, sans scène de biome, de gardien ou de bestiaire.
- Le manuel est **embarqué dans l'APK** (FR et EN) et s'ouvre hors ligne.
- L'ancien manuel complet devient un **Guide complet (spoilers)**, public mais **non indexé**, accessible uniquement depuis le README, et **non embarqué dans l'APK**.

## Annexe Codex du guide

- Le Guide complet se termine par le **Codex entier débloqué** : **110 créatures** et **35 gardiens** classés par biome.
- Chaque entrée affiche son **sprite d'origine** et son nom traduit ; les **gardiens de jalon** ont leur propre section (dont Mère des Abysses, palier 25).
- L'annexe est **générée depuis les mêmes sources que le jeu**, donc synchronisée à chaque build du guide.

## Données et compatibilité

- **Sauvegarde v9** inchangée : les sauvegardes existantes restent lisibles, sans migration.
- Mise à jour signée avec la même clé : les données, la clé Garmin et les réglages sont conservés.
- **189 tests** unitaires, lint Android OK.

## Installation

- **APK** : `La-Marche-des-Ames-v0.25.3.apk` (Android 14+), avec le vérificateur de mise à jour GitHub.
- **AAB** : `La-Marche-des-Ames-v0.25.3.aab` pour la distribution Play.
- **SHA-256 APK** : `639775968c8f873300f781a12dad1b6c6b671f2a028c6188fabed91a2f1d5011`
- **SHA-256 AAB** : `3fb7a89bfaea12fcc1cad6e77dfbf3d9b561f47b14880268049d3a04f2cba815`
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

Réservé aux joueurs qui veulent tout savoir : biomes, règles, bestiaire, simulation et fin du jeu, avec l'annexe Codex complète.

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

> **Spoilers.** Ne consultez ce guide que si vous voulez connaître les biomes, les règles, le bestiaire et la fin du jeu.

## English summary

v0.25.3 makes the **auto chests** and **auto healing** switches greyed out and non-clickable while **auto-optimization** is off, adds a **full-screen biome chapter** card (`BEGIN` / `CONTINUE`, no auto-dismiss) on new game, import and every biome change, and splits the documentation: a new **spoiler-free player's manual** (FR/EN, UI screenshots, embedded in the APK) and a public but **non-indexed spoiler guide** linked only from the README. The guide now ends with the **full unlocked Codex**: 110 creatures and 35 guardians grouped by biome, with their original sprites and the milestone guardians. Signed APK and Play AAB attached. Save v9 unchanged, 189 unit tests, green lint. SHA-256 APK: `639775968c8f873300f781a12dad1b6c6b671f2a028c6188fabed91a2f1d5011`.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
