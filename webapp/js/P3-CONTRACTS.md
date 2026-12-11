# P3.1 — Contrats d'interface (moteur ↔ UI)

Suite de `P1-CONTRACTS.md` et `P2-CONTRACTS.md`. Même règles : ES modules sans
dépendance, moteur pur sans DOM, UI qui ne mute jamais l'état.

## 1. Périmètre P3.1 — Puissance

**Inclus :**

- **Effets d'objet** actifs : vampirisme, rempart, frénésie, chasse, vitalité, précision.
- **Sets** : affectation au butin, bonus 2/4/6, application aux stats et au combat.
- **Consommables** : butin, inventaire, utilisation (soins, ferveur, dégâts, buffs temporaires).

**Exclu (P3.2/P3.3) :** XP/niveaux du héros, capacités de gardien, pression, enrage,
rencontres spéciales/élites, serments, exploits, codex, paliers 11–100, autres biomes.

## 2. État v4

`SCHEMA_VERSION = 4`. Migration v3 → v4 : champs absents → valeurs par défaut.

```js
// item (ItemInstance)
setName: ''            // id de set (veilleur, os, braise…) ou '' ; 0 par défaut

// état
consumables: {}        // { [id]: count } ; ids de consumables.json
buffs: []              // [{ id, effect, value, secondary, remainingMs }]
```

Les buffs sont sérialisables, mis à jour à chaque tick, et purgés à expiration.
Les compteurs de set découverts ne sont pas nécessaires en P3.1.

## 3. Sets

- **Affectation au butin** (`game/loot.js`) : après le tirage de rareté, si la rareté
  est `rare`, `epic` ou `legendary` et `rng.next() < 0.30`, affecter un set tiré dans
  `biomes.json#setFamilies` du biome (`crypts` → `veilleur`, `os`). Un tirage PRNG
  supplémentaire, déterministe.
- **Bonus** (`data/sets.js`) : table portée de `Model.kt#setBonusFor` (26 sets, tiers 1/2/3
  pour 2/4/6 pièces équipées de même `setName`). Champs :
  `atkPct, hpPct, vitPct, crit, regen, lifesteal, damageReduction, bossDamage, critDamage`.
- **Application** (`game/stats.js`) : somme des bonus des sets actifs, puis
  `atk × (1 + atkPct)`, `maxHp × (1 + hpPct)`, `VIT += vitPct` (points de pourcentage),
  `crit += crit`, `regen += regen`, `lifesteal += lifesteal`, `damageReduction += …`,
  `bossDamage += …`, `critDamage += …`. Plafonds : `damageReduction ≤ 75 %`,
  `crit ≤ 75 %`, VIT ≤ 4,0.
- Les **effets d'objet** équipés s'ajoutent aux mêmes totaux (voir § 4).
- Un set n'est actif que sur les objets **équipés** (pas l'inventaire).

## 4. Effets d'objet actifs

| Effet | Application |
|---|---|
| `vampirisme` | `lifesteal += 8 %` des dégâts infligés rendus en PV |
| `rempart` | `damageReduction += 10 %` |
| `frenesie` | `critDamage += 40 %` |
| `chasse` | `bossDamage += 25 %` contre les gardiens |
| `vitalite` | `regen += 1,2 PV/s` |
| `precision` | `crit += 5` points |

## 5. Combat (évolutions)

- Dégâts héros : `ATQ × U(0,9;1,1) × (1 + bossDamage si gardien) × (crit ? 1,6 + critDamage : 1)`.
- Critique : `min(75, 5 + Σ critPct + Σ crit effet/set)`.
- Vol de vie : soin = dégâts infligés × `lifesteal` (plafond `lifesteal ≤ 50 %`).
- Dégâts ennemis : `× (1 − min(0,75, damageReduction))`.
- Régénération : `hero.hp += regen × dt` (plafonné à `maxHp`), hors combat comprise.
- Les buffs de consommables modifient temporairement : `atqPct`, `damageTakenPct`,
  `damageReduction`, `vitPct`, `crit`, `lifesteal`, `regen`, ou infligent des dégâts immédiats.

