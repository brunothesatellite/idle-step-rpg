# P2 — Contrats d'interface (moteur ↔ UI)

Suite de `P1-CONTRACTS.md`. Même règles : ES modules sans dépendance, moteur pur sans DOM,
UI qui ne mute jamais l'état.

## 1. Périmètre P2

**Dans P2 :**

- **Butin** : chute d'objets après les combats, pilotée par `items.json` (46 modèles,
  5 raretés, 6 emplacements : `weapon`, `body`, `head`, `hands`, `feet`, `talisman`).
- **Équipement** : 6 emplacements, objet équipé qui modifie ATQ/PV/VIT/critique/régén.
- **Inventaire** : 24 objets max, comparaison, vente.
- **Forge** : fusion de deux objets du même emplacement (montée de niveau, 90 % de réussite).
- **Coffre** : un coffre à récupérer toutes les 2 h, butin + or.
- **Camp** : repos payant en rations (soin), en plus du bâton et de l'âme errante.
- **Sauvegarde** : schéma v2 + migration depuis v1.

**Hors P2 (P3/V1) :** sets et bonus d'ensemble, XP/niveaux du héros, capacités de gardien,
pression, buffs de consommables en combat, serments, exploits, codex, autres biomes.
Les 16 consommables sont exportés mais **non utilisables** en P2 (l'UI peut les afficher en
lecture seule ou les masquer).

## 2. État v2 (ajouts sérialisables)

`SCHEMA_VERSION = 2`. Migration v1 → v2 : ajouter les champs ci-dessous avec leurs valeurs
par défaut, sans toucher au reste.

```js
inventory: {
  items: [],            // ItemInstance[] — max 24
  nextUid: 1
},
equipment: {
  weapon: null, body: null, head: null, hands: null, feet: null, talisman: null
},                      // chaque valeur = uid (number) ou null
pity: {
  killsSinceRare: 0,    // garantit une rareté >= rare tous les 5 combats
  killsSinceSet: 0      // réservé P3, laissé à 0
},
chest: {
  lastOpenedAt: 0       // horodatage mural (ms) ; dispo si now - lastOpenedAt >= 2 h
},
rations: 0,             // ressource de soin au camp
shards: 0,              // ressource future (affichée, non dépensée en P2)
lootCount: 0,           // compteur de session (stats de fin)
```

**ItemInstance** (objet JSON, aucune fonction) :

```js
{
  uid: 1,                 // unique, stable, croissant
  templateId: 'loot_sword',
  name: 'Lame runique',
  slot: 'weapon',         // weapon | body | head | hands | feet | talisman
  rarity: 'rare',         // common | uncommon | rare | epic | legendary
  level: 1,               // niveau de l'objet (1..20)
  icon: 'item/long_sword3.png',
  atk: 12, hp: 0, vitPct: 0, critPct: 0, regen: 0,
  effect: '',             // id d'effet éventuel (affichage ; effets actifs en P3)
  value: 90,              // valeur de base (vente = 50 %)
  locked: false
}
```

Formules de butin (P2, documentées dans `game/loot.js`) :

- niveau de l'objet = `palier` (1..10 en P1/P2) ;
- stats = stats du modèle × `(1 + 0,12 × (level − 1))`, arrondies au plus proche ;
- valeur = `value` du modèle × `(1 + 0,15 × (level − 1))` ;
- taux de chute : combat normal **35 %**, gardien **100 %** ;
- **pity** : si `killsSinceRare >= 5`, l'objet tiré est au moins `rare` ;
- tirage dans `items.json#byBiome[crypts]`, template filtré par `slot`/`rarity` selon le tirage ;
- inventaire plein (24) : l'objet est **auto-vendu** au prix de vente et l'événement
  `inventoryFull` est émis (pas de perte silencieuse).

## 3. API du moteur (ajouts)

```js
// game/engine.js
equipItem(state, uid, emit)          // -> boolean ; déséquipe l'ancien objet du slot
unequipItem(state, slot, emit)       // -> boolean
sellItem(state, uid, emit)           // -> boolean ; refuse si équipé ou locked
fuseItems(state, uidA, uidB, emit)   // -> boolean ; même slot, coût en or
openChest(state, data, nowMs, emit)  // -> boolean
restAtCamp(state, emit)              // -> boolean ; soin payé en rations
```

`refreshHero` (stats.js) doit intégrer l'équipement :

- `atq = base + Σ atk`, `maxHp = base + Σ hp`,
- `vit = heroVit(palier) × (1 + Σ vitPct / 100)`,
- `crit` bonus = Σ critPct, `regen` = Σ regen,
- bornes : VIT ≤ 4,0 (plafond du plan), critique ≤ 75 %.

Coût de fusion : `60 + 40 × (niveau max des deux objets)` or.
Fusion : 90 % de réussite → l'objet A gagne +1 niveau (plafond 20) et B est consommé ;
échec → B est consommé, A inchangé. Émettre `fuse` avec `{ success, itemUid }`.

Coffre : disponible si `now - chest.lastOpenedAt >= 2 h` (valeur de départ : disponible).
Ouverture : or `50 + 25 × palier`, +1 objet garanti, met `lastOpenedAt = now`.

Repos : coût 2 rations, soin `35 %` des PV max (ou soin complet si PV = 0/repli).
Refus si rations insuffisantes ou PV pleins.

## 4. Événements (ajouts)

