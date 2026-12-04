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
