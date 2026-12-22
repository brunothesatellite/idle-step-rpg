# Historique des releases GitHub

> Archive créée le 26/11/2026 avant le ménage des releases GitHub, mise à jour le 22/12/2026.
> Les releases **v0.41.1** (dernière) et **v0.41.0** (précédente) restent en ligne ; les versions antérieures sont archivées ci-dessous pour mémoire.
> Les **tags Git** de toutes les versions sont conservés : le code reste accessible.
> Les binaires des releases ci-dessous ne sont plus disponibles sur GitHub.

## v0.40.1 - 2026-12-21

**Titre :** DungeonStep - La Marche des Ames v0.40.1
**Assets :** La-Marche-des-Ames-v0.40.1.aab (111,6 Mo), La-Marche-des-Ames-v0.40.1.apk (133,1 Mo)

# DungeonStep - La Marche des Âmes v0.40.1

> Correctif : la capsule SORTS ne s'affiche qu'en combat de gardien confirmé, hors farm et hors Chasse.

## Capsule SORTS

- **Déclencheur corrigé** : la capsule SORTS n'apparaît plus au premier combat normal (marche, farm ou Chasse) ; elle n'est retenue que pour un **combat de gardien confirmé** (mode boss, `isBoss`, hors farm et hors Chasse).
- **Pile d'engagement** : le combat de gardien est déjà lancé et figé quand la capsule s'affiche par-dessus le HUD de combat ; la validation par COMPRIS ou Retour reprend exactement cet état.
- **Non-régression des autres capsules** : PRESSION, PORTAIL, FUSION, OBJET NON IDENTIFIÉ, COFFRE EN ATTENTE, CHASSE, CAMP, COFFRE DE CAMP, AUTO-OPTIMISATION, ABSENCE et SERMENTS conservent leurs déclencheurs et leur file ordonnée.
- **Documentation** : guide complet FR/EN et ADR `docs/adr/0002-capsules-contextuelles-interruptives.md` alignés sur le déclencheur de SORTS.

## Données et compatibilité

- **Sauvegarde v15 inchangée**, aucune migration ; télémétrie **schéma 8** inchangée.
- **Règles de jeu et équilibrage inchangés** : gardiens, butin, consommables, auto-ration, modificateurs, valorisation du coffre.
- **432 tests** unitaires (25 suites), lint Android OK, encodage propre, constantes (110 / 141) et documents alignés.
- Même `applicationId` (`com.brunothesatellite.idlesteprpg`) et même clé release (`CN=La Marche des Ames`) : mise à jour croisée Play ↔ GitHub sans perte de données.

## Installation

- **APK** : `La-Marche-des-Ames-v0.40.1.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.40.1.aab` pour Play.
- SHA-256 APK : 9D12A5452EAD4B32DA4A4560B4037859008821C02F7DDA341A833CAB2C937139
- SHA-256 AAB : F43DE8877DA43EFD82EAD785A3620C6EB72788986F6DBF44E8048E216EA80F23
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## Validation

- **432 / 432** tests unitaires (25 suites), lint Android OK, `check_encoding.py`, `check_constants.py` (110 / 141), `check_hero_items.py` (315/315), `check_docs.py` OK.
- Contrôles PAD : pack `soundtrack_pack` **102** pistes, base **0**, `fast-follow` ; APK GitHub **102** pistes, aucune classe Play Core ; AAB Play sans `REQUEST_INSTALL_PACKAGES`.
- Signature release vérifiée (`CN=La Marche des Ames`).
- **APK GitHub release** : `La-Marche-des-Ames-v0.40.1.apk` — `versionCode 121`, `versionName 0.40.1`.
- **AAB Play** : `La-Marche-des-Ames-v0.40.1.aab`.

## English summary

v0.40.1 fixes the SORTS capsule trigger: it no longer appears on the first normal, farm or Hunt fight and is only queued for a confirmed guardian fight (boss mode, `isBoss`, not farm, not Hunt). The guardian fight is already launched and frozen when the capsule displays over the combat HUD, and GOT IT or Back resumes from that exact state. Other capsules keep their triggers and ordered queue. The FR/EN complete guide and ADR 0002 are aligned. Save v15, telemetry schema 8, rules and balance are unchanged. 432/432 tests (25 suites), Android lint, encoding, constants and docs checks pass. SHA-256 APK : 9D12A5452EAD4B32DA4A4560B4037859008821C02F7DDA341A833CAB2C937139. SHA-256 AAB : F43DE8877DA43EFD82EAD785A3620C6EB72788986F6DBF44E8048E216EA80F23.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

## v0.40.0 - 2026-12-21

**Titre :** DungeonStep - La Marche des Ames v0.40.0
**Assets :** La-Marche-des-Ames-v0.40.0.aab (111,6 Mo), La-Marche-des-Ames-v0.40.0.apk (133,1 Mo)

# DungeonStep - La Marche des Âmes v0.40.0

> Valorisation manuelle du coffre de camp : fusion des doublons, doublons de sets, vente / démontage et lecture du coffre partagée avec l'inventaire.

## Valorisation manuelle du coffre

- **Lisibilité du Coffre de camp** (onglet Inventaire et plein écran) :
  - **Synthèse** : nombre d'objets, sets, hors set, fusions possibles enchaînées hors sets du coffre seul et valeur de vente.
  - **Badges** sur les lignes : `Fusionnable ×N` (N = taille du groupe de fusion Inventaire + Coffre / 3), nom de l'ensemble, `VERROU`, `NON IDENTIFIÉ` et `Protégé` (EN : `LOCKED`, `UNIDENTIFIED`, `Protected`).
  - **Tri** Score / Rareté / Niveau / Nom / Ensemble appliqué au coffre et **filtre Fusion** calculé sur le pool **Inventaire + Coffre**.
  - **Affichage par blocs de 30** avec `AFFICHER PLUS (N restants)` ; le bloc revient à 30 à la réouverture ou après changement de filtre/tri.
- **Fusionner les doublons** : action manuelle sur le pool **Inventaire + Coffre**, hors ensembles, légendaires, verrouillés, équipés et non identifiés, tous les trios enchaînés **sans le quota de 8** de l'auto-fusion et avec la même protection de la meilleure pièce d'un groupe > 3. Une fusion dont les 3 pièces viennent du coffre produit son résultat **au coffre** ; dès qu'une pièce vient de l'inventaire, le résultat va dans l'inventaire. L'inventaire ne dépasse jamais 24 objets (déplacements temporaires restaurés). Aperçu chiffré avant confirmation, filtres ignorés, une seule entrée de journal groupée (`Fusion groupée · …`).
- **Vendre / démonter** : agit sur les **objets affichés** du coffre (filtres actifs) en protégeant sets, verrouillés et non identifiés. À **24/24 éclats**, tout est vendu ; sinon, sélectionne le sous-ensemble à démonter qui maximise les éclats réellement encaissés après plafond, puis minimise l'or de vente sacrifié. Aperçu complet (ventilations, or, éclats avant → après) et garde-fou si des fusions restent possibles (`FUSIONNER D'ABORD`, `CONTINUER LA PURGE` ou Annuler). Journal groupé `Coffre purgé · …`.
- **Doublons de sets** : action dédiée pour les pièces partageant **ensemble et emplacement**, toutes raretés et noms de base confondus. La meilleure pièce par couple est conservée parmi **équipement + inventaire + coffre** au **score de build** (départage : score de tri puis identifiant) ; les trios de doublons de sets éligibles sont fusionnés, la meilleure pièce est recalculée après fusion (une pièce fusionnée participe), puis les doublons restants **du coffre uniquement** sont vendus ou démontés. Les doublons de l'inventaire ne sont pas purgés ; filtres ignorés ; journal groupé `Doublons de sets · …`.
- **Fusion unitaire depuis la fiche d'objet** : le bouton **FUSIONNER** utilise le pool **Inventaire + Coffre de camp** (même emplacement, rareté et type bouclier, identifiés, non verrouillés, non équipés) ; l'objet ouvert fait partie du trio, complété par les deux meilleurs autres objets éligibles, avec déplacements temporaires et restauration si l'inventaire est plein.

## Inventaire et identité visuelle

- Un **emplacement équipé verrouillé** affiche `VERROU` (EN : `LOCKED`) et une **bordure orangée**, y compris dans la rangée des six emplacements.

## Documentation et règles

- **`docs/règles.md` et `docs/règles.html`** synchronisés : fusion unitaire et groupée sur Inventaire + Coffre, coffre de camp (badges, tri, filtre, blocs de 30), vente / démontage, doublons de sets, emplacement verrouillé.
- **Guide complet, manuel et captures** FR/EN enrichis (valorisation du coffre, 4 nouvelles captures) et régénérés avec le badge **0.40.0**.
- **Spécification** : `docs/spec-valorisation-coffre.md` ; `README`, `GLOSSARY` et `docs/README.md` alignés.

## Données et compatibilité

- **Sauvegarde v15 inchangée**, aucune migration ; télémétrie **schéma 8** inchangée.
- **Équilibrage inchangé** : aucune modification des formules de fusion, du butin, des prix, du plafond d'éclats, des gardiens, des consommables ou de l'auto-ration.
- **431 tests** unitaires (25 suites), lint Android OK, encodage propre, constantes (110 / 141) et documents alignés.
- Même `applicationId` (`com.brunothesatellite.idlesteprpg`) et même clé release (`CN=La Marche des Ames`) : mise à jour croisée Play ↔ GitHub sans perte de données.

## Installation

- **APK** : `La-Marche-des-Ames-v0.40.0.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.40.0.aab` pour Play.
- SHA-256 APK : E7FD258C08C8F17FCAD361A3C822F70084AF0FE07BEAB80CD6C4A7183E77E2B0
- SHA-256 AAB : 39B880EB0B6CBFB4F2421C31FDF2398EA9DA627039D7777FD2AFB86EE3BB8E0D
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## Validation

- **431 / 431** tests unitaires (25 suites), lint Android OK, `check_encoding.py`, `check_constants.py` (110 / 141), `check_hero_items.py` (315/315), `check_docs.py` OK.
- Contrôles PAD : pack `soundtrack_pack` **102** pistes, base **0**, `fast-follow` ; APK GitHub **102** pistes, aucune classe Play Core ; AAB Play sans `REQUEST_INSTALL_PACKAGES`.
- Signature release vérifiée (`CN=La Marche des Ames`).
- **APK GitHub release** : `La-Marche-des-Ames-v0.40.0.apk` — `versionCode 120`, `versionName 0.40.0`.
- **AAB Play** : `La-Marche-des-Ames-v0.40.0.aab`.

## English summary

v0.40.0 brings manual stash valorization to the camp stash. The stash panel gains a summary (items, sets, non-set, possible chained fusions, sale value), row badges (`Fusionnable ×N`, set name, `LOCKED`, `UNIDENTIFIED`, `Protected`), shared sorting, a Fusion filter on the Inventory + camp Stash pool, and 30-item paging with SHOW MORE. Three manual actions with a numeric preview and confirmation: **Fuse duplicates** (Inventory + Stash pool, excluding sets, legendaries, locked, equipped and unidentified items, all trios chained without the auto-fusion quota of 8, best piece of a >3 group protected; results stay in the stash when all three pieces come from it, otherwise in the inventory, never exceeding 24 inventory items), **Set duplicates** (same set and slot across rarities and base names; best piece kept among equipment + inventory + stash at build score, eligible set trios fused, best piece recomputed, then remaining stash duplicates only sold or dismantled) and **Sell / dismantle** (displayed stash items, protecting sets/locked/unidentified; at 24/24 shards everything is sold, otherwise dismantles the subset maximizing actual shards then minimizing sacrificed sale gold, with a FUSE FIRST guard when possible fusions remain). Single-item fusion from the item sheet now also uses the Inventory + Stash pool. Locked equipped slots show `LOCKED` and an orange border. Rules, full guide, manual, spec and FR/EN screenshots are updated; save v15, telemetry schema 8 and all balance/formulas/loot/prices are unchanged. 431/431 tests (25 suites), Android lint, encoding, constants and docs checks pass. SHA-256 APK : E7FD258C08C8F17FCAD361A3C822F70084AF0FE07BEAB80CD6C4A7183E77E2B0. SHA-256 AAB : 39B880EB0B6CBFB4F2421C31FDF2398EA9DA627039D7777FD2AFB86EE3BB8E0D.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

## v0.39.0 - 2026-12-21

**Titre :** DungeonStep - La Marche des Ames v0.39.0
**Assets :** La-Marche-des-Ames-v0.39.0.aab (111,3 Mo), La-Marche-des-Ames-v0.39.0.apk (132,7 Mo)

# DungeonStep - La Marche des Âmes v0.39.0

> Auto-fusion étendue au coffre de camp et XP des serments alignée sur l'Autel et la Statue.

## Auto-fusion et coffre de camp

- **Auto-fusion étendue au coffre** : hors sets et légendaires, jusqu'à **8 fusions par passage**, l'auto-fusion puise désormais dans le **coffre de camp** les objets **identifiés, non verrouillés et sans set** nécessaires à un trio.
- **Transferts minimaux** : pour libérer de la place, elle déplace d'abord au coffre le **strict minimum** d'objets non protégés — jamais verrouillés, jamais communs, jamais la meilleure pièce d'inventaire pour leur emplacement ni un objet d'un groupe de fusion de plus de 3 pièces.
- **Restauration en fin de passage** : les objets déplacés par le passage sont remis en inventaire s'il reste de la place.
- **Plafond du coffre** : les envois automatiques s'arrêtent quand le coffre atteint **500 objets**.
- **Journal** : nouvelles lignes « Auto-fusion · … » (repris du coffre, déplacé(s) au coffre, restauré(s) en inventaire) et « … déplacé au coffre », **traduites en anglais** à l'affichage sans modifier le format brut du journal.

## Serments du jour — XP

- **XP d'un serment** : `max(flatReward(or de base, palier) ; 6 % de xpNext(niveau) ; XP d'un monstre normal du palier courant)`.
- **Plancher de début de partie** : l'ancienne XP égale à l'or reçu reste le plancher ; un serment vaut désormais environ **6 % du niveau courant**, soit **≈ 18 % par jour** pour les trois serments.
- **Journée parfaite** et récompenses en or/éclats inchangées.

## Documentation et règles

- **`docs/règles.md` et `docs/règles.html`** synchronisés : auto-fusion avec le coffre de camp (section Fusion) et nouvelle formule d'XP des serments (section Récompenses).
- **Guide complet, manuel et assets embarqués** mis à jour (auto-optimisation, fusion et coffre, serments) puis régénérés avec le badge **0.39.0**.
- **Spécifications** : `docs/spec-auto-optimisation.md`, `docs/plan-equilibrage-consommables.md` et `docs/README.md` alignés.

## Données et compatibilité

- **Sauvegarde v15 inchangée**, aucune migration ; télémétrie **schéma 8** inchangée.
- **Équilibrage** : seule l'XP des serments change ; gardiens, butin, consommables, auto-ration et modificateurs inchangés.
- **415 tests** unitaires (24 suites), lint Android OK, encodage propre, constantes (110 / 141) et documents alignés.
- Même `applicationId` (`com.brunothesatellite.idlesteprpg`) et même clé release (`CN=La Marche des Ames`) : mise à jour croisée Play ↔ GitHub sans perte de données.

## Installation

- **APK** : `La-Marche-des-Ames-v0.39.0.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.39.0.aab` pour Play.
- SHA-256 APK : F89AB075C7532AD2238E58047BA7E8203563BA6BF6D74B3B9383D8E5B816BB5C
- SHA-256 AAB : 89309287A8A842C1232D76D5BAF23E477CAF359D9AB5F7D60A8C1A3ED82BFC74
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## Validation

- **415 / 415** tests unitaires (24 suites), lint Android OK, `check_encoding.py`, `check_constants.py` (110 / 141), `check_hero_items.py` (315/315), `check_docs.py` OK.
- Contrôles PAD : pack `soundtrack_pack` **102** pistes, base **0**, `fast-follow` ; APK GitHub **102** pistes, aucune classe Play Core ; AAB Play sans `REQUEST_INSTALL_PACKAGES`.
- Signature release vérifiée (`CN=La Marche des Ames`).
- **APK GitHub release** : `La-Marche-des-Ames-v0.39.0.apk` — `versionCode 119`, `versionName 0.39.0`.
- **AAB Play** : `La-Marche-des-Ames-v0.39.0.aab`.

## English summary

v0.39.0 extends auto-fusion to the camp stash and aligns daily oath XP with the Altar and Statue. Auto-fusion (excluding sets and legendaries, up to 8 fusions per pass) now draws identified, unlocked, non-set items needed for a trio from the camp stash. To free inventory space it first moves the strict minimum of unprotected items to the stash (never locked, common, the best inventory piece for its slot, or an item from a fusion group larger than 3); items moved by the pass are restored to the inventory at the end if room frees up, and automatic sends stop when the stash reaches 500 items. Journal lines for auto-fusion and stash moves are translated into English without changing the raw journal format. Oath XP is now `max(flatReward(base gold, floor); 6% of xpNext(level); one normal monster XP at the current floor)`, keeping the legacy gold-based XP as an early-game floor: about 6% of the current level per oath, roughly 18% per day for three oaths. Rules, full guide, manual and specs are updated; save v15 and telemetry schema 8 are unchanged, and only oath XP changes in balance. 415/415 tests (24 suites), Android lint, encoding, constants and docs checks pass. SHA-256 APK : F89AB075C7532AD2238E58047BA7E8203563BA6BF6D74B3B9383D8E5B816BB5C. SHA-256 AAB : 89309287A8A842C1232D76D5BAF23E477CAF359D9AB5F7D60A8C1A3ED82BFC74.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

## v0.38.1 - 2026-12-20

**Titre :** DungeonStep - La Marche des Ames v0.38.1
**Assets :** La-Marche-des-Ames-v0.38.1.aab (111,3 Mo), La-Marche-des-Ames-v0.38.1.apk (132,7 Mo)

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

## v0.37.17 - 2026-12-19

**Titre :** DungeonStep - La Marche des Ames v0.37.17
**Assets :** La-Marche-des-Ames-v0.37.17.aab (110,7 Mo), La-Marche-des-Ames-v0.37.17.apk (132,0 Mo)

# DungeonStep - La Marche des Âmes v0.37.17

> Ergonomie du camp, des filtres et des fiches objet, avec documentation et captures actualisées.

## Camp

- **Journal depuis le camp** : le journal s'ouvre par-dessus le camp, qui reste conservé dessous ; Retour ramène au camp.
- **En-tête du camp** : croix de fermeture à droite, lune à gauche, icône pixel de feu de camp.
- **Accès plein écran à AMÉLIORER** : l'onglet Améliorer s'ouvre en overlay plein écran depuis le camp ; Retour ramène au camp.

## Filtres de l'inventaire et du coffre

- **Puces sans défilement horizontal** : les filtres tiennent sur la largeur disponible, avec ellipse si le libellé est trop long.
- **Emplacement et rareté basculables** : un second appui sur la puce active la désélectionne (retour à TOUT).
- **NON IDENTIFIÉ cumulable avec l'emplacement** : le filtre NON IDENTIFIÉ respecte aussi le filtre d'emplacement ; rareté, ensemble et fusion restent ignorés ou désactivés dans ce mode.
- **PRENDRE LES OBJETS AFFICHÉS** suit les filtres actifs.

## Fiche objet

- **AU COFFRE** est déplacé dans les actions du bas, à côté de VENDRE, loin de la croix de fermeture.
- Libellé court `AU COFFRE` / `TO STASH`, avec la description complète conservée pour l'accessibilité.

## Documentation et captures

- **Règles** : la pause cite désormais l'écran **INVENTAIRE** comme overlay bloquant (horloge de jeu gelée).
- **Guide complet, manuel et captures FR/EN** actualisés (camp, filtres, fiches, inventaire).
- Guides et manuels régénérés avec le badge **0.37.17**.

## Données et compatibilité

- **Sauvegarde v15** inchangée, aucune migration ; télémétrie **schéma 8** inchangée.
- **Règles de jeu et équilibrage inchangés** : gardiens, butin, consommables, auto-ration, modificateurs.
- **399 tests** unitaires (23 suites), lint Android OK, encodage propre, constantes (110 / 141) et documents alignés.
- Même `applicationId` (`com.brunothesatellite.idlesteprpg`) et même clé release (`CN=La Marche des Ames`) : mise à jour croisée Play ↔ GitHub sans perte de données.

## Installation

- **APK** : `La-Marche-des-Ames-v0.37.17.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.37.17.aab` pour Play.
- SHA-256 APK : 2CC832DF2EB1B1382BBED6D3BDEBCB740D33D1BB1CA0554FB09833E1993B640B
- SHA-256 AAB : 5FED289CC03F156FA89F6DC952B7FDDE65880B373B9174A955EF12B40EBC5CF8
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## Validation

- **399 / 399** tests unitaires (23 suites), lint Android OK, `check_encoding.py`, `check_constants.py` (110 / 141), `check_hero_items.py` (315/315), `check_docs.py` OK.
- Contrôles PAD : pack `soundtrack_pack` **102** pistes, base **0**, `fast-follow` ; APK GitHub **102** pistes, aucune classe Play Core ; AAB Play sans `REQUEST_INSTALL_PACKAGES`.
- Signature release vérifiée (`CN=La Marche des Ames`).
- **APK GitHub release** : `La-Marche-des-Ames-v0.37.17.apk` — `versionCode 116`, `versionName 0.37.17`.
- **AAB Play** : `La-Marche-des-Ames-v0.37.17.aab`.

## English summary

v0.37.17 polishes the camp, inventory filters and item sheet. Opening the journal from camp now keeps camp underneath, and the Upgrades tab opens as a fullscreen overlay that returns to camp; the camp header gets the close cross on the right, the moon on the left and a pixel campfire icon. Filter chips no longer scroll horizontally (ellipsis when needed), slot and rarity chips toggle off on a second tap, and the NON IDENTIFIED filter can now combine with a slot while still ignoring rarity, set and fusion. The item sheet moves `TO STASH` into the bottom action row next to SELL, away from the close cross. Rules, full guide, manual and FR/EN screenshots are updated (the pause rule now names the INVENTORY screen). Rules, balance, save v15 and telemetry schema 8 are unchanged. 399/399 tests, Android lint, encoding, constants and docs checks pass. SHA-256 APK : 2CC832DF2EB1B1382BBED6D3BDEBCB740D33D1BB1CA0554FB09833E1993B640B. SHA-256 AAB : 5FED289CC03F156FA89F6DC952B7FDDE65880B373B9174A955EF12B40EBC5CF8.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

## v0.37.16 - 2026-12-19

**Titre :** DungeonStep - La Marche des Ames v0.37.16
**Assets :** La-Marche-des-Ames-v0.37.16.aab (110,7 Mo), La-Marche-des-Ames-v0.37.16.apk (132,0 Mo)

# DungeonStep - La Marche des Âmes v0.37.16



> Inventaire repensé : un écran INVENTAIRE plein écran à deux onglets, partagé avec le tableau de bord et accessible depuis le HUD ou le camp.



## Inventaire plein écran à deux onglets



- **Écran INVENTAIRE** : l'ancien plein écran SAC devient INVENTAIRE avec deux onglets, **Équipement** et **Consommables**. Le bouton **Ouvrir en plein écran** de l'onglet Inventaire (icône d'agrandissement en haut à droite) ouvre la section active : Équipement depuis l'onglet Équipement, Consommables depuis l'onglet Consommables.

- **Tableau de bord et plein écran partagent** la section active, le tri, les filtres et l'ouverture du coffre ; la position de défilement reste propre à chaque surface. L'onglet Équipement reprend les six emplacements, le butin, les filtres et le coffre de camp ; l'onglet Consommables reprend les soins, les buffs et les effets actifs.

- **Accès rapides** : le bouton **SAC** du HUD ouvre directement l'inventaire sur l'onglet **Consommables**. Au camp, **INVENTAIRE** ouvre l'onglet **Équipement** et **POTIONS** l'onglet **Consommables**, par-dessus le camp ; fermer l'inventaire ramène au camp.

- **Navigation** : le plein écran reste sous les fiches objet et de coffre, gèle la marche et la synchronisation, et conserve l'onglet, le tri et les filtres en revenant d'une fiche.



## Documentation et captures



- **Vocabulaire harmonisé FR/EN** : inventaire, équipement et sac (`GLOSSARY.md`, guide complet, manuel, `docs/consommables.md`).

- **Captures actualisées FR/EN** : onglet Inventaire du tableau de bord (bouton Ouvrir en plein écran visible), onglet Consommables, écran INVENTAIRE plein écran sur Équipement et sur Consommables ; copies alignées dans le manuel et les assets embarqués.

- Guide complet et manuel régénérés (badges de version 0.37.16).



## Données et compatibilité



- **Sauvegarde v15** inchangée, aucune migration ; télémétrie **schéma 8** inchangée.

- **Règles et équilibrage inchangés** : gardiens, butin, consommables, auto-ration, modificateurs.

- **397 tests** unitaires (23 suites), lint Android OK, encodage propre, constantes (110 / 141) et documents alignés.

- Même `applicationId` (`com.brunothesatellite.idlesteprpg`) et même clé release (`CN=La Marche des Ames`) : mise à jour croisée Play ↔ GitHub sans perte de données.



## Installation



- **APK** : `La-Marche-des-Ames-v0.37.16.apk` (Android 14+).

- **AAB** : `La-Marche-des-Ames-v0.37.16.aab` pour Play.

- SHA-256 APK : ECA51AE62A503312D4CE3C131ECACC91BABCAA9ECA4B2487196580129889B3D9

- SHA-256 AAB : E8286609D0B23A26A03EBB2A440F3F263510298EE5F77D6AC9B5905537EF1EAF

- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.

- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)



## Guide complet (spoilers)



- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)

- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)



## Validation



- **397 / 397** tests unitaires (23 suites), lint Android OK, `check_encoding.py`, `check_constants.py` (110 / 141), `check_hero_items.py` (315/315), `check_docs.py` OK.

- Parcours de l'inventaire vérifié sur l'AVD `MarcheTest` (API 35, 1080×2400) en français et en anglais : onglet Inventaire, plein écran Équipement, onglet et plein écran Consommables.



## English summary



v0.37.16 redesigns the inventory: the dashboard **Inventory** tab and the fullscreen **INVENTORY** screen share two tabs, **Equipment** and **Consumables**, the active section, sorting, filters and the camp stash, while keeping separate scroll positions. The expand button follows the active section; the HUD **BAG** button opens Consumables directly, and at camp INVENTORY and POTIONS open the inventory over the camp. Vocabulary, full guide, manual and FR/EN screenshots are updated. Rules and balance (guardians, loot, consumables, auto-ration, modifiers), save v15 and telemetry schema 8 are unchanged. 397/397 tests, Android lint, encoding, constants and docs checks pass. SHA-256 APK : ECA51AE62A503312D4CE3C131ECACC91BABCAA9ECA4B2487196580129889B3D9. SHA-256 AAB : E8286609D0B23A26A03EBB2A440F3F263510298EE5F77D6AC9B5905537EF1EAF.



---



Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

## v0.37.15 - 2026-12-19

**Titre :** DungeonStep - La Marche des Ames v0.37.15
**Assets :** La-Marche-des-Ames-v0.37.15.aab (110,4 Mo), La-Marche-des-Ames-v0.37.15.apk (131,7 Mo)

# DungeonStep - La Marche des Âmes v0.37.15

> Garde-fou de scaling haut EHP : la release récupère de la pression au très haut niveau sans toucher la zone normale ni la debug.

## Équilibrage — garde-fou ATQ gardien (paliers 81-499)

- **ATQ adaptative des gardiens** : plafond historique **×1,40** maintenu jusqu'à un ratio EHP de **3,5**.
- **Zone haute EHP** : au-delà de 3,5, pente douce de **×1,40 à ×2,0** jusqu'à un ratio de 4,0, puis plafond **×2,0**.
- **Portée** : paliers **81-499** uniquement. Les paliers ≤80 (zone normale, debug incluse), le palier 100 et le boss final 500 (plafond ×2,50) sont inchangés.
- **Effet sur le compte release réel** (ratio 3,81) : ATQ gardien de **×1,40 à ×1,77** (+26,6 % de dégâts gardiens), pour faire baisser les PV fin et réactiver auto-rations et potions.
- **Inchangés** : PV/TTK des gardiens, auto-ration, butin, consommables, verrouillage 0.37.14, sauvegarde v15, télémétrie 8.

## Étape 0 — zone normale mesurée (18/12/2026, 8 graines × 5 000 pas)

Ratio EHP brut (avant caps) mesuré sur les appels de gardien aux paliers 81-499 :

| Profil / compte | Médiane | p90 | p95 | p99 | Max |
|---|---:|---:|---:|---:|---:|
| Debug réel (rapport 26, palier 72) | — | — | — | — | 1,815 |
| `passif_auto_game` (debug simulé) | 1,80 | 2,78 | 3,07 | 3,35 | 3,47 |
| `optimise` | 2,08 | 2,81 | 3,07 | 3,41 | 3,84 |
| `hyper` (fusion 5) | 2,35 | 3,24 | 3,47 | 4,69 | 4,98 |
| Release réel (rapport 25, palier 222) | — | — | — | — | 3,809 |
| Nouveau compte `hyper` fusion 8 | 3,84 | 5,47 | 6,16 | 7,22 | 7,69 |

Le genou est fixé à **3,5** : `passif_auto_game` reste 100 % inchangé, `optimise` seulement 0,85 % de ses appels, `hyper` 4,7 %. La release réelle est à 3,81.

## Simulateur et non-régression

- Option **`--max-fusion-level`** ajoutée (défaut 5) pour tester les fusions 6-8.
- Matrice 5 profils × 5k/8k/15k × 8 graines : **120/120 runs finis**, 8/8 partout, séries ≤3 (24/24 par profil), 0 déficit 7 jours.
- Comparaison avant/après :
  - `passif_plus`, `normal`, `optimise` : résultats identiques ;
  - `passif_auto_game` : identique sauf 15k conso médiane 1,264 → **1,282** (victoires et 0-1 inchangés) ;
  - `hyper` : 8k conso 1,276 → 1,282 et 15k 1,293 → **1,307** (victoires 97,4-98,0 % inchangées).
- Profil frais `hyper` fusion 8 (5k) : **99,1 % de victoires, conso 1,107** — encore trop facile : l'étape 2 (budget stats plates/régén/fusion) reste à faire pour les nouveaux comptes qui poussent les fusions au-delà de 5.

## Données et compatibilité

- **Sauvegarde v15** inchangée, migration automatique ; télémétrie **schéma 8**.
- **395 tests** unitaires (23 suites), lint Android OK, encodage propre, constantes (110 / 141) et documents alignés.
- Même `applicationId` (`com.brunothesatellite.idlesteprpg`) et même clé release (`CN=La Marche des Ames`) : mise à jour croisée Play ↔ GitHub sans perte de données.

## Installation

- **APK** : `La-Marche-des-Ames-v0.37.15.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.37.15.aab` pour Play.
- SHA-256 APK : 053CCCEA1EAF6A29E9C5DAC9648268704B1B70E3A0119CE625CECE6FB2FBF42E
- SHA-256 AAB : D626060EA305B89C571FF44FDC1F78B95DC9FEDBB63776B84F3A48F40E0EAE32
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## Validation

- **395 / 395** tests unitaires (23 suites), lint Android OK, `check_encoding.py`, `check_constants.py` (110 / 141), `check_hero_items.py` (315/315), `check_docs.py` OK.
- Contrôles PAD : pack `soundtrack_pack` **102** pistes, base **0**, `fast-follow` ; APK GitHub **102** pistes, aucune classe Play Core ; AAB Play sans `REQUEST_INSTALL_PACKAGES`.
- Signature release vérifiée (`CN=La Marche des Ames`, empreinte SHA-256 `0F:1A:F2:6C:56:21:F0:AD:7A:AD:09:DB:BB:70:9C:52:99:E5:F0:88:52:2A:D7:BB:91:E2:C2:68:E1:67:8F:BE`).
- **APK GitHub release** : `La-Marche-des-Ames-v0.37.15.apk` — `versionCode 114`, `versionName 0.37.15` — 131,7 Mo (138 055 358 octets).
- **AAB Play** : `La-Marche-des-Ames-v0.37.15.aab` — 110,4 Mo (115 780 410 octets).

## English summary

v0.37.15 adds a high-EHP guardian attack guard for floors 81-499: the ×1.40 attack cap is unchanged up to an EHP ratio of 3.5, then rises smoothly to ×2.0 at ratio 4.0. Normal-range profiles are essentially untouched (debug and `passif_auto_game` unchanged, `optimise` identical, `hyper` only slightly at 8k/15k) while the release account at ratio 3.81 moves from ×1.40 to ×1.77 guardian attack. The simulator gains `--max-fusion-level`; the 120-run matrix still completes 120/120 with all streaks ≤3 and zero 7-day deficits. A fresh hyper-fusion-8 profile is still too easy (99.1% wins, 1.107 consumables), confirming phase 2 (flat stats/regen/fusion budget) remains needed. Save v15 and telemetry schema 8 are unchanged. 395/395 tests, Android lint, encoding, constants and docs checks pass. SHA-256 APK : 053CCCEA1EAF6A29E9C5DAC9648268704B1B70E3A0119CE625CECE6FB2FBF42E. SHA-256 AAB : D626060EA305B89C571FF44FDC1F78B95DC9FEDBB63776B84F3A48F40E0EAE32.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

## v0.35.2 - 2026-12-11

**Titre :** DungeonStep - La Marche des Ames v0.35.2
**Assets :** La-Marche-des-Ames-v0.35.2.aab (110,1 Mo), La-Marche-des-Ames-v0.35.2.apk (131,4 Mo)

# DungeonStep - La Marche des Âmes v0.35.2

> Migration technique de la bande son vers Play Asset Delivery, sans aucun changement de gameplay.

## Bande son en Play Asset Delivery

- Les **102 pistes d'ambiance** `.ogg` sont désormais livrées par un module **Play Asset Delivery** `install-time` (`soundtrack_pack`), séparé du module de base.
- Sur Play, la musique reste disponible dès le premier lancement, comme avant ; les mises à jour de l'application ne retéléchargent plus les pistes.
- Les **APK GitHub restent autonomes** : la bande son est réinjectée dans la variante `github`, donc la musique est intégrée à l'APK sideloadé.
- Aucun chemin d'asset ni code audio n'est modifié : `asset:///music/...` fonctionne à l'identique.
- **Aucun changement de gameplay**, d'équilibrage, d'interface ni de sauvegarde.

## Première mise à jour Play plus volumineuse

- Le pack `soundtrack_pack` est nouveau : la **première** mise à jour Play télécharge les ~97 Mio de musique **une seule fois**.
- Les mises à jour suivantes ne prennent que les différences (delta patching) et restent légères.
- Prévoir environ **2× la taille du pack** d'espace libre pendant l'installation ; en cas d'espace insuffisant, Play conserve l'ancienne version, sans perte de données.

## Données et compatibilité

- **Sauvegarde v13 inchangée**, aucune migration.
- Même `applicationId` (`com.brunothesatellite.idlesteprpg`) et même clé de signature (`CN=La Marche des Ames`) : la mise à jour croisée Play ↔ GitHub conserve les données.
- **326 tests** unitaires, lint Android OK, encodage propre, documents alignés.

## Installation

- **APK** : `La-Marche-des-Ames-v0.35.2.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.35.2.aab` pour Play.
- SHA-256 APK : B8978A2C154A995D47B66935596B37EF3155E49AC121883E26AD13B10FF3E9F1
- SHA-256 AAB : 4C3EB4EE0693DA14C41747B0A741E04E99DA60FA484AFCBF83E7C62CBF4F4E5F
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## English summary

The soundtrack moves to a **Play Asset Delivery** `install-time` module, with **no gameplay change**. The 102 ambient tracks now ship in the `soundtrack_pack` module on Play, while GitHub APKs stay self-contained through the `github` source set. The **first Play update downloads the music once (~97 MiB)**; later updates only fetch the differences. Save v13 is unchanged and cross-channel updates keep your data. 326 unit tests, green Android lint, clean encoding and checked docs. SHA-256 APK : B8978A2C154A995D47B66935596B37EF3155E49AC121883E26AD13B10FF3E9F1.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

## v0.35.1 - 2026-12-11

**Titre :** DungeonStep - La Marche des Ames v0.35.1
**Assets :** La-Marche-des-Ames-v0.35.1.aab (115,4 Mo), La-Marche-des-Ames-v0.35.1.apk (137,8 Mo)

# DungeonStep - La Marche des Âmes v0.35.1

> Correctif de la veillée gratuite au camp et alignement de la documentation sur le jeu livré.

## Veillée gratuite

- La veillée gratuite est de nouveau utilisable **deux fois par jour** au camp, conformément à `FREE_REST_PER_DAY`.
- Les libellés FR/EN annoncent désormais le bon soin : **+20 % PV · 2 fois par jour** (au lieu de 15 % et une fois).
- Le bouton reste grisé quand les deux veillées du jour sont consommées ou que les PV sont complets.

## Documentation

- La **fusion est documentée comme gratuite** : aucun éclat ni or, seuls les 3 objets sont consommés. Aucun changement de comportement, la fusion l'était déjà dans le jeu.
- Règles, guide complet et documentation fonctionnelle alignés sur le code 0.35.0.
- Notes Play recentrées sur les changements depuis la 0.34.3, avec les entrées 0.35.0 et 0.34.5.

## Données et compatibilité

- **Sauvegarde v13 inchangée**, aucune migration.
- **326 tests** unitaires, lint Android OK, encodage propre, documents alignés.

## Installation

- **APK** : `La-Marche-des-Ames-v0.35.1.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.35.1.aab` pour Play.
- SHA-256 APK : 8FF25D56552D3D80F04D05FD15B3D53C25F2DCB83FA403600A47FC1815D48092
- SHA-256 AAB : F9376D3946BDC9E1A824DB1D286549FF45D106C869AA054C1F5C970F93C4EC78
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## English summary

The free camp vigil can be used **twice a day** again, and its FR/EN labels now show **+20% HP · twice a day** instead of 15% once. Documentation is aligned with the shipped 0.35.0 code: item fusion is documented as **free** (no shard or gold, only the three items), with no behaviour change. Save v13 is unchanged, 326 unit tests, green Android lint, clean encoding and docs checked. SHA-256 APK : 8FF25D56552D3D80F04D05FD15B3D53C25F2DCB83FA403600A47FC1815D48092.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

## v0.35.0 - 2026-12-10

**Titre :** DungeonStep - La Marche des Ames v0.35.0
**Assets :** La-Marche-des-Ames-v0.35.0.aab (115,4 Mo), La-Marche-des-Ames-v0.35.0.apk (137,8 Mo)

# DungeonStep - La Marche des Âmes v0.35.0

> Le palier devient réellement long de 1 000 pas (portail à 100 m), et une rencontre ouverte au passage de minuit ne bloque plus la marche.

## Palier de 1 000 pas

- Le portail du gardien passe de **90 à 100 m** : un palier contient désormais **9 combats normaux** (10 à 90 m, dont deux `hard`) puis le gardien.
- **1 000 pas = 100 m = un palier complet**, gardien inclus. Le portail reste gratuit et ne consomme aucun pas.
- La jauge atteint **100 %** au portail, le compteur affiche `100 / 100 m` et le faux « 10 m restants » disparaît.
- Le farm d'un palier coûte désormais 1 000 pas, comme un palier normal.
- `FLOOR_METERS` (constante dupliquée et morte) est supprimé : `Balance.Target.GATE_METERS` est l'unique source de vérité, reprise par les trois simulateurs.

## Correctif rencontre au passage de minuit

- Une rencontre spéciale encore ouverte au reset quotidien pouvait laisser le mode `special` sans données : la marche restait figée malgré la réserve de pas.
- Le reset repasse maintenant en marche et saute le point déjà consommé.
- Les sauvegardes déjà bloquées sont **réparées au chargement**, sans perte de pas, de distance ni de palier.

## Équilibrage

- Simulation 900 → 1 000 pas sur 500 paliers : **+7,4 % à +12,7 % de jours** selon profil et rythme, **+10 % à +13 % de combats normaux**.
- Les profils prudents subissent moins de replis ; le profil normal en subit davantage à cause du second combat `hard` de 90 m.
- Option retenue : accepter l'allongement d'environ 10 % à budget de pas constant. Détail : `docs/analyse-progression-1000-pas.md`.

## Données et compatibilité

- **Sauvegarde v13 inchangée**, aucune migration.
- Une sauvegarde en mode portail reste lisible : le dernier palier peut se terminer à l'ancienne, les suivants passent à 1 000 pas.
- **326 tests** unitaires, lint Android OK, encodage propre, documents alignés.

## Installation

- **APK** : `La-Marche-des-Ames-v0.35.0.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.35.0.aab` pour Play.
- SHA-256 APK : 01587095D1B3CEBBF2B00CD4731270165B3E573F97E9193AA5C342B5624C36DA
- SHA-256 AAB : 530C67F6F7E767ED8CF142E714FCA0898FCDBC759042494F3CF1AD26DA15E803
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## English summary

Floor length is now **1,000 steps**: the guardian gate moved from 90 m to 100 m, adding a ninth normal fight (90 m) before the boss. The UI reaches 100% at the gate, farming a floor costs 1,000 steps, and `FLOOR_METERS` is gone in favor of a single `GATE_METERS` source. A special encounter left open at the daily reset no longer freezes movement: the reset resumes walking and existing stuck saves are repaired on load. Simulation over 500 floors shows +7.4% to +12.7% days depending on profile, with +10% to +13% normal fights. Save v13 is unchanged, 326 unit tests, green Android lint, clean encoding and docs checked. SHA-256 APK : 01587095D1B3CEBBF2B00CD4731270165B3E573F97E9193AA5C342B5624C36DA.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

## v0.34.5 - 2026-12-10

**Titre :** DungeonStep - La Marche des Ames v0.34.5
**Assets :** La-Marche-des-Ames-v0.34.5.aab (115,4 Mo), La-Marche-des-Ames-v0.34.5.apk (137,8 Mo)

# DungeonStep - La Marche des Âmes v0.34.5

> Le guide complet gagne une annexe des 26 ensembles et une planche d'équipement sans double scrollbar, et les noms de créatures FR/EN sont harmonisés.

## Guide complet — Annexe des ensembles

