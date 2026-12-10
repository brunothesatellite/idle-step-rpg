# Prototype de clic — P0

Prototype **jetable mais fonctionnel** de la conversion webapp de *La Marche des Âmes*.
Son but n'est pas d'être le jeu : il sert à **valider le game feel et le rythme** de la boucle
« 1 clic = 1 m = 10 pas » avant d'écrire le vrai moteur (phase P1).

- Aucune dépendance, aucun build, aucun `npm install`.
- HTML + CSS + **un seul fichier JS classique** (pas de module ES) : la page fonctionne en
  double-clic, donc en `file://`.
- 10 paliers simulés localement, puis un **écran de statistiques mesurées** (le livrable clé).

---

## Lancer

### Le plus simple

Double-cliquer sur `webapp/prototype/index.html`.

### Avec un petit serveur statique (optionnel)

```powershell
# depuis la racine du dépôt
python -m http.server 8000
# puis ouvrir http://localhost:8000/webapp/prototype/
```

Un serveur n'est pas nécessaire : le prototype n'utilise ni `fetch`, ni module ES, ni
`localStorage`. Il n'y a donc rien qui casse en `file://`.

Navigateurs visés : Chrome / Edge / Firefox récents, fenêtre desktop (idéal ≥ 1280 × 720).

---

## Commandes

| Action | Effet |
|---|---|
| **Clic gauche dans la scène** | 1 pas : 1 m (avant améliorations), +1 ferveur |
| **Espace / Entrée** | Même chose au clavier (sauf si le focus est dans un bouton ou un champ) |
| **Boutons du camp / réglages / portail** | Action d'interface — **ne comptent jamais comme un pas** |
| **Bouton « Sons »** | Coupe / réactive les sons synthétisés |
| **Bouton « Recommencer »** | Relance une session propre |
| **Écran de fin** | Affiche les mesures ; « Rejouer » repart de zéro |

Le clic est ignoré sur les panneaux, les boutons, les champs et les modales (délégation
d'événements + liste `EXCLUDED`, § 3.7 du plan). Un glissement de plus de 8 px n'est pas
compté comme un clic.

---

## Ce que le prototype valide

1. **Le ratio 1 m / clic** : nombre de clics par palier, temps de marche, fatigue réelle.
2. **Le rythme des rencontres** : 4 rencontres normales (20, 40, 60, 80 m), puis 20 m
   d'approche jusqu'au portail à **100 m, fin du palier**, qui **engage immédiatement le
   gardien**. Un palier = 100 clics = **1 000 pas**. *(Espacement réglé à 20 m après le
   premier test : 10 m donnait trop de combats.)*
3. **La ferveur / combo** : gain de 1 par clic, bonus de régularité ×1,25 (120–350 ms),
   malus ×0,5 (< 80 ms ou > 600 ms), plafond 100, décroissance −5/s après 2 s.
4. **La frénésie** : maintien à 100 pendant 5 s → 12 s de ×2 distance et +25 % de vitesse
   d'attaque, puis ferveur ramenée à 50 et cooldown de 60 s.
5. **L'auto-combat** : PV, dégâts, intervalle d'attaque dépendant de la ferveur, défaite
   non punitive (2,5 s de repli puis reprise de la rencontre).
6. **La couche passive** : l'âme errante produit de la distance pendant que le joueur ne
   clique pas, et peut déclencher les rencontres.
7. **Le camp minimal** : bâton (+0,2 m/clic, 10 niveaux) et âme errante (+0,1 m/s, 10 niveaux).
8. **Le game feel** : `+X m` flottant, micro-secousse de 2 px, son optionnel, barre qui avance,
   variations de couleur de ferveur, `prefers-reduced-motion` respecté.

### Comment lire l'écran de fin

L'écran final affiche : temps total, clics totaux, clics/s moyen, distance totale, pas,
distance moyenne par clic, clics moyens par palier, or gagné, **temps de combat vs temps de
marche**, frénésies déclenchées, replis, et le détail par palier.

Repères issus du plan (§ 3.3, § 5.3) :

- sans amélioration, un palier demande **~100 clics** ;
- à 4 clics/s, la marche d'un palier prend **~25 s** ;
- les combats devraient occuper **50 à 65 %** du temps d'un palier (la marche 35–50 %) ;
- sur une session réelle, la moyenne attendue est **1,5 à 2,5 clics/s**, pas la cadence de burst ;
- une frénésie devrait apparaître après **~30 s de jeu actif régulier** (théorique : 25 s pour
  monter à 100 + 5 s de maintien).

Si les chiffres observés s'écartent fortement de ces repères, c'est le tuning (ou le ratio
1 m/clic) qu'il faut ajuster, pas le prototype qu'il faut garder.

---

## Ce que le prototype ne valide pas

- **Le contenu** : pas de butin, pas d'objets, pas de sets, pas de biomes, pas de coffres,
  pas de rencontres spéciales ou d'élites. Les noms d'ennemis sont décoratifs.
- **L'équilibrage réel** : les PV/dégâts/coûts sont des valeurs de démonstration, pas les
  courbes du moteur Android.
- **La sauvegarde, la production hors ligne, les serments, les exploits, le codex.**
- **La performance à l'échelle** (500 paliers, centaines d'objets) : scène et HUD minimalistes.
- **L'accessibilité complète** : le clavier et `prefers-reduced-motion` sont gérés, mais il
  n'y a pas de lecteur d'écran complet, de focus trap dans la modale, ni de mode « marche
  continue / auto-marche ».