```
'loot'           { item }
'inventoryFull'  { item, gold }
'equip'          { item, slot }
'unequip'        { slot }
'sell'           { item, gold }
'fuse'           { success, itemUid, cost }
'chest'          { gold, item }
'rest'           { healed, rations }
'rations'        { rations }
```

Les événements P1 restent inchangés.

## 5. UI (coquille)

- **Onglet Inventaire** dans la colonne droite, à côté de Camp / Aide :
  - 6 emplacements équipés (icône/emoji + nom + niveau + rareté) ;
  - grille des 24 objets, tri par rareté puis niveau ;
  - sélection d'un objet → fiche : stats, comparaison avec l'objet équipé du même slot
    (+vert / −rouge), boutons **Équiper**, **Vendre**, **Verrouiller**.
- **Forge** : sélection de deux objets du même slot, coût affiché, bouton Fusionner,
  résultat (succès/échec) dans le journal.
- **Coffre** : bouton avec compte à rebours (`prêt`, ou `01:59:32`), ouverture → journal.
- **Camp** : bouton **Se reposer** (coût 2 rations, soin), compteur de rations.
- **Butin** : bannière/journal `Butin : Lame runique (rare)` avec couleur de rareté.
- Raretés visuellement distinctes (couleur **et** libellé/forme, pas la couleur seule).
- Aucun clic d'inventaire/forge/camp ne doit compter comme un pas.
- 60 fps conservés : pas de re-render complet de l'inventaire à chaque tick, seulement sur
  changement (événements) et au plus à 10 Hz.

Identifiants suggérés (UI libre de compléter, mais ceux-ci doivent exister) :

```
#tab-inventory #inventory-panel #inventory-grid #inventory-count
#equipped-weapon #equipped-body #equipped-head #equipped-hands #equipped-feet #equipped-talisman
#item-detail #item-compare #btn-equip #btn-sell #btn-lock
#forge-panel #forge-slot-a #forge-slot-b #forge-cost #btn-fuse
#btn-chest #chest-status
#btn-rest #hud-rations
```

## 6. Tests (moteur)

Ajouter à `webapp/tests/` :

- migration v1 → v2 (sauvegarde P1 rechargée sans perte) ;
- tirage de butin déterministe (même graine → mêmes objets) ;
- pity : 5 combats sans rare → le 5e donne au moins `rare` ;
- inventaire plein → auto-vente + événement `inventoryFull` ;
- équiper/déséquiper met à jour ATQ/PV/VIT et respecte le plafond VIT 4,0 ;
- vente : prix 50 %, refus si équipé ;
- fusion : coût, succès/échec, plafond 20, mêmes emplacements seulement ;
- coffre : disponibilité, cooldown 2 h, or + objet ;
- repos : coût en rations, soin, refus si PV pleins ou rations insuffisantes ;
- aucune ressource négative, aucune référence d'uid invalide.

## 7. Contraintes

- Tout reste sous `webapp/`. `android/`, `tools/`, `legacy/`, `prototype/` en lecture seule.
- Les JSON de `js/data/` ne sont pas modifiés.
- Le moteur ne lit jamais le DOM ; l'UI ne modifie jamais l'état.

## 8. Révision du 11 décembre 2026 — fusion alignée sur l'APK Android

La fusion de P2 (2 objets, coût en or, 90 % de réussite, +1 niveau) est **remplacée** par
la mécanique de l'APK. Le reste du contrat P2 est inchangé.

### Règle

- Un objet est fusionnable si `fusionGroup(state, uid).length >= 3`, où le groupe contient
  les objets de **même emplacement ET même rareté**, non verrouillés et non équipés
  (l'objet cliqué inclus).
- `fuseItem(state, uid, emit)` consomme l'objet cliqué + **les 2 meilleurs** du groupe
  (tri par `itemScore`) et produit **un objet de rareté supérieure**.
- `nextRarity` : common → uncommon → rare → epic → legendary ; legendary reste legendary.
- Stats du résultat : `Σ × 0,90` (arrondis ; régén arrondie à 0,1).
- `level = max` des trois, `fusionLevel = max + 1`, nom = nom de l'objet cliqué.
- `value = Σ value + 120 + 10 × palier`.
- Effet : hérité du premier effet non vide ; **aléatoire (1 tirage PRNG)** si le résultat
  devient légendaire.
- **Aucun coût, aucune chance d'échec.**
- Événement : `fuse { item, consumed: [uids] }` + `log`.

### État — schéma v3

- Ajout de `fusionLevel: 0` sur chaque `ItemInstance`.
- Migration v2 → v3 : champ absent → 0 ; aucune perte.
- `SCHEMA_VERSION = 3`.

### UI

- Suppression du panneau Forge à deux listes déroulantes.
- Filtre **Fusion** dans l'inventaire : n'affiche que les objets fusionnables, badge `xN`,
  rareté cible, **clic direct = fusion** (option « Confirmer chaque fusion » désactivée
  par défaut).
- Bouton `Fusionner (N/3)` dans la fiche d'objet.
- Suffixe d'affichage `— Fusion N` quand `fusionLevel > 0` (le nom stocké est inchangé).

### Tests

- migration v2 → v3 (`fusionLevel` absent → 0) ;
- groupe : même slot + même rareté, exclusion verrouillé/équipé ;
- 3 → 1, rareté +1, stats Σ×0,9, niveau max, `fusionLevel` +1, valeur ;
- légendaire : rareté conservée, `fusionLevel` continue d'augmenter, effet aléatoire ;
- gratuité (or inchangé) et refus si groupe < 3.
