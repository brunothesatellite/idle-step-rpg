# DungeonStep - La Marche des Âmes v0.37.6

> Rééquilibrage des gardiens et de l'attrition, consommables réellement utiles, télémétrie de challenge et portail de farm plus lisible.

## Gardiens : 15-20 s et scaling borné

- **TTK gardien verrouillé autour de 15-20 s** : les PV du gardien suivent `hpPower = min(10 ; ratioDPS^0,90)` avec une rampe de puissance du palier 1 au palier 51.
- **`bossDamage` compté à moitié** dans le ratio de PV : les objets et sets `Chasse` gardent un avantage réel au lieu d'être annulés par le scaling.
- **ATQ du gardien plafonnée à ×1,65** : à 15-20 s, le gardien porte déjà 12-16 coups ; monter l'ATQ le rendait létal.
- **Pitié** : **-5 % PV/ATQ par défaite**, cumulable jusqu'à **-25 %**, remise à zéro à la victoire.
- **Boss final 500** : PV `ratio DPS ×0,90` bornés **0,40-9,00**, ATQ **×0,70 × ratio EHP** plafonnée à **×2,50**, pression paliers 1 et 2 (le palier 2 ne donne que le heal cut). Simulation : **60-63 %** de victoires, **17-28 s**.
- **Boss 100** : phases à 66 % et 33 %, **+15 % ATQ** à chaque palier, en plus de la pression.

## Attrition bas niveau

- **Relief d'attrition** : du palier 25 au 50, les monstres normaux ont **PV ×0,60** et **ATQ ×0,55** ; montée douce depuis le palier 20, fondu jusqu'au palier 70.
- **Gap de niveau adouci** : plafond **1,15** au palier 20, montée linéaire jusqu'à **1,25** au palier 100.
- **Récupération** : **3 veillées gratuites** par jour à **25 %** des PV max (au lieu de 2 × 20 %), **25 %** de chance de ration sur un monstre normal (au lieu de 20 %).
- **Auto-soin** : l'auto-optimisation utilise les trois veillées gratuites avant de puiser dans les rations.
- Attendu sur le rapport debug : **~20-25 % de PV par combat normal**, **2-3 coups subis**, TTK normal autour de **3,5 s** au lieu de 4,8 s / 73,6 %.

## Consommables

- **Bombe de feu** : `max(2 × ATQ ; 12 % PV max ennemi)`, valeur 150 or. Toujours un rare borné, à usage unique.
- **Potions d'assaut / Poudre d'assaut** : **+60 % VIT** si VIT < 4,0, sinon **+15 % / +12 % ATQ**.
- **Potion de force** : +40 % ATQ / **+20 %** de dégâts subis.
- **Fiole de rage** : +50 % ATQ / **+30 %** de dégâts subis.
- **Champignon berserk** : +80 % ATQ / **+30 %** de dégâts subis.
- **Parchemin critique** : **+30 % de dégâts critiques** (au lieu de +50 % critique, mort au cap 75 %).
- **Potion de régénération** : **1,5 % PV max/s** pendant 20 s.
- Les anciens buffs « morts » aux caps (crit, VIT) redeviennent utiles.

## Portail de farm

- En farm actif, le portail devient compact : **ENGAGER ET AVANCER**, **ENGAGER (FARM)** ou **CONTINUER LE FARM**.
- **ENGAGER ET AVANCER** coupe le farm avant le combat : la victoire fait avancer le palier.
- **ENGAGER (FARM)** garde le palier verrouillé et donne les récompenses de gardien (butin, **+1 éclat, +1 ration**, 5 gardiens/jour).
- **CONTINUER LE FARM** renvoie immédiatement à 0 m.
- Hors farm, le portail complet conserve **Camper** et **Relancer le modificateur**.

## Télémétrie et rapport d'équilibrage

- **Schéma télémétrie 6** : `normalTtkAvg`, `normalHpLossPct`, `potionsPer100`, `rationsPerDay`, `bossRetriesLast20`, `avgHpEndBossPct`, `challengeAlerts`.
- Alertes de challenge : monstres trop courts/longs, attrition faible/forte, rations épuisées, gardiens trop faciles/durs, retries élevés, pitié saturée.
- Le **toast d'export** distingue enfin le succès de l'échec : « Rapport d'équilibrage exporté. » / « Export du rapport impossible. ».
- Les noms d'objets sont **normalisés sur l'effet réel** (migration, fusion, reroll), sans toucher aux stats crit/VIT/sets.

## Corrections UX

- **Popups d'événement** : le clic extérieur et le bouton Retour ne refusent plus l'offre. Seuls les boutons explicites acceptent ou refusent, avec une garde d'entrée de **350 ms**.
- **Portail de gardien** : plus de redemande du choix complet à chaque tour de 100 m quand le farm est actif.
- **Rapport d'équilibrage** : export toast correct, alertes lisibles dans l'onglet Stats.

## Données et compatibilité

- **Sauvegarde v13 inchangée**, aucune migration.
- Version **0.37.6**, `versionCode 104`.
- Cross-channel Play/GitHub : même `applicationId`, même clé de signature, données conservées.
- **335 tests** unitaires, lint Android OK, encodage propre, constantes et documents alignés.
- **APK GitHub** : 102 pistes dans `assets/music/`, aucune classe `com.google.android.play.core` dans les DEX.
- **AAB Play** : 102 pistes dans `soundtrack_pack/assets/music/`, 0 dans `base/assets/music/`, manifeste du pack en `fast-follow`.

## Installation

- **APK** : `La-Marche-des-Ames-v0.37.6.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.37.6.aab` pour Play.
- Taille APK : **{{APK_SIZE}}**.
- SHA-256 APK : `{{APK_SHA256}}`
- Taille AAB : **{{AAB_SIZE}}**.
- SHA-256 AAB : `{{AAB_SHA256}}`
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## English summary

v0.37.6 rebalances guardians around a **15-20 s TTK** (`hpPower = min(10, DPS ratio^0.90)`, ATK capped at **×1.65**), with **-5% pity per defeat up to -25%**. The final 500 boss uses `HP ratio ×0.90` capped **0.40-9.00**, `ATK ×0.70 × EHP ratio` capped **×2.50**, and pressure stages 1+2 (stage 2 heal cut only). Early-game attrition is softened: normal monsters get **HP ×0.60 / ATK ×0.55** from floor 25 to 50, fading by 70, the level-gap cap starts at **1.15** and reaches **1.25** at floor 100, with **3 free rests at 25%** and **25%** ration drops. Assault potions restore **+60% SPD** below the 4.0 cap, otherwise grant ATK. The farm gate now offers **ENGAGE AND ADVANCE**, **ENGAGE (FARM)** or **CONTINUE FARMING**. Telemetry schema 6 adds normal TTK, HP loss, potion/ration rates and challenge alerts. Save v13 is unchanged, 335 unit tests, green Android lint, clean encoding and checked docs. APK SHA-256: `{{APK_SHA256}}`.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
