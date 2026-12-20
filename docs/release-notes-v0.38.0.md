# DungeonStep - La Marche des Âmes v0.38.0

> Onboarding refondu en 8 écrans, capsules contextuelles interruptives (notes du veilleur) et mode révision sans toucher à la sauvegarde.

## Onboarding en 8 écrans

- **Parcours de premier lancement** : huit étapes avec indicateur « Étape n / 8 » et boutons Retour / Continuer — 1. Vos pas font le chemin, 2. Confort, 3. D'où viennent vos pas ?, 4. Équiper et fusionner, 5. Potions et consommables, 6. Le gardien vous attend, 7. Reprendre son souffle au camp, 8. Le Codex garde tout. La dernière action est **COMMENCER LA MARCHE**.
- **Étape Confort** : taille du texte (NORMAL / GRAND) et notifications (OUI / NON), modifiables ensuite dans Réglages ; l'autorisation Android des notifications est demandée après COMMENCER LA MARCHE.
- **Étape Source de pas** : cartes **Garmin** et **Santé Connect** avec CHOISIR / PRÊTE / MODIFIER ; la configuration s'ouvre par-dessus l'onboarding et y revient. **Configurer plus tard** laisse une alerte sur le bouton de synchronisation du HUD.
- **PASSER confirmé** : PASSER ouvre « PASSER L'ONBOARDING ? » (Continuer / Passer) ; le retour arrière depuis la première étape ne valide jamais silencieusement le parcours.

## Capsules contextuelles

- **Aides interruptives (notes du veilleur)** : chaque capsule s'affiche avec un voile, bloque toutes les interactions avec l'écran sous-jacent et met la simulation en pause (pause d'interruption, distincte de la pause joueur) ; seul **COMPRIS** (ou Retour) la valide, puis l'action déclenchée reprend. L'en-tête de la carte affiche **NOTE DU VEILLEUR** (EN **WATCHER'S NOTE**).
- **Une seule fois par mécanique et par partie active sur l'appareil** : le suivi est stocké dans les préférences de l'appareil, pas dans la sauvegarde exportée ; une nouvelle partie, un import ou la première ouverture de la version corrigée le réinitialisent. Le mode révision suspend les capsules en attente sans les marquer vues ni les supprimer.
- **Douze thèmes** : Fusion, Objet non identifié, Portail, Sorts, Pression, Camp, Coffre de camp, Coffre en attente, Chasse, Auto-optimisation, Absence et Serments. Déclencheurs corrigés : Portail à l'ouverture du portail du gardien ; Sorts à l'entrée en combat hors Chasse ; Pression prioritaire et modale dès l'activation de la pression en combat de gardien hors farm ; Fusion, Objet non identifié et Coffre en attente dans leur dialogue porteur ; Chasse au lancement effectif d'une Chasse possible ; Absence après le rapport d'absence ; Coffre de camp à l'envoi au dépôt ; Camp à l'ouverture du camp ; Auto-optimisation à la deuxième ouverture de l'onglet Inventaire / Équipement ; Serments dans l'onglet Stats.

## Joueurs existants et mode révision

- **Invitation unique** au lancement après la mise à jour : « L'ACCUEIL DU JEU A ÉTÉ REFAIT » avec **REVOIR L'ACCUEIL** / **PLUS TARD**. Refusée comme acceptée, elle ne revient plus.
- **Mode révision** : depuis **Réglages → Aide → REVOIR L'ONBOARDING**, les huit écrans se rejouent avec le bandeau « RÉVISION · JEU EN PAUSE », sans modifier la sauvegarde ni réactiver les capsules contextuelles. On en sort par FERMER ou, au dernier écran, REPRENDRE LA MARCHE ; le toast confirme « Marche reprise — la sauvegarde n'a pas été modifiée. »

## Police et documentation

- **Pixelify Sans** : glyphes **2** et **5** redessinés sur la grille 5×7, propagés dans le TTF Android et les WOFF2 (export HTML et web).
- **Documentation FR/EN** : guide complet, manuel et capture d'onboarding actualisés (8 étapes, capsules, mode révision) ; glossaire enrichi (Onboarding, Capsule contextuelle, Invitation à revoir l'onboarding, Mode révision).
- **Docs PAD** : `docs/fast-follow-musique.md`, `docs/pad-google-play.md`, `playstore/05-distribution/README.md` et l'entrée v0.35.2 alignés sur le constat Play réel (le pack est relivré à chaque release, delta non garanti).

