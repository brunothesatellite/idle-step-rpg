# DungeonStep - La Marche des Âmes v0.37.8

> Lot 1 haut niveau : gardiens un peu moins létaux et consommation de potions réduite, sans toucher à la bombe de feu.

## Équilibrage des gardiens

- **ATQ adaptative** : le plafond de puissance d'ATQ du gardien passe de **×1,65 à ×1,50**. Un build plus résistant subit moins la contrepartie adaptative, sans changer les PV du gardien ni le TTK.
- **Pression adoucie** :
  - palier 1 (2/3 PV) : **+40 % ATQ** au lieu de +50 % (`BOSS_PRESSURE_ATK_MULT` 1,40) ;
  - palier 2 (50 % PV) : **+18 % ATQ** au lieu de +25 % (`BOSS_PRESSURE_STAGE2_ATK_MULT` 1,18) ;
  - ondes de choc télégraphiées : **13 % / 18 %** des PV max au lieu de 15 % / 20 % ;
  - capacité **Pression** : dégâts **×1,65** au lieu de ×1,8 (ferveur −10 inchangée).
- **Soins manuels sous pression** : le heal cut des potions est plafonné à **−40 %** au lieu de −50 %. Une potion de soin rend **18 %** des PV max au palier 2 (au lieu de 15 %) et l'élixir du veilleur **60 %** (au lieu de 50 %).
- **Modificateurs** :
  - **Blindé** : PV ×1,25 au lieu de ×1,30 ;
  - **Régénérant** : PV ×1,12 au lieu de ×1,15 et régénération **0,5 % PV max/s** au lieu de 0,8 %.

## Inchangé

- **Bombe de feu** inchangée (décision playtest).
- PV des gardiens, `BOSS_TARGET_TTK`, pitié (−5 % par défaite, cap −25 %), rations, butin et courbes des monstres normaux inchangés.
- **Sauvegarde v15** inchangée.
- Aucun changement d'interface.

## Validation

- **348 / 348** tests unitaires, lint Android OK.
- `check_encoding.py`, `check_constants.py` (110 / 127), `check_hero_items.py` (315/315), `check_docs.py` : OK.
- APK GitHub : **102** pistes `assets/music/`, aucune classe `com.google.android.play.core` dans les DEX.
- APK release : `com.brunothesatellite.idlesteprpg`, `versionCode 106`, `versionName 0.37.8`.
- APK debug : `com.brunothesatellite.idlesteprpg.debug`, `versionCode 106`, `versionName 0.37.8-debug`.

## Installation

- **APK GitHub release** : `La-Marche-des-Ames-v0.37.8.apk` (Android 14+, **131,5 Mo**).
- **APK GitHub debug** : `La-Marche-des-Ames-v0.37.8-debug.apk` (**140,9 Mo**).
- SHA-256 APK release : `3F6B481A6455748C2437AB7ECF369454A2984264FFC7EC40F651A3B61B97A4DB`
- SHA-256 APK debug : `543DF5C0E91EC9DC2422A7EB7EBE478583BA848235CE45450D73DFACD4B5D4B0`
- Build local du 14/12/2026, **non publié**. Release et debug installés sur le Pixel 7a (`36091JEHN02009`) par `adb install -r`, sauvegardes conservées.

## English summary

v0.37.8 is lot 1 of the high-level guardian tuning: lower adaptive guardian attack (`BOSS_POWER_ATK_MAX` 1.65 → 1.50), softened pressure (+40 % then +18 % ATK, 13 %/18 % shockwaves, Pressure ability ×1.65), manual potion heal cut capped at −40 % instead of −50 %, Blinded HP ×1.25 and Regenerating HP ×1.12 with 0.5% max HP/s. Guardian HP, target TTK, pity, rations, loot and the fire bomb are unchanged. 348 unit tests, green Android lint, clean encoding and checked docs. Release APK SHA-256: `3F6B481A6455748C2437AB7ECF369454A2984264FFC7EC40F651A3B61B97A4DB`. Debug APK SHA-256: `543DF5C0E91EC9DC2422A7EB7EBE478583BA848235CE45450D73DFACD4B5D4B0`.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
