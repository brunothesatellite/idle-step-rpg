# Rapport UI/UX — taille du texte et ergonomie

> **État au 07/12/2026 - v0.32.0** (`versionCode 84`, branche `main`).
> Audit réalisé **sans modification de code**. Toutes les références sont de la
> forme `fichier:ligne` et pointent vers
> `android/app/src/main/java/com/brunothesatellite/idlesteprpg/`.
>
> Documents liés : [`specifications-fonctionnelles.md`](specifications-fonctionnelles.md),
> [`langue.md`](langue.md), [`reste-a-faire.md`](reste-a-faire.md).

---

## 1. Objectif et méthode

Objectif : vérifier que chaque IHM respecte le réglage **Taille du texte**,
identifier les débordements probables à l'échelle maximale **2,2**, puis lister
les erreurs d'ergonomie flagrantes et un plan de correction priorisé.

Méthode :

1. inventaire de tous les points d'application de l'échelle (`fontScale`,
   `LocalDensity`, `WithAppFontScale`, `MAX_FONT_SCALE`) ;
2. relevé des conteneurs à dimensions figées (`width`, `height`, `size`,
   `heightIn`, `widthIn`) et des textes contraints (`maxLines`, `overflow`) ;
3. relevé des zones défilantes (`verticalScroll`, `LazyColumn`, `horizontalScroll`) ;
4. simulation du pire cas : réglage app **2,0** × échelle Android **1,1** = **2,2**,
   en portrait et en paysage (l'application n'impose aucune orientation) ;
5. contrôle des écrans hors Compose (Manuel, Justification Santé, widget).

---

## 2. Mécanique de mise à l'échelle

### 2.1 Chaîne de calcul

| Élément | Valeur | Référence |
|---|---|---|
| Plafond global | `MAX_FONT_SCALE = 2.2f` | `ui/Theme.kt:47` |
| Calcul dans l'activité | `(fontScaleAndroid × textScaleApp).coerceAtMost(2.2)` | `ui/Theme.kt:93-101` |
| Miroir pour les dialogues | `AppTypography.fontScale` | `ui/Theme.kt:55-58` |
| Réapplication dans les dialogues | `WithAppFontScale` / `AppDialog` | `ui/Common.kt:445-464` |
| Valeurs proposées | 1,15 / 1,35 / 1,6 / 2,0 (Petit / Normal / Grand / Maximal) | `ui/Settings.kt:131-135` |
| Base de conception | **1,35 – 1,6** (défaut 1,35) | `data/SettingsStore.kt:18-37` |
| Défaut | 1,35 | `data/SettingsStore.kt:18-37` |
| Bornes stockées | 1,15 → 2,0 | `data/SettingsStore.kt:24-37` |

> **Depuis le lot 4a** : l'échelle est **Petit 1,15 / Normal 1,35 / Grand 1,6 /
> Maximal 2,0**, le défaut est 1,35 et le plancher typographique est **6 sp**
> (voir §11).

### 2.2 Pourquoi 2,2

L'application offre **2,0** au maximum, mais le facteur Android de l'utilisateur
se **cumule** : 2,0 × 1,1 = 2,2. Le plafond 2,2 protège uniquement contre les
cumuls supérieurs. Autrement dit :

- réglage « Maximal » seul → l'UI est à **2,0** ;
- « Maximal » + police Android « Grand » (≥ 1,1) → **2,2** ;
- c'est donc **2,2 qui doit servir de référence de test**, pas 2,0.

### 2.3 Le piège structurel `dp` / `sp`

Toutes les tailles de police sont en `sp` (donc multipliées), alors que les
largeurs, hauteurs, marges et **positions absolues** sont en `dp` (donc figées).
Plus de **560 `fontSize` explicites** sont déclarées, majoritairement entre
**5 et 8 sp**. Plus l'échelle monte, plus le texte grossit dans des boîtes qui,
elles, ne bougent pas : c'est la cause commune de la majorité des défauts
ci-dessous.

### 2.4 Le niveau « Normal » n'est pas la référence de conception

L'interface a été dessinée et validée autour de **1,35–1,6** (défaut 1,6 sur
installation neuve, 1,35 sur installation existante). Le niveau « Normal »
proposé dans les Réglages vaut **1,0** : il réduit donc toute l'interface de
**~37 % par rapport à la référence**, sans que le bas de l'échelle ait été
revalidé lors de l'ajout des 4 niveaux.

Conséquences :

- un texte de 6 sp conçu pour être lu à 1,6 tombe à **6 sp réels** à « Normal » ;
  un texte de 4,5 sp tombe à **4,5 sp**, sous tout seuil de lisibilité mobile ;
- « Normal » est en pratique un niveau **« Petit »** mal nommé ;
- le rendu perçu dépend en plus de l'échelle Android : « Normal » + système 1,3
  rend à 1,3, ce qui masque le problème chez certains utilisateurs seulement ;
- le plafond des onglets Dashboard (1,35) ne compense pas : `min(1,0 ; 1,35)`
  reste 1,0.

La correction ne peut donc pas se limiter à « monter les tailles » : il faut
**réétalonner l'échelle et ses libellés** (voir Phase 4.1).

> **Corrigé au lot 4a** : « Normal » = 1,35, minimum 1,15, libellés
> Petit / Normal / Grand / Maximal.

---

## 3. Synthèse par IHM

| IHM | Applique l'échelle | Défilement | Risque à 2,2 |
|---|---|---|---|
| Scène / HUD (`ui/Scene.kt`) | Oui | **Non (positions absolues)** | **Élevé** |
| Dashboard (`ui/Dashboard.kt`) | Oui, **sauf onglets plafonnés à 1,35** | Oui | Moyen à élevé |
| Codex (`ui/Codex.kt`) | Oui | Oui (`LazyColumn`) | Moyen (onglets) |
| Inventaire / Coffre | Oui | Oui | Moyen |
| Camp (`ui/Overlays.kt`) | Oui | Oui | Faible |
| Réglages (`ui/Settings.kt`) | Oui | Oui | Faible |
| Succès (`ui/AchievementsScreen.kt`) | Oui | Oui | Faible |
| Journal / Consommables | Oui | Oui | Faible |
| Garmin (`ui/Overlays.kt`) | Oui | Oui | Moyen (+ champ jeton, exception) |
| Onboarding (`ui/Onboarding.kt`) | Oui | Oui | Faible |
| Fin (`ui/Ending.kt`) | Oui | Oui | Moyen (ligne gardiens) |
| Cartes de chapitre (`ui/ChapterCards.kt`) | Oui | Scroll interne | Moyen |
| **Carte de biome (`ui/BiomeSplash.kt`)** | Oui | **Non** | **Élevé** |
| Offline / Resume / Import / SyncDiag | Oui | Oui (`heightIn` + scroll) | Faible |
| **Coffre, Portail, Spécial, Chasse, MàJ** | Oui | **Non** | **Élevé** (paysage / petit écran) |
| Manuel (activité WebView) | **Partiel : plafonné à 1,7** | Oui | Moyen |
| Justification Santé | **Non (aucune lecture du réglage)** | Oui | Moyen |
| Widget | **Non (échelle système seule, comme avant)** | — | Faible |