## 6. Consommables

- **Butin** : à la victoire, `mob` 18 % (1 objet), `boss` 100 % (1–2), coffre 70 % (1–2).
  Tirage uniforme parmi les modèles du contexte compatible ; `palier ≥ 10` débloque le
  tirage « riche » (toutes raretés).
- **Utilisation** (`useConsumable(state, id, emit)`) :
  - refus si count = 0, ou si `context = combat` et mode ≠ fight/boss ; événement `log` clair ;
  - soins : `heal_pct`, `heal_ferveur` (soin + `secondary` ferveur), `ferveur`,
    `full_heal`, `heal_ration` (soin + `secondary` rations) ;
  - combat : `damage` (dégâts immédiats = `magnitude × ATQ`), `berserk` (+`magnitude` ATQ,
    +`secondary` dégâts subis, `durationMs`), `buff_def` (+`magnitude` réduction dégâts),
    `buff_vit` (+`magnitude` VIT), `buff_crit` (+`magnitude × 100` points de critique),
    `buff_lifesteal` (+`magnitude`), `buff_regen` (+`magnitude` PV/s) ;
  - décrémente le stock, applique, émet `consumable { id, item }`.
- Les buffs expirent après `durationMs` (défaut 20 s si 0 pour un effet de combat).

## 7. API — ajouts

```js
// game/engine.js
useConsumable(state, id, emit)     // -> boolean
// game/stats.js
setBonuses(state)                  // -> { activeSets: [...], totals: {...} }
// game/loot.js
setPoolFor(data, biomeKey)         // -> string[] (depuis biomes.json#setFamilies)
```

`setBonuses(state)` retourne aussi, pour l'UI :
`activeSets: [{ setName, count, tier, bonuses }]`.

## 8. Événements

```
'consumable' { id, item }
'setActive'  { setName, count, tier }   // à chaque changement d'équipement
'buff'       { id, remainingMs }
'lootConsumable' { id, name, count }
```

## 9. UI

- **Inventaire** :
  - la fiche d'objet affiche le nom du set et les bonus de set (texte de `items.json#sets`),
    ainsi que l'effet éventuel ;
  - un panneau « Sets » liste les sets actifs (`count/6`, palier atteint, bonus cumulés) ;
  - les objets de set portent un liseré/marqueur et le libellé du set dans la fiche.
- **Camp** :
  - section « Consommables » : liste des objets possédés avec icône, nom, description,
    quantité, bouton **Utiliser** (désactivé hors combat pour les objets `combat`,
    désactivé si quantité 0) ;
  - le stock est visible sans ouvrir l'inventaire.
- **HUD / scène** :
  - buffs actifs affichés (icône/nom + secondes restantes), mise à jour à 10 Hz ;
  - annonce/journal quand un buff expire ;
  - butin de consommable : ligne de journal et bannière discrète.
- Aucun clic d'UI ne compte comme un pas ; `prefers-reduced-motion` respecté.

## 10. Tests (moteur)

- migration v3 → v4 (`setName`, `consumables`, `buffs`) ;
- affectation de set déterministe (même graine), uniquement rare+ ;
- bonus 2/4/6, cumul de sets, plafonds (DR 75 %, crit 75 %, VIT 4,0) ;
- effets d'objet appliqués (vampirisme, rempart, frénésie, chasse, vitalité, précision) ;
- combat : critique avec `critDamage`, dégâts gardien avec `bossDamage`, soin par vol de vie,
  réduction de dégâts, régénération ;
- consommables : butin, stock, refus (contexte/quantité), chaque effet, expiration des buffs ;
- sauvegarde/rechargement des buffs et stocks sans perte ;
- aucune ressource négative, aucun buff orphelin.

## 11. Contraintes

- Tout sous `webapp/`. `android/`, `tools/`, `legacy/`, `prototype/` en lecture seule.
  Exception : `webapp/js/data/*.json` a déjà été régénéré pour corriger `durationMs` ;
  ne plus le modifier à la main.
- Le moteur ne lit jamais le DOM ; l'UI ne modifie jamais l'état.
