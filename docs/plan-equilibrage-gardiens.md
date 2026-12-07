# Plan d'équilibrage — pression des gardiens et plafond de fusion

> Analyse basée sur `tmp/marche-ames-rapport-equilibrage (2).json`
> (app **0.32.0**, palier **94**, niveau **93**), complétée par les formules du
> moteur 0.33.1. Les changements ci-dessous ne touchent ni la sauvegarde, ni le
> contenu, ni les récompenses.

## 1. Diagnostic

### 1.1 Le Harnois du trône 129 est légitime

L'objet n'est pas un bug ni un objet injecté :

- `level = 129`, `maxLevel = 129`, `fusionLevel = 2` ;
- `baseHp = 4 011`, `hp = 7 851` ;
- `baseAtk = 207`, `atk = 399`.

La chaîne est cohérente avec les règles actuelles :

1. trois corps légendaires montés au niveau **105** (11 améliorations chacun) ;
2. fusion : niveau = **105**, nouveau plafond = `105 + itemMaxLevels(94) = 105 + 24 = 129` ;
3. 24 améliorations du fusionné : `4 011 + 24 × 160 = 7 851` PV et
   `207 + 24 × 8 = 399` ATQ.

Coût approximatif : **~183 000 or** et **~57 éclats**. Les compteurs
`autoFusions` et `autoUpgrades` sont à **0** : l'objet a été fabriqué à la main.
C'est une optimisation honnête, pas une anomalie.

### 1.2 Pourquoi la partie est trop facile

- 100/100 combats récents gagnés, dont **11/11 gardiens** ; 0 défaite les 6 et
  7 décembre ; dernier gardien de progression perdu au **palier 71**.
- Le vol de vie est plafonné à **3 % des PV max/s** (≈ 449 PV/s à 15 k PV).
  Les gardiens récents font **332–474 PV/s** après réduction : 10/11 sont
  au-dessus du plafond de seulement 25–180 PV/s, et le tampon de PV absorbe
  l'écart sur 11–20 s.
- L'enrage actuel commence à **25 s** ; les combats durent **11–19,8 s**. Il ne
  se déclenche jamais.
- Les gardiens ont **461–658 ATQ** contre **~1 619** pour les monstres normaux :
  ce sont des sacs à PV, pas des menaces.
- La fusion peut dépasser le butin frais : le butin au palier 94 est plafonné à
  118, mais une fusion de trois objets 105 peut monter à 129.

Le problème n'est donc pas « le joueur triche » : c'est un **seuil de stuff**
(le document d'équilibrage le dit lui-même : 0–8 % ou 100 %, presque pas de zone
35–65 %) combiné à un **anti-sustain qui arrive trop tard**.

## 2. Décisions

### 2.1 Pression du gardien à 1/3 de PV perdu

- Déclenchement quand `PV gardien < 2/3 PV max` et que le combat est un gardien
  non-farm, hors **boss de chapitre 100** et **boss final 500** (ils ont déjà
  leurs phases dédiées).
- Effet immédiat, une fois par combat :
  - **soins de vol de vie, de régénération et auto-ration × 0,5** ;
  - **ATQ du gardien × 1,5** (immédiat, pas un ramp) ;
  - tag `PRESSION · SOINS -50 %` + journal + flash.
- Le heal cut réduit le **débit** du vol de vie : le budget passe de 3 %/s à
  **1,5 %/s**, au lieu de ne couper que le soin par coup.
- L'enrage à 25 s (+15 %/5 s, plafond +60 %) reste en filet de sécurité.
- Les **potions et rations manuelles** ne sont pas réduites : le contrejeu
  reste la préparation. L'auto-ration (déclenchée sous 40 %) est, elle, coupée.
- Le tag de pression remplace le tag de phase 2 pour ne pas ajouter une ligne
  au HUD paysage.
- Télémétrie : `pressureAtMs` et `healCut` dans `FightSample`.

Simulation sur les 11 gardiens du rapport :

| Variante | Victoires | Défaites | PV final moyen | PV final min |
|---|---:|---:|---:|---:|
| Actuel (enrage 25 s) | 11 | 0 | 70,6 % | 54 % |
| Seuil 1/3 + ramp actuel | 11 | 0 | 68 % | 52 % |
| Seuil 1/3 + immédiat +60 % + heal cut 50 % | 11 | 0 | 34 % | 19 % |
| Seuil 1/3 + immédiat +60 % + heal cut 100 % | 10 | 1 | 18 % | -3 % |

> Table de simulation initiale (pression +60 %). L'implémentation retient
> **+50 %** et ajoute le scaling 1,3 PV / 1,4 ATQ ; les chiffres ci-dessus
> (4/11, 9/11, 10/11, 11/11) correspondent au réglage final.

Le seuil seul ne suffit pas ; c'est le **heal cut** qui crée la tension. On
commence à 50 %, avec l'ATQ ×1,5 et le scaling de puissance ci-dessous.

Avec les constantes retenues (1,3 PV / 1,4 ATQ, pression ×1,5, heal cut 50 %),
la simulation sur les 11 gardiens donne :