---

## 4. Débordements probables à 2,2

### 4.1 Scène — le point le plus cassé

Le HUD est posé en **position absolue** avec des décalages `dp` qui supposent la
taille « normale ».

| Défaut | Détail | Référence |
|---|---|---|
| `TopHud` / `ProgressHeader` | `ProgressHeader` est à `top = 38.dp` ; `TopHud` fait ~30 dp à 1,0 mais **~45–52 dp à 2,2** → chevauchement | `ui/Scene.kt:1119-1120`, `1824-1875` |
| Chaîne d'offsets | `SyncButton` 58, `ChestChip` 92, `PauseButton` 104, `BossBanner` 122, `LevelUpBanner` 152 : tout est figé | `ui/Scene.kt:1125-1240` |
| `BottomHud` | `unitBottom = 58.dp` réserve la place d'un HUD qui mesure **~62–66 dp à 2,2** → plaques héros/ennemi qui mordent | `ui/Scene.kt:1105`, `2841-2900` |
| `SpellButton` | **46 × 46 dp** avec icône 24 dp + coût + statut ; le `clip` coupe le texte dès 1,6 | `ui/Scene.kt:3068-3105` |
| `UnitPlate` | Largeur fixe **124 dp** (héros) / **154 dp** (boss) → noms tronqués à 2,2 | `ui/Scene.kt:1941-1990`, `2130-2133` |
| `TopHud` biome | Libellé `weight(1f)` coincé entre le chip de palier et le chip d'or non pondéré → ellipse à 2–3 caractères | `ui/Scene.kt:1859-1875` |
| Nombres flottants | La taille est **réduite** jusqu'à 6,5 sp pour tenir dans la boîte : l'inverse du réglage demandé | `ui/Scene.kt:2373-2379` |

### 4.2 Onglets

- **Codex** : `CodexTab` = `fontSize 6.5.sp`, `maxLines = 1`, **sans
  `overflow = Ellipsis`** (`ui/Codex.kt:223-247`). « ENSEMBLES » à
  6,5 × 2,2 ≈ 14,3 sp ne tient pas dans 1/3 de largeur → **coupé net**, sans
  indication.
- **Dashboard** : onglets **plafonnés à 1,35** (`ui/Dashboard.kt:264-278`) pour
  éviter que « Améliorations » déborde. Résultat : à « Maximal », les onglets
  sont **plus petits que le reste** (≈ 14,2 sp contre 23 sp) et, en paysage
  (Dashboard = 42 % de la largeur), « Améliorations » reste **tronqué**.

### 4.3 Grilles et boutons à largeur figée

| Défaut | Détail | Référence |
|---|---|---|
| Inventaire 3 colonnes | Nom sur 2 lignes (ok), mais **rareté/ensemble `maxLines = 1` sans ellipse** → « ÉPIQUE · MANGROUVE » coupé | `ui/Dashboard.kt:1122`, `1611-1618` |
| Équipement 6 colonnes | Libellés `4,8.sp` dans ~50 dp → « TALISMAN » rogné | `ui/Dashboard.kt:992-1020` |
| Boutons d'action | Largeurs figées **70 / 74 / 88 / 104 dp** : « UTILISER », « PRENDRE », « ACTIVER » passent sur 2 lignes → hauteurs de rangée irrégulières | `ui/Dashboard.kt:509`, `1158`, `1219`, `1379`, `1795` |
| Ligne des gardiens (Fin) | Colonne palier **28 dp** et « victoires/essais » **42 dp** avec `6,2.sp` **sans `maxLines`** → texte coupé | `ui/Ending.kt:736-779` |
| En-tête Dashboard | Colonne devises + 2 boutons non pondérée : elle prend la place du nom/niveau à grande échelle | `ui/Dashboard.kt:227-258` |

### 4.4 Dialogues sans filet de sécurité

Pas de `heightIn` ni de `verticalScroll` :

| Écran | Référence |
|---|---|
| Coffre | `ui/Overlays.kt:1606` |
| Portail du gardien | `ui/Overlays.kt:1429` |
| Événement spécial | `ui/Overlays.kt:3120` |
| Résultat de chasse | `ui/Overlays.kt:3294` |
| Mise à jour | `ui/Update.kt:32-110` |
| **Carte de biome** | `ui/BiomeSplash.kt:133-233` |

En portrait à 2,2, c'est limite ; **en paysage, c'est un débordement certain** :
le bouton d'action sort de l'écran et rien ne défile. La carte de biome est
**centrée verticalement sans scroll** : à 2,2, titre, texte et bouton peuvent
sortir **par le haut et par le bas** en même temps.

### 4.5 Bug d'ordre des modificateurs (indépendant de la taille)

`ItemDialog` et `StashItemDialog` appliquent `verticalScroll` **avant**
`clip` / `background` (`ui/Overlays.kt:213-218` et `625-630`). Le fond et la
bordure sont donc **à l'intérieur** de la zone défilante : quand le contenu
dépasse l'écran, **la carte elle-même défile** dans une zone transparente.
Les autres dialogues (`Codex`, `Offline`, `SyncDiag`) ont le bon ordre
(`heightIn → clip → background → scroll → padding`).

### 4.6 Contrôle du 07/12/2026 — débordements résiduels à Maximal

Le lot UI/UX a déjà corrigé plusieurs points de l'audit initial : onglets Codex
sur 2 lignes avec ellipse (`ui/Codex.kt:245-246`), onglets Dashboard sur 2 lignes
sans plafond (`ui/Dashboard.kt:292-293`), inventaire en 2 colonnes au-delà de
1,6 (`ui/Dashboard.kt:931`, `1118`), ligne rareté/ensemble avec ellipse
(`ui/Dashboard.kt:1659-1661`), talisman abrégé (`ui/Dashboard.kt:1005`, `1013`).
Trois défauts restent confirmés par captures.

#### A. Encadré « Amélioration appliquée » coupé

`ui/Overlays.kt:944` réserve une hauteur **fixe** de 42 dp pour l'encadré vert.
À Maximal, les deux lignes (6,6 sp et 6,2 sp × 2,2) plus le padding vertical
dépassent 42 dp ; le `clip` du `Column` coupe la seconde ligne. Le dialogue est
pourtant déjà défilant (`heightIn(max = 600.dp)` + `verticalScroll`,
`ui/Overlays.kt:1928-1936`).

Correction retenue : `heightIn(min = 42.dp)` au lieu de `height(42.dp)`, et
`maxLines = 2` sur les deux textes. La hauteur minimale conserve le rendu à
taille normale ; l'encadré grandit à Maximal.

#### B. Compteur `×N` du sac sur deux lignes

Dans `ui/Overlays.kt:3475-3485` et `ui/Dashboard.kt:1342-1352`, le nom du
consommable n'a pas de `weight` et le compteur n'a ni `maxLines` ni
`softWrap = false`. Le nom est mesuré en premier, consomme la largeur, et le
compteur se coupe caractère par caractère (`×`, `1`, `1`). Le cas le plus long
est `Potion de régénération` (22 caractères en FR).

