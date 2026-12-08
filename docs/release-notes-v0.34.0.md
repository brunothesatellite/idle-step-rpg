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
