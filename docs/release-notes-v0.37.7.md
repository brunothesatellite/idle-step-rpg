# DungeonStep - La Marche des Âmes v0.37.7

> Pause réellement gelée pour les consommables, ferveur en temps réel, camp protégé pendant les gardiens, filtre « non identifié » et consommables unifiés.

## Pause réelle

- Nouvelle **horloge de jeu** logique (`gameClockMs`) : elle n'avance que pendant les ticks et la simulation d'absence.
- Les **buffs de consommables** et les **cooldowns de soin** (soin et élixir) utilisent cette horloge.
- La pause, le camp, les réglages, les overlays bloquants (dont le SAC) et le passage en arrière-plan **gèlent ces timers**. L'onglet **Inventaire** du dashboard ne stoppe pas la simulation, comme avant.
- Les potions restent utilisables pendant la pause : leurs effets et cooldowns démarrent sur l'horloge figée.
- La simulation d'absence avance l'horloge du **temps simulé**, pas du temps réel.
- La **ferveur**, les coffres et le reset quotidien restent en **temps réel** : la ferveur décroît même en pause ou application fermée, avec rattrapage au premier tick après reprise.
- **Sauvegarde v15** : migration des anciens timers en conservant le temps restant et conversion des timbres de ferveur v14 (horloge de jeu → temps réel).

## Consommables unifiés et timers corrigés

- L'onglet **Inventaire > Consommables** et le **SAC** partagent désormais le même composant : une seule logique de liste, de cooldowns et d'effets actifs.
- Le **SAC reste un raccourci** d'accès en combat ; il n'a plus de traitement dédié.
- Correction du bug où les timers et cooldowns restaient figés après une pause lorsqu'on utilisait les consommables depuis l'onglet Inventaire : la source d'horloge Compose est maintenant mise à jour à chaque recomposition.

## Camp et gardiens

- Le camp est **interdit pendant un combat de gardien**.
- Le bouton est grisé et un message explique : « Impossible pendant un combat de gardien. »
- Aucun reset de combat, aucune récupération de PV du gardien.
- Le camp reste accessible hors combat de gardien ; les combats normaux conservent leur comportement actuel.

## Filtre « non identifié »

- Nouvelle valeur dans la rangée de rareté : **TOUT · COMMUN · INHABITUEL · RARE · ÉPIQUE · LÉGENDAIRE · NON IDENTIFIÉ**.
- Quand **NON IDENTIFIÉ** est actif, seuls les objets non identifiés sont affichés, dans l'**inventaire** et le **coffre de camp**.
- Les filtres emplacement, ensemble et fusion sont ignorés pendant ce mode, pour ne pas révéler la rareté ou l'emplacement cachés.
- **PRENDRE LES OBJETS AFFICHÉS** ne prend que les non identifiés visibles.
- Libellé `NON IDENTIFIÉ` en taille normale, **`NON ID.`** à partir de 1,6 de scale. La rangée reste sur une ligne avec défilement horizontal.

## Données et compatibilité

- **Sauvegarde v15**, migration automatique depuis la v13 et la v14.
- Version **0.37.7**, `versionCode 105`.
- **348 tests** unitaires, lint Android OK, encodage propre, constantes et documents alignés.
- Aucun changement de gameplay hors pause, camp, filtre et unification de l'UI consommables.

## Installation

- **APK** : `La-Marche-des-Ames-v0.37.7.apk` (Android 14+, **131,5 Mo**).
- **AAB** : `La-Marche-des-Ames-v0.37.7.aab` pour Play (**110,4 Mo**).
- SHA-256 APK : `C217E67BFBEAE363F6478EF1A5ADD2EAFA1DB6D115518E9784B2E1D0CE3DF521`
- SHA-256 AAB : `1490F7B5C7769DCBF31483781CC7D30F3C1EEA1F6F1C12AB4532B6CBB325F6E1`
- Build de préparation du 14/12/2026, **non publié**.

## English summary

v0.37.7 adds a real **game clock** for consumable buffs and heal cooldowns (heal and elixir): they freeze during pause, camp, menus and background, while offline simulation advances them with simulated time. Potions stay usable while paused and start their timers on the frozen clock. **Fervour remains on real time** and decays even while paused or closed, catching up on the first tick after resume. Save v15 migrates legacy timers and converts v14 fervour timestamps from game time to real time. The inventory consumables tab and the SAC now share the same UI component, fixing the stale Compose clock that kept cooldowns frozen after resuming. Camp is now **blocked during a guardian fight** with an explicit message, and the inventory/camp stash gain a **NON IDENTIFIED** rarity filter (`NON ID.` at large text) that ignores slot/set/fusion filters and only takes visible unidentified items. 348 unit tests, green Android lint, clean encoding and checked docs. APK SHA-256: `C217E67BFBEAE363F6478EF1A5ADD2EAFA1DB6D115518E9784B2E1D0CE3DF521`.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