Correction retenue : `Modifier.weight(1f)` sur le nom, compteur
`maxLines = 1` + `softWrap = false`. Le nom s'élide, le compteur reste entier.

#### C. Récapitulatif d'absence — `PAS CONSOMMÉS` tronqué

Dans `ui/Overlays.kt:2881-2909`, `RecapTile` place son libellé sur **une seule
ligne** (`maxLines = 1`, `softWrap = false`) dans une tuile d'un tiers de
largeur. À 2,2, `PAS CONSOMMÉS` (12 caractères, 6 sp + interlettrage 0,7 sp)
dépasse la tuile et s'affiche `PAS CONSOMM…`. Les autres libellés (`ABSENCE`,
`MÈTRES`, `COMBATS`, `OR`, `ÉTAGES`, `GARDIENS`, `PORTAIL`) tiennent.

Correction retenue : libellé sur **2 lignes** (`maxLines = 2`, retour à la ligne
autorisé), centré, `lineHeight = 7.sp`. La tuile grandit en hauteur, le dialogue
défile déjà.

#### D. Statistique VIT — badge `MAX` coupé

Dans l'onglet Stats (`ui/Dashboard.kt:378-388`), la valeur VIT était construite
en concaténant `MAX` au nombre puis rendue dans un seul `Text` à 12 sp. Dès que
la VIT atteint `Balance.Target.VIT_CAP` (4,0) sur une sauvegarde avancée, la
tuile d'un tiers de largeur n'a plus la place et affiche `4,37…` : le badge
disparaît et le nombre est élidé.

Correction retenue : `StatTile` accepte un `badge` optionnel rendu dans un
`Text` séparé (6 sp, or) à côté de la valeur. La valeur garde sa taille et son
ellipse de secours ; le badge `MAX` reste lisible et n'est plus fusionné dans la
mesure du nombre.

#### E. Passe FR/EN des libellés à risque

Les paragraphes longs (onboarding, descriptions, notes, journal) sont protégés
par le retour à la ligne et le défilement. Le risque vient des textes courts
dans des conteneurs contraints, et des valeurs dynamiques :

| Zone | FR | EN | Risque | Traitement |
|---|---|---|---|---|
| Bouton atelier | `CONTINUER À AMÉLIORER` (21) | `KEEP UPGRADING` (14) | bouton demi-largeur, ellipse | libellé court à Maximal ou 2 lignes |
| Actions inventaire | `Équiper le meilleur` (19) / `Vendre les communs` (18) | `Equip best` (10) / `Sell commons` (12) | rangée d'actions | `weight` + 2 lignes (déjà `SmallAction`) ; variantes courtes si besoin |
| En-tête sac | `SAC DE CONSOMMABLES` (19) | `CONSUMABLE BAG` (14) | 2 lignes, croix à droite | le `Column` a déjà `weight(1f)` ; ne pas fixer la hauteur |
| Résultat atelier | `Amélioration appliquée · Niv. 128 → 129` (41) | `Upgrade applied · Lv. 128 → 129` (33) | 1 ligne à 6,6 sp | `maxLines=2` + `heightIn(min)` |
| Statistiques atelier | `ATQ 391 → 399 · PV 7891 → 7891` (32) | `ATK 391 → 399 · HP 7891 → 7891` (32) | 2ᵉ ligne coupée | `maxLines=2` + `heightIn(min)` |
| Coût / Disponible | `Disponible` + `1,3 M or · 0 éclats` | `Available` + `1.3 M gold · 0 shards` | `Row` sans `weight` | `weight` sur le label, valeur alignée à droite et ellipsée |
| Chips rareté/contexte | `INHABITUEL` + `CAMP & COMBAT` | `UNCOMMON` + `CAMP & COMBAT` | `Row` sans retour | `weight` sur le contexte + 2 lignes |
| Nom de consommable | `Potion de régénération` (22) | `Regeneration Potion` (19) | nom + compteur | `weight` sur le nom, compteur insécable |
| Noms d'objets dynamiques | `Harnois du trône · Fusion II · CHASSE` | `Throne Harness · Fusion II · CHASE` | 3–5 lignes | laisser wrapper ; le dialogue défile |
| Référence atelier | `Référence : Cotte de glace · Fusion IV · REMPART.` | `Reference: Ice Coat · Fusion IV · WARD.` | 2–3 lignes | laisser wrapper ; pas de `maxLines=1` |

Les **variantes courtes** proposées pour Maximal sont : `AMÉLIORER` /
`UPGRADE`, `ÉQUIPER` / `EQUIP`, `VENDRE` / `SELL`, `PRENDRE (%d)` /
`TAKE (%d)`, `AMÉLIORÉ · Niv. X → Y` / `UPGRADED · Lv. X → Y`. Elles restent
optionnelles : les corrections de mise en page ci-dessus suffisent à éviter le
débordement.

#### F. Validation sur appareil — 07/12/2026

Échelle effective **2,2** (Android 1,15 × réglage « Maximal » 2,0, plafonné par
`MAX_FONT_SCALE`). Captures sur Pixel 7a, build debug `github`, puis **APK
release signé** (même version 0.32.0) installé par-dessus la sauvegarde de
production (Palier 94) pour contrôler les valeurs extrêmes.

| Point | FR | EN |
|---|---|---|
| Encadré atelier, deux lignes | ✅ `Amélioration appliquée · Niv. 22 → 23` + `ATQ 20 → 26 · PV 1 → 2`, bordure complète | ✅ `Upgrade applied · Lv. 23 → 24` + `ATK 20 → 21 · HP 1 → 2` |
| Compteurs `×N` | ✅ sac : `Champignon de braise ×4`, `Poudre d'éclair ×11` ; onglet : `Potion de régénération ×4` | ✅ `Ember Mushroom ×4`, `Regeneration Potion ×4` |
| Coût / Disponible | ✅ `680 or · 1 éclat` / `3 924 or · 2 éclats` alignés | ✅ `710 gold · 1 shard` / `4,108 gold · 1 shards` alignés |
| Chips rareté/contexte | ✅ `INHABITUEL CAMP & COMBAT` | ✅ `UNCOMMON CAMP & COMBAT` |
| `OverlayAction` | ✅ `CONTINUER À AMÉLIORER` sur une ligne | ✅ `KEEP UPGRADING`, `UPGRADE`, `CLOSE` |
| Dialogue objet | ✅ titre sur 2 lignes, table complète | ✅ `Soul Lantern`, `UPGRADE · 710`, `SALVAGE`, `EQUIP` |
| Onglet Améliorer | — | ✅ noms, descriptions et `NEXT GUARDIAN` complets |
| Récapitulatif d'absence | ✅ `BON RETOUR`, `PAS CONSOMMÉS` sur deux lignes (`PAS` / `CONSOMMÉS`), grille 3×3 intacte (5 min, réserve vide) | ✅ `WELCOME BACK`, grille 3×3, `STEPS USED` sur une ligne (absence de 5 min, réserve vide) |
| Stat VIT plafonnée | ✅ `4,14 MAX` complet sur sauvegarde release (Palier 94) | — (valeur identique) |

