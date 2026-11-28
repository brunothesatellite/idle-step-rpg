# DungeonStep — La Marche des Âmes v0.25.2

> Chasse ciblée dans le Codex, tirage des monstres redevenu uniforme, et couloir animé en parallaxe.

## Chasse

- Depuis le **Codex → Bestiaire**, une créature encore inconnue d'un biome débloqué peut être **traquée** (`TRAQUER`).
- C'est un **combat réel, hors progression** : aucun butin, aucune XP, aucun or, aucun palier. Seul le bestiaire est mis à jour.
- **Les dégâts sont conservés.** En cas de défaite, les PV descendent au seuil de défaite normal (**60 %**), sans jamais dépasser les PV d'entrée ; **aucun recul, aucune ténacité, aucune XP**.
- **Abandon ou arrière-plan** : la Chasse s'arrête, les blessures déjà subies restent, la position et le prochain combat ne changent pas.
- Les rations et potions restent utilisables ; une Chasse en cours est annulée avant la simulation d'absence, donc les pas ne sont jamais bloqués.
- La Chasse est le filet de sécurité du Codex : elle permet de compléter un biome quitté, ou de retrouver un monstre manqué.

## Tirage des monstres

- Retour à un **tirage uniforme avec remise**, y compris en farm. Les gardiens sont inchangés.
- **Pas de pity** : un run complet peut se terminer avec 1–2 monstres `hard` manquants, que la Chasse permet de retrouver.
- Les pools `easy`/`mid` restent presque toujours complets naturellement ; la Chasse sert surtout aux monstres coriaces.

## Scène

- **Parallaxe du couloir** quand Kaelen marche : mur lointain, arches/statues/torches, sol et props à des vitesses différentes.
- Le décalage est dérivé de la distance réellement parcourue, donc il s'arrête en combat, au portail, en pause, à la Chasse et avec le **mouvement réduit**.
- **Léger balancement latéral** du héros, synchronisé avec le pas.
- **Props du premier plan et statues opaques** : fini l'effet fantôme où l'arrière-plan se voyait au travers.
- **Porte du gardien** de nouveau visible **derrière le gardien** pendant le combat, sans dupliquer son sprite.

## Tests et compatibilité

- **189 tests** unitaires (dont 6 tests Chasse), lint Android OK.
- Sauvegarde **v9** inchangée : les sauvegardes existantes restent lisibles.
- Les mises à jour installées avec la même signature **conservent les données**.

## Installation

- **APK** : `La-Marche-des-Ames-v0.25.2.apk` (Android 14+), avec le vérificateur de mise à jour GitHub.
- **AAB** : `La-Marche-des-Ames-v0.25.2.aab` pour la distribution Play.
- **SHA-256 APK** : `2251c46a93b4b791482033f28e1368386837bf1e7117f76c60f0e710c01a24f6`
- **SHA-256 AAB** : `273710af03e58b717bbf3a485b329db095613fa76406b641a0bdfb4c311a0807`
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel en ligne : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Points connus

- Le **passif minimal** (auto-optimisation off, aucune action) reste non finissable : mur au palier 30.
- Le gardien final du profil **normal** reste au-dessus de la cible haute (31–38 s selon le rythme).
- Les sinks d'or (relance, marchand, respec) restent marginaux dans l'économie simulée.

## English summary

v0.25.2 adds a targeted **Hunt** from the Codex: fight an undiscovered creature from any unlocked biome for the bestiary only, with real HP damage, no loot/XP/gold and no progression. Monster draws are back to a **uniform with-replacement** roll, including farming, so the Hunt is the safety net for missed entries. The corridor now scrolls in **parallax** while Kaelen walks, the hero has a subtle lateral sway, foreground props are opaque, and the guardian gate stays visible behind the guardian during boss fights. Includes 189 unit tests, green lint and unchanged save v9. Signed APK and Play AAB attached. SHA-256 APK: `2251c46a93b4b791482033f28e1368386837bf1e7117f76c60f0e710c01a24f6`.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
