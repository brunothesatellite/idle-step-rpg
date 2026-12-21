# DungeonStep - La Marche des Âmes v0.41.0

> Écran de fin enrichi avec instantané figé et rejeu, écran Serments détaillé, et reprise après absence fiabilisée (sauvegarde v16).

## Écran de fin enrichi

- **Instantané figé** : le bilan de la victoire sur L'Âme Première (palier 500) est capturé une seule fois dans `endingSnapshot` et reste figé après **CONTINUER SANS FIN** ; la progression sans fin ne modifie plus le bilan rejoué.
- **Scène et identité** : **paper doll de Kaelen** avec l'équipement de victoire (6 pièces copiées) à la place du sprite générique, légende, titre et épilogue conservés.
- **Dossier du héros et grande traversée** : niveau, rang, jours, pas, PV max, ATQ, VIT, critique, régénération, ferveur ; paliers, biomes, ennemis, gardiens, série active et trois barres de collection (créatures, gardiens au Codex, ensembles).
- **Télémétrie et carnet de route** : combats/victoires normaux et de gardiens, tentatives et victoires du palier 500, taux de **Premier essai** (compteur exact `bossFirstTryFloors`, repli approximatif sur anciennes sauvegardes), temps de combat total, nombre de combats, durée moyenne, élites, coffres, Chasses, rencontres spéciales, replis, or gagné.
- **Serments** : total tenus, journées parfaites (jauge 3/3), série active, top 3 « Les plus souvent tenus », répartition par famille et accès à l'écran plein écran **Serments — Les 24 serments de la Marche** (3 indicateurs, top 3, 24 serments groupés par 8 familles avec compteurs `× N`).
- **Exploits** : atteints / restants, progression globale, compteurs par catégorie et grands objectifs, « À deux doigts », derniers exploits débloqués et bouton **VOIR TOUS LES EXPLOITS · 120** ouvrant l'écran complet au-dessus du bilan (sans le fermer).
- **Gardiens 481-500, butin et reliques** : premier essai, essais sur L'Âme Première, liste repliable des 20 gardiens ; or gardé/gagné, éclats, rations, légendaires, fusion max, améliorations et camp ; panneau **Kaelen au moment de la victoire** et équipement porté figé en grille 2 colonnes.
- **Export HTML** : `marche-fin-palier-500.html` généré depuis l'instantané (héros, traversée, télémétrie, serments, butin, gardiens, collections, 120 exploits) ; le rapport exporté depuis un rejeu reste celui de la victoire.

## Rejeu depuis les réglages

- Nouvelle section **Bilan de la Marche** dans **Réglages**, visible uniquement si un instantané existe (`endingSnapshot != null`) : date de victoire, statistiques figées et bouton **REVOIR L'ÉCRAN DE FIN**.
- Le rejeu ouvre l'écran de fin avec le bilan figé (**Bilan figé · <date>**, boutons **RETOUR AUX RÉGLAGES** et **EXPORTER LES STATS · HTML**), sans modifier la sauvegarde ni `endingPending` ; les écrans Exploits et Serments y lisent aussi l'instantané.
- Anciennes sauvegardes vaincues avant la v16 : pas d'instantané rétroactif, section masquée ; le total historique des serments, les journées parfaites et la série restent affichés avec la mention « suivi depuis la mise à jour » pour le détail par serment.

## Reprise après absence et ordre des écrans

- **Combats actifs hors gardien final** (normal, farm, gardien) : terminés à la reprise sans consommer de pas, même avec une réserve vide ou un budget hors ligne nul/épuisé ; victoire, butin ou défaite comptent dans le rapport.
- **Gardien final 500** : jamais simulé hors ligne ; le portail est restauré avec le même gardien à PV pleins, sans récompense ni défaite ; une synchronisation de fond ne touche pas au combat en cours.
- **File de butin** : un gardien vaincu hors ligne place son résumé en file ; l'écran de butin s'affiche après la fermeture du rapport d'absence, puis après le journal s'il a été ouvert depuis le rapport.
- **Chasses et annexes** : annulées proprement à la mise en pause ou à la reprise (blessures conservées, annexe relançable, journal « Annexe interrompue — les blessures restent ») ; sauvegarde orpheline réparée au chargement.
- **Rapports** : l'absence et la synchronisation Garmin/Santé Connect détaillent victimes, combats, butin, rencontres et défaites, avec distinction entre les deux rapports.