**Filtres d'inventaire** : les trois rangées (`Score…Fusion`, `Tous…Talisman`,
`Tous…LÉGENDAIRE`) sont dans un `Row.horizontalScroll`
(`ui/Dashboard.kt:1026-1059`). Le débordement au bord droit est le comportement
attendu d'une rangée défilante, pas une troncature ; le test de défilement
horizontal est concluant. La carte partiellement visible en haut de liste est
le simple rognage du viewport lors du défilement vertical.

**Non couvert par cette passe** : la carte de biome, le portail et le coffre.

### 4.7 Recouvrements du bandeau de scène (09/12/2026)

Les captures du 09/12 montrent un défaut unique derrière trois symptômes : le
statut est centré sur **toute la largeur de la scène**, alors que l'espace
libre est décalé à gauche par les chips SAC/COFFRE, et il n'est pas contraint en
largeur. Les chips, dessinées après, le recouvrent ; leur fond à 88 % d'opacité
laisse en plus transparaître le texte, ce qui donne l'impression qu'il passe sur
l'icône.

**Cause structurelle** (`ui/Scene.kt`) :

| Élément | Ligne | Défaut |
|---|---:|---|
| `Box` du bandeau | 1129 | trois enfants alignés indépendamment (`TopStart`, `TopCenter`, `TopEnd`) |
| Groupe central | 1160-1234 | `offset` compensant le décalage **uniquement en paysage** ; en portrait, centrage sur `sceneWidth / 2` |
| `SceneTag` | 3382-3392 | aucune largeur max, aucun `maxLines`, aucun `textAlign` : le texte ne se replie qu'à la largeur totale |
| Chips SAC/COFFRE | 2717-2887 | fond `Ink.copy(alpha = 0.88f)` ; largeur variable (libellé, compteur, minuteur, barre 58 dp) |
| `compactHud` | 1110 | dépend seulement de `fontScale > 1.95`, pas de la largeur disponible |
| `BossBanner` | 3319-3346 | `maxLines = 1` sans ellipse : clip à 2,2 |
| `CompactBossBanner` | 3353-3379 | `widthIn(max = 200.dp)` + une ligne : troncature |

Sur un Pixel 7a portrait (~411 dp), le groupe gauche fait ~96 dp et le groupe
droit ~165–195 dp : le centre libre fait ~130–140 dp et son milieu réel est
décalé de ~35–45 dp vers la gauche. Même un tag qui tiendrait dans cet espace
passe donc sous les chips. À 1,35 le décalage seul suffit à recouvrir
`FORÇAGE DU COFFRE` ; à 1,6, `RÉCUPÉRATION` déborde en plus de ~90 dp.

**Textes concernés dans la zone** :

| Libellé | FR | EN | Lignes à 2,2 |
|---|---|---:|---|
| Pression | `PRESSION · SOINS -3 %` (21) | `PRESSURE · HEALING -3%` (22) | 2 |
| Gardien affaibli | `GARDIEN AFFAIBLI −10 %` (22) | `GUARDIAN WEAKENED −10%` (23) | 2 |
| Zone de repli | `ZONE DE REPLI · FARM 1/3` (24) | `FALLBACK ZONE · FARM 1/3` (25) | 2 |
| Récupération | `RÉCUPÉRATION · +10 % PV PAR VICTOIRE` (36) | `RECOVERY · +10% HP PER WIN` (26) | 3 |
| Forçage | `FORÇAGE DU COFFRE` (17) | `FORCING CHEST` (13) | 2 |
| Phase 2 | `PHASE 2 · EMBRASÉ` (18) | `PHASE 2 · ABLAZE` (16) | 2 |
| Onde de choc | `ONDE DE CHOC` (12) | `SHOCKWAVE` (9) | 1 |
| Phase finale | `PHASE FINALE` (12) | `FINAL PHASE` (11) | 1 |
| Pause | `PAUSE` (5) | `PAUSE` (5) | 1 |

Sont également concernés : le bandeau gardien (troncature à 2,2), le bandeau
compact paysage (plafond 200 dp), le libellé `COFFRE ×2`, le minuteur
`23 h 59`, le compteur SAC (`×249`) qui élargissent le slot droit, et le tag
`PAUSE` sous les boutons (même famille, largeur faible). Les textes du HUD
haut, de la barre de progression et des buffs sont dans des `Row` pondérées :
pas de recouvrement, mais le biome et la distance restent à surveiller.

**Correction appliquée** :

1. **Trois slots** : `Row` unique avec boutons à gauche, statut au centre en
   `weight(1f)`, chips à droite en largeur intrinsèque ; gouttière de 6 dp.
   Suppression de l'`offset` paysage et des largeurs mesurées.
2. **Tags contraints** : `textAlign = Center`, `maxLines = 3`, `lineHeight`
   dédié, ellipse en dernier recours ; le fond du tag épouse le bloc.
3. **Chips opaques** (`Ink`) et textes internes sur une ligne ; barre du coffre
   réduite à 40 dp en compact.
4. **Bandeaux de boss** : 2 lignes autorisées, centrage, pleine largeur utile
   (suppression du plafond 200 dp du bandeau compact).

Effet attendu : plus aucun recouvrement à toutes les tailles et dans les deux
langues ; les tags courts restent sur une ligne, les longs passent à 2–3 lignes
dans le slot central, et la hauteur du HUD augmente quand un tag passe à
2–3 lignes ou quand deux tags sont empilés, la zone de jeu restant sous le
bandeau.

**Validation sur appareil (09/12/2026)** : Pixel 7a, build debug, captures
`mockups/ui-ux/fix4/01…19`.

| État | Petit 1,15 | Normal 1,35 | Grand 1,6 | Maximal 2,0 |
|---|---|---|---|---|
| Forçage + SAC + COFFRE | 1 ligne | 1 ligne | 2 lignes | 2 lignes |
| Pression + coffre + bandeau | 1–2 lignes | 1–2 lignes | 2 lignes | 2 lignes |
| Repli + récupération + coffre | 2 + 2 lignes | 2 + 2 | 2 + 3 | 2 + 2 |
| Onde de choc | — | — | — | 1 ligne |
| Gardien affaibli (empilé) | — | — | — | 2 + 2 lignes |

- Aucun tag ne passe sous les chips ni sous les boutons ; les chips SAC/COFFRE
  restent entièrement visibles et leur fond opaque supprime le texte fantôme.
- FR et EN validés à 2,0 : `FALLBACK ZONE · FARM 1/3` et
  `RECOVERY · +10% HP PER WIN` sur 2 lignes, `FORCING CHEST` sur 1 ligne,
  `PRESSURE · HEALING -3%` sur 2 lignes.
- Paysage : bandeau compact (`GARDIEN · Chevalier vampire · Niv. 8`) et
  pression dans le slot central, sans recouvrement.
- Le seul coût est une hauteur de HUD plus grande pour les états à deux tags
  (repli) ; la zone de jeu commence sous le bandeau et reste utilisable.