## Données et compatibilité

- **Sauvegarde v15 inchangée**, aucune migration ; télémétrie **schéma 8** inchangée.
- **Règles de jeu et équilibrage inchangés** : gardiens, butin, consommables, auto-ration, modificateurs. L'état de l'onboarding et des capsules est stocké dans les préférences de l'application, pas dans la sauvegarde.
- **400 tests** unitaires (23 suites), lint Android OK, encodage propre, constantes (110 / 141) et documents alignés.
- Même `applicationId` (`com.brunothesatellite.idlesteprpg`) et même clé release (`CN=La Marche des Ames`) : mise à jour croisée Play ↔ GitHub sans perte de données.

## Installation

- **APK** : `La-Marche-des-Ames-v0.38.0.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.38.0.aab` pour Play.
- SHA-256 APK : 16DC9C9E3060BF08D1DF3DBB659F5BC465C98CDA1BD6B32A10AF0E22E5000D1A
- SHA-256 AAB : D702C5B2F498E3E28D71B88A1DBEF3C968FAB3DC2965A844478908475A6305FE
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## Validation

- **400 / 400** tests unitaires (23 suites), lint Android OK, `check_encoding.py`, `check_constants.py` (110 / 141), `check_hero_items.py` (315/315), `check_docs.py` OK.
- Contrôles PAD : pack `soundtrack_pack` **102** pistes, base **0**, `fast-follow` ; APK GitHub **102** pistes, aucune classe Play Core ; AAB Play sans `REQUEST_INSTALL_PACKAGES`.
- Signature release vérifiée (`CN=La Marche des Ames`).
- **APK GitHub release** : `La-Marche-des-Ames-v0.38.0.apk` — `versionCode 117`, `versionName 0.38.0`.
- **AAB Play** : `La-Marche-des-Ames-v0.38.0.aab`.

## English summary

v0.38.0 rebuilds onboarding as **8 screens** (steps and path, comfort, step source, gear and fusion, potions, guardian, camp, Codex) with an "Étape n / 8" indicator, Back/Continue, comfort choices (text size, notifications) and a step-source page for Garmin or Health Connect (configure over onboarding and return, or "set up later"); SKIP requires explicit confirmation. **Contextual capsules** are interruptive tips (Watcher's notes) shown once per mechanic and per active game on the device: each one displays a backdrop, blocks interactions with the screen underneath and pauses the simulation (interruption pause, separate from the player pause) until GOT IT or Back, then the action that triggered it resumes. The card header reads WATCHER'S NOTE. Tracking lives in device preferences, not in the exported save; a new game, an import or the first launch of the fixed version resets it. The 12 themes (fusion, unidentified item, portal, spells, pressure, camp, camp stash, pending chest, hunt, auto-optimization, absence, oaths) get fixed triggers: spells on entering a fight outside Hunt, pressure priority and modal in a non-farm guardian fight, gate on the gate screen, fusion/unidentified item/pending chest inside their host dialog, hunt only when a possible Hunt is actually launched, absence after the absence report, camp stash when sending to the stash, camp on opening the camp, auto-optimization on the second opening of the Inventory / Equipment tab, oaths in the Stats tab. Revision mode suspends pending capsules without marking them seen or removing them. Existing players get a one-time invitation to review the new intro; a **revision mode** (Settings → Help) replays the 8 screens with the game paused and leaves the save untouched, without re-enabling capsules. Pixelify Sans glyphs 2 and 5 are redrawn, docs and PAD notes are updated, and rules, balance, save v15 and telemetry schema 8 are unchanged. 400/400 tests, Android lint, encoding, constants and docs checks pass. SHA-256 APK : 16DC9C9E3060BF08D1DF3DBB659F5BC465C98CDA1BD6B32A10AF0E22E5000D1A. SHA-256 AAB : D702C5B2F498E3E28D71B88A1DBEF3C968FAB3DC2965A844478908475A6305FE.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