- **L'audio final** : les sons sont de simples oscillateurs WebAudio, pas les SFX du jeu.
- **Le mobile** : mise en page pensée pour le desktop.

---

## Simplifications assumées et écarts connus

| Point | Prototype | Plan / cible |
|---|---|---|
| Gardien | Un gardien à **chaque** fin de palier (100 m) | Gardiens de palier, contenu réel à porter |
| Camp | Panneau latéral toujours visible ; les clics dans la scène continuent de marcher | Mode `camp` dédié où le clic est ignoré |
| Portail | **Fin de palier à 100 m** : franchir engage immédiatement le gardien ; farmer repart à 0 m ; camper ouvre le camp | Trois choix engagement / farm / camp |
| Défaite | Repli de 2,5 s puis reprise de la rencontre, sans perte | Règles de défaite du moteur |
| Hors ligne | Aucune production quand l'onglet est caché | Production hors ligne plafonnée |
| Sauvegarde | Aucune (session en mémoire) | `localStorage` + export/import |
| Rencontres | Toutes normales (+ gardien de palier) | 8 % de rencontres spéciales |
| Combat | Attaque automatique, pas de capacités ni de pression | Combat complet |
| Stats | Temps mesuré sur la session **visible** (onglet actif), lecture incluse | Télémétrie locale plus fine |

Le prototype ne dépend d'**aucune source de pas externe** : la seule source de distance est
le clic, complété par la marche passive des âmes errantes.

---

## Tuning — constantes modifiables

Tout est regroupé dans l'objet `TUNING` en haut de `prototype.js` (miroir de l'annexe C du
plan). Les valeurs principales :

| Paramètre | Valeur | Rôle |
|---|---:|---|
| `STEP_MS` | 50 | Pas logique (20 Hz) |
| `MAX_FRAME_MS` | 250 | `dt` plafonné |
| `METERS_PER_CLICK` | 1,0 | Distance de base par clic |
| `STEPS_PER_METER` | 10 | 1 m = 10 pas |
| `MAX_METERS_PER_CLICK` | 5,0 | Plafond (au moins 2 clics / segment) |
| `FERVEUR_GAIN` | 1,0 | Gain par clic |
| `REGULARITY_MIN_MS` / `MAX_MS` | 120 / 350 | Fenêtre du bonus ×1,25 |
| `SPAM_MS` / `ISOLATED_MS` | 80 / 600 | Seuils du malus ×0,5 |
| `FERVEUR_DECAY_PER_SEC` | 5 | Décroissance après 2 s sans clic |
| `FERVEUR_DECAY_DELAY_MS` | 2000 | Délai avant décroissance |
| `FRENZY_HOLD_MS` | 5000 | Maintien à 100 avant frénésie |
| `FRENZY_DURATION_MS` | 12000 | Durée de la frénésie |
| `FRENZY_COOLDOWN_MS` | 60000 | Cooldown |
| `FRENZY_DISTANCE_MULT` | 2,0 | ×2 distance pendant la frénésie |
| `FRENZY_SPEED_MULT` | 1,25 | +25 % vitesse d'attaque |
| `FRENZY_RETURN_FERVEUR` | 50 | Ferveur après la frénésie |
| `STAFF_M_PER_LEVEL` / `MAX_LEVEL` | 0,2 / 10 | Bâton de marche |
| `STAFF_BASE_COST` / `GROWTH` | 80 / 1,55 | Coût du bâton |
| `SOUL_MPS_PER_LEVEL` / `MAX_LEVEL` | 0,1 / 10 | Âme errante |
| `SOUL_BASE_COST` / `GROWTH` | 150 / 1,45 | Coût de l'âme |
| `PALIERS` | 10 | Longueur du prototype |
| `PORTAL_AT_M` | 100 | Portail en fin de palier |
| `ENCOUNTER_EVERY_M` | 20 | Distance entre deux rencontres |
| `STARTING_GOLD` | 250 | Bourse de départ (onboarding) |

Les formules de combat et les PV/dégâts de démonstration sont également dans `TUNING`
(`HERO_*`, `ENEMY_*`, `BOSS_*`) et dans `enemyStats()` / `heroAttackInterval()`.

> Les valeurs de combat du prototype sont volontairement **plus indulgentes** que les
> courbes prévues : l'auto-combat doit rester gagnable sans cliquer pendant les combats,
> sinon le prototype ne mesure plus le rythme mais la difficulté. Si vous durcissez les
> gardiens, vérifiez qu'aucune boucle « mort → repli → mort » ne s'installe.

---

## Fichiers

```text
webapp/prototype/
  index.html      structure HUD / scène / camp / écran de fin
  prototype.css   direction artistique or vieilli + braise, responsive desktop
  prototype.js    état, boucle 20 Hz, clic, ferveur, frénésie, combat, stats
  README.md       ce document
```

Le prototype est **jetable** : il ne doit pas être branché sur le futur moteur ni servir de
base de sauvegarde. Il documente en revanche les chiffres à retrouver en P1.