- Tests unitaires : **verts** après le patch.

---

## 5. Erreurs UI/UX flagrantes

### P0 — à corriger avant la prochaine release

1. **Champ texte + clavier dans Garmin** : `OutlinedTextField` pour le jeton
   d'API (`ui/Overlays.kt:2359`). Contradiction directe avec la règle « plus
   aucun champ texte, plus de clavier », et saisie manuelle d'un secret.
   **Exception acceptée (06/12/2026)** : le champ et le clavier sont tolérés
   pour saisir ou coller le jeton ; ce point n'est plus bloquant.
2. **Tailles de base illisibles** : 11 déclarations ≤ 4,6 sp, dont un statut de
   sort à **3,0 sp** (`ui/Scene.kt:3107`). À « Normal », 4,5–5 sp sont
   difficilement lisibles ; à « Maximal », ces textes plafonnent à **~10 sp**,
   toujours sous le minimum recommandé.
3. **Scène en positions absolues** : chevauchements `TopHud`/`ProgressHeader`,
   `BottomHud`/plaques, boutons de sort rognés (voir §4.1).
4. **Widget** : `minHeight = 80dp` pour 4 lignes (9 + 20 + 9 + 8 sp) → débordement
   dès que la police système monte ; il **ignore le réglage de l'app**
   (`res/layout/widget_marche.xml`, `res/xml/widget_marche_info.xml`).
   **Décision utilisateur (06/12/2026)** : le widget **3×1 historique** est
   restauré tel quel, indépendant du facteur d'échelle de l'app (il suit
   seulement la police système). La version 3×2 riche a été abandonnée.
5. **Échelle mal étalonnée** : « Normal » = 1,0 alors que la référence de
   conception est **1,35–1,6**. Le niveau réduit l'UI de ~37 % et rend les
   textes de 5–6 sp illisibles ; le libellé « Normal » est trompeur (voir §2.4).
   C'est le point qui explique le plus directement le ressenti « Normal =
   illisible ».

### P1 — cohérence et accessibilité

6. **Le Manuel plafonne à 1,7** (`ManualActivity.kt:24-26`) alors que l'app va à
   2,0/2,2 ; son titre (`textSize = 16f`) et sa croix (24 sp dans 38 dp) **ne
   suivent pas le réglage applicatif**.
7. **Justification Santé** : tous les `textSize` sont fixes et aucune lecture de
   `text_scale` (`HealthRationaleActivity.kt:39-72`).
8. **Incohérence de plafonnement** : seuls le Dashboard (1,35) et le Manuel (1,7)
   plafonnent ; tout le reste suit. L'utilisateur voit des onglets plus petits
   que leur contenu.
9. **Changement de réglage sans aperçu** : les 4 boutons se redimensionnent sous
   le doigt et l'écran se réagence ; aucune phrase n'explique que l'échelle
   Android se cumule (2,0 + système = jusqu'à 2,2).
10. **Cartes de chapitre** : le scroll est **à l'intérieur** de la carte, sans
    indication ; à 2,2 le bouton « Continuer » est sous la ligne de flottaison.
11. **Croix de fermeture** : glyphe dimensionné en `sp` dans une boîte `dp`
    fixe (`ui/Common.kt:468-477`, Manuel/Santé 38 dp) → glyphe rogné en grande
    police.

### P2 — finitions

12. **Onglets Codex** sans ellipse (voir §4.2).
13. **Ligne de rareté de l'inventaire** sans ellipse (voir §4.3).
14. **Pas d'indication « valeur effective »** dans les Réglages : « Maximal »
    affiche 2,0 alors que le rendu peut aller à 2,2.
15. **Aucun réglage de secours** : pas de « Revenir à la taille par défaut »
    explicite.

### Points positifs à conserver

- Filtres en `horizontalScroll` : aucun champ texte, aucun clavier.
- `Codex`, `Offline`, `SyncDiag` avec `heightIn` + `verticalScroll`.
- `contentDescription` sur les boutons icônes.
- Dialogues Codex déjà bornés et défilants.
- Aucun `TextField` ailleurs que dans Garmin.

---

## 6. Plan de correction (sans code)

Légende effort : **S** < 1 h · **M** 1–3 h · **L** 3–8 h · **XL** plusieurs jours.

### 6.1 Phase 1 — Rendre la Scène robuste (P0)

| # | Action | Effort |
|---|---|---|
| 1.1 | Remplacer les décalages absolus `top = 38/58/92/104/122/152 dp` par un **empilement en flux** (Column avec poids/`Arrangement`) ou des positions calculées à partir de la hauteur **mesurée** du `TopHud` | L |
| 1.2 | Dériver `unitBottom` et les marges basses de la hauteur réelle du `BottomHud` (mesure ou `fontScale` borné), plus de constante 58 dp | M |
| 1.3 | `SpellButton` en `widthIn`/`minHeight` (ou icône seule + libellé hors boîte) ; plaques d'unité en `widthIn(min = 124.dp)` avec largeur max proportionnelle à l'écran | M |
| 1.4 | Mode « compact » au-delà de 1,8 : masquer les libellés secondaires du HUD et garder l'essentiel | M |

**Critère d'acceptation** : à 2,2, en portrait **et** en paysage, aucun
chevauchement `TopHud`/`ProgressHeader`, `BottomHud`/plaques, et aucun texte de
sort rogné.

### 6.2 Phase 2 — Onglets et grilles (P0/P1)

| # | Action | Effort |
|---|---|---|
| 2.1 | Supprimer le plafond 1,35 des onglets Dashboard : libellé court (« Améliorer »), 2 lignes autorisées, hauteur d'onglet élastique | M |
| 2.2 | Codex : ellipse + 2 lignes, ou libellés courts (BESTIAIRE / SETS / BIOMES) | S |
| 2.3 | Inventaire : 3 → **2 colonnes** au-delà de 1,6 ; ligne de rareté avec ellipse | M |
| 2.4 | Emplacements équipés : 6 colonnes → **3 × 2** ou rangée défilante au-delà de 1,6 | M |
| 2.5 | Boutons à largeur fixe : `weight`/`widthIn(min)` + `maxLines = 2` + ellipse ; hauteur de rangée homogène | M |
| 2.6 | Fin : ligne des gardiens avec colonnes pondérées + `maxLines` | S |

**Critère d'acceptation** : à 2,2, aucun libellé d'onglet, de rareté ou
d'emplacement n'est coupé sans ellipse ; les rangées de boutons restent alignées.

### 6.3 Phase 3 — Dialogues et plein écran (P0)

| # | Action | Effort |
|---|---|---|
| 3.1 | Créer un **conteneur de dialogue unique** : `widthIn(max)`, `heightIn(max = 80 % écran)`, `verticalScroll`, ordre `clip → background → border → scroll → padding` | M |
| 3.2 | Appliquer ce conteneur à Coffre, Portail, Spécial, Chasse, MàJ, et à la carte de biome | L |
| 3.3 | Ajouter un scroll à la carte de biome et **ne pas la fermer automatiquement** tant que le texte n'a pas pu être lu | S |
| 3.4 | Corriger l'ordre des modificateurs dans `ItemDialog` / `StashItemDialog` | S |

**Critère d'acceptation** : en paysage et à 2,2, le bouton principal de chaque
dialogue reste atteignable ; le fond d'une carte ne défile jamais.

### 6.4 Phase 4 — Cohérence du réglage (P1)

| # | Action | Effort |
|---|---|---|
| 4.1 | **Réétalonner l'échelle et les libellés** : « Normal » = 1,35 (référence de conception), minimum 1,15, conserver 1,6 et 2,0 ; ou renommer les niveaux (Petit / Normal / Grand / Maximal) | M |
| 4.2 | Manuel : appliquer la même échelle que l'app (jusqu'à 2,0) au titre et à la croix ; `textZoom` max 200 % | M |
| 4.3 | Justification Santé : lire `text_scale` et l'appliquer, ou assumer un écran système (à documenter) | S |
| 4.4 | Widget : calculer les tailles en `sp` depuis le réglage applicatif et passer `minHeight` à 2 cellules au-delà de 1,3 ; sinon version courte (titre + pas) | L |
| 4.5 | Relever les planchers typographiques : plus aucun texte < 6 sp ; viser 8–9 sp pour le secondaire, 11–12 sp pour le principal | L |
| 4.6 | Réglages : ajouter un **aperçu** (« Exemple de texte ») et la mention « s'ajoute à la taille Android, jusqu'à 2,2 » | M |
| 4.7 | Garmin : **exception acceptée** — conserver le champ texte pour le jeton (clavier toléré) ; éventuellement bouton « Coller » et bascule afficher/masquer. Ne pas supprimer. | S |

