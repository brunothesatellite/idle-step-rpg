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
