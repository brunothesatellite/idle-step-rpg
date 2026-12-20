# DungeonStep - La Marche des Âmes v0.38.1

> Onboarding en 8 écrans, capsules contextuelles interruptives (notes du veilleur) et mode révision sans toucher à la sauvegarde.

## Onboarding en 8 écrans

- **Parcours de premier lancement** : huit étapes avec indicateur « Étape n / 8 » et boutons Retour / Continuer — 1. Vos pas font le chemin, 2. Confort, 3. D'où viennent vos pas ?, 4. Équiper et fusionner, 5. Potions et consommables, 6. Le gardien vous attend, 7. Reprendre son souffle au camp, 8. Le Codex garde tout. La dernière action est **COMMENCER LA MARCHE**.
- **Étape Confort** : taille du texte (NORMAL / GRAND) et notifications (OUI / NON), modifiables ensuite dans Réglages ; l'autorisation Android des notifications est demandée après COMMENCER LA MARCHE.
- **Étape Source de pas** : cartes **Garmin** et **Santé Connect** avec CHOISIR / PRÊTE / MODIFIER ; la configuration s'ouvre par-dessus l'onboarding et y revient. **Configurer plus tard** laisse une alerte sur le bouton de synchronisation du HUD.
- **PASSER confirmé** : PASSER ouvre « PASSER L'ONBOARDING ? » (Continuer / Passer) ; le retour arrière depuis la première étape ne valide jamais silencieusement le parcours.

## Capsules contextuelles — notes du veilleur

- **Aides interruptives (notes du veilleur)** : chaque capsule s'affiche avec un voile, bloque toutes les interactions avec l'écran sous-jacent et met la simulation en pause (pause d'interruption, distincte de la pause joueur) ; seul **COMPRIS** (ou Retour) la valide, puis l'action déclenchée reprend. L'en-tête de la carte affiche **NOTE DU VEILLEUR** (EN **WATCHER'S NOTE**).
- **Une seule fois par mécanique et par partie active sur l'appareil** : le suivi est stocké dans les préférences de l'appareil, pas dans la sauvegarde exportée ; une nouvelle partie, un import ou la première ouverture de la version corrigée le réinitialisent. Le mode révision suspend les capsules en attente sans les marquer vues ni les supprimer.
- **Douze thèmes** : Fusion, Objet non identifié, Portail, Sorts, Pression, Camp, Coffre de camp, Coffre en attente, Chasse, Auto-optimisation, Absence et Serments. Déclencheurs corrigés : Portail à l'ouverture du portail du gardien ; Sorts à l'entrée en combat hors Chasse ; Pression prioritaire et modale dès l'activation de la pression en combat de gardien hors farm ; Fusion, Objet non identifié et Coffre en attente dans leur dialogue porteur ; Chasse au lancement effectif d'une Chasse possible ; Absence après le rapport d'absence ; Coffre de camp à l'envoi au dépôt ; Camp à l'ouverture du camp ; Auto-optimisation à la deuxième ouverture de l'onglet Inventaire / Équipement ; Serments dans l'onglet Stats.

## Correctifs 0.38.1

- **Capsules réellement interruptives** : voile, interactions bloquées, pause d'interruption dédiée et file ordonnée des capsules en attente ; les actions déclenchées par l'utilisateur sont suspendues avant leur effet puis reprises automatiquement à la validation.
- **Déclencheurs fiabilisés** : PORTAL/SORTS, FUSION/UNIDENTIFIED/CHEST dans leur dialogue porteur, HUNT au lancement réel, ABSENCE après le journal, PRESSION prioritaire et modale hors farm (ou capsule en attente si le combat se termine avant son affichage).
- **Suivi des capsules** : remise à zéro par import/nouvelle partie et à la première ouverture de la version corrigée ; le mode révision suspend les capsules sans les marquer vues.
- **En-tête** : la mention « 1 fois par sauvegarde » est remplacée par **NOTE DU VEILLEUR** / **WATCHER'S NOTE**.

## Joueurs existants et mode révision

- **Invitation unique** au lancement après la mise à jour : « L'ACCUEIL DU JEU A ÉTÉ REFAIT » avec **REVOIR L'ACCUEIL** / **PLUS TARD**. Refusée comme acceptée, elle ne revient plus.
- **Mode révision** : depuis **Réglages → Aide → REVOIR L'ONBOARDING**, les huit écrans se rejouent avec le bandeau « RÉVISION · JEU EN PAUSE », sans modifier la sauvegarde ; les capsules en attente sont suspendues sans être marquées vues ni supprimées, puis reprennent à la sortie. On en sort par FERMER ou, au dernier écran, REPRENDRE LA MARCHE ; le toast confirme « Marche reprise — la sauvegarde n'a pas été modifiée. »

