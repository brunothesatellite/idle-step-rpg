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
  non-farm, **boss de chapitre 100 compris**, hors **boss final 500**.
- **Rampe** : la pression et les caps de puissance du gardien montent
  linéairement de **0 à 100 % entre le palier 1 et le palier 51**, puis
  restent pleins. À 25, on est à ~48 % de l'effet ; à 51, plein. Le boss 500
  reste exclu. Une variante **81** est documentée pour plus tard : elle
  adoucit aussi les paliers 51–80, mais retarde le challenge complet.
- **Palier 1** (2/3 PV), immédiat :
  - soins de vol de vie et de régénération × 0,5 ; **auto-ration réduite d'un tiers** (30 % PV) ;
  - **ATQ du gardien × 1,5** ;
  - **onde de choc télégraphiée** : 15 % des PV max du héros après 1,2 s,
    réduction de dégâts appliquée à moitié ;
  - tag `PRESSION · SOINS -50 %`, journal et flash.
- **Palier 2** (50 % PV) :
  - heal cut **75 %**, ATQ × 1,25 supplémentaire ;
  - seconde onde de choc à **20 %** des PV max après 1,2 s ;
  - tag `PRESSION · SOINS -75 %`.
- Le heal cut réduit le **débit** du vol de vie : budget 3 %/s → **1,5 %/s**,
  puis **0,75 %/s** au palier 2.
- **Soins passifs verrouillés 3 s** après chaque capacité de gardien
  (lifesteal et régénération) ; l'auto-ration reste le filet de sécurité et
  les potions manuelles restent utilisables.
- L'enrage à 25 s (+15 %/5 s, plafond +60 %) reste en filet de sécurité.
- **Potions** : aucune limite de nombre ; cooldown global de soin **3 s**,
  **élixir 15 s**, buffs **sans cooldown**. Le heal cut passif monte à 75 %,
  mais le soin des potions manuelles est **plafonné à -50 %** ; l'auto-ration
  est réduite d'un tiers sous pression. Les cooldowns sont stockés
  en **epoch ms** et l'UI utilise un ticker 50 ms + un verrou optimiste au clic :
  le bouton grise immédiatement et le disque de recharge décroît même si le jeu
  est en pause.
- Le tag de pression remplace le tag de phase 2 pour ne pas ajouter une ligne
  au HUD paysage ; le tag `ONDE DE CHOC` est prioritaire pendant les 1,2 s.
- Télémétrie : `pressureAtMs`, `pressureStage2AtMs`, `healCut`, `burstAtMs`,
  `burstDamage` dans `FightSample`.

Simulation sur les 11 gardiens du rapport :

| Variante | Victoires | Défaites | PV final moyen | PV final min |
|---|---:|---:|---:|---:|
| Actuel (enrage 25 s) | 11 | 0 | 70,6 % | 54 % |
| Seuil 1/3 + ramp actuel | 11 | 0 | 68 % | 52 % |
| Seuil 1/3 + immédiat +60 % + heal cut 50 % | 11 | 0 | 34 % | 19 % |
| Seuil 1/3 + immédiat +60 % + heal cut 100 % | 10 | 1 | 18 % | -3 % |

> Table de simulation initiale (pression +60 %). Le pack A+B final retient
> **+50 % puis +25 %**, des caps **1,60 / 1,80**, l'auto-ration réduite d'un
> tiers, les potions plafonnées à -50 %, l'onde de choc et le heal lock ; les
> chiffres 4/11, 9/11, 10/11, 11/11 ne décrivent donc plus le réglage final.

Le seuil seul ne suffit pas ; c'est le **heal cut** qui crée la tension. On
commence à 50 %, avec l'ATQ ×1,5 et le scaling de puissance ci-dessous.