- **4/11 victoires** sans consommer de soin (36 %, dans la bande basse visée) ;
- **8/11** avec l'auto-ration réduite à 22,5 % sous pression ;
- **9/11** avec une potion manuelle de 30 % ;
- **11/11** à PV pleins + potion.

Sur les deux gardiens du nouveau rapport (97 et 98), la correction ramène
l'estimation de fin de combat d'environ **76 % → 54 %** PV au 97 et de
**31 % → 19 %** au 98, à partir des chiffres observés.

La préparation redevient donc décisive : un joueur qui engage à 50–80 % PV sans
consommable peut perdre ; un joueur préparé gagne encore. C'est l'effet visé,
mais la simulation reste optimiste sur le soin : à mesurer sur appareil.

### 2.2 Puissance des gardiens indexée sur le héros

Pour ne pas pénaliser le build de référence, les PV/ATQ du gardien sont
multipliés par un ratio de puissance effective, borné :

- `dpsRatio = DPS héros (crit, dégâts critiques, dégâts gardiens) / referenceDps(palier)` ;
- `ehpRatio = (PV max / (1 − réduction)) / referenceEhp(palier)` ;
- `PV gardien ×= clamp(dpsRatio, 1,0 ; 1,30)` ;
- `ATQ gardien ×= clamp(ehpRatio, 1,0 ; 1,40)`.

Le build de référence reste donc à ×1,0 ; un build optimisé affronte un gardien
plus résistant et plus dangereux. Les multiplicateurs de biome, de modificateur,
de pitié et de fin de jeu s'appliquent après. Le **boss final 500** est exclu :
il a déjà son scaling de stuff.

### 2.3 Plafond des nouveaux objets et fusions

- Nouveau plafond global : `min(niveau + plafond de forge, palier + max(25, plafond de forge))`.
- Appliqué au butin frais et aux fusions ; les objets existants conservent leur
  `maxLevel` enregistré (le Harnois 129 reste tel quel).
- Au palier 94, un nouvel objet/fusion plafonne à **119** au lieu de 129 ; au
  palier 500, le plafond naturel de **540** est conservé (pas de nerf endgame).
- La fusion garde un intérêt : un objet 105 peut encore monter à 119.

### 2.4 Télémétrie

- `FightSample` : `pressureAtMs`, `healCut`.
- `BalanceReport` : `maxItemLevel`, `maxItemLevelGap`, `topSlotHpShare`,
  `lifestealCapPerSecond`, `guardianWinRate20`, `guardianTtkAvg`.
- Ces champs sont additifs et compatibles avec les anciens rapports.

## 3. Implémentation

| Fichier | Changement |
|---|---|
| `engine/Balance.kt` | constantes pression, scaling, plafond objet |
| `engine/Model.kt` | champs `FightData`/`FightSample`/`BalanceReport`, helper de plafond |
| `engine/GameEngine.kt` | déclenchement pression, heal cut, scaling `makeBoss`, plafond butin/fusion, télémétrie |
| `data/GameRepository.kt` | métriques du rapport |
| `ui/Scene.kt` | tag `PRESSION` |
| `res/values-fr/strings.xml`, `res/values/strings.xml` | libellés FR/EN |
| `docs/règles.md`, `docs/règles.html` | règles de pression, scaling, plafond |

## 4. Validation

- Tests unitaires :
  - la pression se déclenche une seule fois sous 2/3 PV ;
  - l'ATQ est multipliée et `healCut = 0,5` ;
  - le heal cut s'applique au vol de vie et à la régénération, pas aux rations ;
  - le plafond d'objet/fusion est respecté et les objets existants ne sont pas
    modifiés ;
  - le scaling reste borné à ×1,0–1,3 PV et ×1,0–1,4 ATQ.
- `:app:testGithubDebugUnitTest`, `:app:lintGithubDebug`, `check_encoding.py`.
- Simulation sur les 11 gardiens du rapport avec le scaling + pression :
  viser **35–65 %** de victoires, TTK 15–22 s, PV final souvent < 40 %.
- Test appareil (si disponible) : paliers 94–95, 4 tailles de texte,
  portrait/paysage, avec et sans le Harnois 129.

## 5. Risques

- **Boss final/chapitre** : la pression et le scaling se cumulent avec les
  phases 66/33 %. À surveiller ; on pourra réduire la pression du boss final.
- **Build de référence** : le scaling est borné à ×1,0 pour lui, mais la
  pression s'applique à tous. Le taux de victoire de référence était déjà bas
  (0–8 %) ; la pression ne doit pas le rendre injouable. Ajuster le heal cut ou
  l'ATQ si besoin.
- **Objets existants** : le Harnois 129 reste ; c'est volontaire. Le plafond ne
  s'applique qu'aux nouveaux objets/fusions.
- **HUD paysage** : le tag pression remplace le tag phase 2, donc pas de ligne
  supplémentaire. À vérifier en Maximal.
- **Sauvegarde** : les nouveaux champs ont des valeurs par défaut ; pas de
  migration.

## 6. Déploiement

- Ces changements sont un lot d'équilibrage : la prochaine release sera
  **0.34.0** (mineure), pas un patch.
- Aucune publication Play/GitHub dans ce lot tant que les tests appareil ne sont
  pas faits.
