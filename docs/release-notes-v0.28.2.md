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
