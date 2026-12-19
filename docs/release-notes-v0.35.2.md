# DungeonStep - La Marche des Âmes v0.35.2

> Migration technique de la bande son vers Play Asset Delivery, sans aucun changement de gameplay.

## Bande son en Play Asset Delivery

- Les **102 pistes d'ambiance** `.ogg` sont désormais livrées par un module **Play Asset Delivery** `install-time` (`soundtrack_pack`), séparé du module de base.
- Sur Play, la musique reste disponible dès le premier lancement, comme avant ; Play réinvalide et relivre le pack à chaque mise à jour de l'application (constat réel sur 0.37.15 à 0.37.17 : ~113 à 132 Mo retéléchargés à chaque release, même avec des pistes identiques).
- Les **APK GitHub restent autonomes** : la bande son est réinjectée dans la variante `github`, donc la musique est intégrée à l'APK sideloadé.
- Aucun chemin d'asset ni code audio n'est modifié : `asset:///music/...` fonctionne à l'identique.
- **Aucun changement de gameplay**, d'équilibrage, d'interface ni de sauvegarde.

## Mise à jour Play

- Le pack `soundtrack_pack` est nouveau ; Play le livre automatiquement après l'installation et le réinvalide/relivre à chaque mise à jour de l'application.
- Le delta patching n'est pas garanti : constat réel sur 0.37.15 à 0.37.17, ~113 à 132 Mo téléchargés à chaque release alors que les 102 `.ogg` sont identiques octet pour octet.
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

The soundtrack moves to a **Play Asset Delivery** `install-time` module, with **no gameplay change**. The 102 ambient tracks now ship in the `soundtrack_pack` module on Play, while GitHub APKs stay self-contained through the `github` source set. Each app update invalidates and re-delivers the pack: observed on 0.37.15 to 0.37.17, ~113–132 MB were downloaded on every release even though the tracks were byte-identical; delta patching is not guaranteed. Save v13 is unchanged and cross-channel updates keep your data. 326 unit tests, green Android lint, clean encoding and checked docs. SHA-256 APK : B8978A2C154A995D47B66935596B37EF3155E49AC121883E26AD13B10FF3E9F1.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
