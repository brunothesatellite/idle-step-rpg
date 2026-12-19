# DungeonStep - La Marche des Âmes v0.37.11

> Gardiens : un peu plus de marge pour permettre occasionnellement des victoires sans consommable.

## Équilibrage

- **ATQ adaptative des gardiens** : `BOSS_POWER_ATK_MAX` **1,50 → 1,40**.
- Pour un build au plafond (cas des rapports récents), toutes les attaques et capacités du gardien sont réduites d'environ **6,7 %**.
- **Inchangés** : PV des gardiens, courbe à deux pentes, TTK cible 19,5 s, plancher 12 s, pression, modificateurs, potions, bombe de feu, rations, butin, sauvegarde v15 et télémétrie 7.
- Inclut aussi les nouveautés 0.37.10 : XP « wow » de la Statue du Serment (6 % du niveau) et de l'Autel de braise (12 % du niveau), avec affichage de la part du niveau.

## Objectif

Sur le rapport 0.37.9 (F190, niveau 126) : 75 % de victoires gardiens, TTK 17,4 s, 1,83 potion par victoire, mais aucune victoire sans consommable. Avec −6,7 % d'ATQ encaissée, les combats à modificateur favorable peuvent se terminer sans potion autour de 5–20 % PV, tout en laissant `RÉGÉNÉRANT` et `BLINDÉ` comme combats à potion. À surveiller : win rate 70–85 %, TTK 15–20 s, potions ≤1 par victoire sur build optimisé.

## Validation

- **358 / 358** tests unitaires, lint Android OK.
- `check_encoding.py`, `check_constants.py` (110 / 130), `check_hero_items.py` (315/315), `check_docs.py` : OK.
- APK release : `com.brunothesatellite.idlesteprpg`, `versionCode 109`, `versionName 0.37.11`.
- APK debug : `com.brunothesatellite.idlesteprpg.debug`, `versionCode 109`, `versionName 0.37.11-debug`.

## Installation

- **APK GitHub release** : `La-Marche-des-Ames-v0.37.11.apk` (Android 14+, **131,6 Mo**).
- **APK GitHub debug** : `La-Marche-des-Ames-v0.37.11-debug.apk` (**141,1 Mo**).
- SHA-256 APK release : `3E579E5A603C27FB12ED1D81A5A22782E6E98B95C556A7C639CED0AFC1C8F5AB`
- SHA-256 APK debug : `D3D487C11DC30F28CBA79A0296F3F169AADABA004D210990570DE73BE504A4C6`
- Copie prête dans `C:\Users\bruno\AppData\Local\Temp\opencode\release-0.37.11\`.

## English summary

v0.37.11 lowers adaptive guardian attack (`BOSS_POWER_ATK_MAX` 1.50 → 1.40, about −6.7% guardian ATK for capped builds), without changing guardian HP, TTK curve, pressure, modifiers, potions or save format. It also includes the 0.37.10 rare-event XP update for the Statue (6% of level) and Altar (12% of level). 358 unit tests, green Android lint, clean encoding, checked docs. Release APK SHA-256: `3E579E5A603C27FB12ED1D81A5A22782E6E98B95C556A7C639CED0AFC1C8F5AB`. Debug APK SHA-256: `D3D487C11DC30F28CBA79A0296F3F169AADABA004D210990570DE73BE504A4C6`.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