**Critère d'acceptation** : à « Normal » (recalibré), aucun texte n'est sous le
seuil de lisibilité ; un même réglage produit un rendu cohérent entre l'app, le
Manuel et le widget ; aucun écran ne nécessite le clavier.

### 6.5 Découpage en lots de mise en œuvre

Le chantier est découpé en 4 lots, chacun livrable et testable séparément
(build + tests + matrice de captures + go/no-go). Il **ne sera lancé que plus
tard**, après arbitrage des décisions listées en §7.6.

| Lot | Contenu | Phases | Effort indicatif |
|---|---|---|---|
| **L1 — Scène** | Offsets absolus, `BottomHud`, sorts, plaques, mode compact | 1 | L |
| **L2 — Onglets et grilles** | Dashboard, Codex, inventaire, équipement, fin | 2 | M–L |
| **L3 — Dialogues** | Conteneur unique, biome, ordre des modificateurs | 3 | L |
| **L4 — Cohérence** | Échelle/libellés, Manuel, Santé, widget, Garmin (exception champ), planchers | 4 | L–XL |

Chaque lot doit être validé sur la matrice §7.2 **avant** de passer au suivant,
et ne doit pas modifier la courbe, la sauvegarde ni les contenus.

---

## 7. Validation sur appareil

### 7.1 Principe

- Le build **debug** (`com.brunothesatellite.idlesteprpg.debug`, `0.32.0-debug`)
  coexiste avec la release installée : sauvegarde et données séparées, pas de
  conflit d'installation.
- Le réglage applicatif se pilote par l'UI (4 boutons, sans clavier) ; l'échelle
  Android se règle par `adb`. Le cumul des deux donne l'échelle effective.
- La validation se fait par **lot** (§6.5), pas en une passe : build, tests
  unitaires, lint, puis captures et vérifications de la matrice §7.2.
- « Non-régression totale » ne peut pas être garantie par des captures : elles
  prouvent l'absence de débordement, pas la qualité perçue. Une validation
  visuelle humaine reste nécessaire sur les écrans clés.

### 7.2 Matrice d'échelles

| App | Android | Effectif | Usage |
|---|---|---|---|
| 1,0 | 1,0 | **1,0** | Reproduire le « Normal illisible » |
| 1,35 | 1,0 | **1,35** | Référence de conception (install existante) |
| 1,6 | 1,0 | **1,6** | Référence de conception (install neuve) |
| 2,0 | 1,0 | **2,0** | « Maximal » seul |
| 2,0 | 1,1 | **2,2** | **Cible principale** |
| 1,6 | 1,3 | **2,08** | Cas réel « Grand » système |
| 2,0 | 1,3 | **2,2** | Plafond atteint (2,6 borné) |
| 1,0 | 1,3 | **1,3** | « Normal » sauvé par le système |

Les échelles 1,0 / 1,35 / 1,6 / 2,0 / **2,2** sont les cinq points de contrôle
obligatoires ; les autres servent à vérifier les effets de bord du cumul.
Depuis le lot 4a, le minimum applicatif est **1,15** : la ligne 1,0 ne concerne
plus que d'anciennes sauvegardes migrées.

### 7.3 Outillage `adb`

| Commande | Usage |
|---|---|
| `adb devices -l` | Vérifier que le téléphone est vu (actuellement **aucun**) |
| `adb shell settings put system font_scale 1.1` | Régler l'échelle Android |
| `adb shell settings put system accelerometer_rotation 0` puis `user_rotation 1` | Forcer le paysage (0 = portrait) |
| `adb exec-out screencap -p > ecran.png` | Capture par écran et par palier |
| `adb shell uiautomator dump` | Vérifier les bornes des textes, les nœuds à 0 largeur, les boutons atteignables |
| `adb logcat` | Détecter exceptions, avertissements de mesure, jank |

### 7.4 Limites du test automatisé

- Ce qui dépend de l'environnement (Garmin, Santé Connect, notifications, widget
  sur le launcher, TalkBack, sons, vibrations, pas réels) n'est que
  **partiellement** testable.
- Les animations, le rendu des polices et le ressenti tactile demandent un
  contrôle humain.
- Le volume est important : 19 écrans × 8 combinaisons × 2 orientations ≈ 300
  captures. Prioriser Scène, Dashboard, Codex, dialogues, cartes, Fin, widget.
- Certaines corrections relèvent d'un **choix produit** (Garmin, widget,
  planchers, libellés d'onglets) et doivent être tranchées avant de coder.

### 7.5 Checklist

1. `adb shell settings put system font_scale 1.1` + app « Maximal » →
   **2,2 effectif**.
2. Captures : Scène portrait **et paysage**, Dashboard paysage (colonne 42 %),
   Codex, Coffre, Portail, Spécial, carte de biome, Fin.
3. Vérifier visuellement les chevauchements `TopHud`/`ProgressHeader` et
   `BottomHud`/plaques.
4. Tester la carte de biome et le dialogue de coffre en **paysage** : le bouton
   doit rester atteignable.
5. Ouvrir un objet depuis le sac et faire défiler : le fond de la carte ne doit
   pas se déplacer.
6. Comparer **1,0 vs 1,35 vs 2,2** : le niveau « Normal » doit devenir lisible
   après réétalonnage ; aucun texte coupé sans ellipse sur les onglets Dashboard
   et Codex.