- Nouvelle **Annexe — Ensembles** : les **26 ensembles** du jeu (11 de base, 15 d'extension), les séries de paliers où ils tombent et leurs bonus à **2, 4 et 6 pièces**.
- Le tableau est **généré au build depuis les sources du jeu** : noms, paliers et bonus restent alignés sur le code, sans recopie manuelle.
- L'annexe est disponible en **français et en anglais**, avec les intitulés de sets traduits comme dans le Codex.
- Les colonnes s'empilent sur mobile ; le tableau reste lisible à l'impression.

## Guide complet — Annexe Équipement

- La planche d'équipement intégrée s'adapte désormais à sa **hauteur réelle** : plus de barre de défilement interne ni de **double scrollbar** dans la page du guide.
- Le redimensionnement suit le chargement, la rotation et les changements de taille de fenêtre.

## Noms de créatures

- **153 noms français** corrigés : ordre des mots, hybrides anglais et accords. Exemples : `Mana vipère` → **Vipère de mana**, `Trapdoor araignée` → **Araignée piégeuse**, `Guerrier homme-poisson`, `Scarabée foreur`, `Mite de courroux`.
- **59 noms anglais** rendus descriptifs : les variantes numérotées deviennent des noms de créatures. Exemples : `Hydra 5` → **Five-Headed Hydra**, `Butterfly 1` → **Blue Butterfly**, `Hell Wizard 50` → **Minor Hell Wizard**, `Abomination Large 1` → **Legged Abomination**.
- **Codex et guide FR/EN régénérés** : 636 noms par langue, alignés sur `strings.xml` et vérifiés par `tools/check_docs.py`.

## Données et compatibilité

- **Sauvegarde v13 inchangée**, aucune migration.
- **323 tests** unitaires, lint Android OK, encodage propre, documents alignés.
- Aucun changement de règles, d'équilibrage ou de comportement de jeu : le lot est documentaire et i18n.

## Installation

- **APK** : `La-Marche-des-Ames-v0.34.5.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.34.5.aab` pour Play.
- SHA-256 APK : 145770AA7881071A9998AF35EC9B4E2BF8EBE26CCF5C0C023FEEF9A7214CF182
- SHA-256 AAB : D2287A4AE79755AE9BF769104E8ABC9C8348ABCF56AE1C5C473197BB7486CC93
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## English summary

v0.34.5 adds a **26-set annex** to the complete guide (11 base sets, 15 extensions, floor ranges and 2/4/6-piece bonuses, generated from the game sources at build time in FR and EN) and fixes the embedded equipment board so it grows to its real height with no nested scrollbar. It also harmonises creature names: 153 French fixes and 59 descriptive English names (`Hydra 5` → **Five-Headed Hydra**, `Butterfly 1` → **Blue Butterfly**, `Hell Wizard 50` → **Minor Hell Wizard**). The Codex and both guides are regenerated with 636 aligned names per language. Save v13 is unchanged, 323 unit tests, green Android lint, clean encoding and docs checked. SHA-256 APK : 145770AA7881071A9998AF35EC9B4E2BF8EBE26CCF5C0C023FEEF9A7214CF182.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

## v0.34.4 - 2026-12-09

**Titre :** DungeonStep - La Marche des Ames v0.34.4
**Assets :** La-Marche-des-Ames-v0.34.4.aab (115,4 Mo), La-Marche-des-Ames-v0.34.4.apk (137,8 Mo)

# DungeonStep - La Marche des Âmes v0.34.4

> Le bandeau de scène passe à trois slots : les tags de statut ne glissent plus sous les chips SAC et COFFRE, quelle que soit la taille du texte.

## Bandeau de scène

- Le bandeau haut est désormais une **rangée à trois slots** : boutons à gauche, statut au centre, chips `SAC` et `COFFRE` à droite. Les trois groupes ne se partagent plus la même surface.
- Les tags de statut (`PRESSION`, `RÉCUPÉRATION`, `FORÇAGE DU COFFRE`, phases de gardien…) sont **centrés et contraints à la largeur libre** : plus de texte sous les chips, en portrait comme en paysage.
- Les tags courts restent sur une ligne, les plus longs passent à 2–3 lignes avec une ellipse seulement en dernier recours.
- Les chips `SAC` et `COFFRE` ont un fond **opaque** : le contenu de la scène ne transparaît plus derrière le libellé, le compteur ou le minuteur.
- La barre de progression du coffre passe à **40 dp** en mode compact pour laisser la place aux textes.

## Bandeaux de gardien

- Le bandeau de gardien utilise toute la largeur utile et accepte **deux lignes**, au lieu d'être tronqué.
- Le bandeau compact du paysage n'est plus plafonné à 200 dp ; les noms longs ne sont plus coupés.
- La hauteur du HUD augmente quand deux tags sont empilés ou passent sur plusieurs lignes ; la zone de jeu reste sous le bandeau.

## Données et compatibilité

- **Sauvegarde v13 inchangée**, aucune migration.
- **323 tests** unitaires, lint Android OK, encodage propre.
- Aucun changement de règles, d'équilibrage ou de comportement de jeu : le correctif est limité au HUD.
- Validation sur appareil (Pixel 7a) : **19 captures**, tailles Petit/Normal/Grand/Maximal, FR et EN, portrait et paysage, sans recouvrement.

## Installation

- **APK** : `La-Marche-des-Ames-v0.34.4.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.34.4.aab` pour Play.
- SHA-256 APK : 81048820B1D195B6AED41789F2E32F257BE8DAE41AA66BFA4A85E1BC814A3B7E
- SHA-256 AAB : DBB22EA97B9C6DD4962ED3CDD1E0201BFDAD52707F6B0898D4F34F758618D3CC
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## Statistiques du projet

- [Page de statistiques](https://brunothesatellite.github.io/idle-step-rpg/stats.html)

## English summary

v0.34.4 moves the scene header to a three-slot row: buttons on the left, status tags in the centre and the `BAG`/`CHEST` chips on the right, so status text no longer slides under the chips at any text size, in portrait or landscape. Tags are centred, wrap to 2–3 lines and ellipsize only as a last resort; the bag and chest chips are now opaque, and the chest progress bar is 40 dp in compact mode. Guardian banners span the full usable width over up to two lines. Save v13 is unchanged, no gameplay or balance change, 323 unit tests, green Android lint. SHA-256 APK : 81048820B1D195B6AED41789F2E32F257BE8DAE41AA66BFA4A85E1BC814A3B7E.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

## v0.34.3 - 2026-12-08

**Titre :** DungeonStep - La Marche des Ames v0.34.3
**Assets :** La-Marche-des-Ames-v0.34.3.aab (115,4 Mo), La-Marche-des-Ames-v0.34.3.apk (137,8 Mo)

# DungeonStep - La Marche des Âmes v0.34.3

> Les améliorations de camp retrouvent leur vrai plafond après le palier 101, et « Pas vifs » s'arrête au dernier niveau réellement utile.

## Améliorations de camp

- Après le **palier 101**, `Lame affûtée`, `Souffle ancien` et `Pas vifs` affichent de nouveau un plafond de **60** au lieu de rester bloqués à 30.
- `Pas vifs` s'arrête au dernier niveau qui augmente encore la VIT avant le plafond **4,00**.
- Le bouton affiche **MAX VIT** quand la VIT est au plafond.
- Les niveaux de `Pas vifs` déjà achetés sont conservés ; aucun remboursement automatique.
- Les dix barres de progression sont maintenant proportionnelles au plafond réel.

## Cohérence

- L'achat manuel, l'auto-optimisation et les serments utilisent le même plafond effectif.
- Le jeu ne propose plus un achat de camp qui ne changerait aucune statistique.

## Données et compatibilité

- **Sauvegarde v13 inchangée**, aucune migration.
- **323 tests** unitaires, lint Android OK, encodage propre.
- Aucun changement d'équilibrage : les plafonds de statistiques et les coûts restent identiques.

## Installation

- **APK** : `La-Marche-des-Ames-v0.34.3.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.34.3.aab` pour Play.
- SHA-256 APK : 0A75939C5965D0FCF97567EFD83770FD8D498671B748E7AC877E9BD7E7BF4FB8
- SHA-256 AAB : F093FEDC9AFA605A575E9E287C569CB29D97D27B8861AE6E355A31E1DEFB52D0
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## Statistiques du projet

- [Page de statistiques](https://brunothesatellite.github.io/idle-step-rpg/stats.html)

## English summary

v0.34.3 restores the real camp upgrade cap of 60 after floor 101 and stops Pas vifs at the last useful level before the 4.00 VIT cap, showing MAX VIT. Existing purchased levels are kept, and progress bars now scale to the real cap. Manual purchases, auto-optimization and oaths share the same effective cap. Save v13 is unchanged, 323 unit tests, green Android lint. SHA-256 APK : 0A75939C5965D0FCF97567EFD83770FD8D498671B748E7AC877E9BD7E7BF4FB8.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

## v0.34.2 - 2026-12-08

**Titre :** DungeonStep - La Marche des Ames v0.34.2
**Assets :** La-Marche-des-Ames-v0.34.2.aab (110,1 Mo), La-Marche-des-Ames-v0.34.2.apk (131,4 Mo)

# DungeonStep - La Marche des Âmes v0.34.2

> La seconde passe de noms français corrige les matières, les zombies, les élémentaires et les rôles, et le guide complet retrouve un Codex à jour.

## Noms de créatures, suite

- **87 corrections supplémentaires** dans le Codex FR.
- Matières et domaines remis dans l'ordre français : `Lave poisson` → **Poisson de lave**, `Lave serpent` → **Serpent de lave**, `Feu drake` → **Drakon de feu**, `Enfer porc` → **Porc infernal**.
- Zombies corrigés : `Zombi de ogre` → **Ogre zombie**, `Zombi de tortue` → **Tortue zombie**, `Zombi de kraken head` → **Tête de kraken zombie**.
- Élémentaires et statues : `Terre elemental` → **Élémentaire de terre**, `Eau elemental` → **Élémentaire d'eau**.
- Rôles remis dans l'ordre français : `Orc grand prêtre` → **Grand prêtre orc**, `Naga guerrier` → **Guerrier naga**, `Gnoll chaman` → **Chaman gnoll**.
- Hybrides nettoyés : `Two à deux têtes ogre` → **Ogre à deux têtes**, `Hideux thing I` → **Chose hideuse I**, `Insubstantial feu follet` → **Feu follet insubstantiel**, `Beast` → **Bête**.

## Guide complet

- Codex FR et EN régénéré.
- Badges de version remis à **0.34.2**.
- Les 636 noms de créatures FR du guide correspondent à `values-fr/strings.xml`.
- Le guide EN, encore en 0.32.0, est également remis à jour.

## Pipeline des documents

- Le guide est désormais régénéré par `generateFullGuide` au build, comme le manuel.
- `tools/check_docs.py` vérifie les noms du Codex et les badges de version.
- Les workflows CI vérifient que les documents générés sont bien commités.

## Données et compatibilité

- **Sauvegarde v13 inchangée**, aucune migration.
- **322 tests** unitaires, lint Android OK, encodage propre.
- Aucun changement d'équilibrage, de progression ou de récompense.

## Installation

- **APK** : `La-Marche-des-Ames-v0.34.2.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.34.2.aab` pour Play.
- SHA-256 APK : CB4A22448A52E736CF37F6706016F8744F56884F6BBF3AFBF221F489B9B52D9C
- SHA-256 AAB : AD176E13C8AD39EE846B8AD8D9B1EC6401A47B9CF427E4FD891EA6A70D90F925
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## Statistiques du projet

- [Page de statistiques](https://brunothesatellite.github.io/idle-step-rpg/stats.html)

## English summary

v0.34.2 is the second French creature-name pass: 87 more fixes for materials, zombies, elementals, roles and English hybrids (Poisson de lave, Ogre zombie, Ogre à deux têtes, Bête). The FR and EN complete guides were regenerated, their version badges updated to 0.34.2, and the build now regenerates the guide while CI checks the docs. Save v13 is unchanged, 322 unit tests, green Android lint. SHA-256 APK : CB4A22448A52E736CF37F6706016F8744F56884F6BBF3AFBF221F489B9B52D9C.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

---

## v0.34.1 - 2026-12-08

**Titre :** DungeonStep - La Marche des Ames v0.34.1
**Assets :** La-Marche-des-Ames-v0.34.1.aab (110,1 Mo), La-Marche-des-Ames-v0.34.1.apk (131,4 Mo)

# DungeonStep - La Marche des Âmes v0.34.1

> Les noms de créatures français sont corrigés, et le combat affiche enfin ces noms traduits au lieu des noms anglais bruts.

## Noms de créatures

- **141 corrections** dans les noms français des créatures.
- Ordre des adjectifs corrigé : `Electric anguille` → **Anguille électrique**, `Géant gecko` → **Gecko géant**, `Jaune serpent` → **Serpent jaune**.
- Accords et genres corrigés : `Grand momie` → **Grande momie**, `Mort bleu` → **Mort bleue**.
- Hybrides anglais/français nettoyés : `Kraken tentacule` → **Tentacule de kraken**, `Chaos rejeton` → **Rejeton du chaos**, `Pierre golem` → **Golem de pierre**.
- Noms restés en anglais traduits lorsque c'était utile : `Jellyfish` → **Méduse**, `Bumblebee` → **Bourdon**, `Hellwing` → **Aile infernale**, `Demonspawn` → **Engeance**.

## Combat et Codex

- En français, la **plaque ennemie** et les dialogues de combat utilisent désormais les noms traduits, comme le Codex.
- Les noms trop longs pour la plaque ont une version courte : **Dragon bourbeux**, **Drakon bourbeux**, **Engeance**, **Corps de tourbe**, **Mage spriggan**.
- Le Codex affiche les noms complets sans troncature.

## Données et compatibilité

- **Sauvegarde v13 inchangée**, aucune migration.
- **322 tests** unitaires, lint Android OK, encodage propre.
- Aucun changement d'équilibrage, de progression ou de récompense.

## Installation

- **APK** : `La-Marche-des-Ames-v0.34.1.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.34.1.aab` pour Play.
- SHA-256 APK : 06F5B958D9BC6E6AF7BA45F5137CB8E581F8D5A072B9A69AF7A06B31C572132C
- SHA-256 AAB : AA06844DF10B12CB168AE71389167AF74C8B15AC86E0A0CA948C1C55931A8078
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## Statistiques du projet

- [Page de statistiques](https://brunothesatellite.github.io/idle-step-rpg/stats.html)

## English summary

v0.34.1 fixes 141 French creature names (adjective order, gender, English/French hybrids and untranslated names). Combat now uses the localized names in French, like the Codex, and the longest labels have shorter forms (Dragon bourbeux, Drakon bourbeux, Engeance, Corps de tourbe, Mage spriggan). Save v13 is unchanged, 322 unit tests, green Android lint. No balance or progression changes. SHA-256 APK : 06F5B958D9BC6E6AF7BA45F5137CB8E581F8D5A072B9A69AF7A06B31C572132C.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

---

## v0.34.0 - 2026-12-08

**Titre :** DungeonStep - La Marche des Ames v0.34.0
**Assets :** La-Marche-des-Ames-v0.34.0.aab (110,1 Mo), La-Marche-des-Ames-v0.34.0.apk (131,4 Mo)

# DungeonStep - La Marche des Âmes v0.34.0

> Gardiens 2.0 : la pression monte progressivement, les potions ont une vraie recharge, et le camp reste lisible quand le marchand s'ouvre.

## Gardiens 2.0

- Pression à deux paliers : **2/3 PV**, puis **50 % PV**.
- La pression et les caps de puissance montent progressivement du **palier 1 au 51**, puis restent pleins.
- Ondes de choc télégraphiées à **15 %**, puis **20 %** des PV max, avec la réduction de dégâts appliquée à moitié.
- Soins passifs verrouillés **3 s** après une capacité de gardien.
- Le boss du **100** conserve ses phases renforcées ; le **boss final 500** reste exclu de la pression.
- Scaling des gardiens élargi à **×1,60 PV / ×1,80 ATQ** pour absorber l'arc +35 % du palier 101.

## Potions et soins

- Recharge globale des soins : **3 s** ; élixir du veilleur : **15 s** ; les buffs n'ont pas de recharge.
- Sous pression, les potions manuelles restent utilisables mais leur soin est plafonné à **-50 %**.
- L'auto-ration est réduite d'un tiers à pleine pression (**30 % PV**).
- Disque de recharge décroissant plus lisible, partagé entre le sac et l'inventaire.
- Suppression des toasts de succès qui masquaient les objets suivants.

## Camp et lisibilité

- Le marchand de camp décale désormais la tente, le feu et Kaelen **en bloc**, sans écraser la scène.
- La scène se réduit uniformément si nécessaire à taille de texte maximale.
- Le dégagement sous le feu évite que la carte recouvre les bûches.

## Données et compatibilité

- Sauvegarde **v13**, migration automatique.
- **322 tests** unitaires, lint Android OK, encodage propre.
- Aucun changement d'`applicationId`.

## Installation

- **APK** : `La-Marche-des-Ames-v0.34.0.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.34.0.aab` pour Play.
- SHA-256 APK : A9233A1C7C8B706AFC893198FCC26CAE0383C89FCE03717F9F2C2461511E9945
- SHA-256 AAB : 8CBD6916F720E10EA34C69215BE39D39744C45BC7AE28F16922C9D35A99EFC49
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) — [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## English summary

Guardians 2.0: progressive pressure up to floor 51, telegraphed shockwaves, heal lock, capped manual heals and potion cooldowns (3 s, 15 s for the elixir). The camp merchant now shifts the tent, fire and hero as one group. Updated manual and complete guide in French and English. Save v13 compatible, 322 unit tests, green Android lint. SHA-256 APK : A9233A1C7C8B706AFC893198FCC26CAE0383C89FCE03717F9F2C2461511E9945.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

---

## v0.33.1 - 2026-12-07

**Titre :** DungeonStep - La Marche des Ames v0.33.1
**Assets :** La-Marche-des-Ames-v0.33.1.aab (109,6 Mo), La-Marche-des-Ames-v0.33.1.apk (130,9 Mo)

# DungeonStep - La Marche des Âmes v0.33.1

> Les combats de gardien restent lisibles : le nom, la capacité et la barre de vie ne sont plus recouverts par le bandeau ni par le coffre, en portrait comme en paysage.

## Scène en flux

- La scène est structurée en **Column** : HUD haut mesuré, **zone de jeu pondérée**, puis HUD bas. La plaque du gardien ne peut plus remonter sous le bandeau ou les chips.
- Actions Sync/Pause sur une ligne, SAC et coffre sur une ligne, bandeau de niveau et effets confinés à la zone de jeu.
- Part de scène portrait adaptée : **46 %** (Petit/Normal), **50 %** (Grand), **54 %** (Maximal) ; le Dashboard défile.

## Bandeau de gardien en paysage

- Bandeau compact d'une ligne `GARDIEN · Nom · Niv.` dans la rangée haute, centré entre les boutons et SAC/coffre.
- Il remplace le spacer de 16 dp : aucune hauteur retirée à la zone de jeu, la plaque reste dégagée.
- Le modificateur n'est plus affiché deux fois : la plaque porte le nom complet (`DISPATER · BLINDÉ`), le bandeau garde le nom de base.
- Bandeau plein conservé en portrait ; bandeau de niveau toujours masqué en paysage.

## Données et compatibilité

- **Sauvegarde v13 inchangée**, aucune migration.
- **307 tests** unitaires, lint Android OK, encodage propre.

## Installation

- **APK** : `La-Marche-des-Ames-v0.33.1.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.33.1.aab` pour Play.
- SHA-256 APK : ff7623c3f2e88cdb56d801a48890b83fb94e8dc82f2285c66e564690a9517b8c
- SHA-256 AAB : 87e4d1451b02f378c321e6d2fd5b314a18dc65c16bf57ae70915ceda05c955dd
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## English summary

v0.33.1 fixes guardian fight readability. The scene now flows as a measured top HUD, a weighted play area and a bottom HUD, so the guardian plate can no longer be hidden behind the boss banner or the chest chip. In landscape, a compact one-line guardian banner (GUARDIAN · Name · Lv.) sits in the free gap between the action buttons and the bag/chest chips, replacing the old 16 dp spacer without shrinking the play area. Portrait keeps the full banner. The boss modifier is no longer duplicated: the plate carries the full name. Save v13 is unchanged. 307 unit tests, green lint. SHA-256 APK : ff7623c3f2e88cdb56d801a48890b83fb94e8dc82f2285c66e564690a9517b8c.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

---

## v0.33.0 - 2026-12-07

**Titre :** DungeonStep - La Marche des Ames v0.33.0
**Assets :** La-Marche-des-Ames-v0.33.0.aab (109,6 Mo), La-Marche-des-Ames-v0.33.0.apk (130,9 Mo)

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

---

## v0.32.0 - 2026-12-05

**Titre :** DungeonStep - La Marche des Ames v0.32.0
**Assets :** La-Marche-des-Ames-v0.32.0.aab (114,9 Mo), La-Marche-des-Ames-v0.32.0.apk (137,2 Mo)

# DungeonStep - La Marche des Âmes v0.32.0

> Le coffre et l'inventaire passent aux filtres au doigt, et le Trône reçoit cinq ensembles hauts niveaux jusqu'au 500.

## Filtres sans clavier

- Suppression des deux champs texte : plus de clavier dans l'inventaire ni dans le sélecteur d'ensembles.
- **Filtres de rareté** : Commun, Inhabituel, Rare, Épique, Légendaire.
- **Filtres d'emplacement** : Arme, Tête, Torse, Mains, Bottes, Talisman.
- **Tri par nom** et **tri par ensemble**, en plus de Score, Rareté et Niveau.
- **Sélecteur d'ensemble** unique, groupé en **Base 1–100** et **Extension 101–500**, avec compteurs `découvertes / possédées`.
- Les filtres s'appliquent **à l'inventaire et au coffre de camp**.
- `PRENDRE LES OBJETS AFFICHÉS (N)` ne prend que les objets visibles.

## Coffre de camp

- Le **nom complet de l'ensemble** apparaît sous la rareté : `RARE · BOIS DES ÂMES`.
- Compteur total / affiché quand un filtre est actif.
- État vide clair avec `TOUT AFFICHER`.
- Le bouton de reprise en bloc s'adapte aux objets filtrés.

## Codex des ensembles

- Quatre états distincts : **équipé**, **possédé**, **trouvé puis absent**, **jamais trouvé**.
- Badge **rond rouge barré** sur une pièce découverte mais vendue, démontée ou fusionnée.
- Compteurs par set : `Collection x/6 · Possédées y/6 · Équipées z/6`.
- Légende explicite dans l'onglet Ensembles.

## Cinq sets 101–500

| Set | Bande | Bonus 6 pièces |
|---|---|---|
| **Mangrove** | 101–160 | +12 % VIT, +0,8 PV/s, −4 % dégâts subis |
| **Marée noire** | 161–240 | +12 % PV, +8 % vol de vie, +0,4 PV/s |
| **Prisme** | 241–320 | +6 % crit., +24 % dégâts crit., +4 % ATQ |
| **Zénith** | 321–400 | +12 % ATQ, +16 % dégâts gardiens, +4 % VIT |
| **Éternité** | 401–500 | +12 % ATQ, +12 % PV, +4 % réduction, +6 % dégâts crit. |

Répartition des drops :

- Mangrove : Fosses de vase, Cavernes fongiques
- Marée noire : Hauts-fonds, Cathédrale des marées
- Prisme : Cavernes de cristal, Laboratoire interdit
- Zénith : Ziggurat, Désert de verre
- Éternité : Trône brisé, Trône de l'Ultra

Les bonus restent dans le budget des sets existants : aucun set ne domine strictement un autre, ils changent la forme de la puissance.

## Codex et exploits

- **26 ensembles** au total : 11 de base et 15 d'extension.
- L'exploit secret **« Maître des ensembles »** passe à **26 sets**.
- **438 créatures** et **201 gardiens** restent les cibles du Codex.

## Données et compatibilité

- **Sauvegarde v13 inchangée**, aucune migration.
- Les anciennes découvertes de sets sont conservées ; les nouvelles pièces s'ajoutent à la collection.
- **307 tests** unitaires, lint Android OK, CI et Pages vertes.

## Installation

- **APK GitHub** : `La-Marche-des-Ames-v0.32.0.apk` (Android 14+).
- **AAB Play** : `La-Marche-des-Ames-v0.32.0.aab`.
- SHA-256 APK : `a8180af7345c0f493be1fb15004fefb77ced8960b541fbe74cc9af26764d1c3f`
- SHA-256 AAB : `53cb101759dbe5a823f85e3ae5e93f4b7f363676d27c46fa29707b4c6d3eea60`
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## English summary

v0.32.0 removes the text fields from the inventory and set selector, replacing them with rarity chips, slot filters, Name/Set sorting and a grouped set picker. Filters now apply to both the bag and the camp stash, and the filtered bulk action only takes visible items. The camp stash shows the full set name under rarity. The Sets Codex distinguishes equipped, owned, discovered-but-absent and unknown pieces, with a red slashed badge for pieces sold, dismantled or fused. Five new sets cover floors 101–500: Mangrove, Black Tide, Prism, Zenith and Eternity, with sidegrade bonuses and new drop mappings. The secret "Master of sets" now requires 26 sets. Save v13 is unchanged. 307 unit tests, green lint. SHA-256 APK: `a8180af7345c0f493be1fb15004fefb77ced8960b541fbe74cc9af26764d1c3f`.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

## v0.31.1 - 2026-12-05

**Titre :** DungeonStep - La Marche des Ames v0.31.1
**Assets :** La-Marche-des-Ames-v0.31.1.aab (109,6 Mo), La-Marche-des-Ames-v0.31.1.apk (130,8 Mo)

# DungeonStep - La Marche des Âmes v0.31.1

> Correctif de publication Play : le même jeu que la 0.31.0, avec un AAB Play propre et un `versionCode` 83.

## Correctif de publication Play

- L'AAB de la v0.31.0 avait été construit depuis la variante **GitHub** : il déclarait `REQUEST_INSTALL_PACKAGES` et embarquait l'updater.
- La v0.31.1 fournit l'AAB de la variante **Play**, sans permission d'installation ni mise à jour GitHub.
- `versionCode 83` : Google Play refuse de réutiliser le code 82 déjà associé à l'upload précédent.
- **Aucun changement de gameplay**, de sauvegarde ou d'équilibrage.

## Contenu inchangé

- **Trône des Âmes** en trois actes (71–100), 20 créatures dont 8 échos.
- **Héraut du Trône** au 80, **Vice-roi déchu** au 90, **Asmodée** au 100.
- Cartes narratives, palettes, particules et musiques par acte.
- Codex : **438 créatures** et **201 gardiens**.

## Données et compatibilité

- **Sauvegarde v13 inchangée**, aucune migration.
- **302 tests** unitaires, lint Android OK.
- APK GitHub et AAB Play signés avec la même clé release.

## Installation

- **APK GitHub** : `La-Marche-des-Ames-v0.31.1.apk` (Android 14+).
- **AAB Play** : `La-Marche-des-Ames-v0.31.1.aab`.
- SHA-256 APK : `d812a8c8d67839296fef77085150bc845300ec76c5a5fe392edc19fe1aec36a8`
- SHA-256 AAB : `b6039f07e33935b776b3867295484999954fcad2fbf0915e1625f2e026d87317`
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## English summary

v0.31.1 is a Play publication fix. The v0.31.0 AAB had been built from the GitHub flavour and declared `REQUEST_INSTALL_PACKAGES`; v0.31.1 ships the proper Play AAB without the installer permission or GitHub updater. Version code 83 is required because Play already associates code 82 with the previous upload. Gameplay, save data and balance are unchanged: the Throne of Souls still has three acts, 20 creatures including 8 echoes, named guardians at 80/90/100, narrative cards, per-act music and a 438/201 Codex. 302 unit tests, green lint. SHA-256 APK: `d812a8c8d67839296fef77085150bc845300ec76c5a5fe392edc19fe1aec36a8`.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

---

## v0.31.0 - 2026-12-05

**Titre :** DungeonStep - La Marche des Ames v0.31.0
**Assets :** La-Marche-des-Ames-v0.31.0.aab (114,9 Mo), La-Marche-des-Ames-v0.31.0.apk (137,2 Mo)

# DungeonStep - La Marche des Âmes v0.31.0

> Le Trône des Âmes devient un vrai chapitre : trois actes, vingt monstres, des gardiens nommés et une transition vers le Chapitre II.

## Le Trône des Âmes — 71–100

- **Trois actes** de dix paliers : **Les Marches** (71–80), **Le Trône brisé — Échos** (81–90) et **Le Seuil** (91–100).
- **20 monstres** dans le biome, dont **8 échos** des biomes précédents : Goule du Trône, Araignée de braise, Golem de scories, Tréant noirci, Horreur du Trône, Éfrit du Trône, Ogre du Trône, Griffon des cimes.
- Budgets moyens quasi neutres : les échos échangent PV, ATQ et intervalle sans multiplicateur d'or ou d'XP.

## Gardiens et boss

- **Mère des Abysses** au 75, **Héraut du Trône** au 80, **Vice-roi déchu** au 90, **Asmodée** au 100.
- **Antée, le Seuil** rejoint le pool aléatoire du Trône ; Asmodée devient le boss fixe du palier 100.
- **Édit du Trône**, **Serment brisé** et **Verdict du Trône** mélangent des capacités existantes à valeurs réduites.
- Le boss du 100 joue réellement ses **trois phases** (frappe, pression, rupture) **sans gagner d'ATQ** ni accélérer ses capacités.
- Le cap du 100 reste **narratif et cosmétique** : aucun bonus de puissance gratuit.

## Cartes de chapitre

- Cartes d'ouverture pour les **actes 71, 81 et 91** : titre, lore et règle du biome, sans roster ni checklist.
- Cartes de **première rencontre** pour les gardiens 75/80/90/100 : nom, épithète et capacité, **sans formules**.
- Carte **« Le Seuil est franchi »** au 100, puis ouverture du **Chapitre II — Les marches lointaines**.
- Une seule fois par sauvegarde, et la **marche et le combat sont suspendus** pendant la lecture.
- Les détails mécaniques restent dans le **Codex** et sur le portail du gardien.

## Ambiance et audio

- **Palettes et particules dédiées** : braise pour les Marches, noir et or pour les Échos, or pâle pour le Seuil.
- **Trois musiques d'acte**, deux variantes chacune : `throne_marches`, `throne_echoes`, `throne_seuil`.
- **Effets de capacité colorés** : or pour l'Édit, pourpre pour le Serment, braise pour le Verdict.
- **Sprites retravaillés** du Héraut du Trône et du Vice-roi déchu : plus de contraste et de relief.

## Codex, exploits et documentation

- **438 créatures** et **201 gardiens** au Codex.
- Capstones « Toutes les créatures » et « Tous les gardiens » ajustés.
- Guide complet FR/EN, manuel, règles et annexes mis à jour avec les trois actes, les échos, les boss et le cap du 100.
- Trois pistes d'acte documentées et écoutables dans le guide.

## Données et compatibilité

- **Sauvegarde v13 inchangée**, aucune migration bloquante.
- Nouveau champ optionnel pour les cartes déjà lues ; les anciennes sauvegardes restent valides.
- Plafonds d'éclats (24) et de rations (30) inchangés.
- **302 tests** unitaires, lint Android OK, CI et Pages vertes.

## Installation

- **APK** : `La-Marche-des-Ames-v0.31.0.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.31.0.aab` pour la distribution Play.
- SHA-256 APK : `a553b5dec81dd56acd09bf0990237b83d751ffef5442523e72605d28c4181d72`
- SHA-256 AAB : `16a91e7110f38ab750724f413c62e69482d91e7cd43d58e640baca962cd45fd3`
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## English summary

v0.31.0 turns the Throne of Souls into a real chapter: three acts at floors 71–80, 81–90 and 91–100, 20 creatures including 8 echoes, and named guardians at 75/80/90/100. Antaeus joins the random Throne pool while Asmodeus becomes the fixed floor-100 boss with a three-phase Verdict that adds no raw power. Narrative act and boss cards appear once per save, pause walking and combat while open, and avoid spoiling formulas. Each act gets its own palette, particles and music (two variants each), ability flashes are colour-coded, and the Herald and Fallen Viceroy sprites were reworked for contrast. The Codex now holds 438 creatures and 201 guardians. Save v13 is unchanged. 302 unit tests, green lint. SHA-256 APK: `a553b5dec81dd56acd09bf0990237b83d751ffef5442523e72605d28c4181d72`.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

## v0.30.0 - 2026-12-04

**Titre :** DungeonStep - La Marche des Ames v0.30.0
**Assets :** La-Marche-des-Ames-v0.30.0.aab (109,2 Mo), La-Marche-des-Ames-v0.30.0.apk (131,3 Mo)

# DungeonStep - La Marche des Âmes v0.30.0

> Le paper doll par objet arrive : l'équipement se voit dans la scène et le widget, avec une sauvegarde fiable et des slots manuels protégés.

## Paper doll par objet

- **315 sprites** générés pour les 63 silhouettes d'objets × 5 raretés.
- Le héros porte désormais chaque pièce réellement équipée : corps, pieds, tête, mains, arme et talisman.
- Le rendu est identique dans la scène et le widget.
- L'ancien rendu reste disponible derrière `USE_LEGACY_PAPER_DOLL`.

## Équipement et sauvegarde

- Les slots équipés à la main ne sont plus remplacés par l'auto-optimisation.
- « Équiper le meilleur » et la réactivation de l'auto-optimisation reprennent la main sur tous les slots.
- Sauvegarde immédiate après tout changement d'équipement, même entre deux objets visuellement identiques.
- Widget redessiné uniquement lorsque le visuel change ; PNG périmé ignoré.
- Sprite manquant : couche transparente au lieu d'un carré gris.
- Corps absent : repli pantalon.
- Doublons de slot normalisés au chargement.

## Guide complet

- Table des **48 biomes** complétée en FR et EN.
- **120 exploits** et **24 serments** documentés intégralement.
- Annexe « Équipement » avec la planche complète du paper doll.
- Rencontres spéciales dynamiques documentées.

## Rencontres et événements

- L'autel affiche l'XP réellement scalée.
- La statue affiche son coût en or et son XP réels.
- Le coffre scellé affiche sa mise et son gain réels.
- Les journaux utilisent les montants dynamiques.

## Correctifs

- La Mère des Abysses est signalée comme récurrente (25, 75, 125…), pas comme un boss unique au palier 25.
- L'Âme Première n'apparaît plus dans la rotation du Trône des Âmes : elle est réservée au palier 500.
- Les quatre méga-bosses 100/200/300/400 (Antée, Géryon, Tiamat, Lom Lobon) entrent dans le Codex ; le capstone « Tous les gardiens » passe à **199**.
- Les titres de rang progressent après le palier 100 avec les biomes d'extension ; « Légende des Âmes » reste le titre du palier 100 et du boss final 500.
- Règles alignées sur la courbe continue : butin **×16**, forge **20 → 40**.

## Données et compatibilité

- **Sauvegarde v13 inchangée**, aucune migration supplémentaire.
- Plafonds d'éclats (24) et de rations (30) inchangés.
- **297 tests** unitaires, lint Android OK.
- Couverture paper doll vérifiée : **315 / 315** sprites.

## Installation

- **APK** : `La-Marche-des-Ames-v0.30.0.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.30.0.aab` pour la distribution Play.
- SHA-256 APK : 818cd70d8a3f6a00c0e10f2e15d22b52c4d6b72bc399d06329f8e0f3e1deb90e
- SHA-256 AAB : cd0592fb578ecc6db302021c299fefa50ff0d197f87263138455107fa645e9b2
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## English summary

v0.30.0 adds a per-item paper doll: 315 sprites across 63 item silhouettes and five rarities, rendered in both the scene and the widget. Manually equipped slots are protected from auto-optimisation, equipment changes save immediately, missing sprites fall back cleanly and duplicate slots are normalised. The complete guide now covers all 48 biomes, 120 achievements and 24 oaths, with a full equipment sheet. Special encounters show dynamic costs and rewards. The Mother of the Abyss is shown as recurring, the First Soul is reserved for floor 500, and the four mega-bosses at floors 100/200/300/400 are now included in the Codex (199 guardians). Rank titles progress beyond floor 100. Save v13 is unchanged. 297 unit tests, green lint. SHA-256 APK : 818cd70d8a3f6a00c0e10f2e15d22b52c4d6b72bc399d06329f8e0f3e1deb90e.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

## v0.29.1 - 2026-12-04

**Titre :** DungeonStep - La Marche des Ames v0.29.1
**Assets :** La-Marche-des-Ames-v0.29.1.aab (109,0 Mo), La-Marche-des-Ames-v0.29.1.apk (131,1 Mo)

# DungeonStep - La Marche des Âmes v0.29.1

> Les objets de haut palier redeviennent utiles, avec des prix cohérents et un pari enfin indexé sur l’économie réelle.

## Objets

- **Une seule courbe de puissance de 1 à 500** : fin de la frontière héritée au palier 101.
- Les plafonds ×6 / ×12 sont remplacés par un plafond unique **×16**.
- Paliers 1–200 : progression inchangée.
- Palier 500 : un objet est **1,33× plus puissant** qu’avant, au lieu de plafonner comme au palier 200.
- Niveaux d’amélioration continus : **20 au palier 1, 24 au 100, 28 au 200, 40 au 500**. Plus de saut brutal à 101.

## Prix et vente

- Le prix marchand est désormais indexé sur la **puissance de l’objet** et sur l’**or d’un monstre normal**.
- La valeur de vente suit la même logique : au moins la valeur de puissance, sinon 40 % du prix marchand.
- Exemple au palier 500 : un objet rare se vend environ **6 300 or** et coûte environ **15 800 or** chez le marchand.
- Les fiches d’objet affichent la valeur de vente réelle.

## Pari / coffre scellé

- La mise n’est plus figée à 100 or : elle suit l’or d’un monstre normal.
- `mise = max(100 ; 0,50 × orMonstre)` ; `gain = 3 × mise`.
- Chance conservée : **45 %**.
- Palier 100 : 1 377 / 4 131. Palier 500 : 15 813 / 47 439.

## Correctifs et règles

- La popup de l’autel affiche maintenant l’XP réellement scalée, plus « 180 XP » fixe.
- Règles complétées : autel/offrande, source, marchand, statue, pari, et autres événements de marche.

## Données et compatibilité

- **Sauvegarde v13 inchangée**, aucune migration supplémentaire.
- Plafonds d’éclats (24) et de rations (30) inchangés.
- **282 tests** unitaires, lint Android OK.
- Simulation 1→500 : 56/60 parties terminées avant, **60/60 après**, avec des replis encore présents.

## Installation

- **APK** : `La-Marche-des-Ames-v0.29.1.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.29.1.aab` pour la distribution Play.
- SHA-256 APK : 810a23d323c7cc599515ce6e807fc010dc788bf80f1ce2db1c741cb6215ec538
- SHA-256 AAB : d8da50c62414360ab2d8ed2d876731eefb4e154dde4a43a874cc76ab450f967a
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## English summary

v0.29.1 removes the legacy floor-101 item cap and uses a single power curve from 1 to 500, capped at ×16. Items remain unchanged through floor 200 and become meaningfully stronger at floor 500. Merchant prices and sale values now follow item power and normal-monster gold; upgrade levels scale continuously from 20 to 40. The sealed-chest bet uses a stake indexed on monster gold and pays 3× the stake at 45% odds. The altar popup now shows its real scaled XP. Save v13 is unchanged. 282 unit tests, green lint. SHA-256 APK : 810a23d323c7cc599515ce6e807fc010dc788bf80f1ce2db1c741cb6215ec538.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

## v0.29.0 - 2026-12-03

**Titre :** DungeonStep - La Marche des Ames v0.29.0
**Assets :** La-Marche-des-Ames-v0.29.0.aab (103,9 Mo, 1 téléchargement), La-Marche-des-Ames-v0.29.0.apk (125,0 Mo, 1 téléchargement)

# DungeonStep - La Marche des Âmes v0.29.0

> 120 exploits à collectionner et 24 serments qui changent chaque jour.

## Exploits

- **120 hauts faits** répartis en six catégories : Marche, Combat, Butin, Exploration, Serments et Défis.
- Carte « derniers exploits » sur l'onglet Stats, avec total et progression globale.
- Popup complète : filtres par catégorie et par état, critères détaillés, progression et dates.
- **12 grands objectifs** (capstones) et six secrets masqués en `???` tant qu'ils ne sont pas découverts.
- Exploits **purement cosmétiques** : aucun bonus de puissance, aucun objet, aucun or.
- Les sauvegardes existantes sont rétro-remplies avec la mention **« acquis avant le suivi »**.
- Toast et entrée de journal à chaque déblocage.

## Serments du jour

- **24 serments** dans huit familles : marche, distance, gardiens, Chasse, coffres, forge, camp et rencontres.
- **3 serments tirés chaque jour**, dans trois familles différentes, dont au moins une marche ou un coffre.
- Cibles et récompenses figées pour la journée ; certains serments de marche et d'or s'adaptent au palier.
- Le trio de la veille n'est jamais répété exactement.
- Un serment de rencontre garantit une rencontre spéciale dans la journée.
- Progression et réclamation persistantes ; la carte de l'onglet Stats affiche les trois serments réels.

## Écran de fin et export

- Nouvelle carte **EXPLOITS** dans le bilan du palier 500 : total, pourcentage, catégories, grands objectifs, exploits débloqués et dates.
- Bouton pour ouvrir la popup complète depuis la fin.
- **Rapport HTML** enrichi : les 120 exploits, critères, dates, capstones et secrets masqués, en plus des statistiques existantes.

## Récompenses scalées

- L'or des coffres, l'XP de l'autel, les offrandes de la statue, les paris, le marchand errant, l'or des serments et des annexes suivent désormais le palier.
- Les plafonds d'éclats et de rations restent **inchangés** ; ces ressources ne servent pas de monnaie de scaling.
- Les consommables de coffre peuvent être plus rares et plus nombreux à haut palier.
- Le bonus plat de fusion suit le palier.

## Performances et interface

- La popup des exploits met le jeu en pause et utilise un instantané figé : plus de saccades au défilement.
- Le journal met en cache les noms de créatures et le filtre courant.
- Nouvelles **icônes pixel-art** pour les catégories d'exploits.
- Les clics ne traversent plus les popups Exploits, Codex, Onboarding et les transitions de biome.
- Nouvelle installation : la taille du texte est réglée par défaut sur **« Très grand »**. Les joueurs existants conservent leur réglage.

## Données et compatibilité

- **Sauvegarde v13** : migration automatique depuis la v12, sans perte des serments du jour déjà réclamés.
- Les anciens exploits remplis sont datés « acquis avant le suivi » ; les nouveaux reçoivent une date réelle.
- **281 tests** unitaires, lint Android OK.
- Manuel FR/EN et spécifications fonctionnelles mis à jour.

## Installation

- **APK** : `La-Marche-des-Ames-v0.29.0.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.29.0.aab` pour la distribution Play.
- SHA-256 APK : 519a4a8a55f9fc63b8fb63c4c8b00aded8c88727f2b81b50177c50b0e2df363a
- SHA-256 AAB : 91d3577d5e790d255c77b4d573706e7d064e179f66ef4fc6b05b1edfb7ffdea8
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## English summary

v0.29.0 adds 120 cosmetic feats with a filterable popup, progress, criteria and dates, plus 12 capstones and hidden secrets. Existing saves are backfilled with an “earned before tracking” label. Daily oaths now draw 3 of 24 definitions from 8 families, with deterministic selection, anti-repeat, floor-scaled targets and a guaranteed encounter when the encounter oath is drawn. The floor 500 summary and the HTML report include the feat collection. Save v13 migrates automatically. New installs default to the "Very large" text size; existing players keep their setting. Flat rewards now scale with floor (chest gold, altar XP, statue, bets, wandering merchant, oath and annex gold) while shard and ration caps stay unchanged. 281 unit tests, green lint. SHA-256 APK : 519a4a8a55f9fc63b8fb63c4c8b00aded8c88727f2b81b50177c50b0e2df363a.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

---

## v0.28.2 - 2026-12-02

**Titre :** DungeonStep - La Marche des Ames v0.28.2
**Assets :** La-Marche-des-Ames-v0.28.2.aab (103.8 Mo, 2 téléchargements), La-Marche-des-Ames-v0.28.2.apk (124.8 Mo, 1 téléchargement)

# DungeonStep - La Marche des Âmes v0.28.2

> Le portail ne soigne plus, et les fusions affichent enfin leur rang.

## Portail du gardien

- **Plus de régénération gratuite** : attendre devant le gardien ne remonte plus les PV.
- La régénération reprend en marche, en farm, en combat (au tiers) et dès que le gardien est engagé.
- Le camp, les rations et les potions restent les moyens de récupérer.
- Une ligne dans le portail rappelle la règle : « Le gardien veille : les PV ne se régénèrent pas ici. »

## Fusions

- **Rang visible** : `Fusion I`, `Fusion II`, `Fusion III`… au lieu de « fusionné fusionné ».
- Au-delà de X : `Fusion ×11`, `Fusion ×12`, etc.
- Le nom de base est stocké proprement ; le rang n'est plus empilé dans la sauvegarde.
- **Anciennes sauvegardes** : les noms `X fusionné fusionné…` sont normalisés au chargement.
- **Codex** : plus d'entrées `X fusionné` ; les anciennes sont nettoyées.

## Données et compatibilité

- Pas de changement de numéro de sauvegarde (v12) ; migration inchangée.
- **244 tests** unitaires, lint Android OK.
- Manuel FR/EN mis à jour pour la fusion et le portail.

## Installation

- **APK** : `La-Marche-des-Ames-v0.28.2.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.28.2.aab` pour la distribution Play.
- SHA-256 APK : 65b9e3e2e986a0bf873291026307f92bbd893b72a3901682c942d8072164659c
- SHA-256 AAB : 90e067674002cd882f9a6ad906707d7324ff0ea323551232cca722ac74b5963f
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## English summary

v0.28.2 stops HP regeneration while the guardian gate is open, so waiting at the gate is no longer a free full heal; regeneration resumes while walking, farming, fighting and after engaging the guardian. Fused items now show a rank (`Fusion I`, `Fusion II`, `Fusion III`…, then `Fusion ×N` beyond X) instead of stacking "fusionné" suffixes, and old stacked names are normalized on load. The Codex no longer records fused suffixes. The FR/EN manual is updated. Save v12, 244 unit tests, green lint. SHA-256 APK : 65b9e3e2e986a0bf873291026307f92bbd893b72a3901682c942d8072164659c.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

## v0.28.1 - 2026-12-02

**Titre :** DungeonStep - La Marche des Ames v0.28.1
**Assets :** La-Marche-des-Ames-v0.28.1.aab (103.8 Mo, 2 téléchargement(s)), La-Marche-des-Ames-v0.28.1.apk (124.8 Mo, 2 téléchargement(s))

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
- SHA-256 APK : 5458fd192c3296ee0386ece8fb5556f9bb71123fbe87d978e7c3a85d33a778f0
- SHA-256 AAB : 14d0b03bee48ebaa8b996add6c9b4a277f397ef9f88fcd06c4ff68f3664af2bf
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## English summary

v0.28.1 fixes Back navigation with a real screen stack, so Back always closes the visible screen and never reopens a hidden one. Settings and the Garmin screen close together, the guardian gate asks for confirmation before exiting, and camps, journals, consumables, chests, item sheets, the Codex and encounters close in the right order. Garmin now accepts a day with `totalSteps: null` without losing the other days, decodes day by day, and keeps today's steps when a new source is first imported. The sync log uses readable ISO timestamps and multi-line HTTP details. Save v12, 239 unit tests, green lint. SHA-256 APK : 5458fd192c3296ee0386ece8fb5556f9bb71123fbe87d978e7c3a85d33a778f0.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

## v0.28.0 - 2026-11-30

**Titre :** DungeonStep - La Marche des Ames v0.28.0
**Assets :** `La-Marche-des-Ames-v0.28.0.aab` (103.8 Mo, 1 téléchargement(s)), `La-Marche-des-Ames-v0.28.0.apk` (124.8 Mo, 1 téléchargement(s))

# DungeonStep - La Marche des Âmes v0.28.0

> Trois sorts de gardien, et une interface qui ne bouge plus.

## Sorts de gardien

- **Givre** : gèle le gardien pendant 4 s, avec badge, compteur et son de glace.
- **Brasier** : retire 20 % des PV maximum du gardien, avec flash, braises et son de feu.
- **Châtiment** : foudroie le gardien (éclair, crâne, secousse et vibration, son de glas). Une fois par jour, interdit sur les paliers jalons, au palier 25 et au palier 500.
- **Une utilisation par combat** : Givre et Brasier ne peuvent être lancés qu'une fois chacun par affrontement. Seul Châtiment demande une confirmation.
- **Prix en pas** : le coût augmente avec le palier et reste affiché sur chaque sort. Un sort est grisé si la réserve est insuffisante, s'il a déjà servi ou s'il est interdit ici.
- **Châtiment sans butin** : aucun objet, éclat ou ration de gardien ; la progression, l'or et l'XP restent acquis.
- **Bouton SORTS compact** : un seul bouton flottant pendant les combats de gardien, au-dessus du HUD, sans déplacer les unités, les plaques de vie ni le HUD. Il ouvre un panneau de trois icônes.
- **Interface** : le bouton pause, les plaques de Kaelen et du gardien et le bouton SAC ne sont plus recouverts.
- **Manuel** : nouvelle section « Les sorts de gardien » (FR/EN) avec une capture du panneau.
- **Sauvegarde v12**, migration automatique depuis la v11.
- **215 tests** unitaires, lint Android OK.

## Installation

- **APK** : `La-Marche-des-Ames-v0.28.0.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.28.0.aab` pour la distribution Play.
- **SHA-256 APK** : `93383826d9243f74ca51ef10cc4a2549a9c50fd379b0003330a9bd2573ed6838`
- **SHA-256 AAB** : `21ac86d6697e89e5a63b25faf3cc75b952f60b3e9f2e26c6e0c11545c457a42c`
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## English summary

v0.28.0 adds **three guardian spells**. **Frost** freezes the guardian for 4 s, **Blaze** removes 20% of its maximum HP, and **Smite** kills it instantly once per day, except on milestone floors, floor 25 and floor 500. Frost and Blaze are usable once per fight; only Smite asks for confirmation. Smite grants no loot, but progression, gold and XP are kept. A compact floating **SPELLS** button opens the three-spell panel without moving the HUD, the health plates or the pause button. The manual has a new guardian-spells section (FR/EN). Save v12, 215 unit tests, green lint. SHA-256 APK: `93383826d9243f74ca51ef10cc4a2549a9c50fd379b0003330a9bd2573ed6838`.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

## v0.27.0 - 2026-11-30

**Titre :** DungeonStep - La Marche des Ames v0.27.0
**Assets :** `La-Marche-des-Ames-v0.27.0.aab` (103.5 Mo, 1 téléchargement(s)), `La-Marche-des-Ames-v0.27.0.apk` (124.3 Mo, 3 téléchargement(s))

# DungeonStep - La Marche des ├émes v0.27.0

> Neuf boucliers rejoignent le slot Mains, avec un paper doll qui affiche enfin le vrai ├®quipement.

## Boucliers

- **9 boucliers** : 3 rondaches, 3 boucliers et 3 pavois, du commun au l├®gendaire.
- **Aucune ATQ** : PV, VIT et critique en ├®change du slot occup├® par les gants.
- **Butin d├®di├®** : 10 % des drops deviennent un bouclier, par bandes de paliers (rondaches 1-30, boucliers 31-60, pavois 61+).
- Les boucliers peuvent porter un **nom d'ensemble** et des effets, comme les autres objets.

## Paper doll

- Le bouclier n'est plus dessin├® en permanence : la couche d├®pend du bouclier r├®ellement ├®quip├®.
- Avec des **gants**, aucun bouclier n'est affich├®.
- Chaque bouclier a sa propre couche : rondache, kite ou pavois, avec recoloration violette pour le bouclier d'ab├«me.
- Correction appliqu├®e ├á la **sc├¿ne**, au **widget** et ├á la sauvegarde `hero_layers`.

## ├ëquilibrage

- **Auto-optimisation** : les boucliers sont ignor├®s ; un bouclier ├®quip├® manuellement est conserv├®.
- **Fusion** : impossible de m├®langer gants et boucliers.
- Simulation 500 paliers : temps de clear stable (├®cart inf├®rieur ├á 1 % sur les profils test├®s).

## Contenu et licence

- Ic├┤nes et couches import├®es de l'export DCSS **Nov-2015**, licence **CC0 1.0**, via `tools/import_shields.py`.
- Noms FR/EN, chip **BOUCLIER** dans la fiche d'objet, guide complet mis ├á jour.
- **206 tests** unitaires, lint Android OK.

## Installation

- **APK** : `La-Marche-des-Ames-v0.27.0.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.27.0.aab` pour la distribution Play.
- **SHA-256 APK** : `3ebf265482be9ffef754072b0ac80bf2ec71e19cd4149668f0f8305dad3ff276`
- **SHA-256 AAB** : `7db7809058618a77149f2182426488f79dbd07076b32d6e471027842f78b0aad`
- Application sideload├®e, sans publicit├®, sans achat int├®gr├®, sans serveur ├®diteur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) ┬À [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## English summary

v0.27.0 adds **nine shields** to the hands slot (three bucklers, three kite shields, three tower shields) with a dedicated 10% loot roll and floor bands. The paper doll now draws the equipped shield only, and shows no shield with gloves. Auto-optimization ignores shields, fusion no longer mixes gloves and shields, and shield set pieces are supported. 206 unit tests, green lint. SHA-256 APK: `3ebf265482be9ffef754072b0ac80bf2ec71e19cd4149668f0f8305dad3ff276`.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

## v0.25.1 - 2026-11-28

**Titre :** DungeonStep - La Marche des Ames v0.25.1
**Assets :** `La-Marche-des-Ames-v0.25.1.aab` (31.9 Mo, 1 téléchargement(s)), `La-Marche-des-Ames-v0.25.1.apk` (51.8 Mo, 2 téléchargement(s))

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

## v0.25.0 – 2026-11-26

**Titre :** DungeonStep - La Marche des Ames v0.25.0
**Assets :** `La-Marche-des-Ames-v0.25.0.aab` (31.9 Mo, 1 téléchargement(s)), `La-Marche-des-Ames-v0.25.0.apk` (51.8 Mo, 2 téléchargement(s)), `onboarding-fr.jpg` (183 Ko, 25 téléchargement(s)), `onboarding-en.jpg` (178 Ko, 24 téléchargement(s))

# DungeonStep ÔÇö La Marche des ├émes v0.25.0

> Lot 2 : gardien final m├®morable, ├®conomie de camp, auto-optimisation d├®sactiv├®e par d├®faut, onboarding et manuel mis ├á jour.

## Gardien final

- **Palier 100** : LÔÇÖ├éme Premi├¿re adapte ses PV au DPS du h├®ros pour viser **20ÔÇô30 s** de combat. Le multiplicateur reste born├® (0,75ÔÇô3,5) pour ├®viter les combats triviaux ou infaisables.
- **Trois phases** : 100ÔÇô66 %, 66ÔÇô33 %, 33ÔÇô0 %. LÔÇÖATQ augmente de **+8 %** puis **+12 %**, et la capacit├® sÔÇÖacc├®l├¿re (6,5 s puis 5,8 s).
- **RUPTURE DU TR├öNE** : 230 % de lÔÇÖATQ, ÔêÆ20 ferveur et 3 % de PV rendus.
- Les multiplicateurs finaux sont maintenant **r├®ellement appliqu├®s** : ils ├®taient auparavant annul├®s par la courbe cible au palier 100.
- Test r├®el sur Pixel 7a : **30,4 s**, phase 2 atteinte, victoire, ├®cran ┬½ Le Tr├┤ne est bris├® ┬╗.

## ├ëconomie et camp

- **Auto-optimisation d├®sactiv├®e par d├®faut** : elle reste disponible dans **R├®glages ÔåÆ Inventaire**, avec les coffres et soins automatiques.
- **Relance du modificateur** au portail : une fois par gardien, co├╗t `200 + 30 ├ù palier` or.
- **Marchand de camp** : potions de soin, ├®corce de fer, potion de force, ├®lixir du veilleur ; prix index├® sur le palier.
- **Respec du camp** : rembourse **70 %** de lÔÇÖor investi et remet Lame, Souffle et Pas vifs ├á z├®ro.
- **Camp** : le marchand est repli├® par d├®faut et la carte est plafonn├®e en hauteur ; la tente et le feu restent visibles.

## Onboarding et manuel

- La page 1 de lÔÇÖonboarding pr├®cise que le h├®ros avance seul, mais que **les grandes d├®cisions restent au joueur** : ├®quiper, forger, camper, oser le gardien.
- LÔÇÖauto-optimisation est pr├®sent├®e comme une **option**, pas une obligation : ┬½ Pas besoin dÔÇÖoptimiser chaque d├®tail ÔÇö et si vous pr├®f├®rez, lÔÇÖauto-optimisation peut prendre le relais dans les r├®glages. ┬╗
- Le manuel **FR/EN** reprend la m├¬me nuance dans ┬½ D├®couvrir le jeu ┬╗, avec une capture de la page 1.
- **Langue de secours** : lÔÇÖanglais devient la langue par d├®faut des ressources (`values/`) ; le fran├ºais passe dans `values-fr/`. Appareil **FR ÔåÆ FR**, **EN ÔåÆ EN**, **toute autre langue ÔåÆ EN**. Le manuel et les formats de date/nombre suivent la m├¬me r├¿gle.

## Donn├®es et compatibilit├®

- **T├®l├®m├®trie v5** : phase finale, or investi dans le camp, nouveaux compteurs.
- **Sauvegarde v9** : migration automatique ; les sauvegardes v8 restent lisibles.
- **179 tests** unitaires, lint Android OK, CI verte.

## Simulation

- Analyse compl├¿te **5 profils ├ù 3 rythmes ├ù 5 graines**, paliers 1 ÔåÆ 101.
- Le **passif minimal** (auto-optimisation off) ne termine pas : mur aux paliers 31ÔÇô34.
- Le **passif optimis├®** termine 5/5, mais son gardien final monte ├á **35 s** ├á 8 000/15 000 pas/j.
- Les sinks ├®conomiques sont **mod├®lis├®s mais marginaux** : 0ÔÇô2 relances, 0 potion achet├®e, 1 respec par run.
- Rapport complet : [`docs/analyse-progression-025.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/15e99b9/docs/analyse-progression-025.md).

## Installation

- **APK** : `La-Marche-des-Ames-v0.25.0.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.25.0.aab` pour la distribution Play.
- **SHA-256 APK** : `3eaf3fb6030e9cd7cb411d0c6132b96b7c4d3c682e3ca0c2f47a39c4f5de6b2b`
- Les mises ├á jour install├®es avec la m├¬me signature **conservent les donn├®es**.
- Application sideload├®e, sans publicit├®, sans achat int├®gr├®, sans serveur ├®diteur.
- Manuel en ligne : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) ┬À [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Points connus

- Le **passif minimal** reste non finissable sans intervention ; un signal dÔÇÖaide au premier mur est pr├®vu.
- Le gardien final du **passif optimis├®** d├®passe la cible ├á haut rythme ; un plancher de PV final ├á **0,55** est ├á lÔÇÖ├®tude.
- Les sinks dÔÇÖor (relance, marchand, respec) ne p├¿sent pas encore assez dans lÔÇÖ├®conomie simul├®e ; prochain chantier.

## English summary

v0.25.0 adds a memorable final guardian with adaptive HP and three phases (20ÔÇô30 s target), the camp economy (guardian modifier reroll, camp merchant, 70% camp respec), and disables auto-optimization by default. The onboarding and FR/EN manual now state that the hero walks alone but the big decisions remain the playerÔÇÖs; auto-optimization is an option, not an obligation. Includes telemetry v5, save v9, 179 unit tests and a green CI. Signed APK and Play AAB attached. SHA-256 APK: 3eaf3fb6030e9cd7cb411d0c6132b96b7c4d3c682e3ca0c2f47a39c4f5de6b2b.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

## v0.22.1 – 2026-11-25

**Titre :** DungeonStep - La Marche des Ames v0.22.1
**Assets :** `La-Marche-des-Ames-v0.22.1.apk` (51.4 Mo, 2 téléchargement(s))

# DungeonStep ÔÇö La Marche des ├émes v0.22.1

> Correctif de progression et premi├¿re version publique de la difficult├® adaptative et de la t├®l├®m├®trie locale.

## Difficult├® adaptative

- Au-del├á de **4 niveaux d'avance** sur le palier, les ennemis gagnent **+5 % de PV et d'ATQ par niveau d'├®cart**, avec un plafond de **├ù2,0**.
- Aucun effet au niveau du palier : un h├®ros de niveau 1 au palier 1 n'est pas p├®nalis├®.
- Le build de test niveau 24 au palier 9 passe ainsi ├á **├ù1,55** ; au palier 15, le plafond ├ù2,0 s'applique.
- La r├¿gle s'applique aux monstres, aux gardiens et au farm.

## T├®l├®m├®trie locale

- **100 derniers combats** d├®taill├®s : TTK/TTD, PV d├®but/fin, d├®g├óts, soins (lifesteal, r├®g├®n, ration, potion), stats du h├®ros au d├®part, ennemi, modificateur, capacit├®, potions, rations.
- Agr├®gats par palier, historique des niveaux et **60 jours** de synth├¿se.
- **Rapport d'├®quilibrage** d├®di├® : `R├®glages ÔåÆ Sauvegarde ÔåÆ Exporter le rapport d'├®quilibrage`.
- Le rapport ne contient ni journal, ni inventaire, ni coffre, ni cl├® Garmin. Tout reste local.

## Correctifs

- **Portail du gardien masqu├®** : un drapeau de coffre rest├® ouvert apr├¿s l'ouverture ou la disparition du coffre pouvait bloquer le h├®ros ├á 90 m sans afficher la gate. Le drapeau est maintenant ferm├® d├¿s que le coffre n'existe plus.
- Les donn├®es de combat sont enregistr├®es avec les statistiques du h├®ros **au d├®but** du combat, pas apr├¿s les mont├®es de niveau.

## Validation

- **160 tests** unitaires, 0 ├®chec.
- Lint Android OK, CI verte.
- **versionCode 63**, **versionName 0.22.1**.
- APK release sign├® avec la m├¬me cl├® que les versions pr├®c├®dentes : les donn├®es sont conserv├®es lors de la mise ├á jour.

## Installation

- **APK uniquement** : `La-Marche-des-Ames-v0.22.1.apk` (Android 14+).
- Aucun AAB n'est joint ├á cette release.
- Application sideload├®e, sans publicit├®, sans achat int├®gr├®, sans serveur ├®diteur.

## English summary

v0.22.1 adds adaptive difficulty (+5% enemy HP/ATK per level above the floor's level, after 4 levels, capped at ├ù2.0), local combat telemetry (last 100 fights, per-floor aggregates, level history, 60 days of daily summaries), a dedicated balance report export, and a fix for the guardian gate being hidden by a stale chest overlay. 160 unit tests, lint OK. APK only; no AAB attached.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

## v0.21.3 — 2026-11-25

**Titre :** DungeonStep - La Marche des Ames v0.21.3
**Assets :** `La-Marche-des-Ames-v0.21.3.aab` (31.6 Mo, 1 téléchargement(s)), `La-Marche-des-Ames-v0.21.3.apk` (51.3 Mo, 1 téléchargement(s))

# DungeonStep — La Marche des Âmes v0.21.3

> Mise à jour de confort centrée sur l’inventaire et le coffre de camp. Les sauvegardes existantes sont conservées.

## Coffre de camp

- **PRENDRE** est grisé quand l’inventaire est plein.
- **TOUT PRENDRE** n’est actif que si tous les objets du coffre tiennent dans les places libres. Sinon, le bouton reste grisé et indique combien de places manquent.
- Le raccourci **Coffre de camp** du camp suit la même règle.
- Le coffre affiche les objets en réserve et les **places libres / 24**.

## Aller-retour inventaire ↔ coffre

- Une **icône coffre** apparaît dans la fiche d’un objet de l’inventaire, à côté de la croix.
- Elle envoie l’objet au coffre immédiatement, avec un toast.
- Elle est **grisée** si l’objet est verrouillé et **absente** si l’objet est équipé.
- Un appui sur un objet du coffre ouvre une **fiche réduite** : comparaison avec l’équipement porté, **PRENDRE** si une place est libre, **VENDRE** et **DÉMONTER** avec confirmation.

## Correctifs

- Les éclats de démontage affichés et réels sont alignés : **6** pour l’épique, **10** pour le légendaire, plafond d’éclats compris.
- Les séquences de **mojibake** de l’interface sont corrigées : compteur `×`, puces de butin, tirets, flèche retour et libellé Garmin.
- Un garde-fou d’encodage (`tools/check_encoding.py`) est exécuté en CI.

## Validation

- **155 tests** unitaires, 0 échec.
- Lint Android OK, CI verte.
- **versionCode 61**, **versionName 0.21.3**.

## Installation

- **APK** : `La-Marche-des-Ames-v0.21.3.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.21.3.aab` pour la distribution Play.
- Même signature que les releases précédentes : les données sont conservées lors de la mise à jour.
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.

## English summary

Comfort update focused on inventory and camp stash. Take buttons are greyed out when the bag is full, Take All requires enough free slots, and the camp shortcut follows the same rule. Inventory item sheets get a chest icon to send an item to the stash (greyed when locked, hidden when equipped). Tapping a stashed item opens a reduced sheet with equipment comparison, Take, Sell and Dismantle. Salvage shard values are now consistent, and UI mojibake is fixed with a CI encoding guard. 155 unit tests, lint OK. Android 14+.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

## v0.21.2 — 2026-11-24

**Titre :** DungeonStep - La Marche des Ames v0.21.2
**Assets :** `La-Marche-des-Ames-v0.21.2.aab` (31.6 Mo, 1 téléchargement(s)), `La-Marche-des-Ames-v0.21.2.apk` (51.2 Mo, 1 téléchargement(s))

# DungeonStep — La Marche des Âmes v0.21.2

> Première release publiée depuis **v0.19.1**. Elle regroupe les lots 0 à 10 du plan d'équilibrage, l'écran de fin enrichi, l'export HTML, la localisation FR/EN et la calibration des gardiens.

## Points forts

### Équilibrage 1 → 100

- **XP** : courbe `1,09^niveau`, récompenses linéaires par palier, rattrapage ×1,25.
- **Butin** : stats ×1 à ×6 selon le palier, raretés 1,15 / 1,5 / 1,9 / 2,4, upgrades additifs +4 % (20 niveaux max).
- **Camp et sets** : bonus en pourcentage, coût indexé sur le palier, plafond 30 niveaux.
- **Rations** : cap 30, revenus renforcés, auto-ration 40 %/45 %, repos gratuit 2×20 %, farm +10 % PV.
- **Gardiens** : niveau palier +1, bouclier 35 %/3 s/8 s, enrage 25 s, phase 2 télégraphiée, pitié −1 %/défaite (cap −3 %), portail à 90 m.
- **Calibration 0.21.1/0.21.2** : TTK visé 18 s, ATQ par capacité, potions d'ATQ à risque, `reference` mesuré à 44–60 % sans potion.
- **Farm et pity** : rare garanti tous les 5 kills, set tous les 10 gardiens, farm de gardien +1 éclat/+1 ration.
- **Fin de jeu** : Trône brisé +15 % → +35 %, boss final **L'Âme Première**, fin unique au palier 100, mode sans fin, télémétrie locale.

### Écran de fin et export

- Diorama avec la **vraie statue du palier 100**, l'**aura dorée** et le gardien déchu.
- Dossier du héros, progression, télémétrie, gardiens 81–100, économie, équipement, collections et jalons.
- **Export HTML autonome** (fonte pixel embarquée), enregistré via le sélecteur Android.
- **Aperçu de la fin** dans les réglages des builds debug.

### Localisation et qualité

- Interface, journal, Codex, notifications, widget et manuel en **français et anglais**.
- Noms d'objets fusionnés traduits (`Gnoll Axe (fused ×3)`).
- Correctif VIT : intervalle minimum **180 ms** réellement appliqué.
- 151 tests unitaires, lint OK.

## Installation

- **APK** : `La-Marche-des-Ames-v0.21.2.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.21.2.aab` pour la distribution Play.
- Les mises à jour installées avec la même signature **conservent les données**.
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.

## Playtest

La fiche de suivi est dans [`docs/playtest-0.21.2.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/15e99b9/docs/playtest-0.21.2.md) : journal quotidien, points à noter et exports à J+3/J+7/J+14.

Points connus à surveiller : `under` à 0–37 % selon le palier, sur-stuff à 100 %, et le ressenti des potions à risque.

## English summary

First public release since v0.19.1. It includes the full 1→100 balance pass, the enriched ending screen with a standalone HTML report, French/English localisation, the 180 ms VIT fix, and guardian calibration (18 s TTK, ability-based ATK, risk/reward attack potions). 151 unit tests, lint OK. Android 14+.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).

## v0.19.1 — 2026-11-23

**Titre :** DungeonStep - La Marche des Ames v0.19.1
**Assets :** `La-Marche-des-Ames-v0.19.1.apk` (50.9 Mo, 2 téléchargement(s))

## DungeonStep — La Marche des Âmes v0.19.1

### Atelier
- **Vendre**, **démonter** et **reforger** demandent désormais une **confirmation** (FR/EN).
- **« Reforger encore »** reste direct dans le panneau de résultat : pas de seconde confirmation.
- **« Vendre les communs »** est inchangé.

### Build
- **versionCode 46**, **versionName 0.19.1**, **targetSdk 36**.
- Tests : **117 / 117**, lint Android OK.
- Manuel FR/EN régénéré en 0.19.1 et publié sur GitHub Pages.

### Asset
- `La-Marche-des-Ames-v0.19.1.apk` : APK GitHub signé, avec mise à jour intégrée.
- **Pas d’AAB pour cette version** (release APK uniquement).

### Installation
- Même clé de signature que la v0.19.0 : la progression est conservée.
- SHA-256 APK : `A8AAC04BAB78B5961240539B642C66E4FEAD7DF484B23D7939CD315283812A2C`

## v0.19.0 — 2026-11-23

**Titre :** DungeonStep - La Marche des Ames v0.19.0
**Assets :** `La-Marche-des-Ames-v0.19.0-play.aab` (31.4 Mo, 1 téléchargement(s)), `La-Marche-des-Ames-v0.19.0.apk` (50.8 Mo, 3 téléchargement(s))

## DungeonStep — La Marche des Âmes v0.19.0

### Internationalisation FR/EN
- Interface, journal, Codex, notifications, widget, dialogues de mise à jour et contenus dynamiques en **français et en anglais**.
- En anglais, « Santé Connect » devient **« Health Connect »**.
- Formats localisés : séparateur de milliers (`7 464` / `7,464`), nombres compacts (`18,5 k` / `18.5k`), dates (`jj/mm/aaaa` / `mm/dd/yyyy`), heures (24 h / 12 h) et journal de synchronisation.
- **Manuel bilingue** : 36 captures anglaises, sélecteur FR/EN, génération Gradle des deux versions.
- **README bilingue** (FR puis EN) et **kit Play Store EN** : captures, descriptions, mots-clés, notes de version, feature graphic.
- **Promo EN** : pitch et captures anglaises.

### Widget
- Le **héros avec son équipement actuel** est affiché à droite.
- Le gros chiffre est la **réserve de pas** ; les pas du jour restent en dernière ligne.
- Réserve vide : la dernière ligne devient **« Touchez pour synchroniser »**.
- Le widget suit la langue de l’app et se rafraîchit quand elle passe en arrière-plan.

### Correctifs
- Ouverture des **Réglages en anglais** (format `%1$s` de la version).
- Titre et invite du widget résolus avec la langue de l’app, pas celle du lanceur.
- Captures anglaises du manuel et du kit Play corrigées.

### Build
- **versionCode 45**, **versionName 0.19.0**, **targetSdk 36**.
- Tests : **117 / 117**, lint Android OK.
- Sauvegarde **v7 inchangée** : aucune migration ajoutée.

### Assets
- `La-Marche-des-Ames-v0.19.0.apk` : APK GitHub signé, avec mise à jour intégrée.
- `La-Marche-des-Ames-v0.19.0-play.aab` : Android App Bundle pour Google Play, sans l’updater GitHub.

### Installation
- Même clé de signature que la v0.18.1 : la progression est conservée.
- SHA-256 APK : `FB0317D92E9C41525280E5EDC530C1119E8E7B3F7B91E8DD744E7A9195BF053B`
- SHA-256 AAB : `5417637EF23DE9EEA9F89C3479D289966C664E30BFA68381EB5A637E175BAF05`

## v0.18.1 — 2026-11-23

**Titre :** DungeonStep - La Marche des Ames v0.18.1
**Assets :** `La-Marche-des-Ames-v0.18.1-play.aab` (28.4 Mo, 1 téléchargement(s)), `La-Marche-des-Ames-v0.18.1.apk` (47.0 Mo, 2 téléchargement(s))

## DungeonStep — La Marche des Âmes v0.18.1

### Correctif Codex
- Les **gardiens des biomes non découverts** ne sont plus affichés comme découverts.
- Cause : la migration v6 effaçait les compteurs des **monstres** des biomes verrouillés, mais pas ceux des **gardiens**. Les anciens compteurs du bestiaire avaient rempli `bossKills` et `bossFirstSeen` pour des gardiens de biomes pas encore atteints (par exemple les Cimes du Serment).
- `bossKills`, `bossFirstSeen` et les entrées de bestiaire des gardiens sont maintenant nettoyés pour les biomes verrouillés.
- Les gardiens de jalon restent visibles uniquement à partir de leur palier fixe : **Mère des Abysses au 25**, **L'Âme Première au 100**.
- Vérifié sur la sauvegarde release au palier 36 : les Cimes affichent désormais **0 / 4 gardiens**, et le compteur global passe de 12 à **10 / 35**.

### Build
- **versionCode 44**, **versionName 0.18.1**, **targetSdk 36**.
- Tests : **115 / 115**, lint Android OK.

### Assets
- `La-Marche-des-Ames-v0.18.1.apk` : APK GitHub signé, avec mise à jour intégrée.
- `La-Marche-des-Ames-v0.18.1-play.aab` : Android App Bundle pour Google Play, sans l'updater GitHub.

### Installation
- Même clé de signature que la v0.18.0 : la progression est conservée.
- Le correctif s'applique automatiquement au premier lancement, sans réinitialisation.
- SHA-256 APK : `321574273003180EAAB48FC62215E7D9F87DFB759B7066073D52B91AAFD2D4D4`
- SHA-256 AAB : `1373D50BC026168FF455C4FDC6821B2C3CA658560CF3E474844DECEAD478A571`

## v0.18.0 — 2026-11-23

**Titre :** DungeonStep - La Marche des Ames v0.18.0
**Assets :** `La-Marche-des-Ames-v0.18.0-play.aab` (28.4 Mo, 1 téléchargement(s)), `La-Marche-des-Ames-v0.18.0.apk` (47.0 Mo, 2 téléchargement(s))

## DungeonStep — La Marche des Âmes v0.18.0

### Codex
- **110 monstres uniques** : 13 variantes inter-biomes, 3 variantes internes et Manticore recolorée. Plus aucun nom n'est partagé entre plusieurs pools ni entre deux tiers d'un même biome.
- **35 gardiens** au total, avec un chip **GARDIEN** sur les entrées du Codex.
- **Badge `NON DÉCOUVERT`** dans le Bestiaire pour les biomes non atteints.
- **Noms des biomes verrouillés** affichés dans l'onglet Biomes, avec leur palier d'ouverture.
- **Première rencontre** : biome, palier, tier et niveau enregistrés à la première victoire. Les fiches affichent les statistiques de cette rencontre ; Mère des Abysses et L'Âme Première ont un palier fixe (25 et 100).
- Nouvelle carte **GARDIENS DE JALON** pour les gardiens hors rotation.

### Migration
- Sauvegarde **v6** : fusion des anciens noms suffixés (`Balrug · BLINDÉ`), copie des compteurs vers les variantes découvertes et suppression des compteurs des biomes non découverts.
- Les kills de gardien sont retirés du compteur de monstre (Option B).
- La première rencontre est conservée uniquement sur la variante du biome/tier d'origine.
- Une sauvegarde `pre_migration_v5` est créée avant migration.

### Manuel
- Les compteurs du Codex (**110 créatures, 35 gardiens, 11 ensembles**) et la version de l'application sont injectés au build depuis `manuel/index.template.html`.

### Assets
- 17 variantes recolorées, créditées dans `assets/CREDITS.md`.
- `statue_hero.png` ajouté à la source `assets/env`.

### Build
- **versionCode 43**, **versionName 0.18.0**, **targetSdk 36**.
- Tests : **113 / 113**, lint Android OK.

### Assets
- `La-Marche-des-Ames-v0.18.0.apk` : APK GitHub signé, avec mise à jour intégrée.
- `La-Marche-des-Ames-v0.18.0-play.aab` : Android App Bundle pour Google Play, sans l'updater GitHub.

### Installation
- Même clé de signature que les versions précédentes : la progression est conservée.
- La migration vers la sauvegarde v6 est automatique au premier lancement.
- SHA-256 APK : `5B778FE2AAB6FFB8F0C6B3121E7963B8FC2C6D369C5D8D723231F43CA9BED5C5`
- SHA-256 AAB : `FADBE4C411F2D6D7769A13856677A5206977459891A27177BEE2B43FA8EE370B`

### Google Play
- L'AAB est destiné à la Play Console (versionCode 43). Il n'embarque pas la vérification de mise à jour GitHub.

## v0.17.8 — 2026-11-22

**Titre :** DungeonStep - La Marche des Ames v0.17.8
**Assets :** `La-Marche-des-Ames-v0.17.8-play.aab` (28.4 Mo, 1 téléchargement(s)), `La-Marche-des-Ames-v0.17.8.apk` (46.9 Mo, 2 téléchargement(s))

## DungeonStep — La Marche des Âmes v0.17.8

### Combat
- Les dégâts affichés proviennent désormais d'un **événement de coup exact** : le coup fatal est enfin visible, y compris quand le héros tue en un seul coup.
- L'ennemi reste affiché **~0,9 s après sa mort**, avec sa barre vide et son chiffre de dégâts, au lieu de disparaître instantanément.
- Les coups sur le héros et sur l'ennemi sont traités séparément, sans doublon.
- La remontée à 60 % des PV après une défaite n'est plus affichée comme un soin vert.

### Zone de repli
- Le tag indique la progression : **« ZONE DE REPLI · FARM 1/3 »**, puis `2/3`, `3/3`.
- Chaque ferme est journalisée : **« Farm · … vaincu · +N PV »**.
- Le soin de farm de **8 % des PV max** est visible dans le journal et dans les floats de soin.
- **« Fin du repli — le sentier reprend »** apparaît toujours après la troisième ferme.

### Build
- **versionCode 42**, **versionName 0.17.8**, **targetSdk 36**.
- Tests : **106 / 106**.

### Assets
- `La-Marche-des-Ames-v0.17.8.apk` : APK GitHub signé, avec mise à jour intégrée.
- `La-Marche-des-Ames-v0.17.8-play.aab` : Android App Bundle pour Google Play, sans l'updater GitHub.

### Installation
- Même clé de signature que les versions précédentes : la progression est conservée.
- SHA-256 APK : `B0D92B40FE04A5A3C198608E3E818B745479D0740AC73E164D91E215FAC05DCF`
- SHA-256 AAB : `76A19C5FE72A0139633A79F1D12D2FC07B805FE4CD3493553C51F74BD6404753`

### Google Play
- L'AAB est destiné à la Play Console (versionCode 42). Il n'embarque pas la vérification de mise à jour GitHub.

## v0.17.7 — 2026-11-22

**Titre :** DungeonStep - La Marche des Ames v0.17.7
**Assets :** `La-Marche-des-Ames-v0.17.7-play.aab` (28.4 Mo, 1 téléchargement(s)), `La-Marche-des-Ames-v0.17.7.apk` (46.9 Mo, 1 téléchargement(s))

## DungeonStep — La Marche des Âmes v0.17.7

### Reprise
- Un seul résumé au lancement : la simulation d'absence et l'import des pas sont désormais fusionnés.
- Le résumé indique les défaites simulées : « N défaites simulées · X m de recul ».
- Plus de combat fantôme : une simulation qui s'arrête en plein combat le termine hors écran, ou le clôt en défaite.
- Si la synchro dépasse le budget de 3 s, le résumé s'affiche sans l'attendre ; les pas sont ajoutés ensuite, sans second écran.

### Affichage
- Nombres compacts (k / M / Md) dans les stats, ressources, camp, rapport et codex.
- Nombres de combat sur une ligne, auto-réduits pour rester dans la zone du sprite ; le « ! » de critique est remplacé par la couleur or.
- Régénération cumulée à 4 nombres par seconde au maximum, et 4 nombres visibles par unité.
- Puissance et niveau réorganisés, badge de niveau compact, tuiles PV/ATQ sans troncature.
- Camp et ressources en grille, camp défilable en paysage aux grandes tailles de texte.

### Build
- **versionCode 41**, **versionName 0.17.7**, **targetSdk 36**.
- Tests : **103 / 103**.

### Assets
- `La-Marche-des-Ames-v0.17.7.apk` : APK GitHub signé, avec mise à jour intégrée.
- `La-Marche-des-Ames-v0.17.7-play.aab` : Android App Bundle pour Google Play, sans l'updater GitHub.

### Installation
- Même clé de signature que les versions précédentes : la progression est conservée.
- SHA-256 APK : `2DF7BADF9812A276D3DECFF7B9C3FB3170D04C7A7297099380387E128740AC76`
- SHA-256 AAB : `65E1C490268BC19C87D207513C9EEAC957F49B5D3A686699E701F0484895648D`

### Google Play
- L'AAB est destiné à la Play Console (versionCode 41). Il n'embarque pas la vérification de mise à jour GitHub.

## v0.17.6 — 2026-11-21

**Titre :** DungeonStep - La Marche des Ames v0.17.6
**Assets :** `La-Marche-des-Ames-v0.17.6.apk` (46.9 Mo, 1 téléchargement(s))

## DungeonStep — La Marche des Âmes v0.17.6

### Notifications
- Clé Garmin expirée ou refusée : la notification propose désormais **« Remplacer la clé »** et ouvre directement l'écran Compte Garmin.
- Limite Garmin (429) : le message indique l'**heure exacte du nouvel essai** au lieu d'un délai approximatif.
- Nouveau réglage **« Synchro de fond »** (désactivé par défaut) pour être prévenu des pas crédités ou d'une erreur lors des synchronisations automatiques.

### Campement
- **Animation de soin** par flammes lorsque vous vous reposez.
- **Bilan de veillée** : PV rendus et ressource consommée, affichés après le soin.

### Build
- **versionCode 40**, **versionName 0.17.6**, **targetSdk 36**.
- Tests : **96 / 96**.

### Assets
- `La-Marche-des-Ames-v0.17.6.apk` : APK GitHub, à installer sur le téléphone.

### Installation
- Même clé de signature que les versions précédentes : la progression est conservée.
- SHA-256 APK : `2211EC87587C9D3E33B74E64A62E1AFDDED0DFC95DA0A01B85E4A3C96989D75A`

## v0.17.5 — 2026-11-21

**Titre :** DungeonStep - La Marche des Ames v0.17.5
**Assets :** `La-Marche-des-Ames-v0.17.5.apk` (46.9 Mo, 1 téléchargement(s))

## DungeonStep — La Marche des Âmes v0.17.5

### Réglages avancés : budget d'absence
- Nouvelle carte **Réglages avancés** dans les réglages, **repliée par défaut**.
- Budget de progression hors ligne réglable : **pourcentage** (0–30 % des pas du jour, **30 % par défaut**) ou **pas maximum** (0–5 000, raccourcis 300 / 1 000 / 3 000).
- Budget **journalier** : ce qui a déjà été consommé hors ligne aujourd'hui est déduit ; deux fermetures partagent la même enveloppe.
- La durée de simulation découle des pas (~1 s pour 60 pas, jusqu'à 2× si la réserve est presque vide) et reste plafonnée à 4 min.
- `0` désactive la progression hors ligne ; **RÉTABLIR 30 %** revient aux valeurs recommandées.

### Manuel
- Nouvelle sous-section **Réglages avancés** avec capture d'écran.
- Section **Résumé d'absence** mise à jour : budget réglable, plafond journalier, arrêt devant le gardien.

### Build debug
- Icône debug **émeraude** et libellé **La Marche des Âmes · dev** pour distinguer les deux installations.
- Badge **ver** à droite du palier dans le HUD, uniquement dans le build debug.

### Build
- **versionCode 39**, **versionName 0.17.5**, **targetSdk 36**.
- Tests : **91 / 91**.

### Assets
- `La-Marche-des-Ames-v0.17.5.apk` : APK GitHub, à installer sur le téléphone.

### Installation
- Même clé de signature que les versions précédentes : la progression est conservée.
- SHA-256 APK : `274C7343BE74D221C0BE19F43AB17A879C886F23F4FE94434B181811180911A5`

## v0.17.4 — 2026-11-20

**Titre :** DungeonStep - La Marche des Ames v0.17.4
**Assets :** `La-Marche-des-Ames-v0.17.4.apk` (46.8 Mo, 1 téléchargement(s))

## DungeonStep — La Marche des Âmes v0.17.4

### Fusion d'objets
- **Le bouton FUSIONNER tient toujours compte de l'objet ouvert** : il fait partie des trois objets consommés, complété par les **deux meilleurs** objets éligibles (même emplacement, même rareté, identifiés et non verrouillés).
- L'échec injustifié est corrigé : dès qu'un quatrième objet éligible existait, la fiche pouvait afficher « Il faut 3 objets… » alors que le bouton était actif.
- Le bouton affiche **FUSIONNER** quand la fusion est possible, sinon **FUSIONNER 2/3** et reste grisé.
- Les légendaires restent fusionnables entre eux et donnent un légendaire fusionné.

### Filtre Fusion dans l'inventaire
- Nouveau bouton **Fusion** à côté de **Score / Rareté / Niveau** : il ne montre que les objets dont le bouton **FUSIONNER** est actif.
- Indépendant du tri, cumulable avec le filtre d'emplacement, conservé au changement d'onglet.
- Liste vide : « Aucun objet fusionnable. »

### Manuel
- Section Inventaire : règle de fusion détaillée, nouveau paragraphe **Trier et filtrer le butin**.

### Build
- **versionCode 38**, **versionName 0.17.4**, **targetSdk 36**.
- Tests : **86 / 86**.

### Assets
- `La-Marche-des-Ames-v0.17.4.apk` : APK GitHub, à installer sur le téléphone.

### Installation
- Même clé de signature que les versions précédentes : la progression est conservée.
- SHA-256 APK : `38799539DFCFD14BF1A5EAF50FFF81A66BECBB4699E97B207CCAEA870ACE7BBB`

## v0.17.3 — 2026-11-20

**Titre :** DungeonStep - La Marche des Ames v0.17.3
**Assets :** `La-Marche-des-Ames-v0.17.3.aab` (28.3 Mo, 2 téléchargement(s)), `La-Marche-des-Ames-v0.17.3.apk` (46.8 Mo, 2 téléchargement(s))

## DungeonStep — La Marche des Âmes v0.17.3

### Atelier d'amélioration
- **AMÉLIORER** ouvre un atelier dans la fiche d'objet : niveau actuel → suivant, tableau `Équipé / Objet / Après`, coût en or et éclats, puis validation.
- Après une amélioration, **la feuille reste ouverte** : bandeau du gain appliqué, aperçu du niveau suivant et bouton **CONTINUER À AMÉLIORER**.
- Pour un objet équipé, le tableau devient `Actuel / Après +1 niv.` avec une ligne **Héros** (ATQ et PV totaux).
- La flèche **←** revient à la fiche, **FERMER** quitte.

### Atelier de reforge
- **REFORGER** affiche le pool complet : **25 %** aucun effet, **12,5 %** pour chacun des six effets.
- Coût **2 éclats** ; le niveau, les statistiques et l'ensemble ne changent pas.
- Le résultat affiche **ancien → nouveau** (ou « identique »), puis **REFORGER ENCORE** relance un tirage.

### Tableau de statistiques sur la fiche d'objet
- Remplace l'ancienne comparaison sur une ligne par un tableau `Statistique / Équipé / Cet objet`.
- Valeurs vertes ou rouges selon l'équipement, gains affichés en petit, valeur de vente conservée sous le tableau.

### Manuel et Play Store
- Nouvelle section **« Atelier : comparer, améliorer, reforger »**.
- Captures `item.jpg`, `atelier.jpg` et `codex_sets.jpg` actualisées.
- Cinquième capture Play `05-atelier.png`.

### Build
- **versionCode 37**, **versionName 0.17.3**, **targetSdk 36**.
- Tests : **84 / 84**.

### Assets
- `La-Marche-des-Ames-v0.17.3.apk` : APK GitHub, à installer sur le téléphone.
- `La-Marche-des-Ames-v0.17.3.aab` : **AAB pour la Play Console** (upload de publication), **pas** à installer sur un téléphone.

### Installation
- Même clé de signature que les versions précédentes : la progression est conservée.
- SHA-256 APK : `8B9D94ED620141D854011028B033BE6032E0B0A76CC055E923E88F0F84C0ECB1`
- SHA-256 AAB : `7C4BC8057FCA0371C98F738C40E89DD641C37FAD57B9BE89A13D4E2C8D6FC0B8`

## v0.17.2 — 2026-11-20

**Titre :** DungeonStep - La Marche des Ames v0.17.2
**Assets :** `La-Marche-des-Ames-v0.17.2.aab` (28.2 Mo, 2 téléchargement(s)), `La-Marche-des-Ames-v0.17.2.apk` (46.7 Mo, 3 téléchargement(s))

## DungeonStep — La Marche des Âmes v0.17.2

### Collections d'ensembles permanentes
- Une pièce d'ensemble **reste acquise** même si vous la vendez, la démontez ou la fusionnez. La collection ne recule plus.
- Nouvelle sauvegarde **version 4** : `setPiecesDiscovered` est recalé automatiquement depuis l'équipement, le sac et le coffre au chargement ou à l'import.
- Les pièces non identifiées comptent déjà dans la collection ; identifiez-les pour révéler leur ensemble.

### Codex clarifié
- **Collection x/6** (permanente) et **Équipé y/6** (bonus) sont affichés séparément.
- Le badge **BONUS ACTIF** ne s'affiche que si 2, 4 ou 6 pièces sont réellement équipées ; sinon « À ÉQUIPER ».
- Les slots manquants, le biome où farmer (« Se trouve : … ») et le prochain palier sont indiqués.
- La fiche d'objet affiche « équipé y/6 · collection x/6 ».

### Manuel
- Nouvelle section **« Compléter une collection »** : deux compteurs, règles de drop (rare+ / 30 % / biome), pièces non identifiées, tableau des 11 ensembles avec biomes et bonus 2/4/6.

### Build
- **versionCode 36**, **versionName 0.17.2**, **targetSdk 36**.
- Tests : **84 / 84**.

### Assets
- `La-Marche-des-Ames-v0.17.2.apk` : APK GitHub, à installer sur le téléphone.
- `La-Marche-des-Ames-v0.17.2.aab` : **AAB pour la Play Console** (upload de publication), **pas** à installer sur un téléphone.

### Installation
- Même clé de signature que les versions précédentes : la progression est conservée.
- SHA-256 APK : `5F0399481859C0A4F89678E826CBD7D3C29663222C8CC48157204F924B6C16B1`
- SHA-256 AAB : `15469BB30F62A4C08AB780DC7158E7A51CE87E0EBCAF976F336F20D35EE63C91`
- Manuel : <https://brunothesatellite.github.io/idle-step-rpg/manuel/>

## v0.17.1 — 2026-11-19

**Titre :** v0.17.1 - Pause de la marche
**Assets :** `La-Marche-des-Ames-v0.17.1.aab` (28.2 Mo, 1 téléchargement(s)), `La-Marche-des-Ames-v0.17.1.apk` (46.7 Mo, 6 téléchargement(s))

# v0.17.1 — Pause de la marche

## Nouveautés

- **Bouton de pause** sous le bouton de synchronisation, en haut à gauche de la scène.
- **Badge PAUSE** et toast de confirmation ; l'icône devient lecture pour reprendre.
- La pause fige la **marche, les combats, l'ouverture des coffres et les animations**.
- Un second appui reprend exactement au même point.
- **Pause de session** : elle reste active si l'application passe en arrière-plan. Fermer complètement l'application la termine et la simulation d'absence reprend normalement.
- **Temps réel conservé** : ferveur, buffs temporisés, coffres et reset de minuit continuent de suivre l'horloge réelle.
- **Manuel** : nouvelle section « Pause de la marche » avec capture.

## Distribution

- **APK GitHub** : mise à jour intégrée depuis GitHub, installable par-dessus la version précédente.
- **AAB Play** : variante sans installateur d'APK ni vérification GitHub, à envoyer dans la Play Console.
- Même nom de paquet et même clé release : la mise à jour croisée GitHub ↔ Play conserve les données.
- Cible Android 16 (`targetSdk 36`).

## Technique

- 81 tests unitaires, lint Android sans erreur.
- `versionCode` 35, `versionName` 0.17.1, Android 14+.

## Fichiers

| Fichier | Taille | SHA-256 |
|---|---|---|
| `La-Marche-des-Ames-v0.17.1.apk` | 48 928 245 o | `54D7F46E8254E07010B47D968E265EC052A7FA435CA887A289751BDAC70B7E9B` |
| `La-Marche-des-Ames-v0.17.1.aab` | 29 565 806 o | — |

Manuel en ligne : https://brunothesatellite.github.io/idle-step-rpg/manuel/

## Mise à jour

L'APK se met à jour par-dessus la 0.17.0 ou la 0.16.0 : la clé Garmin, la source de pas et la progression sont conservées. La v0.17.0 reste disponible ; cette 0.17.1 ajoute le bouton de pause et la section correspondante du manuel.

## v0.17.0 — 2026-11-19

**Titre :** DungeonStep - La Marche des Ames v0.17.0
**Assets :** `La-Marche-des-Ames-v0.17.0.apk` (46.5 Mo, 2 téléchargement(s))

## DungeonStep — La Marche des Âmes v0.17.0

> **Réédition** : l'icône définitive est maintenant celle de l'application (release **et** debug), et l'Histoire est intégrée au README et au manuel. Le numéro de version reste 0.17.0 : si vous avez déjà cette version, réinstallez l'APK pour voir la nouvelle icône.

### Distribution
- **Deux variantes** avec le même nom de paquet et la même clé release :
  - **GitHub** (cet APK) : mise à jour intégrée depuis les releases.
  - **Play** (AAB) : sans installateur d'APK, sans vérification GitHub ; Play gère les mises à jour.
- **Mise à jour croisée Play ↔ GitHub** : même paquet, même certificat, donc les données sont conservées dans les deux sens (avec un `versionCode` supérieur).
- Pack Play Store complet dans `playstore/`.

### Application
- **Nouvelle icône** : porte scellée, Kaelen, Balrug, buste de statue et lanterne, avec calques adaptive icon et toutes les densités. Utilisée par la version release et la copie debug.
- **Histoire** : le lore long (Kaelen, les âmes retenues, les huit biomes) est ajouté au README et au manuel, dans une section « Histoire » au début.
- Variante Play : `REQUEST_INSTALL_PACKAGES` et le `FileProvider` d'installation retirés, carte « Mises à jour » et dialogues masqués.
- Manuel : section **Durée de vie estimée** (5 000, 8 000 et 10 000 pas par jour).
- Tests : **81 / 81**.

### Installation
- APK signé avec la même clé que les versions précédentes : la progression est conservée.
- Android peut demander d'autoriser « Installer des applications inconnues » pour La Marche des Âmes.
- SHA-256 APK : `B0777420B9A080F7117E35AD2BAA2439570C6ACA031328CEDA87FF2843ED51F6`
- Manuel : <https://brunothesatellite.github.io/idle-step-rpg/manuel/>

## v0.16.0 — 2026-11-18

**Titre :** v0.16.0 - Effets actifs et fiches du Codex
**Assets :** `La-Marche-des-Ames-v0.16.0.aab` (27.7 Mo, 1 téléchargement(s)), `La-Marche-des-Ames-v0.16.0.apk` (46.2 Mo, 2 téléchargement(s))

# v0.16.0 — Effets actifs et fiches du Codex

## Bandeau des effets actifs

- Une **seule ligne** juste au-dessus de la ferveur et de la réserve.
- Jusqu'à **6 effets** simultanés, avec la **durée restante en direct**.
- Largeur adaptée au nombre d'effets, **plafonnée à un tiers**.
- Bonus colorés par famille, **malus en rouge** (FRAGILE, RACINES, ACIDE, GIVRE).
- Compte à rebours rafraîchi chaque seconde, même en pause ou le sac ouvert.
- Les durées sont **réelles** : un effet de 30 s expire au bout de 30 s, même application fermée.
- Le bandeau disparaît quand aucun effet n'est actif.

## Codex

- **Fiche de créature** : image, biome, zone d'apparition, niveau, PV, ATQ, cadence, or, XP, victimes et règle de biome.
- **Fiche de gardien** : les mêmes statistiques, plus la capacité, ses effets réels et les modificateurs aléatoires possibles.
- Les créatures et gardiens non vaincus restent **verrouillés**.
- Les fiches respectent la **taille de texte** choisie dans les réglages.

## Technique

- 81 tests unitaires, lint Android sans erreur.
- `versionCode` 33, `versionName` 0.16.0, Android 14+.
- APK universel signé, AAB inclus.

## Fichiers

| Fichier | Taille | SHA-256 |
|---|---|---|
| `La-Marche-des-Ames-v0.16.0.apk` | 48 408 477 o | `BE9553D43556A4A8A8EBD131628792BED1A569733F27C6FFA763ED6C0067EB3A` |
| `La-Marche-des-Ames-v0.16.0.aab` | 29 075 410 o | — |

Le manuel est aussi en ligne : https://brunothesatellite.github.io/idle-step-rpg/manuel/

## Mise à jour

L'APK se met à jour par-dessus la version précédente : la clé Garmin, la source de pas et la progression sont conservées. Le manuel contient les nouvelles captures des effets actifs et des fiches du Codex.

## v0.15.0 — 2026-11-18

**Titre :** La Marche des Âmes v0.15.0
**Assets :** `La-Marche-des-Ames-v0.15.0.apk` (45.6 Mo, 2 téléchargement(s))

## La Marche des Âmes v0.15.0

### Nouveau
- **Diagnostic de synchronisation** — Réglages → Diagnostic. Source active, fenêtre d'import des 7 derniers jours avec l'état de chaque journée (crédité, aujourd'hui, avant connexion, aucun pas), garde-fous appliqués (7 jours, 60 000 pas/jour, 100 000 pas par import, 250 pas/min) et bouton de synchronisation manuelle. Lecture seule : aucun pas n'y est ajouté.

### Corrigé
- **Santé Connect en arrière-plan** : le worker périodique ne tente plus la lecture. Android la refuse sans `READ_HEALTH_DATA_IN_BACKGROUND`, ce qui remplissait le journal d'erreurs « lecture impossible » toutes les heures. La synchronisation Santé Connect se fait à l'ouverture et manuellement, sans perte de pas.
- **Cause réelle des échecs** : le type et le message de l'exception sont désormais conservés, écrits dans logcat et ajoutés au journal, au lieu d'un message générique.

### Amélioré
- **Journal de synchronisation horodaté** : `18/11 16:32 · OK · +12 pas` (jour et heure).
- **Manuel** : section diagnostic, règle Santé Connect et arrière-plan, journal horodaté.

### Installation
- APK signé avec la même signature que les versions précédentes : la progression est conservée.
- Android peut demander d'autoriser « Installer des applications inconnues » pour La Marche des Âmes.
- SHA-256 APK : `F852E231F78E21D9F99ABBEC5202E407952623E90E4EC2270B6A711617BCD731`
- Manuel en ligne : <https://brunothesatellite.github.io/idle-step-rpg/manuel/>

## v0.14.0 — 2026-11-18

**Titre :** v0.14.0 - choix de la source de pas
**Assets :** `La-Marche-des-Ames-v0.14.0.apk` (45.6 Mo, 2 téléchargement(s))

﻿- **Choix de la source de pas** : **Garmin** (Personal API) ou **Santé Connect**. Le choix se fait à l'onboarding, puis se change dans **Réglages → Source de pas**, avec une carte par source, son état et son journal de synchronisation.
- **Santé Connect** : lecture locale des pas (`android.permission.health.READ_STEPS`), agrégation par origine (téléphone, montre, application de santé) en gardant le total le plus élevé par jour, sans double comptage. Fonctionne avec Google Fit, Samsung Health ou une montre qui écrit dans le hub.
- **Correction « lecture des pas refusée »** : Android 14+ exige une activité sur `VIEW_PERMISSION_USAGE` + `HEALTH_PERMISSIONS`. Sans elle, Santé Connect refermait la demande d'autorisation aussitôt.
- **Changement de source sans double comptage** : le premier import de la nouvelle source sert de base, le total du jour ne recule jamais et aucun pas n'est recrédité.
- **Nouvelle fenêtre d'import** : la toute première synchronisation ne crédite que les **pas de la journée**. Ensuite, le rattrapage lit **7 jours maximum**, borné par la **date de première connexion**. Un oubli de synchronisation est donc rattrapé, mais on ne démarre pas le jeu avec une réserve héritée de la semaine passée.
- **Journal générique** : les messages suivent la source active (« Garmin synchronisé » ou « Santé Connect synchronisé »).
- **Mise à jour technique** : `compileSdk 36`, AGP 8.10.1, Health Connect 1.1.0 stable.

---

### Installation

APK signé avec la même clé : `La-Marche-des-Ames-v0.14.0.apk` (Android 14+).

SHA-256 APK : 18B0B7A9E0044D9F8BCA5126EFF30089B7CB4044F3DBBC1D972B462B345DC940

Manuel : <https://brunothesatellite.github.io/idle-step-rpg/manuel/>

Les données existantes sont conservées : même identifiant d'application et même signature.

## v0.13.2 — 2026-11-18

**Titre :** v0.13.2 - sauvegardes fiables et autosave
**Assets :** `La-Marche-des-Ames-v0.13.2.apk` (43.2 Mo, 3 téléchargement(s))

- **Sauvegarde atomique** : le fichier temporaire est désormais écrit et synchronisé sur disque, puis déplacé sur `game_state.json` en un seul `rename`. L'ancien code **supprimait** le fichier principal avant de le remplacer : un arrêt du processus entre les deux pouvait faire repartir du `.bak` (jusqu'à 10 min de retard) ou d'une partie neuve si le `.bak` n'existait pas encore.
- **Sauvegarde périodique pendant le jeu** : toutes les 30 secondes environ, et immédiatement à chaque changement de palier ou de niveau. Jusqu'ici rien n'était écrit entre deux événements : installer une mise à jour pouvait ramener le jeu **avant un gardien déjà battu**.
- **Sauvegarde avant l'installateur de mise à jour** : la progression est écrite sur disque juste avant de lancer l'installation de l'APK, qui tue le processus sans passer par `onPause`.
- **Manuel** : la FAQ précise la sauvegarde automatique.

---

### Installation

APK signé avec la même clé : `La-Marche-des-Ames-v0.13.2.apk` (Android 14+).

SHA-256 APK : 682AA71AFF8C1957D2549C4598209900133F5D9950C0BC3C386636C166390B9B

Manuel : <https://brunothesatellite.github.io/idle-step-rpg/manuel/>

## v0.13.1 — 2026-11-18

**Titre :** v0.13.1 - reserve de pas et idle sur la reserve heritee
**Assets :** `La-Marche-des-Ames-v0.13.1.apk` (43.2 Mo, 1 téléchargement(s))

- **Réserve de pas visible** : une seconde jauge sous celle de la ferveur, avec la valeur (pleine à 4 000 pas).
- **Idle sur la réserve héritée** : la synchronisation Garmin est téléchargée **en parallèle** mais n'est **appliquée qu'à la fermeture du résumé**. La simulation d'absence travaille donc uniquement sur la réserve présente au moment de la fermeture, et plus jamais sur les pas qui viennent d'arriver.
- **Résumé systématique** dès 2 min d'absence, y compris réserve vide : le rapport explique alors que rien n'a avancé et annonce que les pas de la synchro arrivent ensuite.
- **Butin détaillé** dans le résumé : objets récupérés (nom, 8 max puis « … et N autres »), consommables, rations et éclats.
- **Message de synchro après fermeture** : « Garmin synchronisé · +N pas » (ou le rattrapage) n'apparaît qu'une fois le résumé refermé.
- **Bandeau de gardien compact** : une seule ligne `GARDIEN · nom · modificateur · Niv.` placée sous la barre de distance, qui ne recouvre plus le SAC, le COFFRE, le bouton de synchronisation ni le nom du gardien. Les étiquettes « BÉNÉDICTION » et « PHASE 2 » sont remontées au-dessus.
- **Manuel** : légende de l'écran mise à jour avec la réserve de pas (17 repères) et nouvelle section sur l'enchaînement résumé → synchro.

---

### Installation

APK signé avec la même clé : `La-Marche-des-Ames-v0.13.1.apk` (45,3 Mo, Android 14+).

SHA-256 APK : 81A122864014F46502E5ED2D0E9BF083D0D028709CF2487E43267EB3E9C2847D

Manuel : <https://brunothesatellite.github.io/idle-step-rpg/manuel/>

## v0.13.0 — 2026-11-17

**Titre :** v0.13.0 - consommation, codex et compte Garmin
**Assets :** `La-Marche-des-Ames-v0.13.0.apk` (43.2 Mo, 1 téléchargement(s))

- **Consommation** : le décor animé se fige après 10 s sans pas (météo, aura de ferveur, balancements) et la simulation passe de 10 Hz à 2 Hz au repos. Mesuré sur appareil : **~60 fps → 2 fps**, CPU à l'écran **~60-70 % → ~30 %**, arrière-plan inchangé à 0 %.
- **Boucles supprimées** : l'horodatage d'activité n'écrit plus la sauvegarde toutes les 5 s (mémoire seule, toutes les 30 s) ; maintenance toutes les **2 h** (au lieu de 15 min), synchro de fond toutes les **60 min** avec backoff, widget toutes les 15 min.
- **Codex** : bandeau de couloir sous chaque biome découvert, dessiné par la **même fonction** que la scène (arches, torches, statues, props, sol).
- **Interface** : bouton « G » supprimé ; carte « Compte Garmin » déplacée des Stats vers les **réglages** ; devises réorganisées (or seul en haut, rations/éclats/réglages en bas) ; alerte « ! » affichée uniquement si Garmin n'est pas configuré ou si la clé approche de l'expiration.
- **Onboarding** : la page Garmin propose « CONNECTER GARMIN » et précise que sans clé la marche ne peut pas démarrer.
- **Manuel** : captures refaites (accueil, réglages, camp, objet, inventaire, codex) et nouvelle **légende numérotée** de l'écran principal.
- **Résumé d'absence** (depuis 0.12.1) : la synchro Garmin est effectuée avant la simulation, l'écran « Bon retour » réapparaît.

---

### Installation

APK signé avec la même clé que les versions précédentes : `La-Marche-des-Ames-v0.13.0.apk` (45,3 Mo, Android 14+).

SHA-256 APK : 663B58058F12377FFF1ACBF09EACD687EDD7CD5070DF329735B65367E9F4CFFB

Le manuel est publié sur <https://brunothesatellite.github.io/idle-step-rpg/manuel/>. L'application vérifie l'empreinte après téléchargement depuis *Réglages > Mises à jour*.

## v0.12.1 — 2026-11-17

**Titre :** v0.12.1 - le resume d'absence repart de la synchro
**Assets :** `La-Marche-des-Ames-v0.12.1.apk` (43.1 Mo, 1 téléchargement(s))

- **Résumé d'absence rétabli** : la synchronisation Garmin est désormais effectuée **avant** la simulation d'absence. La réserve étant presque toujours vide à la fermeture (la marche l'a consommée pendant la session), la simulation ne se déclenchait jamais et l'écran « Bon retour » n'apparaissait plus.
- **Synchro de reprise** silencieuse et attendue : pas de toast avant le résumé, indicateur de synchronisation et « +N pas » mis à jour, simulation lancée sur une réserve fraîche.
- **Le jeu continue de tourner pendant l'appel réseau** ; seule la simulation suspend la marche.
- Aucun changement de règle de jeu : 30 % des pas du jour, 4 minutes simulées, arrêt sur événement (rencontre spéciale, portail du gardien, coffre, défaite).

---

### Installation

APK signé avec la même clé que les versions précédentes : `La-Marche-des-Ames-v0.12.1.apk` (45,2 Mo, Android 14+).

SHA-256 APK : 44719ADB08493687A376D731FC532237BC481A26FBD89FFE3A43C9369A98AB32

L'application vérifie cette empreinte après téléchargement depuis *Réglages > Mises à jour*. La progression est conservée lors de la mise à jour.

## v0.12.0 — 2026-11-17

**Titre :** v0.12.0 - progression hors ligne, forge et lisibilite
**Assets :** `La-Marche-des-Ames-v0.12.0.apk` (43.1 Mo, 2 téléchargement(s))

- **Progression hors ligne repensée** : la simulation ne consomme plus que **30 % des pas du jour** (et **4 minutes de jeu** au maximum), au lieu de 100 % du rythme jusqu'à 15 minutes. La réserve restante vous attend à l'ouverture.
- **Budget partagé** : la synchro de fond de 30 minutes puise dans le même quota ; une synchronisation manuelle ne simule plus rien, les pas importés restent à vivre à l'écran.
- **Arrêt sur événement** : la simulation s'interrompt sur une rencontre spéciale, devant le portail du gardien (s'il reste moins d'un palier de budget), sur un coffre ou une défaite, et laisse le reliquat.
- **Marche ralentie** : 140 → **60 pas/s** (30 sous 600 pas), pour que la consommation des pas soit visible.
- **Deux nouvelles notifications** : « Rencontre en attente » et « Gardien en attente », avec leurs cases dans les réglages ; elles ne se déclenchent que si l'application n'est pas à l'écran et respectent les heures calmes.
- **Forge corrigée** : améliorer, reforger, verrouiller et démonter fonctionnent désormais sur un **objet équipé** (le moteur ne cherchait que dans l'inventaire). Les messages disent ce qui manque (« Il manque 120 or et 1 éclat ») au lieu du générique « or ou éclat insuffisant ».
- **Aperçu d'amélioration** : le bandeau compare `ACTUEL → APRÈS +1 NIV.` avec des deltas colorés (vert/rouge) et chiffrés ; le bouton affiche le coût complet et se désactive quand il n'est pas payable.
- **Progression des objets** : chaque statistique non nulle gagne au moins +1 par niveau (8 % de 2 PV ou de 6 % crit. ne s'arrondissent plus à zéro).
- **Taille de texte « Maximal »** (2,0×), cumul system+app plafonné à 2,2×, et les fenêtres de dialogue suivent enfin le réglage. Croix de fermeture recentrée dans toutes les fenêtres, débordements corrigés en grand texte.
- **Campement** : titre « CAMPEMENT » (le feu veille en sous-titre), pastilles rations et éclats, et tente, feu et héros restent visibles au-dessus du panneau à toutes les tailles.
- **Portail du gardien** : porte plus haute que le gardien (132 × 116 dp), gardien à 96 dp, ovale décoratif supprimé au profit d'un halo.
- **Coffre** : croix et bouton « Masquer · le forçage continue », progression de la serrure sur la pastille du HUD, toast à l'ouverture.
- **Manuel et spécifications** mis à jour (règles d'absence, forçage de coffre).

---

### Installation

APK signé avec la même clé que les versions précédentes : `La-Marche-des-Ames-v0.12.0.apk` (45,2 Mo, Android 14+).

SHA-256 APK : 480A56E3C36A27CAFB6A4FB92AC5B258B2C6B4C5B52B7186D2FEDDFF6D9777A2

L'application vérifie cette empreinte après téléchargement depuis *Réglages > Mises à jour*. La progression est conservée lors de la mise à jour.

## v0.11.0 — 2026-11-16

**Titre :** v0.11.0 - Resume d'absence
**Assets :** `La-Marche-des-Ames-v0.11.0.aab` (26.4 Mo, 1 téléchargement(s)), `La-Marche-des-Ames-v0.11.0.apk` (43.1 Mo, 2 téléchargement(s))

# v0.11.0 — Résumé d'absence

Quand vous fermez le jeu avec une réserve de pas, cette réserve continue de s'écouler pendant votre absence. Au retour, un écran **« Bon retour »** résume ce qui s'est passé.

## Nouveautés

- **Résumé d'absence** : simulation à la réouverture de l'application, avec un écran récapitulatif complet.
- **Consommation** : 100 % du rythme actif, plafonnée à **60 000 pas** ou **15 minutes simulées**, au premier des deux atteint. La réserve restante est conservée.
- **Déclenchement** : absence d'au moins 2 minutes, réserve non vide, hors camp et hors rencontre spéciale.
- **Contenu** : durée, pas consommés, mètres, combats, or, paliers, gardiens, niveaux, coffres et réserve restante.
- **Rencontre spéciale** : la simulation s'arrête dessus et le résumé l'indique, sans résoudre la rencontre à votre place.
- **Défaite** : repli signalé, zone de farm retrouvée au retour.
- **Fusion Garmin** : si une synchronisation et une absence arrivent ensemble, un seul rapport combine les pas importés et la réserve, sans double comptage.
- **Rapport persistant** : il reste disponible tant que « REPRENDRE LA MARCHE » n'a pas été utilisé.
- **Anti-abus** : absence bornée à 7 jours, ferveur décrémentée selon le temps réel.
- **Manuel** : nouvelle section 19 « Résumé d'absence » avec capture de l'écran « Bon retour ».

## Technique

- 74 tests unitaires (simulation d'absence, plafond, camp, fusion des rapports), lint Android OK.
- `versionCode` 25, `versionName` 0.11.0.
- APK universel signé, Android 14+.

## Fichiers

| Fichier | Taille | SHA-256 |
|---|---|---|
| `La-Marche-des-Ames-v0.11.0.apk` | 45 166 023 o | `BB1BA1D8975556762CEADD58F22B42A0C73E8ED45583323516D6A7ACC5754C42` |
| `La-Marche-des-Ames-v0.11.0.aab` | 27 662 229 o | — |

Le manuel est aussi en ligne : https://brunothesatellite.github.io/idle-step-rpg/manuel/

## Mise à jour

L'APK se met à jour par-dessus la version précédente : la clé Garmin et la progression sont conservées.

## v0.10.0 — 2026-11-16

**Titre :** v0.10.0 - Musiques d'ambiance 8 bits
**Assets :** `La-Marche-des-Ames-v0.10.0.aab` (26.3 Mo, 1 téléchargement(s)), `La-Marche-des-Ames-v0.10.0.apk` (43.0 Mo, 1 téléchargement(s))

## La Marche des Âmes - v0.10.0

- **16 musiques d'ambiance 8 bits** : deux variantes de 3 minutes pour chacun des 8 biomes, générées pour le projet et publiées en **CC0**.
- **Boucle longue** avec démarrage à une **position aléatoire** à chaque ouverture, pour éviter la redondance.
- **Fondu court** au changement de biome.
- **Réglages musique** : toggle `Musique d'ambiance` et volume indépendant des effets sonores, **activée à 30 % par défaut**.
- **Cycle de vie** : pause automatique quand l'application passe en arrière-plan, reprise au retour.
- **Technique** : Media3 ExoPlayer, pistes OGG Vorbis mono 22 050 Hz, environ 16 Mo de musiques.
- **Générateur inclus** : `tools/generate_music.py` permet de régénérer les 16 pistes.
- **Manuel** : nouvelle section musique avec capture des réglages.
- **Qualité** : 70 tests unitaires et lint Android OK.

### Installation

```bash
adb install -r La-Marche-des-Ames-v0.10.0.apk
```

SHA-256 APK : E44B2CC4749C552725479141A5F06C54281E823D424B2C7F0E747033083AA586

## v0.9.1 — 2026-11-16

**Titre :** v0.9.1 - Icône de synchronisation
**Assets :** `La-Marche-des-Ames-v0.9.1.aab` (9.5 Mo, 1 téléchargement(s)), `La-Marche-des-Ames-v0.9.1.apk` (23.4 Mo, 1 téléchargement(s))

## La Marche des Âmes - v0.9.1

- **Icône de synchronisation Garmin redessinée** : remplacement du glyphe dessiné à la main par une icône vectorielle à deux flèches, beaucoup plus lisible dans le petit bouton carré.
- **Licence** : l'icône est dérivée de Material Icons (Apache 2.0), créditée dans `LICENSES.md`.
- **Qualité** : 70 tests unitaires et lint Android OK.

### Installation

```bash
adb install -r La-Marche-des-Ames-v0.9.1.apk
```

SHA-256 APK : 62C55B31419C5E598F0D8302E884A4277C8D73FB37287B2E301E53274C8A4F07

## v0.9.0 — 2026-11-16

**Titre :** v0.9.0 - Codex, mode Farm et synchro compacte
**Assets :** `La-Marche-des-Ames-v0.9.0.aab` (9.5 Mo, 1 téléchargement(s)), `La-Marche-des-Ames-v0.9.0.apk` (23.4 Mo, 1 téléchargement(s))

## La Marche des Âmes - v0.9.0

- **Codex** : nouvel écran de collection avec trois onglets — **Bestiaire**, **Ensembles** et **Biomes**.
- **Bestiaire** : créatures et gardiens découverts, silhouettes inconnues, victimes et capacités des gardiens.
- **Ensembles** : pièces possédées par emplacement, bonus 2/4/6 et prochain palier.
- **Biomes** : règle active, créatures, gardiens et objets découverts pour chaque biome.
- **Mode Farm** : bouton `ACTIVER` / `DÉSACTIVER` dans la carte BIOME. Inactif par défaut. Le palier est verrouillé, le gardien revient et les jalons sont désactivés. Badge **FARM** dans le HUD.
- **Synchronisation compacte** : petit bouton carré en haut à gauche de la scène, aligné avec le SAC, avec icône ↻ et point d'état. La grosse barre du bas est supprimée.
- **Migration** : les gardiens déjà vaincus sont récupérés depuis le bestiaire pour le Codex.
- **Manuel** : captures du Codex, du mode Farm et du nouveau bouton de synchronisation.
- **Qualité** : 70 tests unitaires et lint Android OK.

### Installation

```bash
adb install -r La-Marche-des-Ames-v0.9.0.apk
```

Ou utilisez la mise à jour intégrée depuis l'application.

SHA-256 APK : 28E712F66CC2C750F233B4F8F0EB79FEE90890F8B16DDDBE28D7C5C9F4ACD362

## v0.8.1 — 2026-11-16

**Titre :** v0.8.1 - Casques et armures distincts
**Assets :** `La-Marche-des-Ames-v0.8.1.aab` (9.1 Mo, 1 téléchargement(s)), `La-Marche-des-Ames-v0.8.1.apk` (22.9 Mo, 1 téléchargement(s))

## La Marche des Âmes - v0.8.1

- **Correction du paper doll** : les heaumes rares/épiques affichent désormais un vrai casque au lieu d'une couche de cheveux rouges.
- **Armures différenciées** : cotte de mailles en acier, plate sombre, cuir, robe, carapace et armure de glace ont des sprites distincts.
- **Casques et bottes différenciés** : heaume gravé, capuche elfique, casque vert, bottes de mousse, bottes des cimes et bottes de cuir/métal ne partagent plus la même couche.
- **Jambes cohérentes** : les jambes suivent le matériau du torse (maille sombre, plate claire, tissu ou pantalon).
- **Qualité** : 63 tests unitaires et lint Android OK.

### Installation

```bash
adb install -r La-Marche-des-Ames-v0.8.1.apk
```

Ou utilisez la mise à jour intégrée depuis l'application.

SHA-256 APK : BF389DF31003F1B49F8188CEB090513036EDA6180DFFF99AC3288CCBA4A2F322

## v0.8.0 — 2026-11-16

**Titre :** v0.8.0 - Inventaire lisible, paper doll fidèle et gardiens mémorables
**Assets :** `La-Marche-des-Ames-v0.8.0.aab` (9.1 Mo, 1 téléchargement(s)), `La-Marche-des-Ames-v0.8.0.apk` (22.9 Mo, 1 téléchargement(s))

## La Marche des Âmes - v0.8.0

- **Inventaire lisible** : barre de synchronisation compacte sur les onglets Inventaire et Améliorations, emplacements équipés cliquables et libellé d'ensemble visible sur les cartes de butin.
- **Paper doll fidèle** : l'apparence suit la famille d'objet (épée, hache, masse, bâton, dague, lance, fouet ; cuir, maille, plate, robe ; capuche, heaume, couronne ; bottes de cuir ou de métal), plus seulement la rareté.
- **Règles de biome** : 8 modificateurs actifs pour le héros et les ennemis, affichés dans une carte BIOME de l'onglet Stats.
- **Gardiens mémorables** : capacités propres (drain d'âme, régénération, frappe lourde, blindage, souffle, racines, acide, pression) avec libellé sous la barre de vie et bandeau d'activation.
- **Manuel enrichi** : nouvelles captures du paper doll, de l'inventaire et d'un combat de gardien ; tableaux des règles de biome et des capacités.
- **Qualité** : 63 tests unitaires et lint Android OK.

### Installation

```bash
adb install -r La-Marche-des-Ames-v0.8.0.apk
```

Ou utilisez la mise à jour intégrée depuis l'application.

SHA-256 APK : 0BF7F10852E052825812460867A3F7E1BD9D074FA70BE2A0C96FC9F46F806CEC

## v0.7.0 — 2026-11-16

**Titre :** v0.7.0 - Huit biomes, nouveau bestiaire et paper doll
**Assets :** `La-Marche-des-Ames-v0.7.0.aab` (8.9 Mo, 1 téléchargement(s)), `La-Marche-des-Ames-v0.7.0.apk` (22.7 Mo, 1 téléchargement(s))

## La Marche des Âmes - v0.7.0

- **8 biomes distincts** : Cryptes de Vael, Catacombes, Cavernes de cendre, Forge noyée, Cimes du Serment, Bois des Âmes, Abîme organique et Trône des Âmes.
- **Décors dédiés** : murs, sols, statues, props, portes runiques/scellées et météo propres à chaque biome (neige, cendres, spores, feuilles, étincelles, poussière).
- **Plus de 60 nouvelles créatures** réparties par biome et par distance dans le palier, avec des boss de biome et les gardiens de jalon.
- **36 nouveaux objets de butin** : armes, armures, casques, bottes, gantelets et talismans thématiques.
- **8 nouveaux ensembles** : Ossature ancienne, Toile des catacombes, Cendre éternelle, Forge abyssale, Serment des cimes, Bois des âmes, Abîme organique et Trône des âmes.
- **2 nouveaux effets d'objet** : Vitalité et Précision.
- **4 nouveaux consommables** : Potion de hâte, Potion de force, Potion de régénération et Viande séchée.
- **Héros en paper doll** : casque, armure, bottes et arme changent selon l'équipement porté.
- **Retour visuel d'impact adouci** : halo radial autour de l'ennemi au lieu d'un grand carré translucide.
- **Manuel enrichi** : galerie de 8 captures de biomes et section consacrée aux nouveaux décors, créatures et tables de butin.
- **Assets CC0 DCSS** vérifiés contre la liste des licences incertaines ; crédits mis à jour.

### Installation

```bash
adb install -r La-Marche-des-Ames-v0.7.0.apk
```

Ou utilisez la mise à jour intégrée depuis l'application.

SHA-256 APK : 4CC61F7A8A9F695BFCE72F4334B22294D06CF1110EFC399F904F20017BC2D2D5

## v0.6.2 — 2026-11-16

**Titre :** v0.6.2 - Mises a jour GitHub et installation in-app
**Assets :** `La-Marche-des-Ames-v0.6.2.aab` (8.4 Mo, 1 téléchargement(s)), `La-Marche-des-Ames-v0.6.2.apk` (22.0 Mo, 2 téléchargement(s))

## La Marche des Âmes - v0.6.2

- **Mises à jour depuis GitHub** : vérification automatique au lancement, au plus une fois toutes les 24 h, active par défaut et désactivable dans les réglages.
- **Vérification manuelle** : `Réglages → Mises à jour → Vérifier maintenant`.
- **Installation in-app** : l'APK de la dernière release est téléchargé, vérifié par **SHA-256** quand l'empreinte est publiée, puis installé via Android après confirmation. La première fois, autorisez « Installer des applications inconnues » pour La Marche des Âmes.
- **Après installation** : l'application propose d'ouvrir la **page GitHub de la release** pour lire les changements, ou de le faire plus tard.
- **Données conservées** : progression, réglages et clé Garmin restent en place tant que l'APK est signé avec la même clé.
- **Tests** : 12 nouveaux tests unitaires pour la comparaison de versions, le parsing des releases et le calcul SHA-256.
- **Manuel** : nouvelle section « Mises à jour » et documentation README/CHANGELOG mise à jour.

### Installation

```bash
adb install -r La-Marche-des-Ames-v0.6.2.apk
```

Ou utilisez directement la mise à jour intégrée depuis une version qui l'embarque.

SHA-256 APK : C5EF6FB5A48AC4E4AEBA73958CB9AFE39AF7BD784E5CE1C29BD705709ED7A31C

## v0.6.1 — 2026-11-16

**Titre :** v0.6.1 - Manuel complet et plafond marathon
**Assets :** `app-release.aab` (8.3 Mo, 1 téléchargement(s)), `app-release.apk` (22.0 Mo, 1 téléchargement(s))

## La Marche des Âmes - v0.6.1

- **Manuel utilisateur complet** en HTML : [`manuel/index.html`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/manuel/index.html)
- **Manuel intégré** dans l'application : `Réglages → Aide → Ouvrir le manuel du jeu`, avec les captures et toutes les mécaniques.
- **Plafond de rattrapage Garmin porté à 100 000 pas** par synchronisation : un marathon (~45 000 pas) et plusieurs jours passent sans troncature.
- **Inventaire plein** : le meilleur objet reste dans le sac, le moins bon part au coffre de camp ; les objets verrouillés sont protégés.
- **Notes de release GitHub corrigées** : les blocs de code mal échappés ont été réparés.
- README réécrit : présentation du jeu, manuel, architecture, compilation, installation et connexion Garmin.

### Installation

```bash
adb install -r La-Marche-des-Ames-v0.6.1.apk
```

Ou télécharger l'APK sur le téléphone et autoriser l'installation d'applications inconnues.

SHA-256 APK : `23E0DBCC3D54207486437B2C1B1F4E3DED4BA785EE6F8D6FFE13F800D51B18F8`

## v0.6.0 — 2026-11-16

**Titre :** v0.6.0 - Sons 8 bits et réglages audio
**Assets :** `app-release.aab` (7.4 Mo, 1 téléchargement(s)), `app-release.apk` (20.8 Mo, 1 téléchargement(s))

## La Marche des Ames - v0.6.0

- **11 sons 8 bits originaux** sous licence CC0 : combat, critique, degats, niveau, gardien, coffre, consommable, victoire, defaite, forge.
- **Reglages audio** : sons on/off, volume 0-100 %, bouton Tester le son.
- Porte du gardien : libelle **EN ATTENTE DE PAS** quand il manque des pas avant les 100 m.
- Backlog : anglais, Room, Play Store, equilibrage long terme, farm 0 pas et batterie faible restent explicitement non planifies.
- Inclut les consommables v0.5.3, le camp lisible, les rations affichees et la fenetre de resultat des rencontres.

### Installation

```bash
adb install -r La-Marche-des-Ames-v0.6.0.apk
```
SHA-256 APK : 878B3ABC4CE379E95371A285E3A6D8683B5EF5C92DC25E3F24D67E609DEEBD72

## v0.5.3 — 2026-11-16

**Titre :** v0.5.3 - Consommables et camp lisible
**Assets :** `app-release.aab` (7.3 Mo, 1 téléchargement(s)), `app-release.apk` (20.7 Mo, 1 téléchargement(s))

## La Marche des Ames - v0.5.3

- **Categorie Consommables** dans l'inventaire et le sac de scene : 12 objets avec icones dediees.
- Soins et ferveur : potion, herbe de lune, champignon de braise, elixir du veilleur, pain de route.
- Combat : fiole de rage, ecorce de fer, poudre d'eclair, bombe de feu, elixir de vampire, parchemin critique, champignon berserk.
- Butin sur les monstres, gardiens et coffres ; buffs temporaires avec compte a rebours.
- **Rations enfin visibles** dans la carte Ressources (rations, eclats, or, consommables), dans l'en-tete et au camp.
- **Camp** : heros, tente et feu repositionnes au-dessus du panneau ; le feu et la tente sont visibles.
- Bouton **POTIONS** au camp et **SAC** en scene.

### Installation

```bash
adb install -r La-Marche-des-Ames-v0.5.3.apk
```
SHA-256 APK : 45106206FC817FEC225C92153107273B5EF6051332228B909D8817E603AE7BAE

## v0.4.2 — 2026-11-16

**Titre :** v0.4.2 - Résultats des rencontres et toasts
**Assets :** `app-release.aab` (7.3 Mo, 1 téléchargement(s)), `app-release.apk` (20.6 Mo, 2 téléchargement(s))

## La Marche des Ames - v0.4.2

- **Resultat visible** apres chaque rencontre speciale : pari gagne/perdu, achat, offrande, soin. Le pari affiche clairement ┬½ Pari gagne ┬À +300 or ┬╗ ou ┬½ Pari perdu ┬À -100 or ┬╗.
- **Plus de toasts empiles** : un seul toast a la fois, remplace par le suivant.
- **Ameliorations** : plus de toast repetitif a chaque achat, la carte et l'or se mettent a jour directement.
- Inclut toutes les nouveautes v0.4.0 : simulation hors ligne, onboarding, forge, sets, objets non identifies, meteo, boss uniques, widget, tests et CI.

### Installation

```bash
adb install -r La-Marche-des-Ames-v0.4.2.apk
```
SHA-256 APK : 13D443FD008B59FC7E8AD681B9090EA67B700503A4151A24DDA2043003216521

## v0.4.0 — 2026-11-16

**Titre :** v0.4.0 - Simulation hors ligne, forge et robustesse
**Assets :** `app-release.aab` (7.3 Mo, 1 téléchargement(s)), `app-release.apk` (20.6 Mo, 1 téléchargement(s))

## La Marche des Ames - APK Android v0.4.0

- **Simulation hors ligne** : les pas Garmin rattrapes font avancer combats, or et paliers, avec un recap detaille.
- **Robustesse** : camp qui reinitialise le combat, ferveur rattrapee hors ligne, workers coffre/cle, notifications par categorie, heures calmes, liens directs, import avec apercu, limite 250 pas/min, backoff 429.
- **Onboarding** en 4 ecrans, revoyable.
- **Jalons complets** : or, eclats, titres, journal de legende, compteurs de vie, serie de jours, semaine.
- **Camp** : pas en attente, or, journal, inventaire, veillee gratuite +15 %.
- **Inventaire** : tri/filtres, coffre de camp detaille, objets non identifies, ensembles 2/4/6, forge (reforge, amelioration, demontage), vente auto des communs.
- **Contenu** : meteo animee, rencontres supplementaires, boss uniques 10/25/50/100, modificateurs regenerant/voleur, bestiaire.
- **Technique** : sauvegarde versionnee + validation, tests Garmin MockWebServer (401/429), 30 tests unitaires, 3 tests UI Compose, lint, CI, workflow release signee conditionnel, widget d'ecran d'accueil, mise a jour in-app.
- **Mise en page paysage/tablette**, confidentialite et licences dans l'app.
- Garmin Personal API uniquement, 2FA navigateur, aucun Health Connect.

### Installation

```bash
adb install -r La-Marche-des-Ames-v0.4.0.apk
```
SHA-256 APK : A875334E5A126707FE4B6F11129E388665F937EA66F26D72E715C9FB83E7B054

L'AAB est fourni pour une publication Play Store eventuelle.

## v0.3.1 — 2026-11-16

**Titre :** v0.3.1 - Correctif overlays
**Assets :** `app-release.apk` (20.4 Mo, 1 téléchargement(s))

## La Marche des Ames - APK Android v0.3.1

Correctif : les ecrans plein ecran (campement, reglages, compte Garmin) bloquent desormais les taps vers l'interface derriere. Les dialogues ouverts sont fermes quand on ouvre un autre ecran.

Inclut toutes les nouveautes de la v0.3.0 : reglages, notifications on/off, ferveur qui decroit, equiper le meilleur, fusion, verrouillage, effets legendaires, coffre de camp, biomes, rencontres speciales, jalons et export/import.

### Installation

```bash
adb install -r La-Marche-des-Ames-v0.3.1.apk
```
SHA-256 APK : 6F5B0BC6D31C9360623CC83AD29DC36FE667FAAA4D1D45BDF3CBD3EC1FB66FEC

## v0.3.0 — 2026-11-16

**Titre :** v0.3.0 - Réglages, notifications et inventaire avancé
**Assets :** `app-release.apk` (20.4 Mo, 2 téléchargement(s))

## La Marche des Ames - APK Android v0.3.0

- **Reglages** : taille du texte (Normal / Grand / Tres grand), notifications on/off, animations reduites, vibrations, journal de synchronisation, export/import JSON, effacement de la progression.
- **Notifications** : cle Garmin a 30/7/1 jour, gardien, niveau, serments et coffre qui expire. Desactivable dans les reglages.
- **Ferveur** : decroissance apres 2 h sans pas et aura dans la scene.
- **Inventaire** : bouton **Equiper le meilleur**, vente en masse des communs, verrouillage, fusion 3 vers 1, effets legendaires (vampirisme, rempart, frenesie, chasse), coffre de camp quand l'inventaire est plein.
- **Campement** : veillee gratuite quotidienne et recuperation du coffre de camp.
- **Contenu** : biomes colores tous les 10 paliers, rencontres speciales (autel, source, marchand, statue), jalons, rang et modificateurs de gardien (rapide, blinde, berserk).
- **Sauvegarde** : export/import local, copie de secours automatique et workflow GitHub Actions.
- Corrections : porte du gardien masquee pendant les combats, coffre repositionne, journal et recapitulatif qui mettent la simulation en pause.
- Donnees de jeu et cle Garmin conservees. Garmin Personal API uniquement, 2FA via navigateur, aucun Health Connect.

### Installation

```bash
adb install -r La-Marche-des-Ames-v0.3.0.apk
```
SHA-256 APK : A539C93B08EA22D53D2F0925D2089EDD8AA6D401D62FE558492CAD724636172F

## v0.2.0 — 2026-11-16

**Titre :** v0.2.0 - Historique Garmin, serments et combats animés
**Assets :** `app-release.apk` (20.3 Mo, 1 téléchargement(s))

## La Marche des Ames - APK Android v0.2.0

- **Historique Garmin 7 jours** : chaque journ├®e est compt├®e une seule fois (ledger idempotent), plafond de rattrapage de 20 000 pas par synchronisation.
- **R├®capitulatif hors ligne** au retour : jours, pas et m├¿tres r├®cup├®r├®s.
- **Serments journaliers** : 3 000 pas, 1 gardien, 1 coffre ; r├®compenses automatiques en or, ├®clats et objet ; renouvel├®s ├á 00:00.
- **Combat anim├®** : d├®g├óts et soins flottants, flash de coup, estafilade, banni├¿re de niveau, aura et tag de phase 2, b├®n├®diction +25 %.
- **Journal complet** : 80 ├®v├®nements, filtres favorables / alertes / neutres.
- **Coffres** : expiration 24 h, 2 en attente maximum, compte ├á rebours et badge de file.
- Donn├®es de jeu et cl├® Garmin conserv├®es lors de la mise ├á jour.
- Garmin Personal API uniquement, 2FA via navigateur, jeton OAuth2 24 h, aucun Health Connect.

### Installation

```bash
adb install -r La-Marche-des-Ames-v0.2.0.apk
```
SHA-256 APK : 2319C69A94A888A2C11AF82E456FEC79E136A20D922570D07C6E9111BF0A1911

## v0.1.4 — 2026-11-16

**Titre :** v0.1.4 - Icône ronde et porte du gardien
**Assets :** `app-release.apk` (20.2 Mo, 1 téléchargement(s))

## La Marche des Ames - APK Android v0.1.4

- Ic├┤ne adaptative ronde plein cadre (fond sombre, anneau dor├®, h├®ros), fini le rond blanc avec un carr├® ├á l'int├®rieur.
- La porte du gardien n'appara├«t plus en permanence derri├¿re les monstres : elle n'est visible que dans les 15 derniers m├¿tres du palier ou pendant le combat du gardien.
- Texte agrandi (1,35x), tableau de bord lisible.
- Garmin Personal API uniquement, 2FA via navigateur, jeton OAuth2 24 h, aucun Health Connect.
- Reset quotidien ├á 00:00 local.

### Installation

```bash
adb install -r La-Marche-des-Ames-v0.1.4.apk
```
SHA-256 APK : 661D5A512DD3627320A4A8B40959C685A4DFDEBD3F465D33A06CB0ABC5FFDBEA

## v0.1.3 — 2026-11-16

**Titre :** v0.1.3 - Lisibilité et Garmin Personal API
**Assets :** `app-release.apk` (20.1 Mo, 1 téléchargement(s))

## La Marche des Ames - APK Android v0.1.3

- Texte agrandi (facteur 1,35) et tableau de bord plus haut pour la lisibilit├® sur Pixel 7a.
- Application native Kotlin/Compose, minSdk 34, APK release sign├®.
- Garmin Personal API uniquement : cl├® personnelle, 2FA dans le navigateur, jeton OAuth2 24 h, aucun Health Connect.
- IHM Compte Garmin : cl├®, date d'expiration, test, synchronisation, r├®vocation.
- Reset quotidien ├á 00:00 local, align├® sur Garmin.
- Sc├¿ne pixel art, combats automatiques, gardiens, coffre, camp, inventaire, am├®liorations.

### Installation

```bash
adb install -r La-Marche-des-Ames-v0.1.3.apk
```
Ou t├®l├®charger l'APK sur le t├®l├®phone et autoriser les applications inconnues.

### Garmin

Ouvrir l'app, Compte Garmin, ouvrir Garmin Connect, se connecter avec la 2FA, cr├®er une Personal API Key, la coller, saisir la date d'expiration, tester et synchroniser.

Ne jamais committer une cl├® Garmin. Si une cl├® a ├®t├® expos├®e, la r├®voquer et en cr├®er une nouvelle.

SHA-256 APK : 8FCDBA5EDC734449A7682A6176DB26AE97E3432BD99FDAE33EF1FBE7542780F9
