# P1 — Contrats d'interface (moteur ↔ UI)

Document de travail pour P1. Il fixe les frontières entre le **moteur** (logique pure,
testable sans DOM) et la **coquille** (HTML/CSS/DOM). Les deux parties sont développées en
parallèle et doivent respecter ce contrat à la lettre.

Règles générales :

- ES modules natifs, **aucune dépendance**, aucun build. Servi par un serveur statique
  (`python -m http.server`), jamais ouvert en `file://` (fetch des JSON + modules).
- Le moteur **ne touche jamais au DOM**. La coquille **ne mute jamais l'état** : elle lit
  `state` et appelle les actions du moteur.
- Tout le contenu vient de `webapp/js/data/*.json` (déjà exporté, `schemaVersion: 1`).
- Textes en français. Aucune occurrence de Garmin / Santé Connect / montre / téléphone.
- Chemins : `webapp/index.html`, `webapp/css/*`, `webapp/js/main.js`, `webapp/js/core/*`,
  `webapp/js/game/*`, `webapp/js/ui/*`, `webapp/tests/*`.

## 1. Constantes de tuning (validées en P0)

Source de vérité : `webapp/prototype/prototype.js` (`TUNING`), validée le 10/12/2026.
Reprendre ces valeurs dans `webapp/js/data/balance.js` :

```
STEP_MS = 50                    // logique 20 Hz
MAX_FRAME_MS = 250
STEPS_PER_METER = 10
PALIER_LENGTH_M = 100           // 1 000 pas
PORTAL_AT_M = 100               // portail en fin de palier, prime sur la rencontre
ENCOUNTER_EVERY_M = 20
PALIERS = 10 (P1)
STARTING_GOLD = 250             // onboarding
FERVEUR_MAX = 100 ; gain 1/clic ; bonus ×1,25 si 120–350 ms ; ×0,5 si <80 ou >600 ms
FERVEUR_DECAY = 5/s après 2 s sans clic
FRENZY : 100 maintenu 5 s → 12 s, ×2 distance, +25 % vitesse d'attaque, retour F=50, cooldown 60 s
STAFF : +0,2 m/clic, 10 niveaux, coût 80 × 1,55^n
SOUL : +0,1 m/s, 10 niveaux, coût 150 × 1,45^n
MAX_METERS_PER_CLICK = 5,0
```

## 2. État sérialisable (`game/state.js`)

Objet JSON, sans classe, sans fonction. Champs minimum :

```js
{
  version: 1,
  seed: 123456,            // graine du PRNG
  palier: 1,               // 1..10 en P1
  distance: 0,             // m dans le palier (0..100)
  nextEncounterM: 20,
  portalPassed: false,
  totalDistanceM: 0,
  totalSteps: 0,
  gold: 250,
  goldEarned: 0,
  ferveur: 0,
  lastClickAt: null,       // ms (horloge logique du moteur)
  fullSince: null,
  frenzy: { active: false, remaining: 0 },
  frenzyCooldown: 0,
  frenzyCount: 0,
  deaths: 0,
  staffLevel: 0,
  soulLevel: 0,
  mode: 'walk',            // walk | fight | boss | gate | recover | end
  enemy: null,             // { id, name, icon, maxHp, hp, atq, intervalMs }
  hero: { hp, maxHp, atq, intervalMs },
  pendingKind: null,       // 'normal' | 'boss'
  recoverTimer: 0,
  elapsedMs: 0,
  lastSavedAt: 0
}
```

Le PRNG n'est **pas** sérialisé : il est recréé depuis `seed` + un compteur de tirages
(`rngDraws`) afin que la sauvegarde reste déterministe.

## 3. API du moteur

Chaque module exporte des fonctions pures ou des actions sur `state`. Pas de singletons
cachés : l'état est toujours passé en argument.

```js
// game/engine.js
createGame({ data, seed, now })            // -> state
loadSave({ data, save })                   // -> state (migrations incluses)
tick(state, dtMs, data, emit)              // -> void ; emit(type, payload)
clickStep(state, data, nowMs, emit)        // -> void
buyUpgrade(state, 'staff' | 'soul', emit)  // -> boolean
engageBoss(state, data, emit)              // -> boolean (seulement en mode gate)
farmFromGate(state, emit)                  // -> boolean
passGateAlias = engageBoss
metersPerClick(state)
passiveMetersPerSecond(state)
```

`emit(type, payload)` est fourni par l'appelant (la coquille le branche sur le journal).
Types d'événements (définitifs) :