7. Widget 3×1 historique : aucune ligne coupée avec la police système « Grand ».
8. Contrôle TalkBack des boutons icônes (les `contentDescription` existants
   doivent rester à jour).
9. Vérifier qu'aucun écran ne fait apparaître le clavier, **sauf le champ du
   jeton Garmin** (exception acceptée).

### 7.6 Prérequis et décisions à prendre avant le chantier

- **Téléphone** : branché, déverrouillé, débogage USB autorisé. `adb devices`
  ne détecte actuellement qu'un émulateur `offline`.
- **Arbitrages produit** : Garmin = exception acceptée (champ conservé) ;
  widget (1 ou 2 cellules) ; planchers typographiques ; libellés d'onglets.
- **Périmètre** : valider le découpage en 4 lots (§6.5) et l'ordre de livraison.
- **Contraintes** : aucune modification de la courbe, de la sauvegarde ni des
  contenus ; tests et lint verts à chaque lot.

Le chantier est **reporté** : ce document sert de référence pour le lancer plus
tard.

---

## 8. Annexe A — points de plafonnement

| Emplacement | Plafond | Référence |
|---|---|---|
| Global | 2,2 | `ui/Theme.kt:47,96` |
| Réglage applicatif | 2,0 | `data/SettingsStore.kt:25,36` |
| Onglets Dashboard | aucun (échelle complète) | `ui/Dashboard.kt` |
| Manuel (WebView) | 2,0 (échelle app) | `ManualActivity.kt:24-26` |
| Justification Santé | 2,0 (échelle app) | `HealthRationaleActivity.kt:25-29` |
| Widget | aucun (échelle système seule) | `res/layout/widget_marche.xml` |

---

## 9. Annexe B — répartition des tailles de police (UI Compose, avant lot 4a)

Relevé des `fontSize = …sp` explicites (toutes occurrences confondues) :

| Taille | Occurrences |
|---|---|
| 3 sp | 1 |
| 4,2 – 4,8 sp | 13 |
| 5 – 5,9 sp | 97 |
| 6 – 6,8 sp | 201 |
| 7 – 7,8 sp | 102 |
| 8 – 8,5 sp | 54 |
| 9 – 9,5 sp | 31 |
| 10 – 12 sp | 38 |
| 14 sp et + | 27 |

Lecture : **312 textes** sont sous 7 sp (soit plus de la moitié). Même à 2,2, ils
plafonnent à **~15 sp**, et les plus petits (≤ 4,6 sp) restent sous **10 sp**.
À « Normal » (1,0), ils restent à leur taille nominale (3–6 sp), ce qui explique
directement l'illisibilité constatée sur ce niveau.

---

## 10. Fichiers de référence

| Fichier | Rôle |
|---|---|
| `ui/Theme.kt` | Échelle de texte, `MAX_FONT_SCALE` |
| `ui/Common.kt` | `WithAppFontScale`, `AppDialog`, `DialogFrame`, composants partagés |
| `ui/Dashboard.kt` | Onglets, inventaire, coffre, filtres, boutons adaptatifs |
| `ui/Scene.kt` | HUD en flux adaptatif, plaques, sorts |
| `ui/Overlays.kt` | Dialogues, camp, Garmin, chasse |
| `ui/Codex.kt` | Onglets et grille des sets |
| `ui/BiomeSplash.kt` | Carte de biome défilante |
| `ui/ChapterCards.kt` | Cartes narratives |
| `ui/Ending.kt` | Écran de fin, ligne des gardiens |
| `ui/Settings.kt` | Réglage de taille du texte et aperçu |
| `ui/Update.kt` | Dialogue de mise à jour |
| `ManualActivity.kt` | Manuel WebView (suit l'échelle de l'app jusqu'à 2,0) |
| `HealthRationaleActivity.kt` | Justification Santé (suit l'échelle de l'app) |
| `widget/MarcheWidgetProvider.kt` + `res/layout/widget_marche.xml` | Widget 3×1 historique (échelle système) |
| `res/values-fr/strings.xml` | Longueurs des libellés FR |

---

## 11. Suivi de mise en œuvre

> **État au 07/12/2026 - branche `evol-ui-ux`.**

| Lot | Commit | Livré | Validation |
|---|---|---|---|
| L1 — Scène | `4ac40e3` | HUD en flux, marge basse mesurée, plaques élargies, sorts flexibles, mode compact | 1,0 / 1,84 / 2,2, portrait + paysage |
| L2 — Onglets et grilles | `d2ce934` | onglets sans plafond, « Améliorer », inventaire 2 colonnes, équipement 3×2, boutons `widthIn`, fin | 1,84 et 2,2 |
| L3 — Dialogues | `fccbf5d` | `DialogFrame` plafonné + défilant, appliqué à 7 dialogues, biome défilant | ItemDialog à 2,2 ; autres via le composant commun |
| L4a — Réglage et lisibilité | `18416d9` | **Petit 1,15 / Normal 1,35 / Grand 1,6 / Maximal 2,0**, défaut 1,35, plancher **6 sp**, Manuel et Santé à l'échelle, aperçu | 1,55 et 2,2 |
| L4b — Widget | `7633fdd` | retour au widget **3×1 historique**, indépendant du facteur d'échelle de l'app ; palier, réserve, niveau/or, pas du jour et paper doll comme avant | validé visuellement (identique à la release) |
| L5 — Débordements à Maximal | `ad47496`, `6c53b28`, lot `RecapTile`, lot `VIT MAX` | encadré atelier `heightIn(min)`, compteurs `×N` insécables, coûts pondérés, chips de contexte, boutons `OverlayAction` sur 2 lignes, `PAS CONSOMMÉS` sur 2 lignes, badge `MAX` séparé | **validé FR/EN à 2,2** (§4.6-F) |
| L6 — Bandeau de scène | `c557f04` | trois slots (boutons / statut / chips), tags contraints et centrés, chips opaques, bandeaux de boss sur 2 lignes, barre coffre 40 dp en compact | **4 tailles × 3 états**, EN 2,0, paysage ; captures `mockups/ui-ux/fix4/01…19` (§4.7) |

**Décisions appliquées** : « Normal » = 1,35 ; minimum 1,15 ; plancher
typographique 6 sp (la cible 8–9 / 11–12 reste un objectif ultérieur) ; widget
**3×1 historique**, indépendant de l'échelle de l'app (décision utilisateur du
06/12/2026, la version 3×2 riche est abandonnée).

**Exception acceptée (06/12/2026)** : le jeton Garmin conserve son champ texte
et le clavier, pour la saisie ou le collage. Les autres champs texte restent
proscrits.

**Correctifs du 07/12/2026 (commits `ad47496`, `6c53b28`, puis lot
`RecapTile`)** : encadré atelier en `heightIn(min = 42.dp)` avec deux lignes
autorisées ; compteurs `×N` du sac et du Dashboard protégés par `weight` sur le
nom et `softWrap = false` sur le compteur ; `CostRow` pondéré avec valeur
alignée à droite ; chips rareté/contexte autorisées sur deux lignes ;
`OverlayAction` autorise deux lignes ; `RecapTile` autorise deux lignes pour
`PAS CONSOMMÉS`. **Validé sur appareil à 2,2 en FR et EN** (§4.6-F).

**Reste à faire (après L5)**

1. **Typographie cible** : monter les textes secondaires à 8–9 sp et les
   principaux à 11–12 sp, écran par écran (le plancher 6 sp est fait).
2. **Finitions P2** : « AMÉLIORER · … » tronqué dans `ItemDialog`, légende de
   fin, suppression de `settings_text_xlarge` devenu inutilisé.
3. **Libellés longs à Maximal** : `OverlayAction` autorise désormais deux
   lignes et « CONTINUER À AMÉLIORER » tient sur une ligne à 2,2 ; envisager
   quand même les variantes courtes (`AMÉLIORER`, `ÉQUIPER`, `VENDRE`,
   `PRENDRE (%d)`) pour les futurs libellés.
4. **Validation naturelle** : récapitulatif d'absence réel, carte de biome,
   portail, coffre, mise à jour, justification Santé.

**Widget de test** : l'app debug s'appelle « La Marche des Âmes · dev » dans le
sélecteur ; le widget release porte le même nom sans suffixe et affiche la
sauvegarde release. Le widget dev est identique au release (3×1 historique) ;
choisir la variante « dev » pour voir la sauvegarde de test.

**Incident sauvegarde (06/12/2026)** : l'édition du JSON de sauvegarde via la
console Windows a décodé les accents en CP850 puis réécrit le texte en UTF-8,
provoquant du mojibake dans les noms d'objets (et l'affichage vide de l'objet
équipé). Restauré depuis `game_state.before-gate.json`, copie prise avant
l'édition ; le fichier corrompu est conservé en `game_state.mojibake.json`.
Ne plus éditer une sauvegarde via une chaîne décodée par la console : passer par
des octets UTF-8 ou un outil JSON.