## Données et compatibilité

- **Sauvegarde v16** : migration automatique depuis la v15 (copie `game_state.pre_migration_vN.json` conservée) ; nouveaux champs `endingSnapshot` (`null` par défaut) et `oathsCompletedById` (vide par défaut) ; l'ancien total `oathsCompleted` est conservé, la migration ne rétro-crée ni l'instantané ni le détail des serments.
- **Télémétrie schéma 9** : nouveau champ `bossFirstTryFloors` (vide par défaut sur les anciennes sauvegardes).
- **Équilibrage inchangé** : aucune modification des formules de combat, de butin, de prix, de fusion, des gardiens ou des consommables.
- **454 tests** unitaires (26 suites), lint Android OK, encodage propre, constantes (110 / 141) et documents alignés.
- Même `applicationId` (`com.brunothesatellite.idlesteprpg`) et même clé release (`CN=La Marche des Ames`) : mise à jour croisée Play ↔ GitHub sans perte de données.

## Installation

- **APK** : `La-Marche-des-Ames-v0.41.0.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.41.0.aab` pour Play.
- SHA-256 APK : 63C3B9BC04C5E81C34E07FA5591D2421F46E5766372F64ECD0606F506677004A
- SHA-256 AAB : 79C23CCCB517D776832E948E37467512716CA547D1FF3383EBFF0DE21418048E
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## Validation

- **454 / 454** tests unitaires (26 suites), lint Android OK, `check_encoding.py`, `check_constants.py` (110 / 141), `check_hero_items.py` (315/315), `check_docs.py` OK.
- Correctif CI : suivi du butin hors ligne (`simulateAbsence`) par identifiant d'objet et non par nom, pour un test déterministe.
- Contrôles PAD : pack `soundtrack_pack` **102** pistes, base **0**, `fast-follow` ; APK GitHub **102** pistes, aucune classe Play Core ; AAB Play sans `REQUEST_INSTALL_PACKAGES`.
- Signature release vérifiée (`CN=La Marche des Ames`).
- **APK GitHub release** : `La-Marche-des-Ames-v0.41.0.apk` — `versionCode 122`, `versionName 0.41.0`.
- **AAB Play** : `La-Marche-des-Ames-v0.41.0.aab`.

## English summary

v0.41.0 enriches the palier 500 ending screen and hardens offline resumes. The victory report is now captured once into a frozen `endingSnapshot` (hero stats, Kaelen's paper doll with the 6 victory items, great crossing and collections, combat telemetry with exact first-try tracking, detailed oaths, achievements, guardians 481-500, loot and relics, milestones) and no longer changes in Endless mode. New fullscreen **Oaths** and **Achievements** screens open above the ending without closing it; a **Bilan de la Marche** section in Settings replays the frozen ending (no save mutation). Offline resume settles active non-final combats without consuming steps, restores the final boss gate untouched, queues guardian victory summaries behind absence/journal overlays, and cleanly cancels Hunts and annexes while keeping wounds. Save v16 migrates automatically (adds `endingSnapshot` and `oathsCompletedById`, no retroactive snapshot for old victories); telemetry is schema 9 (`bossFirstTryFloors`). Balance, loot, prices and fusion formulas are unchanged. The Android CI flake is fixed by tracking offline loot by item id instead of name. 454/454 tests (26 suites), Android lint, encoding, constants and docs checks pass. SHA-256 APK : 63C3B9BC04C5E81C34E07FA5591D2421F46E5766372F64ECD0606F506677004A. SHA-256 AAB : 79C23CCCB517D776832E948E37467512716CA547D1FF3383EBFF0DE21418048E.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
