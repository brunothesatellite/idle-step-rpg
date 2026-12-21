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