## Police, dépendances et documentation

- **Pixelify Sans** : glyphes **2** et **5** redessinés sur la grille 5×7, propagés dans le TTF Android et les WOFF2 (export HTML et web).
- **Dépendances Play** : `androidx.fragment:fragment` relevée de **1.1.0 à 1.8.9** côté flavor **Play uniquement** (tirée par Play Asset Delivery), pour supprimer l'avertissement Google Play sur un SDK Fragment obsolète ; l'APK GitHub reste inchangé.
- **Documentation FR/EN** : guide complet, manuel et capture d'onboarding actualisés (8 étapes, notes du veilleur interruptives, mode révision) ; glossaire enrichi ; ADR `docs/adr/0002-capsules-contextuelles-interruptives.md` ; docs PAD fast-follow alignées sur le constat Play réel.

## Données et compatibilité

- **Sauvegarde v15 inchangée**, aucune migration ; télémétrie **schéma 8** inchangée.
- **Règles de jeu et équilibrage inchangés** : gardiens, butin, consommables, auto-ration, modificateurs. L'état de l'onboarding et des capsules est stocké dans les préférences de l'application, pas dans la sauvegarde.
- **403 tests** unitaires (23 suites), lint Android OK, encodage propre, constantes (110 / 141) et documents alignés.
- Même `applicationId` (`com.brunothesatellite.idlesteprpg`) et même clé release (`CN=La Marche des Ames`) : mise à jour croisée Play ↔ GitHub sans perte de données.

## Installation

- **APK** : `La-Marche-des-Ames-v0.38.1.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.38.1.aab` pour Play.
- SHA-256 APK : AB88397884BB059DF807812D8E784B3B157BD166DB33E1163399D63609843E6A
- SHA-256 AAB : 96ABF27A9914F8F664074698DD193035AFDFA4171D6A8B0DE89EC47ADDFD9A66
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## Validation

- **403 / 403** tests unitaires (23 suites), lint Android OK, `check_encoding.py`, `check_constants.py` (110 / 141), `check_hero_items.py` (315/315), `check_docs.py` OK.
- Contrôles PAD : pack `soundtrack_pack` **102** pistes, base **0**, `fast-follow` ; APK GitHub **102** pistes, aucune classe Play Core ; AAB Play sans `REQUEST_INSTALL_PACKAGES`.
- Signature release vérifiée (`CN=La Marche des Ames`).
- **APK GitHub release** : `La-Marche-des-Ames-v0.38.1.apk` — `versionCode 118`, `versionName 0.38.1`.
- **AAB Play** : `La-Marche-des-Ames-v0.38.1.aab`.

## English summary

v0.38.1 ships the reworked onboarding and fixes the contextual capsules as interruptive Watcher's notes. Onboarding has 8 screens (steps and path, comfort, step source, gear and fusion, potions, guardian, camp, Codex) with Back/Continue, comfort choices (text size, notifications), a Garmin/Health Connect step-source page and confirmed SKIP. Each Watcher's note displays a backdrop, blocks interactions with the screen underneath and pauses the simulation (a dedicated interruption pause separate from the player pause) until GOT IT or Back, then the triggering action resumes. Notes are shown once per mechanic and per active game, tracked in device preferences (a new game, an import or the first launch of the fixed version resets tracking); revision mode suspends pending notes without marking them seen. Triggers are fixed for portal/spells, fusion/unidentified item/pending chest inside their host dialog, hunt on actual launch, absence after the journal, and pressure modal outside farm. Existing players get a one-time invitation to review the intro, and revision mode (Settings → Help) replays the 8 screens with the game paused without touching the save. Pixelify Sans glyphs 2 and 5 are redrawn; Play builds bump `androidx.fragment` to 1.8.9 (GitHub APK unchanged); docs and PAD notes are updated. Rules, balance, save v15 and telemetry schema 8 are unchanged. 403/403 tests, Android lint, encoding, constants and docs checks pass. SHA-256 APK : AB88397884BB059DF807812D8E784B3B157BD166DB33E1163399D63609843E6A. SHA-256 AAB : 96ABF27A9914F8F664074698DD193035AFDFA4171D6A8B0DE89EC47ADDFD9A66.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