```
'log'        { text, tone: 'neutral'|'good'|'danger'|'gold' }
'encounter'  { kind, enemyName }
'victory'    { gold, kind }
'defeat'     {}
'floor'      { palier }
'portal'     {}
'frenzy'     {}
'frenzyEnd'  {}
'purchase'   { item, level }
'maxLevel'   { item }
'save'       {}
'end'        {}
```

## 4. Modules et responsabilités

| Fichier | Rôle |
|---|---|
| `core/loop.js` | fixed timestep 20 Hz + rAF, dt plafonné, interpolation `acc/STEP_MS` |
| `core/rng.js` | mulberry32, `next()`, état `draws` |
| `core/events.js` | petit bus pub/sub (optionnel, si utile) |
| `core/format.js` | nombres, distances, durées, unités |
| `game/state.js` | `createState`, schéma, valeurs par défaut |
| `game/engine.js` | orchestration : tick, clic, transitions |
| `game/walk.js` | distance, bornes, portail, rencontres |
| `game/combat.js` | attaques auto, dégâts, victoire/défaite, repli |
| `game/stats.js` | stats héros/ennemi à partir du palier et des JSON |
| `game/camp.js` | achats bâton / âme, prix, plafonds |
| `game/save.js` | serialize, migrate, localStorage, export/import JSON |
| `data/loader.js` | `fetch` des 7 JSON, validation légère, cache |
| `data/balance.js` | constantes du § 1 (recopiées du prototype validé) |
| `ui/scene.js` | héros, ennemi, portail, parallaxe, FX DOM |
| `ui/hud.js` | valeurs HUD (10 Hz), barres (20 Hz) |
| `ui/input.js` | clic scène + EXCLUDED, clavier Espace/Entrée |
| `ui/fx.js` | nombres flottants, poussière, bannière frénésie |
| `main.js` | chargement, boucle, câblage événements, autosave |

## 5. Contrat DOM

La coquille **doit** fournir ces identifiants ; le moteur n'en connaît aucun.

```
#scene                 zone de clic (contient tout le décor)
#hero, #enemy          sprites/placeholders
#enemy-name
#gate-visual           portail (opacité pilotée par la distance)
#progress-fill         barre de progression (scaleX)
#progress-text
#hero-bar, #hero-hp-fill
#enemy-bar, #enemy-hp-fill
#combat-log            journal (max 4 lignes)
#hud-palier #hud-distance #hud-steps #hud-gold #hud-mode #hud-tier
#hud-ferveur #ferveur-fill
#buy-staff #staff-cost #staff-desc
#buy-soul #soul-cost #soul-desc
#gate-panel #gate-pass #gate-farm #gate-camp
#frenzy-banner
#btn-sound #btn-save #btn-export #btn-import #file-import #btn-reset
#end-screen #end-stats #end-restart
```

Classes d'exclusion du clic (le clic scène ne doit pas compter) :
`button, a, input, select, textarea, label, [role="button"], [data-ui], [data-no-step],`
`.panel, .gate-panel, .modal, .tooltip, .camp`.

Mise en page : 3 colonnes (≥ 1280 × 720), scène centrale, HUD en haut, panneau camp à
droite. Identité : or vieilli, braise, pixel art, `prefers-reduced-motion` respecté.

## 6. Sauvegarde

- Clé : `lma.web.save.v1`.
- `serialize(state)` → objet `{ version, state }` ; `migrate(obj)` applique les versions.
- Autosave toutes les 10 s et sur `visibilitychange` / `beforeunload`.
- Export : téléchargement JSON ; import : `FileReader` + validation, jamais `eval`.
- État invalide au chargement → démarrer une partie neuve sans écraser la sauvegarde
  (deux slots : `lma.web.save.v1` et `lma.web.save.v1.bak`).

## 7. Tests (moteur)

`node --test webapp/tests/` avec des modules purs, sans DOM :

- `rng` déterministe (même graine → même suite) ;
- création d'état, sauvegarde → rechargement → état identique ;
- 100 clics atteignent le portail à 100 m, quel que soit l'ordre ;
- 4 rencontres normales à 20/40/60/80, portail à 100, gardien immédiat ;
- après victoire du gardien : palier +1, distance 0 ;
- farmer : distance 0, portail non franchi ;
- achat bâton/âme : coût, plafond, effet sur `metersPerClick` / `passiveMetersPerSecond` ;
- aucune ressource négative.

## 8. Hors périmètre P1

Butin, équipement, coffres, forge, sets, serments, exploits, codex, biomes au-delà de
Cryptes, capacités de gardien, pression, rencontres spéciales, audio complet, mobile.
