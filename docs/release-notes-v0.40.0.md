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
