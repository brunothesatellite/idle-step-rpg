# DungeonStep - La Marche des Âmes v0.37.9

> Lots 1 et 2 : transparence de l'adaptation des gardiens et récompense réelle de l'ATQ au-delà du genou de puissance. Inclut aussi l'écran de butin après victoire sur un gardien (PR #11).

## Lot 1 — Transparence de l'adaptation des gardiens

- **Portail du gardien** : affiche en plus des PV et de l'ATQ les **PV sans adaptation**, le **facteur d'adaptation** (par exemple ×2,28), le **DPS effectif retenu** et le **TTK estimé**.
- **Comparaison d'objets** (sac, coffre, atelier) :
  - affiche le **TTK gardien estimé avant/après** et son pourcentage de variation ;
  - affiche le delta d'**EHP** (PV max, réduction, dégâts subis) ;
  - affiche les **effets réels après caps** (ATQ, PV, VIT, critique, régénération, vol de vie, réduction, dégâts critiques, dégâts gardiens) ;
  - signale les statistiques déjà au cap : critique 75 %, VIT 4,0, dégâts gardiens +50 %, dégâts critiques +100 %, vol de vie 25 %, réduction 40 %.
  - Exemple : `PRÉCISION` à +5 % critique quand le critique est déjà à 75 % est explicitement signalé comme sans effet.
- **Télémétrie schéma 7** :
  - `baseStats` séparé de `stats` (ce dernier inclut les buffs actifs) ;
  - par combat de gardien : `bossDpsRatio`, `bossHpPower`, `bossAtkPower`, `bossBaseHp`, `bossEstimatedTtk` ;
  - résumé : `guardianDpsRatioAvg`, `guardianHpPowerAvg`, `guardianEffectiveDpsGainPct`, `bossRecentCount` ;
  - le libellé des retries de gardien affiche le vrai dénominateur (`4 / 13` au lieu de `4 / 20`).
- **Sauvegarde v15 inchangée** ; les nouveaux champs ont des valeurs par défaut.

## Lot 2 — Récompense de l'ATQ sur les gardiens

- **Courbe à deux pentes** pour le facteur de PV du gardien :
  - jusqu'à un ratio de DPS de **2,0** : `ratio^0,90` (protection du sous-stuff) ;
  - au-delà : `2,0^0,90 × (ratio / 2,0)^0,60` ;
  - plafond de facteur **×10** conservé.
- **Cible de TTK recalibrée** : `BOSS_TARGET_TTK` **18 → 19,5 s**.
- **Plancher dur de TTK** : **12 s** pour les builds sur-stuffés ; le facteur de PV ne peut pas descendre sous `ratio × 12 / 19,5 × (1 + dégâts gardiens) / (1 + 0,5 × dégâts gardiens)`.
- **Conservés** : ATQ adaptative du gardien plafonnée à **×1,50**, traitement `bossDamage × 0,5`, formule spéciale du boss final 500.
- **Effet attendu d'un gain d'ATQ au-dessus du genou** : +20 % d'ATQ → environ **−7 % de TTK** (contre −1,8 % avant), +50 % → environ **−15 %** (contre −4 % avant).
- **Monstres normaux inchangés** : `referenceDps`/`referenceEhp` ne sont pas modifiés ; le genou 2,0 sert d'ancrage pour les gardiens.
- Miroir simulateur `progression_sim_500.py` et `balance_constants.py` aligné.

## Écran de butin après victoire sur un gardien (PR #11)

- Après la victoire contre un gardien, un **récapitulatif bloquant** affiche le butin obtenu (objet, rareté, statistiques, ajout au sac ou au coffre), les consommables, les gains (or, XP, éclats, rations, montée de niveau) et les éventuels jalons.
- Le panneau est fermé uniquement par **CONTINUER** ou le bouton Retour ; il gère aussi les gardiens foudroyés, le farm sans butin, les butins non identifiés et les files de résumés.
- Les tests dédiés couvrent l'overlay, la navigation et la file de résumés.

## Inchangé

- Bombe de feu, pression 0.37.8, pitié, rations, butin, monstres normaux, sauvegarde v15.
- Aucun changement d'interface hors ajouts de transparence.

## Validation

- **357 / 357** tests unitaires, lint Android OK.
- `check_encoding.py`, `check_constants.py` (110 / 130), `check_hero_items.py` (315/315), `check_docs.py` : OK.
- APK GitHub : **102** pistes `assets/music/`, aucune classe `com.google.android.play.core` dans les DEX.
- APK release : `com.brunothesatellite.idlesteprpg`, `versionCode 107`, `versionName 0.37.9`.
- APK debug : `com.brunothesatellite.idlesteprpg.debug`, `versionCode 107`, `versionName 0.37.9-debug`.

## Installation

- **APK GitHub release** : `La-Marche-des-Ames-v0.37.9.apk` (Android 14+, **131,6 Mo**).
- **APK GitHub debug** : `La-Marche-des-Ames-v0.37.9-debug.apk` (**145,0 Mo**).
- SHA-256 APK release : `7884B031836594032441F58D3980B6B03CA6916A5E8177FCF99A2AF20694BC01`
- SHA-256 APK debug : `DB5EF34E8F1FDF4DEA4C65FB742B4EFEAA2B3CAAFB2C29AE47D6C205CD18F8F4`
- Build local du 15/12/2026, **non publié et pas encore installé**. Copie prête dans `C:\Users\bruno\AppData\Local\Temp\opencode\release-0.37.9\`.

## English summary

v0.37.9 adds guardian scaling transparency (gate preview of base HP, scaling factor, effective DPS and estimated TTK; item comparisons with estimated guardian TTK before/after, EHP delta, effective post-cap gains and cap warnings) and updates telemetry to schema 7 with separate base/buffed stats and per-guardian scaling fields. It also changes guardian HP scaling to a two-slope curve (0.90 exponent up to ratio 2.0, then 0.60 above; target TTK 19.5 s; hard 12 s TTK floor) while keeping adaptive ATK capped at 1.50, bossDamage half-counting, final boss handling, save v15 and normal monsters unchanged. Includes the guardian victory loot overlay (PR #11). 357 unit tests, green Android lint, clean encoding, checked docs. Release APK SHA-256: `7884B031836594032441F58D3980B6B03CA6916A5E8177FCF99A2AF20694BC01`. Debug APK SHA-256: `DB5EF34E8F1FDF4DEA4C65FB742B4EFEAA2B3CAAFB2C29AE47D6C205CD18F8F4`.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