Le rapport `(4)` montre le problème restant : le **99** finit à 37 % PV avec la
pression palier 1, et le **100** finit à **86 %** car il était exclu de la
pression (`pressureAt=0`, auto-ration 45 %, lifesteal 3 %/s). Le pack A+B
ajoute au 100 la pression, les phases +15 %, l'onde de choc et l'auto-ration
réduite ; au 99, le palier 2, la seconde onde et le heal lock. Objectif :
**20–40 % PV ou défaite sans potion**, avec les potions manuelles (3 s / 15 s)
comme contrejeu.

Le rapport `(6)` a validé le diagnostic et révélé deux réglages à corriger :
trois défaites au 99 à **-693 / -963 / -1105 PV**, avec l'ancienne auto-ration
à 22,5 % qui se déclenchait bien mais des potions de palier 2 à seulement
**7,5 %** (923 PV, moins d'un coup de gardien). Les potions manuelles sont
désormais plafonnées à **-50 %** de heal cut (15 % PV au palier 2, 50 % pour
l'élixir) et l'auto-ration sous pression passe à **30 % PV à pleine pression**. Les trois combats auraient
alors été gagnés de 0,3 à 0,8 k PV, sans toucher aux ondes, à l'ATQ ni au heal
lock.

### 2.1bis Variante 81/81 (documentée, non active)

Si les paliers 51–80 restent trop punitifs après playtest, la même formule
peut utiliser `BOSS_PRESSURE_RAMP_END = 81` et `BOSS_POWER_RAMP_END = 81`.
La pression pleine n'arrive alors qu'au 81 : c'est plus confortable sur
51–80, mais cela retarde le challenge complet. Le 100 et le 500 ne changent
pas (100 % au 100, pression exclue au 500). Cette variante ne doit être
activée qu'après comparaison des deux courbes ; le réglage actuel reste 51.

### 2.2 Puissance des gardiens indexée sur le héros

Pour ne pas pénaliser le build de référence, les PV/ATQ du gardien sont
multipliés par un ratio de puissance effective, borné :

- `dpsRatio = DPS héros (crit, dégâts critiques, dégâts gardiens) / referenceDps(palier)` ;
- `ehpRatio = (PV max / (1 − réduction)) / referenceEhp(palier)` ;
- `PV gardien ×= clamp(dpsRatio, 1,0 ; 1,60)` ;
- `ATQ gardien ×= clamp(ehpRatio, 1,0 ; 1,80)`.

Le build de référence reste donc à ×1,0 ; un build optimisé affronte un gardien
plus résistant et plus dangereux. Les caps relevés absorbent l'**arc +35 %** du
palier 101 : le bonus est déjà dans les stats du héros, donc dans les ratios ;
on ne l'ajoute pas une seconde fois à la référence, sinon les ratios baissent.
Les multiplicateurs de biome, de modificateur, de pitié et de fin de jeu
s'appliquent après. Le **boss final 500** est exclu : il a déjà son scaling de
stuff.

### 2.3 Plafond des nouveaux objets et fusions

- Nouveau plafond global : `min(niveau + plafond de forge, palier + max(25, plafond de forge))`.
- Appliqué au butin frais et aux fusions ; les objets existants conservent leur
  `maxLevel` enregistré (le Harnois 129 reste tel quel).
- Au palier 94, un nouvel objet/fusion plafonne à **119** au lieu de 129 ; au
  palier 500, le plafond naturel de **540** est conservé (pas de nerf endgame).
- La fusion garde un intérêt : un objet 105 peut encore monter à 119.

### 2.4 Télémétrie

- `FightSample` : `pressureAtMs`, `pressureStage2AtMs`, `healCut`,
  `burstAtMs`, `burstDamage`.
- `BalanceReport` : `maxItemLevel`, `maxItemLevelGap`, `topSlotHpShare`,
  `lifestealCapPerSecond`, `guardianWinRate20`, `guardianTtkAvg`.
- Ces champs sont additifs et compatibles avec les anciens rapports.

## 3. Implémentation

| Fichier | Changement |
|---|---|
| `engine/Balance.kt` | constantes pression 1/2, rampes 51, burst, heal lock, cooldowns, scaling, plafond objet |
| `engine/Model.kt` | champs `FightData`/`FightSample`/`BalanceReport`, helper de plafond |
| `engine/GameEngine.kt` | pression 2 paliers, rampes pression/puissance 1 → 51, burst, heal lock, phases du 100, heal cut potions, cooldowns, scaling `makeBoss`, plafond butin/fusion, télémétrie |
| `data/GameRepository.kt` | métriques du rapport |
| `ui/Scene.kt` | tags `PRESSION` et `ONDE DE CHOC`, anneau sur la chip SAC |
| `ui/Overlays.kt` | cooldown des soins, anneau, soin effectif, note auto-ration |
| `res/values-fr/strings.xml`, `res/values/strings.xml` | libellés FR/EN |
| `docs/règles.md`, `docs/règles.html` | règles de pression, burst, cooldowns, scaling, plafond |

## 4. Validation

- Tests unitaires :
  - rampe 1 → 51 : pression nulle au palier 1, partielle au 25, pleine au 51 ; les caps de puissance suivent la même rampe ;
  - pression palier 1 sous 2/3 PV, palier 2 à 50 %, une seule fois chacun ;
  - ATQ ×1,5 puis ×1,25 supplémentaire ; `healCut` 0,5 puis 0,75 ;
  - auto-ration réduite d'un tiers sous pression (30 % PV) ;
  - onde de choc appliquée après 1,2 s, dégâts = % PV max, DR à moitié ;
  - heal lock passif 3 s après capacité, potions manuelles toujours possibles ;
  - cooldown global 3 s, élixir 15 s, buffs sans cooldown ;
  - soin effectif des potions réduit par la pression, mais plafonné à -50 % ;
  - chapitre 100 : pression + phases +15 % / +15 % ;
  - plafond d'objet/fusion et objets existants inchangés ;
  - scaling borné à ×1,0–1,6 PV et ×1,0–1,8 ATQ.
- `:app:testGithubDebugUnitTest`, `:app:lintGithubDebug`, `check_encoding.py`.
- Re-test appareil : boss 99 et 100 (sauvegarde palier 99), puis 101–102.
  Objectif : **20–40 % PV final ou défaite sans potion**, avec potions
  manuelles comme contrejeu ; 4 tailles de texte, portrait/paysage.

## 5. Risques

- **Boss 100 et final 500** : le 100 reçoit pression + phases +15 % ; le 500
  reste exclu de la pression/scaling et garde ses trois phases. À surveiller.
- **Build de référence** : le scaling est borné à ×1,0 pour lui, mais la
  pression s'applique à tous. Le taux de victoire de référence était déjà bas
  (0–8 %) ; la pression ne doit pas le rendre injouable. Ajuster le heal cut,
  l'ATQ ou les caps si besoin.
- **Burst** : 15/20 % PV max à moitié DR peut être violent en Maximal ; à
  mesurer. Le burst est télégraphié 1,2 s et les potions manuelles restent
  possibles.
- **Potions** : aucune limite, cooldown 3 s / élixir 15 s, buffs sans cooldown.
  Le heal cut passif monte à 75 %, mais les potions manuelles sont plafonnées à
  -50 % ; à ajuster si le stock reste trop dominant.
- **Objets existants** : le Harnois 129 reste ; c'est volontaire. Le plafond ne
  s'applique qu'aux nouveaux objets/fusions.
- **HUD paysage** : les tags pression/onde remplacent le tag phase 2, donc pas de
  ligne supplémentaire. À vérifier en Maximal.
- **Sauvegarde** : les nouveaux champs ont des valeurs par défaut ; pas de
  migration.

## 6. Déploiement

- Ces changements sont un lot d'équilibrage : la prochaine release sera
  **0.34.0** (mineure), pas un patch.
- Aucune publication Play/GitHub dans ce lot tant que les tests appareil ne sont
  pas faits.
