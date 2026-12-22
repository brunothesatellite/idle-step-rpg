# DungeonStep - La Marche des Âmes v0.41.1

> Correctifs UI et d'ordre d'affichage : popups de rencontre allégés, rapport d'absence prioritaire, icône de l'Anneau des âmes redessinée et documentation à jour.

## Popups de rencontre

- **Autel de braise** et **Statue du Serment** : la part approximative du niveau est retirée de l'affichage ; seuls les gains sont montrés (par exemple `+1,2 k XP` ou `+15 ferveur, +1 éclat, +1,2 k XP`), dans les popups comme dans les messages de résolution, en FR et EN.
- **Règles et guide** : `docs/règles.md`, `docs/règles.html` et le guide complet alignés sur ces libellés.

## Reprise après absence et ordre des événements

- **Rapport d'absence seul en premier** : aucun popup de rencontre spéciale ou d'événement de marche ne le recouvre plus.
- **File ordonnée** : après fermeture du rapport, les popups d'événements de marche en attente s'affichent un par un, **du plus ancien au plus récent** (compteur monotone `eventSeq` et champs `seq` ajoutés avec valeurs par défaut) ; le résultat d'une rencontre reste immédiat après le choix du joueur.
- **Capsules et transitions** : la capsule ABSENCE est retardée au bon moment et le splash de biome est conservé ; guide, manuel et règles mis à jour.

## Icône de l'Anneau des âmes

- **Nouvelle icône pixel-art originale** pour `item/i-slaying.png` et les cinq variantes de rareté de l'Anneau des âmes, reprise dans le widget (`WidgetHero`) et la planche d'équipement du guide ; `assets/CREDITS.md` précise que la tuile DCSS d'origine n'est plus utilisée.

## Documentation et dépôt

- **Politique de confidentialité** : favicons ajoutés à `privacy/index.html` (page publique mise à jour) et détail des appels réseau Garmin dans `docs/privacy.md` / `privacy/index.html` ; liens vers la politique dans les pitchs.
- **Dépôt** : template d'issue **Bug** ajouté (`.github/ISSUE_TEMPLATE/bug.md`) ; pitchs FR/EN précisés sur l'usage de l'IA.

## Données et compatibilité

- **Sauvegarde v16 inchangée**, migration automatique v15 → v16 ; les nouveaux champs d'ordre (`eventSeq`, `seq`) ont des valeurs par défaut. Télémétrie **schéma 9** inchangée.
- **Règles de jeu et équilibrage inchangés** : seuls l'affichage des popups et l'ordre de présentation des événements changent.
- **464 tests** unitaires (26 suites), lint Android OK, encodage propre, constantes (110 / 141) et documents alignés.
- Même `applicationId` (`com.brunothesatellite.idlesteprpg`) et même clé release (`CN=La Marche des Ames`) : mise à jour croisée Play ↔ GitHub sans perte de données.

## Installation

- **APK** : `La-Marche-des-Ames-v0.41.1.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.41.1.aab` pour Play.
- SHA-256 APK : C6D626AB75A4607AA4ACCCC52929CB47C3F88DB16A56BB5C8D7507984647544F
- SHA-256 AAB : D81A77886B2A7A4D1252A66423A2E9CC2B83B63D0988F0A0DD9DB6EF695B7EC8
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## Validation

- **464 / 464** tests unitaires (26 suites), lint Android OK, `check_encoding.py`, `check_constants.py` (110 / 141), `check_hero_items.py` (315/315), `check_docs.py` OK.
- Contrôles PAD : pack `soundtrack_pack` **102** pistes, base **0**, `fast-follow` ; APK GitHub **102** pistes, aucune classe Play Core ; AAB Play sans `REQUEST_INSTALL_PACKAGES`.
- Signature release vérifiée (`CN=La Marche des Ames`).
- **APK GitHub release** : `La-Marche-des-Ames-v0.41.1.apk` — `versionCode 123`, `versionName 0.41.1`.
- **AAB Play** : `La-Marche-des-Ames-v0.41.1.aab`.

## English summary

v0.41.1 is a UI and ordering patch. Altar of Embers and Oath Statue popups and resolution messages now show only the gains (`+1.2k XP`, no approximate level share) in both languages, with rules and guide aligned. On return from absence, the absence report appears alone first; queued walking-event popups then show one by one from oldest to newest (monotonic `eventSeq` and `seq` fields with defaults), the ABSENCE capsule is delayed and the biome splash is preserved. The Ring of Souls icon and its five rarity variants are redrawn as original pixel art, propagated to the widget and equipment board with credits updated. The privacy page gains favicons, Garmin network calls are detailed in the privacy policy, pitches link to it, and a Bug issue template is added. Save v16, telemetry schema 9, rules and balance are unchanged. 464/464 tests (26 suites), Android lint, encoding, constants and docs checks pass. SHA-256 APK : C6D626AB75A4607AA4ACCCC52929CB47C3F88DB16A56BB5C8D7507984647544F. SHA-256 AAB : D81A77886B2A7A4D1252A66423A2E9CC2B83B63D0988F0A0DD9DB6EF695B7EC8.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
