# DungeonStep — La Marche des Âmes v0.25.1

> Correctif Codex : les monstres coriaces redeviennent accessibles, le bestiaire peut être complété, et l'analyse d'équilibrage est régénérée.

## Bestiaire et Codex

- **Combat coriace à 80 m** : le dernier combat normal d'un palier est désormais de tier `hard` (le portail du gardien reste à 90 m). Les **34 monstres coriaces** des 8 biomes redeviennent accessibles — ils étaient absents depuis le lot 5, car le portail était vérifié avant le combat de 90 m.
- **Codex complétable** : un monstre homonyme d'un gardien déjà vaincu (Chevalier vampire, Dragon d'os, etc.) est compté comme découvert.
- **Priorité aux inconnus** : le tirage d'un monstre privilégie les espèces encore absentes du bestiaire du biome, pour éviter qu'une seule traversée laisse 1–2 entrées verrouillées.
- La fiche d'un monstre homonyme reprend la première rencontre du gardien si le monstre n'a pas encore été croisé.

## Résumé d'absence

- La simulation s'arrête désormais dès le **portail du gardien**, même s'il reste du budget de pas.
- Le résumé affiche **PORTAIL** au lieu de « Paliers / Gardiens » quand aucun gardien n'a été combattu, avec la mention « Portail du gardien en attente - engagez-le à votre retour ».
- Les compteurs Paliers/Gardiens ne peuvent être non nuls que si un combat de gardien était déjà engagé à la fermeture.

## Équilibrage vérifié

Analyse complète **5 profils × 3 rythmes × 5 graines**, paliers 1 → 101, avec les seuils de tier alignés sur le jeu (`easy` < 50 m, `mid` 50–79 m, `hard` ≥ 80 m) :

| Profil | Jours (5k / 8k / 15k) | Gardien final | Victoire |
|---|---|---:|---:|
| Passif minimal (auto off) | mur p.30 | non atteint | 0/5 |
| Passif optimisé (auto on) | 30,5 / 21,0 / 12,4 | 27,1–31,3 s | 60–78 % |
| Normal | 31,2 / 19,7 / 11,1 | 31,3–38,1 s | 78–98 % |
| Optimisé | 29,5 / 20,3 / 10,9 | 20,0–21,7 s | 96–100 % |
| Hyper-optimisé | 36,6 / 22,4 / 12,3 | 19,3–19,4 s | 100 % |

- Les combats normaux gagnent en relief : TTK coriace de **2,2 s** au palier 10 à **5,8 s** au palier 100 pour le profil normal.
- Le **passif optimisé** et le **normal** terminent 5/5 ; seul le profil **vraiment passif** (auto off et aucune action) bloque, au palier 30.
- Le gardien final du normal reste **au-dessus de la cible** (31–38 s) ; le plancher de PV final à 0,55 reste à l'étude.

Rapport complet : [`docs/analyse-progression-025.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/15e99b9/docs/analyse-progression-025.md).

## Tests et compatibilité

- **183 tests** unitaires (3 nouveaux tests de non-régression), lint Android OK.
- Sauvegarde **v9** inchangée : les sauvegardes existantes restent lisibles.
- Les mises à jour installées avec la même signature **conservent les données**.

## Installation

- **APK** : `La-Marche-des-Ames-v0.25.1.apk` (Android 14+), avec le vérificateur de mise à jour GitHub.
- **AAB** : `La-Marche-des-Ames-v0.25.1.aab` pour la distribution Play.
- **SHA-256 APK** : `5c2685f3e264a7bf8db2b3c2ff0f32d8f66514f7281c5a20ee417cf6cf3b1997`
- **SHA-256 AAB** : `070eaa2098106bd2da75d798ff6e2abc126e83584c34ebe23676cb68db9063aa`
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel en ligne : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Points connus

- Le **passif minimal** reste non finissable sans intervention ; un signal d'aide au premier mur est prévu.
- Le gardien final du **normal** dépasse la cible haute ; un plancher de PV final à **0,55** est à l'étude.
- Les sinks d'or (relance, marchand, respec) ne pèsent pas encore assez dans l'économie simulée.

## English summary

v0.25.1 fixes the bestiary: the 80 m normal fight is now `hard`, making all 34 hard-tier monsters reachable in the 8 biomes, counting guardian homonyms as discovered and prioritizing unseen species. The absence simulation now stops at the guardian gate. The 0.25.1 balance analysis (5 profiles × 3 paces × 5 seeds) confirms that optimized and normal profiles finish the game, while the fully passive profile still walls at floor 30. Includes 183 unit tests, green lint, unchanged save v9. Signed APK and Play AAB attached. SHA-256 APK: `5c2685f3e264a7bf8db2b3c2ff0f32d8f66514f7281c5a20ee417cf6cf3b1997`.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
