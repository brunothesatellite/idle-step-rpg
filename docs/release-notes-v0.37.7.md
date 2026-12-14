# DungeonStep - La Marche des Âmes v0.37.7

> Pause réellement gelée pour les consommables, camp protégé pendant les gardiens et filtre « non identifié » dans l'inventaire et le coffre.

## Pause réelle

- Nouvelle **horloge de jeu** logique (`gameClockMs`) : elle n'avance que pendant les ticks et la simulation d'absence.
- Les **buffs de consommables**, les **cooldowns de soin** et la **décroissance de ferveur** utilisent cette horloge.
- La pause, le camp, l'inventaire, les réglages, les overlays et le passage en arrière-plan **gèlent les timers**.
- Les potions restent utilisables pendant la pause : leurs effets et cooldowns démarrent sur l'horloge figée.
- La simulation d'absence avance l'horloge du **temps simulé**, pas du temps réel.
- Les coffres et le reset quotidien restent en temps réel.
- **Sauvegarde v14** : migration des anciens timers en conservant le temps restant.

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

- **Sauvegarde v14**, migration automatique depuis la v13.
- Version **0.37.7**, `versionCode 105`.
- **340 tests** unitaires, lint Android OK, encodage propre, constantes et documents alignés.
- Aucun changement de gameplay hors pause, camp et filtre.

## English summary

v0.37.7 adds a real **game clock**: consumable buffs, heal cooldowns and fervour decay now freeze during pause, camp, menus and background, while offline simulation advances them with simulated time. Potions stay usable while paused and start their timers on the frozen clock. Save v14 migrates legacy timers. Camp is now **blocked during a guardian fight** with an explicit message, and the inventory/camp stash gain a **NON IDENTIFIED** rarity filter (`NON ID.` at large text) that ignores slot/set/fusion filters and only takes visible unidentified items. 340 unit tests, green Android lint, clean encoding and checked docs.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