**Validation combat de boss** : Dispater (Palier 71, 241 k PV) engagé avec
3 effets actifs — **ÉCORCE 18 s**, **BERSERK 19 s**, **FRAGILE 19 s** — et le
toast « Fiole de rage · ATQ +50 % · dégâts subis +50 % » (captures 99 et 100).
Le combat est perdu (boss trop puissant), mais l'affichage des effets et des
temps restants est validé.

**Ajustements du 06/12/2026**

- **Consommables de camp** : `prix = max(base, arrondi5(fraction × normalMobGold(palier)))`,
  fractions 0,15 / 0,20 / 0,25 / 0,40 et bases 60 / 90 / 120 / 200. L'**Élixir
  du veilleur** est ajouté à la boutique. Au palier 71 : **270 / 355 / 445 /
  710 or** (au lieu de 145 / 220 / 290).
- **Équipement** : les **6 emplacements tiennent sur une ligne** à toutes les
  échelles ; cellule compacte de 52 dp, padding réduit ; libellé **TALI.**
  au-delà de 1,95 (les 5 autres noms restent entiers).
- **Serments** : le titre affiche la **cible scalée** (ex. « 8 800 pas » au
  palier 92) au lieu du libellé de base ; la progression reste
  « 8 510 / 8 800 ».

### Correctif 3 — scène en flux (07/12/2026)

La scène n'est plus un empilement de couches absolues. Elle est structurée en
**Column** : HUD haut mesuré, **zone de jeu pondérée** (unités en bas), puis HUD
bas. Le bandeau de boss et les chips sont dans le flux du haut ; la plaque de
l'ennemi ne peut plus remonter dessous.

- Actions Sync/Pause en **Row** à toutes les tailles ; tag PAUSE en dessous.
- SAC et coffre en **Row** ; libellés masqués au palier maximal.
- Bandeau boss dans le flux en portrait. En paysage, **bandeau compact** d'une
  ligne (`GARDIEN · Nom · Niv.`) inséré dans la rangée haute, centré dans
  l'espace libre entre Sync/Pause et SAC/coffre ; il remplace la respiration de
  16 dp, donc la zone de jeu ne rétrécit pas. Le modificateur reste porté par la
  plaque, qui affiche déjà le nom complet, le niveau et la capacité. Bandeau de
  niveau toujours masqué en paysage.
- Le bandeau (portrait et paysage) ne répète plus le modificateur : `enemyName`
  le contient déjà (« · RÉGÉNÉRANT »).
- Part de scène portrait : **46 %** (Petit/Normal), **50 %** (Grand), **54 %**
  (Maximal) ; le Dashboard perd la hauteur correspondante et défile.
- Effets de sort/feu confinés à la zone de jeu.

Validation : **8 captures** `mockups/ui-ux/fix3/01…08` — Petit/Normal/Grand/
Maximal × portrait/paysage, combat de Dispater + coffre en attente. Les quatre
captures paysage (02/04/06/08) ont été refaites avec le bandeau compact et un
gardien modifié (`BLINDÉ`) ; le portrait est inchangé (contrôle Grand refait).
Le nom `DISPATER`, la capacité `PRESSION` et la barre de vie restent visibles ;
le bandeau rouge est centré entre les boutons et les chips, sans recouvrement à
aucune taille. Les tags phase/pitié n'ont pas été capturés, mais la hauteur du
HUD haut reste neutre : le bandeau compact (~17 dp) remplace le spacer de 16 dp
qui les surmontait déjà en paysage, soit 1 dp d'écart au plus. La plaque ne peut
donc pas être rognée par leur apparition.

### Correctif 4 — bandeau de scène à trois slots (09/12/2026)

Le Correctif 3 avait sorti la scène de l'empilement absolu, mais le bandeau haut
restait une `Box` à trois alignements indépendants : en portrait, le statut était
centré sur toute la largeur et pouvait passer sous les chips SAC/COFFRE. Le
Correctif 4 remplace cette `Box` par un **`Row` à trois slots** : boutons à
gauche, statut au centre en `weight(1f)`, chips à droite en largeur intrinsèque,
gouttière de 6 dp. L'`offset` paysage et les largeurs mesurées disparaissent.

- `SceneTag` : `textAlign = Center`, `maxLines = 3`, `lineHeight = 7.sp`,
  ellipse en dernier recours ; le tag est contraint par le slot central.
- Chips : fond `Ink` opaque, libellés/compteur/minuteur sur une ligne, barre du
  coffre à 40 dp en compact.
- Bandeau gardien : pleine largeur utile (10 dp de marge), 2 lignes max.
- Bandeau compact paysage : plafond de 200 dp supprimé, 2 lignes max.

Validation : **19 captures** `mockups/ui-ux/fix4/01…19` — forçage + SAC +
COFFRE, pression + coffre + bandeau, repli + récupération + coffre, aux tailles
Petit/Normal/Grand/Maximal ; onde de choc et gardien affaibli à Maximal ; les
trois états en EN à Maximal ; paysage repli et paysage boss. Aucun recouvrement,
aucune ellipse sur les statuts, chips entièrement visibles. Tests unitaires
verts. Le seul effet secondaire est une hauteur de HUD plus grande quand deux
tags sont présents (repli), la zone de jeu restant sous le bandeau.
