# La Marche des Âmes — Conversion en webapp desktop

> **Statut :** P0 (cadrage) **terminé le 10 décembre 2026** : décisions validées, contenu exporté, prototype de clic validé. La suite relève de P1 (cœur du moteur). Aucune implémentation du moteur n'est faite ici.
> **Cible :** navigateur desktop (1280 × 720 minimum), HTML / CSS / JS.
> **Source auditée :** dépôt `idle-step-rpg`, moteur Kotlin `0.34.4`, règles `0.29.0`.
> **Date :** 9 décembre 2026 — décisions de cadrage du 10 décembre 2026.

---

## Sommaire

- **0.** Verdict en une page
- **1.** Audit de l'existant
- **2.** Le problème central : remplacer la source de pas
- **3.** Analyse de la mécanique de clic (viabilité, 1 m/click, rythme)
- **4.** Frénésie et combo : proposition détaillée
- **5.** Économie et rééquilibrage
- **6.** Architecture technique
- **7.** UI/UX desktop
- **8.** Contenu, textes et localisation
- **9.** Plan de réalisation, tests, risques
- **10.** Décisions validées (P0)
- **Annexes A–E.** Formules, pseudo-code, tuning, purge Garmin/Santé Connect, correspondance des écrans

---

## 0. Verdict en une page

**Le clic comme ressource est viable — mais pas sous la forme d'un clicker pur.**

Le jeu Android tient parce qu'il a **deux moteurs** : une source de pas (la marche réelle) et un moteur de progression (marche, combats, butin, camp). Si on remplace la source par des clics, on remplace le premier moteur, pas le second. Il faut donc reconstruire une **couche passive** : des « âmes marcheuses » achetées au camp, qui produisent des pas pendant que le joueur ne clique pas. Sans cette couche, le jeu n'est plus un idle game : c'est un clicker qui exige 100 clics par palier, sans respiration.

| Question posée | Réponse | Justification courte |
|---|---|---|
| **Le mécanisme est-il viable ?** | **Oui, avec une couche passive.** | Le clic fournit le rythme actif ; les compagnons fournissent le rythme idle. |
| **1 clic = 1 m, est-ce trop dur ?** | **Non, c'est le bon point de départ.** | 6 clics/s = 60 pas/s = exactement la vitesse de marche originale. |
| **Trop dur en endurance ?** | **Oui si on reste à 1 m/click.** | 100 clics par palier ; il faut des améliorations de clic et du passif. |
| **Faut-il une frénésie ?** | **Oui, mais bornée et fusionnée avec la ferveur.** | Elle récompense le flow, sans devenir obligatoire ni infinie. |
| **Faut-il garder le rythme quotidien ?** | **Oui pour les serments, non pour la ferveur.** | La ferveur devient un combo temps réel. |
| **Architecture ?** | **Vanilla ES modules + DOM/canvas, sans framework.** | Contrôle du frame budget, zéro dépendance, hébergement statique. |
| **Périmètre v1 ?** | **Tranche verticale de 10 paliers, puis 100, puis 500.** | Le contenu est déjà là ; le risque est le moteur et l'équilibrage. |

**Décision recommandée :** conserver le moteur de progression presque tel quel, remplacer la synchronisation de pas par **clic + compagnons + production hors ligne**, transformer la ferveur en **combo de clic**, et ajouter une **frénésie plafonnée**. Le tout dans une coquille desktop 3 colonnes, sans aucune référence à Garmin ou Santé Connect.

---

## 1. Ce qui existe déjà (audit)

### 1.1 Trois couches distinctes

| Couche | Fichiers | État | Réutilisable ? |
|---|---|---|---|
| **Maquette web mobile** | `index.html`, `styles.css`, `game.js` (racine) | Simulation de pas, écran 390 × 844, sources Garmin/Santé Connect | **Partiellement** : tokens CSS, scène, assets, ambiance. **Pas** le JS ni le cadre téléphone. |
| **Moteur Android** | `android/app/src/main/java/.../engine/*.kt` | Source de vérité, ~370 Ko de Kotlin, sauvegarde v13 | **Oui**, à porter module par module. |
| **Documentation** | `docs/règles.md`, `docs/specifications-fonctionnelles.md`, `docs/equilibrage.md`, `tools/equilibrage/*.py` | Formules, courbes, simulateurs | **Oui**, c'est la référence de portage. |

### 1.2 Ce que la maquette racine ne doit pas devenir

`game.js` est une **démonstration** : les pas sont simulés toutes les secondes, la synchronisation Garmin/Santé Connect est factice, et l'écran est un cadre de téléphone. Le convertir en webapp serait plus long que repartir du moteur Kotlin. En revanche :

- `styles.css` contient déjà la direction artistique (or vieilli, braise, pixel art, paliers de ferveur) et les sprites sont chargés depuis `assets/`.
- La structure de scène (parallaxe, portail, coffre, HUD, barre de progression) est une bonne base visuelle.
- Les assets sont légers : ~300 Ko de sprites, 24 Ko de polices, 340 Ko de SFX. **La musique est le seul point lourd : 99 Mo** (102 fichiers OGG d'environ 1 Mo).

### 1.3 Le vrai moteur : ce qu'il faut porter

| Module Kotlin | Rôle | Volume | Priorité |
|---|---|---:|---|
| `Model.kt` | État, objets, biomes, pools, sets, consommables | 142 Ko | **P0** |
| `GameEngine.kt` | Marche, combat, gardiens, camp, coffres, butin, sorts | 169 Ko | **P0** |
| `Balance.kt` | Constantes d'équilibrage | 11 Ko | **P0** |
| `Rewards.kt` | Échelle des récompenses | 1 Ko | **P0** |
| `OathEngine.kt` | 24 serments | 15 Ko | **P1** |
| `Achievements.kt` | 120 exploits | 26 Ko | **P2** |
| `AnnexContent.kt` | 8 annexes | 7 Ko | **P2** |

Le moteur est **déterministe**, **sans dépendance réseau**, et **sans monétisation**. C'est un excellent candidat à un portage JS : la seule dépendance Android est le stockage et l'interface.

---

## 2. Le problème central : remplacer la source de pas

### 2.1 Pourquoi un clicker pur ne suffit pas

Dans le jeu Android, la boucle est :

```
Marche réelle → pas → réserve → le héros avance → combats → butin → camp → puissance
```

Le joueur peut fermer l'application : la marche réelle continue, la réserve se remplit, le jeu reste « idle ». Si on remplace la marche par des clics :

```
Clic → pas → réserve → le héros avance → combats → butin → camp → puissance
```

…la réserve ne se remplit **que** quand le joueur est devant l'écran. Ce n'est plus un idle game, c'est un clicker. Or le jeu est équilibré pour **5 à 8 paliers par jour** (5 000 à 8 000 pas), avec des sessions de 20 s à 3 min. Un clicker desktop typique demande 20 à 40 minutes de présence. Le rythme change complètement.

### 2.2 Le modèle à trois étages (recommandé)

```
   Clic actif ──────────────▶ distance immédiate (1 m = 10 pas)
                                        │
   Compagnons ──▶ réserve de pas ───────┤
                  (consommée à 60 pas/s)│
                                        ▼
                              distance, combats, paliers
                                        │
                                        ▼
                              or, XP, butin, camp, forge
```

1. **Clic actif** : 1 clic = 1 m = 10 pas. C'est la source manuelle, immédiate, spectaculaire.
2. **Compagnons** : des « âmes marcheuses » achetées avec de l'or produisent des pas/s. C'est la source idle, lente, qui remplace la marche réelle.
3. **Hors ligne** : les compagnons continuent à produire pendant l'absence (rendement réduit, plafonné). Pas de simulation de combat hors ligne en v1.

> **Détail d'implémentation :** pour la réactivité, le clic ajoute la distance **immédiatement** et crédite les pas correspondants pour les compteurs (serments, rations, éclats) ; les compagnons alimentent une **réserve** consommée à 60 pas/s. Les deux chemins convergent vers la même distance et les mêmes rencontres. Le pseudo-code est en annexe B.

Ce modèle est exactement celui d'un idle clicker classique (Cookie Clicker : clic + bâtiments), mais avec la fiction et l'économie de La Marche des Âmes.

### 2.3 Pourquoi cela préserve l'équilibrage existant

C'est le point le plus important de l'analyse.

Le jeu original consomme la réserve à **60 pas/s** (6 m/s) quand elle est pleine, et **30 pas/s** (3 m/s) quand elle est basse. Un joueur humain qui clique régulièrement atteint **3 à 6 clics/s**. Avec 1 clic = 1 m = 10 pas :

| Cadence | Pas/s équivalents | Vitesse | Comparaison avec l'original |
|---:|---:|---:|---|
| 2,5 clics/s | 25 pas/s | 2,5 m/s | entre la marche lente et la marche rapide |
| 3 clics/s | 30 pas/s | 3,0 m/s | **exactement la marche lente originale** |
| 4 clics/s | 40 pas/s | 4,0 m/s | marche normale |
| 6 clics/s | 60 pas/s | 6,0 m/s | **exactement la marche rapide originale** |
| 8 clics/s | 80 pas/s | 8,0 m/s | au-delà de l'original (à encadrer) |

**Conclusion : 1 clic = 1 m n'est pas une valeur arbitraire. C'est la valeur qui reproduit la vitesse de marche d'origine à une cadence humaine normale.** Le joueur qui clique à 6 clics/s marche exactement à la vitesse du jeu Android. C'est le meilleur argument en faveur de ce ratio.

Le corollaire : le temps par palier reste dominé par les **combats**, pas par la marche. C'est ce qui rend le clic soutenable et ce qui empêche les multiplicateurs de casser le rythme.

---

## 3. Analyse de la mécanique de clic

### 3.1 Cadence humaine : ordres de grandeur

| Profil | Cadence soutenue | Cadence en burst | Usage réel |
|---|---:|---:|---|
| Occasionnel | 2,0–2,5 clics/s | 4–5 clics/s | sessions courtes, lecture |
| Régulier | 3,5–4,5 clics/s | 6–7 clics/s | joueur engagé |
| Rapide | 5–6 clics/s | 8–10 clics/s | joueur « tryhard » |
| Autoclicker | > 10 clics/s | — | à ne pas récompenser |

Une session de 20 minutes à 4 clics/s représente **4 800 clics** si le joueur clique en continu. En pratique, il alterne clics, lecture de combat, gestion du camp : la moyenne réelle tourne autour de **1,5 à 2,5 clics/s** sur la session. C'est cette moyenne qu'il faut utiliser pour le tuning, pas le burst.

### 3.2 Le rythme « 10 clics = 1 rencontre »

C'est l'atout majeur du ratio 1 m/click :

- 1 segment = 10 m = **10 clics**.
- Le jeu déclenche une rencontre **tous les 10 m**.
- Le joueur clique donc par rafales de 10, puis regarde un combat de 3 à 8 s, puis repart.

Ce découpage est excellent : il donne un objectif court, une récompense fréquente (butin, or, XP) et une pause naturelle. C'est la raison pour laquelle **1 m/click est meilleur que 2 m/click** (5 clics par segment, trop court) ou **0,5 m/click** (20 clics, trop long).

### 3.3 Combien de temps prend un palier ?

Hypothèses : 8 combats normaux + 1 gardien, temps de combat **arrondis** d'après les simulations (`docs/analyse-progression-025.md`), 6 s de transitions par palier, **sans amélioration ni combo** (1 m/click).

| Phase | TTK normal | TTK gardien | Temps de combat | Temps de marche à 2,5 clics/s | à 4 clics/s | à 6 clics/s | **Total à 4 clics/s** |
|---|---:|---:|---:|---:|---:|---:|---:|
| Début (paliers 1–10) | 2,5 s | 10 s | 36 s | 40 s | 25 s | 16,7 s | **61 s** |
| Milieu (30–60) | 6 s | 18 s | 72 s | 40 s | 25 s | 16,7 s | **97 s** |
| Fin (80–100) | 7,5 s | 25 s | 91 s | 40 s | 25 s | 16,7 s | **116 s** |

**Lecture :** la marche ne représente que **20 à 35 %** du temps d'un palier. Les combats dominent. Un multiplicateur de clic ×2 ne réduit donc le temps de palier que de **10 à 20 %** — ce qui est sain : il enlève de l'attente, pas du contenu.

### 3.4 Verdict : « 1 clic = 1 m » est-il trop dur ?

**Non, en rythme. Oui, en endurance si on n'ajoute rien.**

- **En rythme** : 100 clics pour un palier, c'est 25 s à 4 clics/s. Le jeu original demande 1 000 pas, soit 16,7 s de marche à 60 pas/s. On est dans le même ordre de grandeur. Les 10 clics par rencontre donnent une cadence naturelle.
- **En endurance** : 100 clics par palier, répétés sur 100 paliers, c'est 10 000 clics. Acceptable pour un clicker, mais fatigant si le joueur veut progresser vite. Il faut des **améliorations de clic** (1 m → 2 m → 3 m) et des **compagnons** pour réduire le nombre de clics par palier.
- **En difficulté** : le vrai défi n'est pas de cliquer, c'est de gérer l'équipement, les potions et les gardiens. Le clic ne doit jamais devenir un test d'endurance.

**Recommandation :** 1 m/click comme **valeur de départ**, avec une courbe d'amélioration qui amène à **2–3 m/click** en milieu de partie, et des compagnons qui prennent le relais pour la marche. Le joueur ne doit jamais avoir l'impression de « faire du cardio pour jouer ».

### 3.5 Alternatives étudiées

| Ratio | Clics / palier | Temps de marche à 4 clics/s | Verdict |
|---|---:|---:|---|
| 0,5 m | 200 | 50 s | **Trop long.** 20 clics par segment, la rencontre arrive trop tard. |
| 1 m | 100 | 25 s | **Retenu.** 10 clics par segment, rythme naturel. |
| 2 m | 50 | 12,5 s | **Trop court.** 5 clics par segment, le combat interrompt tout le temps. |
| 5 m | 20 | 5 s | **Non.** 2 clics par segment, la marche disparaît. |

Le ratio 1 m est le seul qui aligne **la cadence humaine**, **la vitesse de marche originale** et **le rythme des rencontres**.

### 3.6 Pendant les autres modes : le clic doit toujours servir

Le clic ne doit pas être « mort » pendant les combats, sinon le joueur s'ennuie. Proposition :

| Mode | Effet du clic |
|---|---|
| `walk` | +1 m (ou plus avec améliorations), +ferveur |
| `fight` / `boss` | **+ferveur uniquement** (pas de dégâts), pour entretenir le combo |
| `gate` | +ferveur uniquement ; le portail ne s'ouvre pas au clic |
| `chest` | +progression de la serrure (1 clic = 10 pas), +ferveur |
| `camp` / modales | **ignoré** (c'est de l'UI) |
| `special` / `hunt` | +ferveur, pas de distance |

Cette règle a plusieurs vertus :
- le joueur a une action utile pendant les combats ;
- le clic ne casse pas l'auto-combat (pas de dégâts directs) ;
- le forçage de coffre devient un choix actif ;
- le portail reste un moment de décision, pas de spam.

### 3.7 Règles d'entrée (« hors boutons et objets déjà cliquables »)

Implémentation recommandée, par délégation d'événements sur la scène :

```js
// Pseudo-code, pas une implémentation
scene.addEventListener('pointerdown', (e) => {
  if (e.button !== 0) return;                    // clic primaire uniquement
  if (document.body.classList.contains('modal-open')) return;
  if (e.target.closest(EXCLUDED)) return;        // boutons, coffre, portail, camp, tabs, inputs
  onStepClick();
});
```

Avec :

```js
const EXCLUDED = [
  'button', 'a', 'input', 'select', 'textarea', 'label',
  '[role="button"]', '[data-ui]', '[data-no-step]',
  '.chest', '.gate', '.camp-btn', '.tab', '.modal', '.panel', '.tooltip'
].join(',');
```

Points de vigilance :

- **Ne pas** utiliser `click` sur `document` : on déclencherait des pas en cliquant dans les panneaux.
- **Ignorer** les clics secondaires (bouton droit, molette) et le multi-touch.
- **Ignorer** les drags : si le pointeur se déplace de plus de 8 px, ne pas compter (ou compter quand même, un pas est inoffensif, mais éviter la sélection de texte).
- **Bloquer** la sélection de texte sur la scène (`user-select: none`) et le menu contextuel.
- **Clavier** : `Espace` / `Entrée` = un pas, sauf si le focus est dans un champ ou un bouton. `aria-keyshortcuts` sur la scène.
- **Accessibilité** : proposer une option « marche continue » (maintien du clic à 3–5 clics/s) et un mode « auto-marche » pour les joueurs qui ne peuvent pas cliquer vite.

### 3.8 Ce qu'il ne faut pas faire

- **Ne pas** simuler des clics (frénésie = multiplicateur de valeur, jamais de clics gratuits). Sinon le joueur perd le lien entre son action et le résultat, et les autoclickers deviennent rois.
- **Ne pas** récompenser la vitesse brute sans plafond : au-delà de 8 clics/s, le gain de ferveur doit plafonner.
- **Ne pas** rendre le clic obligatoire pour les combats : l'auto-combat doit rester viable.
- **Ne pas** mettre de clic sur les boutons d'interface : c'est la première source de frustration.

---

## 4. Frénésie et combo : proposition détaillée

### 4.1 Faut-il une frénésie ?

**Oui, mais pas comme un multiplicateur infini.** Trois raisons :

1. **Game feel** : un clicker a besoin de pics de satisfaction. Le combo donne une courbe d'excitation, la frénésie donne le pic.
2. **Réduction de la fatigue** : en amplifiant la valeur des clics, elle réduit le nombre de clics nécessaires pour un palier. C'est une soupape.
3. **Identité** : la ferveur est déjà un système central du jeu. La transformer en combo est plus élégant que d'ajouter une jauge de plus.

**Mais** une frénésie mal bornée casse le rythme, favorise les troubles musculo-squelettiques (TMS) et rend le jeu injouable sans spam. Il faut donc :

- un **plafond** de multiplicateur ;
- un **temps de montée** et une **décroissance** ;
- une **fenêtre de régularité** plutôt que de la vitesse brute ;
- un **cooldown** ;
- une **option d'accessibilité**.

### 4.2 Fusionner ferveur et combo (une seule jauge)

Dans le jeu Android, la ferveur est un bonus **quotidien** : +1 par 50 pas, plafond 100, décroissance d'1 point toutes les 3 minutes après 2 h. Dans une webapp, cette échelle n'a plus de sens : le joueur peut atteindre 100 en quelques minutes, et la décroissance est trop lente pour créer du rythme.

**Proposition : garder le nom et les effets de combat, changer la cinétique.**

| Paramètre | Ancien (Android) | Nouveau (webapp) |
|---|---|---|
| Gain | +1 par 50 pas | **+1 par clic** (avec bonus de régularité) |
| Plafond | 100 | 100 |
| Décroissance | 1 pt / 3 min après 2 h | **-5 pts/s après 2 s sans clic** |
| Reset | Quotidien | **Jamais** (combo temps réel) |
| Critique | +0,02 % / point | **+0,02 % / point** (inchangé) |
| Vitesse d'attaque | +0,4 % / point | **+0,4 % / point** (inchangé) |
| Régénération | +0,8 % / point | **+0,8 % / point** (inchangé) |
| Nouveau | — | **+1 % de distance par clic / point** |

La ferveur devient donc **le** système actif : elle récompense le flow, accélère les combats et, dans cette conversion, augmente légèrement le rendement des clics.

### 4.3 Formule proposée (à valider par simulation)

```text
F ∈ [0, 100]                              // ferveur / combo

Gain par clic :
  g = 1,0
  si 120 ms ≤ intervalle ≤ 350 ms : g ×= 1,25   // rythme régulier
  si intervalle < 80 ms          : g ×= 0,50   // anti-spam
  si intervalle > 600 ms         : g ×= 0,50   // clic isolé
  F = min(100, F + g)

Décroissance :
  si aucun clic depuis 2 s et mode actif : F -= 5 × dt
  (pause en camp / modale / onglet caché)

Multiplicateur de distance :
  baseClick = 1,0 + 0,2 × niveauBâton        // 1,0 → 3,0 m
  comboMult = 1 + 0,01 × F                   // ×1,00 → ×2,00
  frénésieMult = 2,0 si frénésie active, sinon 1,0
  mParClic = min(5,0, baseClick × comboMult × frénésieMult)

Combat (inchangé) :
  intervalle = max(180 ms, 1000 / (VIT × (1 + 0,004 × F)))
  critique   = min(75 %, critique + 0,02 × F)
  régénération = × (1 + 0,008 × F)
```

Le plafond de **5 m par clic** est volontaire : il garantit au moins **2 clics par segment de 10 m**, même à haut niveau. Sans ce plafond, un clic pourrait traverser un segment entier et le rythme « 10 clics = 1 rencontre » disparaîtrait.

### 4.4 Table de ferveur

| Ferveur | Palier | Distance / clic | Vitesse d'attaque | Critique | Ambiance |
|---:|---|---:|---:|---:|---|
| 0–24 | Tison | ×1,00 | +0 % | +0 | braise faible |
| 25–49 | Braise | ×1,25 | +10 % | +0,5 | lueur |
| 50–74 | Fournaise | ×1,50 | +20 % | +1,0 | halo |
| 75–99 | Tempête | ×1,75 | +30 % | +1,5 | aura |
| 100 | Âme ardente | ×2,00 | +40 % | +2,0 | flamme |

### 4.5 La frénésie

**Déclenchement :** F atteint 100 et y reste **5 secondes** (ou 12 clics consécutifs à 100).

**Effet :** pendant **12 secondes** :

- multiplicateur de distance **×2 supplémentaire** (donc ×4 au total avec le combo) ;
- vitesse d'attaque **+25 %** ;
- VFX dédié : bord d'écran embrasé, particules dorées, bannière « FRÉNÉSIE », son montant.

**Point clé :** la frénésie n'ajoute **pas de clics fantômes**. Elle amplifie le **rendement** des clics réels : chaque clic compte double (ou quadruple avec le combo). C'est ce qui répond à la demande « amplifier le nombre de clics » sans casser le lien entre l'action du joueur et le résultat, et sans transformer le jeu en concours d'autoclicker.

**Fin :** F retombe à **50** (pas à 0), puis **cooldown de 60 s**. Cela évite les frénésies en chaîne et laisse une fenêtre de récupération.

**Pourquoi ces valeurs :**

- À 4 clics/s, F monte de 0 à 100 en 25 s ; la frénésie arrive donc après ~30 s de jeu actif.
- Elle dure 12 s, soit ~20 % du temps si le joueur est régulier.
- Le multiplicateur moyen sur une session est d'environ **×1,6 à ×1,9** sur la distance, ce qui réduit le temps de marche de 15 à 25 % — sans toucher au temps de combat, qui reste le vrai porteur de contenu.
- Le retour à 50 évite l'effet « tout ou rien » et récompense la continuité.

### 4.6 Variantes et recommandation

| Variante | Avantage | Inconvénient | Verdict |
|---|---|---|---|
| A. Pas de frénésie | simple, prévisible | pas de pic, fatigue de clic | non |
| B. Frénésie sur la distance uniquement | réduit la fatigue | accélère la marche plus que le combat | partiel |
| C. Frénésie sur le combat uniquement | préserve le rythme | ne répond pas à la demande « amplifier les clics » | partiel |
| **D. Frénésie mixte (distance + combat)** | **satisfaisant, borné, fidèle à la ferveur** | un peu plus de tuning | **recommandé** |
| E. Braise errante aléatoire (Cookie Clicker) | surprise, délice | peut frustrer si loupée | **optionnel, plus tard** |

**Recommandation : D**, avec la braise errante en option post-v1 (apparition toutes les 2–4 min, clic = +50 ferveur ou ×2 pendant 15 s). Elle ajoute de la surprise sans devenir la mécanique centrale.

### 4.7 Éthique, accessibilité et anti-abus

Le clic intensif est un risque réel (TMS, fatigue oculaire, photosensibilité). Mesures :

- **Plafond de cadence utile** : au-delà de **8 clics/s**, le gain de ferveur n'augmente plus. Les autoclickers ne sont pas récompensés.
- **Fenêtre de régularité** : le bonus maximal est accordé entre 120 et 350 ms d'intervalle, pas en spam (< 80 ms). On récompense le rythme, pas la violence du clic.
- **Pause de la décroissance** dans les menus, le camp et les onglets cachés : lire une fiche d'objet ne doit pas punir.
- **Mode « marche continue »** : maintenir le clic produit 3–5 pas/s, sans frénésie (ou avec une frénésie réduite). Alternative pour les personnes qui ne peuvent pas cliquer vite.
- **Mode « auto-marche »** : les compagnons couvrent la marche ; le joueur peut jouer sans cliquer. C'est la voie idle.
- **`prefers-reduced-motion`** : suppression des secousses, des flashs et des particules ; les nombres et les barres restent.
- **Pas de flash plein écran** ; limiter les pulsations à 3 Hz ; jamais de blanc/noir alterné rapide.
- **Rappel de pause** discret après 45–60 min (optionnel, désactivable).
- **Aucune monétisation** : pas de boost payant, pas de pub, pas de « clics supplémentaires » achetables.

### 4.8 Matrice de viabilité

| Critère | Note | Commentaire |
|---|---:|---|
| Lisibilité | **5/5** | 1 clic = 1 m = 10 pas ; 10 clics = 1 rencontre. |
| Rythme | **4/5** | Le découpage en segments est naturel ; les combats coupent bien. |
| Fatigue | **2/5** sans upgrades, **4/5** avec | 100 clics/palier au départ ; 20–30 en milieu de partie. |
| Équilibrage | **4/5** | 6 clics/s ≈ 60 pas/s : l'échelle d'origine est préservée. |
| Accessibilité | **2/5** sans options, **4/5** avec | Nécessite maintien, auto-marche, réduction des animations. |
| Rétention | **3/5** | Dépend des paliers, du butin et des serments ; le passif aide. |
| Technique | **5/5** | Déterministe, sans réseau, facile à tester. |
| Éthique | **4/5** | Pas de monétisation ; risque TMS à encadrer. |

**Verdict global : viable, avec une note de 3,8/5 après ajout des garde-fous.** Sans upgrades, passif et options d'accessibilité, la note tombe à 2,8/5.

---

## 5. Économie et rééquilibrage

### 5.1 Les ressources

| Ressource | Source | Puits | Changement |
|---|---|---|---|
| **Pas** | clics (10 pas/m) + compagnons | marche, coffres, sorts | La source change ; l'unité reste 10 pas = 1 m. |
| **Distance** | pas | paliers, rencontres | Inchangée. |
| **Or** | combats, coffres, serments | camp, équipement, potions, **compagnons** | Nouveau puits : les compagnons. |
| **Éclats** | gardiens, coffres, serments | forge, identification, soins | Inchangé. |
| **Rations** | pas, coffres | soins | Inchangé. |
| **Ferveur** | clics | temps (décroissance) | Devient un combo, plus une monnaie quotidienne. |
| **XP / niveau** | combats | — | Inchangé. |

### 5.2 Nouveaux puits (à équilibrer)

| Amélioration | Effet | Coût de base | Courbe | Plafond |
|---|---|---:|---|---:|
| **Bâton de marche** | +0,2 m par clic | 80 or | ×1,55 / niveau | 10 niveaux (3 m) |
| **Braise** | +0,1 ferveur par clic | 120 or | ×1,60 / niveau | 5 niveaux (1,5) |
| **Âme errante** | +0,1 m/s | 150 or | ×1,45 / niveau | 10 niveaux (1 m/s) |
| **Veilleur** | +0,2 m/s | 1 200 or | ×1,50 / niveau | 10 niveaux (2 m/s) |
| **Pèlerin** | +0,3 m/s | 9 000 or | ×1,55 / niveau | 10 niveaux (3 m/s) |
| **Gardien** | +0,4 m/s | 60 000 or | ×1,60 / niveau | 10 niveaux (4 m/s) |

Total passif maximal : **10 m/s**, soit 100 pas/s — au-delà de la vitesse de marche originale (60 pas/s). C'est volontaire : le passif peut devenir plus rapide que la marche d'origine, mais les rencontres et les combats plafonnent la progression. Si l'on veut rester strictement fidèle, plafonner le passif total à **6 m/s** (60 pas/s) et utiliser l'excédent pour réduire le seuil de marche lente. **Recommandation : plafonner à 6 m/s en v1**, quitte à ajouter une « Allure » plus tard.

> Les coûts ci-dessus sont des points de départ. Ils doivent être validés par le simulateur (voir § 9.2), pas figés dans le marbre.

### 5.3 Courbe de progression cible

Objectif : une session de **20–30 minutes** doit être une unité de progression satisfaisante, pas une journée de marche simulée.

| Moment | Temps par palier | Clics par palier | Sessions pour 101 paliers | Sessions pour 500 paliers |
|---|---:|---:|---:|---:|
| Début (1–10) | 55–75 s | 100 | — | — |
| Milieu (30–60) | 85–100 s | 30–50 | — | — |
| Fin (80–100) | 95–120 s | 20–30 | — | — |
| **Total** | — | — | **5–8 sessions** | **30–45 sessions** |

Autrement dit : **2 à 3 heures** pour l'arc 1–100, **10 à 15 heures** pour l'arc 1–500. C'est un bon format web, très différent des 20–30 jours mobiles. Il faut l'assumer : la webapp n'est pas un jeu quotidien, c'est un jeu de session.

**Conséquence sur l'équilibrage :** les courbes d'XP et de puissance peuvent rester celles de l'Android, mais les **serments quotidiens** doivent être recalibrés pour être réalisables en 1 à 2 sessions (par exemple 3 000–8 000 pas, 1–3 paliers), et les **caps quotidiens** (60 000 pas) doivent être supprimés ou relevés.

### 5.4 Ce qui change dans les formules existantes

| Formule | Changement |
|---|---|
| `10 pas = 1 m`, `100 m = 1 palier` | **Inchangé.** |
| Marche 60 pas/s / 30 pas/s | **Inchangé** pour le passif ; le clic ajoute de la distance instantanée. |
| Ferveur `+1 / 50 pas`, décroissance 3 min | **Remplacé** par le combo du § 4. |
| Génération de rations `pas du jour / 200` | **Inchangé**, mais basé sur les pas gagnés (distance × 10). |
| Génération d'éclats `pas du jour / 500` | **Inchangé**, plafond 24. |
| Cap 60 000 pas/jour | **À supprimer ou relever** (recommandation : supprimer, garder un rendement décroissant sur les rations/éclats après 30 000). |
| Sync 250 pas/min, minimum 5 000 | **Supprimé** (plus de synchronisation). |
| Absence 30 % des pas du jour, 4 min simulées | **Remplacé** par la production hors ligne des compagnons (50 %, plafond 8 h, sans combat). |
| Coffres 24 h | **À réduire** à 2 h ou « jusqu'à la prochaine session + 1 h » pour créer une urgence douce. |
| Châtiment 1/jour | **Inchangé** (garde un intérêt quotidien). |
| Serments 3/jour | **Conservé**, cibles recalibrées. |
| Reset quotidien | **Conservé** pour les serments, les compteurs, la série ; **supprimé** pour la ferveur. |

### 5.5 Le cas des serments et de la rétention

Les serments sont un bon outil de rétention, mais ils sont calibrés pour des pas réels. Dans la webapp :

- Un serment « 3 000 pas » = 300 m = 3 paliers = ~5 minutes de marche pure, ~4–6 minutes avec les combats. C'est raisonnable pour une session.
- Un serment « 8 000 pas » = 8 paliers = ~12–15 minutes. C'est une session complète.
- Les serments « 1 gardien », « 1 coffre », « 1 fusion » restent pertinents.
- La série quotidienne (streak) peut être conservée, mais elle ne doit pas punir : un joueur qui revient après 3 jours doit pouvoir reprendre sans pénalité.

**Recommandation :** garder 3 serments, réduire les cibles de pas à **2 000–6 000**, et ajouter un serment de session (« gagner 3 paliers ») plutôt qu'un serment de journée.

### 5.6 Faut-il un prestige ?

**Non en v1.** Le jeu a déjà 500 paliers, 48 biomes, 120 exploits et 26 sets. Un prestige (reset contre un multiplicateur permanent) ajouterait une complexité et un risque d'équilibrage pour un gain de rétention incertain. À envisager seulement après validation de la boucle de base.

---

## 6. Architecture technique

### 6.1 Stack recommandée

| Choix | Recommandation | Pourquoi |
|---|---|---|
| **Langage** | JavaScript ES2022, modules natifs | Pas de build obligatoire, lisible, portable. |
| **Framework** | **Aucun** (vanilla) | Le jeu est une boucle + des panneaux ; React/Vue ajoutent du poids et du risque de re-render. |
| **Build** | **Vite** en développement, sortie statique | HMR, minification, mais le résultat reste des fichiers statiques. |
| **Rendu scène** | DOM + CSS transforms | Accessible, facile à styliser, 60 fps pour une scène 2D simple. |
| **Particules** | Canvas 2D superposé | Meilleur compromis pour les nombres flottants et les étincelles. |
| **État** | Objet JS + petit store pub/sub | Sérialisable, testable, pas de dépendance. |
| **Sauvegarde** | `localStorage` + export/import JSON | Aucun serveur, vie privée. |
| **Tests** | Vitest (unitaire) + Playwright (E2E) | Rapides, bien intégrés à Vite. |
| **Hébergement** | GitHub Pages / statique | Pas de backend, pas de tracking. |

### 6.2 Arborescence cible

```text
webapp/
  index.html
  css/
    tokens.css          # couleurs, typo, espacements
    layout.css          # grille desktop 3 colonnes
    scene.css           # scène, parallaxe, sprites
    panels.css          # camp, inventaire, codex, serments
    components.css      # boutons, cartes, barres, tooltips
    a11y.css            # focus, reduced-motion, contraste
  js/
    main.js             # bootstrap, chargement, boucle
    core/
      loop.js           # fixed timestep + rAF
      rng.js            # mulberry32 seedé
      events.js         # bus d'événements
      format.js         # nombres, dates, unités
    game/
      state.js          # état sérialisable
      engine.js         # tick, modes, transitions
      walk.js           # distance, rencontres, portail
      combat.js         # attaques, capacités, pression
      stats.js          # calcul des statistiques
      loot.js           # objets, raretés, sets, pity
      camp.js           # améliorations, repos, soins
      chests.js         # coffres, forçage
      oaths.js          # serments
      achievements.js   # exploits
      offline.js        # production hors ligne
      save.js           # versioning, migration, import/export
    data/
      balance.js        # constantes (générées)
      biomes.json       # 48 biomes
      mobs.json         # pools de créatures
      bosses.json       # pools de gardiens
      items.json        # templates, sets, effets
      consumables.json
      oaths.json
      achievements.json
      strings.fr.json
      strings.en.json
    ui/
      scene.js          # hero, ennemi, portail, coffre
      hud.js            # or, éclats, rations, ferveur, palier
      panels/
        camp.js
        inventory.js
        codex.js
        oaths.js
        achievements.js
        stats.js
      modals.js
      fx.js             # particules, nombres flottants
      audio.js          # WebAudio, musique, SFX
      input.js          # clic, clavier, hold-to-walk
  assets/               # copie de assets/ (sprites, fonts, sfx)
  tests/
    unit/
    e2e/
    sim/                # simulateur de progression headless
  tools/                # extracteur Kotlin->JSON, validateurs (hors build Android)
  prototype/            # prototype de clic P0 (jetable)
```

### 6.3 Boucle de jeu déterministe

```js
// Pseudo-code
const STEP_MS = 50;              // logique à 20 Hz
let acc = 0, last = performance.now();

function frame(now) {
  const dt = Math.min(250, now - last); // anti-spiral
  last = now;
  acc += dt;
  while (acc >= STEP_MS) {
    engine.tick(STEP_MS);
    acc -= STEP_MS;
  }
  render(acc / STEP_MS);         // interpolation visuelle
  requestAnimationFrame(frame);
}
```

- **Logique à 20 Hz**, rendu à 60 Hz : suffisant pour un idle RPG, beaucoup plus stable qu'un tick par frame.
- **`dt` plafonné** : un onglet en arrière-plan ne doit pas faire 10 000 ticks d'un coup.
- **Horloge** : `performance.now()` pour la boucle, `Date.now()` pour le jour local.
- **Aléatoire** : un PRNG seedé (`mulberry32`) stocké dans la sauvegarde. Tous les tirages du moteur passent par lui. Les particules peuvent utiliser `Math.random`.
- **Visibilité** : `visibilitychange` → pause de la boucle ; au retour, appliquer la production hors ligne, pas les combats.

### 6.4 Portage du moteur Kotlin → JS

| Kotlin | JS | Remarque |
|---|---|---|
| `GameState` (data class) | objet JS sérialisable | Pas de classes pour la sauvegarde ; fonctions pures. |
| `GameEngine.tick` | `engine.tick(dt)` | Même ordre : ferveur, régénération, mode. |
| `tickWalk` | `walk.tick` | Distance, prochain combat, portail. |
| `tickFight` | `combat.tick` | Timers, capacités, pression, enrage. |
| `statsOf` | `stats.compute` | Fonction pure, testable. |
| `lootItem` | `loot.roll` | RNG injecté. |
| `OathEngine` | `oaths` | Tirage déterministe par date. |
| `Achievements` | `achievements` | Data-driven. |
| `simulateOffline` | `offline.apply` | Version simplifiée (pas de combat). |
| `GameRepository` | `save` | `localStorage`, migrations. |

**Pièges de portage :**

- **Arrondis** : Kotlin `roundToInt()` arrondit au plus proche ; `Math.round()` aussi pour les positifs. Attention aux négatifs et aux `.5`.
- **Dates** : utiliser `YYYY-MM-DD` local, jamais `toISOString()` (UTC) pour le reset quotidien.
- **Nullabilité** : JS n'a pas de `?` ; utiliser `null` explicite et des gardes.
- **Immuabilité** : le moteur Kotlin mute l'état ; en JS, muter un objet sérialisable est acceptable, mais les fonctions de calcul doivent être pures pour les tests.
- **Performance** : éviter les allocations dans le tick (objets temporaires), surtout dans le combat.

### 6.5 Pipeline de données : exporter le contenu Kotlin

Le contenu (biomes, pools, objets, sets, serments, exploits) est aujourd'hui **dans le code Kotlin**, pas en JSON. Deux options :

1. **Export automatique (recommandé)** : un **extracteur sous `webapp/tools/`** lit les sources `android/.../engine/*.kt` et sérialise les structures (`EXTENSION_POOLS`, `BIOME_LOOT`, `ITEM_SETS`, `OathEngine.ALL`, `Achievements.ALL`) en JSON dans `webapp/js/data/`. **Sans tâche Gradle** : `android/` reste en lecture seule (§ 10.3).
2. **Portage manuel** : recopier les premières tables à la main pour le MVP, puis exporter le reste.

L'export automatique évite les erreurs de transcription et permet de garder le dépôt Android comme source de vérité. Il faut :

- un schéma JSON versionné (`schemaVersion`) ;
- un script de validation (comptages, IDs uniques, icônes existantes) ;
- un test de non-régression : le JSON exporté contient bien 48 biomes, ~438 créatures, ~201 gardiens, 26 sets, 120 exploits, 24 serments.

**Volume estimé :** 200–400 Ko de JSON, compressé à ~80 Ko en gzip. C'est négligeable.

### 6.6 Sauvegarde

- Clé : `lma.web.save.v1` (ou `lma.save` avec un champ `version`).
- Contenu : état du jeu + `version` + `seed` + `lastSavedAt` + `day`.
- **Auto-save** toutes les 10 s et sur `visibilitychange` / `beforeunload`.
- **Export/import** : fichier JSON téléchargé, validation du schéma à l'import, message d'erreur clair.
- **Migrations** : fonction `migrate(save)` qui applique les versions successives ; conserver une copie de secours avant migration.
- **Taille** : plafonner le journal (80 entrées), la légende (120), les combats récents (100). Le reste (inventaire 24, sets, bestiaire) reste petit. Objectif < 100 Ko.
- **Anti-corruption** : si le JSON est invalide, proposer de restaurer la sauvegarde précédente (deux slots) plutôt que d'écraser.

### 6.7 Rendu et performance

**Scène en DOM** :

- Couches : fond (mur), arches, torches, sol, portail, héros, ennemi, FX, HUD.
- Parallaxe : `transform: translate3d()` sur les couches, pas de `left/top` animés.
- Sprites : `image-rendering: pixelated`, échelle entière (×2, ×3) pour éviter le flou.
- Héros : position interpolée entre l'ancienne et la nouvelle distance ; en cas de combat, snap à la borne.
- HUD : mise à jour à **10 Hz** uniquement si la valeur change (`textContent`), pas à chaque frame.
- Barres de combat : mise à jour à **20 Hz**, via `style.transform: scaleX()` plutôt que `width`.
- Panneaux : `contain: layout paint`, scroll interne, pas de reflow global.

**Particules** :

- Canvas superposé, taille de la scène, `devicePixelRatio` plafonné à 2.
- Pool de 80 particules maximum, recyclées.
- Nombres flottants : DOM ou canvas ? Canvas est plus simple pour 20–30 nombres simultanés ; le DOM est plus accessible mais coûteux. Recommandation : canvas pour les nombres de dégâts, DOM pour les annonces importantes (level up, boss).

**Budgets** :

| Métrique | Cible |
|---|---|
| Premier rendu utile | < 1,5 s sur desktop |
| Poids initial (hors musique) | < 1,5 Mo |
| FPS | 60 stable, jamais < 45 |
| Long tasks | < 50 ms |
| Mémoire | < 150 Mo |
| Latence input → feedback | < 50 ms |

### 6.8 Audio

- **WebAudio** avec un graphe `master → music / sfx`, volumes séparés, mute.
- **Déverrouillage** au premier clic (politique navigateur).
- **SFX** : 15 fichiers, 340 Ko ; les garder en WAV (petits) ou convertir en OGG. Variation de pitch légère pour éviter la lassitude.
- **Musique** : ne pas embarquer les 99 Mo. Sélectionner **8 à 12 pistes** (une par famille de biomes), les ré-encoder en **OGG/Opus 64–96 kbps** (~300–600 Ko chacune), chargement paresseux au changement de biome, fondu enchaîné.
- **Pas d'autoplay** : la musique démarre après la première interaction, avec un bouton visible.

### 6.9 Accessibilité

- **Clavier** : `Espace` / `Entrée` pour un pas ; `Tab` pour les panneaux ; `Échap` pour fermer les modales ; focus visible.
- **Lecteurs d'écran** : `aria-live="polite"` pour les événements majeurs (palier, gardien, level up), pas pour chaque clic. La scène a un label et une description.
- **Contraste** : texte ≥ 4,5:1 ; les raretés ne doivent pas être codées uniquement par la couleur (ajouter un libellé/forme).
- **Mouvement** : `prefers-reduced-motion` → pas de secousses, pas de particules, transitions réduites.
- **Photosensibilité** : pas de flash > 3 Hz, pas d'inversion plein écran.
- **Sans clic rapide** : mode maintien, auto-marche, difficulté réglable.
- **Zoom** : supporter 125–200 % sans casser la grille (desktop).

### 6.10 Sécurité, vie privée, licences

- **Aucun réseau**, aucun cookie, aucun analytics, aucun tracking. Tout est local.
- **CSP** dans `index.html` : `default-src 'self'; img-src 'self' data:; media-src 'self'; style-src 'self' 'unsafe-inline'` (ajuster si Vite).
- **Import de sauvegarde** : valider le JSON, ne jamais `eval`, ne jamais injecter de HTML non échappé.
- **Licences** : code MIT, sprites CC0, sons/musiques CC0, polices OFL. Conserver `LICENSE`, `LICENSES.md`, `assets/CREDITS.md` et les textes OFL.
- **Marques** : supprimer toute mention de Garmin et Santé Connect (voir annexe D).

---

## 7. UI/UX desktop

### 7.1 Principe

La maquette racine est un **téléphone 390 × 844**. La webapp doit être une **application desktop** : plus d'espace, moins de scroll, une scène large, des panneaux latéraux. On garde l'identité visuelle, pas le cadre.

### 7.2 Layout 3 colonnes

```text
┌──────────────────────────────────────────────────────────────────────────────┐
│ BARRE HAUTE : palier · biome · or · éclats · rations · ferveur · réglages     │
├───────────────┬──────────────────────────────────────────┬───────────────────┤
│ COLONNE GAUCHE│                SCÈNE                     │  COLONNE DROITE   │
│ 280–320 px    │            flex, 16:9 ou 21:9            │   340–400 px      │
│               │                                          │                   │
│ Kaelen        │  parallaxe, héros, ennemi, portail       │  Onglets :        │
│ niveau / XP   │  barre de progression 0–100 m            │  Camp             │
│ stats         │  HUD ferveur / pas                       │  Inventaire       │
│ équipement    │  zone de clic (toute la scène)           │  Codex            │
│ compagnons    │  journal de combat (2–3 lignes)          │  Serments         │
│               │                                          │  Exploits         │
│               │                                          │  Stats            │
└───────────────┴──────────────────────────────────────────┴───────────────────┘
```

- **Minimum :** 1280 × 720. En dessous, afficher un message « conçu pour ordinateur » plutôt que d'essayer de compresser (cible desktop assumée).
- **Idéal :** 1440 × 900 à 1920 × 1080.
- **Pas de scroll global** : chaque colonne scrolle indépendamment. La scène reste toujours visible.
- **Plein écran** : bouton `F11`-like ou `document.documentElement.requestFullscreen()`.

### 7.3 Hiérarchie visuelle

1. **Distance / palier** : la barre de progression est l'élément le plus lisible.
2. **Ferveur / combo** : jauge près du héros ou en bas de scène, avec palier nommé.
3. **Ressources** : or, éclats, rations dans la barre haute.
4. **Butin / journal** : colonne droite, pas de popup permanent.
5. **Détails** : tooltips au survol, fiches au clic.

### 7.4 Feedback de clic (le cœur du game feel)

Chaque clic doit produire **au moins trois feedbacks** parmi :

- **Visuel** : le héros fait un pas, micro-secousse de caméra (2 px), poussière sous les bottes, `+1 m` flottant, barre de progression qui avance, aura de ferveur qui monte.
- **Sonore** : pas étouffé, pitch légèrement variable, volume bas ; pas de son identique à chaque clic (lassitude).
- **Haptique** : pas applicable sur desktop, mais un micro-flash du curseur ou de la jauge.
- **Textuel** : `+10 pas` / `+1 m` / `+0,2 ferveur` selon le contexte.
- **Combo** : à chaque palier de ferveur, un changement de couleur/aura + un son plus grave.
- **Palier** : bannière discrète, pas de popup bloquante.

**Anti-patterns :** pas de full-screen flash, pas de shake fort, pas de son strident, pas de particules qui masquent l'ennemi.

### 7.5 Les panneaux

| Panneau | Contenu | Interaction clé |
|---|---|---|
| **Camp** | feu, repos, soins, améliorations, compagnons, journal | achat en un clic, comparaison de coûts |
| **Inventaire** | 6 slots équipés, 24 objets, comparaison, vente, fusion, forge | tooltip au survol, `Échap` ferme |
| **Codex** | bestiaire, gardiens, biomes, sets | filtres, recherche, découverte |
| **Serments** | 3 objectifs du jour, progression, récompense | claim, explication des cibles |
| **Exploits** | 120 exploits, filtres, progression | regroupement par catégorie |
| **Stats** | puissance, DPS, EHP, historique, télémetrie locale | graphes simples |

### 7.6 Onboarding (3 étapes)

1. **« Faites un pas »** : overlay pointant la scène ; 10 clics obligatoires ; premier combat déclenché. Expliquer : 1 clic = 1 m = 10 pas.
2. **« La ferveur »** : pendant le premier combat, demander 20 clics ; montrer la jauge et le bonus de vitesse d'attaque. Expliquer : cliquez pendant les combats pour entretenir le combo.
3. **« Le camp »** : offrir 150 or ; faire acheter une amélioration et une âme errante. Expliquer : les compagnons marchent pour vous quand vous ne cliquez pas.

Puis : **« Le portail »** au premier palier, avec les trois choix (engager / farmer / camper) et la promesse « la défaite n'est qu'un détour ».

L'onboarding doit être **skippable** et **rejouable** dans les réglages. Il ne doit contenir **aucune** mention de source de pas, de montre, de téléphone ou de synchronisation.

### 7.7 Ce qu'il faut supprimer de l'interface existante

- Écran « Source de pas » (Garmin / Santé Connect).
- Bouton de synchronisation et son icône.
- Diagnostic de synchronisation, journal de sync, rattrapage 7 jours.
- Onboarding « choisissez votre source ».
- Toute mention de « pas réels », « aujourd'hui » au sens de la marche réelle, « montre », « téléphone ».
- Le cadre téléphone, la barre de statut, l'encoche, les boutons latéraux.
- Les notifications et le widget (hors périmètre web).

### 7.8 Erreurs UI à éviter

- **Trop de modales** : privilégier les panneaux latéraux et les tooltips.
- **Texte trop petit** : 14 px minimum pour le corps, 16 px recommandé sur 1440p ; Press Start 2P uniquement pour les titres.
- **Boutons trop petits** : 32 × 32 minimum, 40 × 40 recommandé.
- **Confusion clic scène / clic UI** : curseur différent, zones interactives clairement délimitées, pas de clic « à travers ».
- **Animations qui masquent l'état** : la barre de vie et la ferveur doivent rester lisibles pendant les FX.

---

## 8. Contenu, textes et localisation

### 8.1 Ce qu'on garde

- 500 paliers, 48 biomes, ~438 créatures, ~201 gardiens.
- 26 sets, 6 effets d'objet, 5 raretés, 15 consommables.
- 24 serments, 120 exploits, 8 annexes, l'écran de fin.
- Le lore (Kaelen, Vael, la braise) et le ton.

### 8.2 Stratégie de contenu

| Étape | Contenu | Objectif |
|---|---|---|
| **MVP** | 10 paliers, 1 biome (Cryptes), 8 monstres, 2 gardiens, camp, butin, équipement, coffres | Valider la boucle clic + combat + camp |
| **V1** | 100 paliers, 8 biomes, sets, forge, serments, exploits, codex | Jeu complet « chapitre I » |
| **V2** | 500 paliers, 48 biomes, annexes, fin, EN | Portage complet |

Le contenu existant est un atout, mais il ne faut pas commencer par les 500 paliers : le risque est de passer trois mois sur du JSON avant d'avoir validé le clic.

### 8.3 FR / EN

- Le jeu Android est bilingue. La webapp peut démarrer en **français uniquement** (le public initial est francophone), avec des clés i18n dès le départ (`strings.fr.json`).
- L'anglais peut être ajouté en V2, en réutilisant `values/strings.xml` et `values-fr/strings.xml`.
- Ne pas mettre de texte en dur dans le JS de rendu : tout passe par des clés.

### 8.4 Textes à réécrire

| Texte | Action |
|---|---|
| README, pitch, page Play Store | Réécrire pour la webapp : plus de pas réels, plus de Garmin/Santé Connect. |
| Manuel du joueur | Réécrire la boucle : clic, ferveur, compagnons, hors ligne. |
| Guide complet / Codex | Vérifier qu'aucune mention de source de pas ne subsiste. |
| Page confidentialité | Remplacer par « aucune donnée collectée, sauvegarde locale ». |
| Maquette racine (`index.html`, `game.js`) | Ne pas publier telle quelle ; soit la retirer, soit la marquer « archive de la maquette mobile ». |
| Crédits | Conserver MIT / CC0 / OFL, retirer les mentions Garmin. |

---

## 9. Plan de réalisation

### 9.1 Phases

| Phase | Contenu | Livrable | Estimation |
|---|---|---|---:|
| **P0 — Cadrage** | Validation des décisions, export des données, prototype de clic — **terminé** | `PLAN-WEBAPP.md` validé + `js/data/*.json` + prototype validé | 3–5 j |
| **P1 — Cœur** | Boucle, état, scène, clic, distance, combat simple, sauvegarde — **terminé** | 10 paliers jouables, 1 biome | 10–15 j |
| **P2 — Gestion** | Camp, équipement, butin, coffres, forge, inventaire — **terminé** | Boucle de puissance complète | 10–15 j |
| **P3 — Systèmes** | Gardiens 2.0, capacités, pression, spéciaux, serments, exploits, codex | Chapitre I complet (100 paliers) | 10–15 j |
| **P3.5 — Habillage** | Assets réels : paper-doll, monstres, décors, typo, icônes, SFX, musique sélectionnée — **terminé** | Rendu quasi final de la tranche Cryptes | 5–6 j |
| **P4 — Polish** | Audio, FX, onboarding, accessibilité, perf, tests, équilibrage | Build public | 15–20 j |
| **P5 — Extension** | 500 paliers, 48 biomes, annexes, fin, EN | Portage complet | 15–25 j |

**Total :** 5–7 semaines pour le MVP (P0–P2), 2–3 mois pour le chapitre I (P0–P4), 3–4 mois pour le portage complet (P0–P5), pour un développeur expérimenté seul et avec une marge de sécurité. Les estimations supposent que le contenu est exporté automatiquement, pas recopié à la main.

### 9.2 Tests

| Type | Contenu | Outil |
|---|---|---|
| **Unitaires** | Formules (XP, or, combat, butin), stats, transitions d'état | Vitest |
| **Golden seeds** | 100 paliers simulés avec un seed fixe et un script de clics ; comparer temps, or, morts | Vitest + snapshot |
| **Propriétés** | Pas de ressources négatives, pas de double comptage, rencontre toujours déclenchée | fast-check (optionnel) |
| **E2E** | 10 clics → combat ; achat compagnon → progression passive ; save/reload ; offline | Playwright |
| **Équilibrage** | Profils 2,5 / 4 / 6 clics/s + idle ; temps par palier, clics, or, morts | Script Node headless |
| **Performance** | FPS, long tasks, mémoire, taille du bundle | Lighthouse + DevTools |
| **Accessibilité** | Clavier seul, contraste, reduced motion, lecteur d'écran | axe-core + manuel |

**Simulateur de progression :** c'est l'outil le plus important. Il doit répondre à :
- Combien de sessions pour atteindre le palier 100 avec 2,5 / 4 / 6 clics/s ?
- Quel est le taux de victoire du premier gardien ?
- Combien de clics par palier en début/milieu/fin ?
- Les compagnons sont-ils rentables ? À quel moment ?
- Le passif permet-il de jouer sans cliquer, et à quel rythme ?

Sans ce simulateur, l'équilibrage sera de l'intuition, et l'intuition se trompe vite sur 500 paliers.

### 9.3 Risques et mitigations

| Risque | Impact | Mitigation |
|---|---|---|
| **Fatigue de clic** | Abandon | Upgrades, combo, compagnons, mode maintien, auto-marche. |
| **Dérive de l'équilibrage** | Jeu trop facile/dur | Simulateur, golden seeds, profils de clics. |
| **Scope creep (500 paliers)** | Retard | Tranche verticale 10 → 100 → 500. |
| **Performance DOM** | < 60 fps | HUD à 10 Hz, transforms, canvas pour les FX, budgets. |
| **Musique 99 Mo** | Chargement | 8–12 pistes ré-encodées, lazy load. |
| **Sauvegarde corrompue** | Perte de progression | Deux slots, validation, export. |
| **Textes Garmin/Santé Connect oubliés** | Incohérence, marques | Checklist d'annexe D + grep automatisé. |
| **Accessibilité insuffisante** | Exclusion | Options dès le MVP, tests clavier. |
| **Temps de développement** | Déception | P1 jouable rapidement, itérations. |

### 9.4 Definition of Done (MVP)

- 10 paliers jouables de bout en bout, avec un gardien.
- 1 clic = 1 m ; 10 clics = 1 rencontre ; 100 clics = 1 palier (base).
- Clic ignoré sur tous les éléments d'UI (boutons, coffre, portail, camp, onglets, champs).
- Ferveur combo fonctionnelle, avec décroissance et paliers.
- Frénésie fonctionnelle, plafonnée, avec cooldown.
- Au moins 2 compagnons achetables et une production hors ligne.
- Camp, inventaire, équipement, butin, coffres.
- Sauvegarde/rechargement, export/import.
- 60 fps sur 1280 × 720, < 1,5 Mo initial.
- Aucune occurrence de « Garmin », « Santé Connect », « Health Connect », « pas réels » dans le build.
- Tests unitaires + E2E verts.
- Accessible au clavier, reduced motion respecté.

---

## 10. Décisions validées (P0 — cadrage)

**Arrêtées le 10 décembre 2026.** Elles font foi pour P1 et au-delà ; toute remise en cause doit être explicitement documentée ici.

| # | Décision | Choix retenu | Impact |
|---:|---|---|---|
| 1 | **Couche passive (compagnons)** | **Oui.** | Le jeu reste un idle game. Deux sources de pas : clic actif + compagnons. Production hors ligne incluse dès le MVP (au moins 2 compagnons). |
| 2 | **Rythme de session** | **20–30 min** par session. | Cibles des serments, coûts des améliorations et courbe de progression calibrés sur ce format (§ 5.3). Objectif : 5–8 sessions pour 100 paliers. |
| 3 | **Reset quotidien** | **Serments : oui** (conservés, cibles recalibrées 2 000–6 000 pas). **Ferveur : non** (combo temps réel, jamais remis à zéro). | La ferveur suit la cinétique du § 4.2. Les compteurs de jour, la série et les serments repartent à minuit local. |
| 4 | **Périmètre v1** | **10 paliers — vertical slice** (1 biome : Cryptes, 8 monstres, 2 gardiens, camp, butin, équipement, coffres). | P1–P2 visent le MVP ; P3–P5 restent planifiés mais hors périmètre de la première livraison. |
| 5 | **Langues** | **FR en v1, EN en V2.** | Toutes les chaînes passent par des clés i18n dès le MVP (`strings.fr.json`) ; aucun texte en dur dans le rendu. |
| 6 | **Intensité de la frénésie** | **×2 distance + +25 % vitesse d'attaque** pendant 12 s, cooldown 60 s, retour de ferveur à 50. | Tuning de l'annexe C conservé tel quel. Pas de clics fantômes (§ 4.5). |
| 7 | **Musique** | **Ré-encoder 8–12 pistes** (une par famille de biomes) en OGG/Opus 64–96 kbps, chargement paresseux, fondu enchaîné. | Ne pas embarquer les 99 Mo d'origine. Budget cible : 300–600 Ko par piste (§ 6.8). |
| 8 | **Maquette racine** | **Conservée comme archive et déplacée dans `legacy/`.** | Voir la note de migration ci-dessous : le déplacement physique ne doit pas casser la démo GitHub Pages publiée. |

### 10.1 Note de migration de la maquette racine

La maquette mobile (`index.html`, `styles.css`, `game.js` + `assets/` à la racine) **est actuellement la démo publiée** sur `https://brunothesatellite.github.io/idle-step-rpg/` (Pages servies depuis la racine du dépôt). Un simple `git mv` vers `legacy/` rendrait cette URL orpheline.

Séquence retenue :

1. **Maintenant (P0)** : créer `legacy/` avec un `README.md` qui explique que c'est l'archive de la maquette mobile, **sans déplacer les fichiers** (la démo reste en ligne).
2. **Quand la webapp est publiable (fin P1)** : déplacer `index.html`, `styles.css`, `game.js` et `assets/` de la maquette vers `legacy/`, puis faire pointer la Pages sur `webapp/` (ou publier la webapp à la racine).
3. **Mettre à jour les liens du `README.md` racine** (lignes « Web demo ») vers le nouvel emplacement, et retirer la mention « démonstration jouable » de la maquette au profit de « archive ».

Aucun fichier n'est supprimé : l'archive sert de référence visuelle (tokens CSS, scène, sprites).

### 10.2 Reste à trancher (non bloquant pour P0)

- **Tuning fin** du combo et des coûts de compagnons : à valider par le simulateur headless (§ 9.2), pas à l'intuition.
- **Cap du passif total** : retenu à 6 m/s pour la v1 (§ 5.2), à évaluer après simulation.
- **Sort de `assets/music`** : sélection exacte des 8–12 pistes à ré-encoder.

### 10.3 Règle de travail : tout le développement webapp vit dans `webapp/`

**Décision du 10 décembre 2026.** Tout ce qui concerne la webapp — code, styles, données générées, outils d'export et de validation, tests, prototype — doit être créé et maintenu **sous `webapp/`**. Le reste du dépôt est en lecture seule pour ce chantier.

Conséquences pratiques :

| Élément | Emplacement | Interdit |
|---|---|---|
| Code, CSS, HTML | `webapp/` | écrire à la racine |
| Données exportées | `webapp/js/data/` | `tools/`, racine |
| Scripts d'export / validation | `webapp/tools/` | `tools/` |
| Prototype de clic | `webapp/prototype/` | racine |
| Tests | `webapp/tests/` | — |
| Sources Kotlin du moteur | `android/` (lecture seule) | modifier `android/**`, y compris `build.gradle.kts` |
| Ancienne maquette mobile | `legacy/` (archive figée) | — |

L'export du contenu Kotlin se fait donc **sans ajouter de tâche au build Android** : l'extracteur (script sous `webapp/tools/`) lit `android/.../engine/*.kt` et écrit le JSON dans `webapp/js/data/`. Le dépôt Android reste la source de vérité, mais n'est jamais modifié par le chantier webapp.

La seule exception documentée est `legacy/`, qui n'est pas du développement : c'est l'archive de la maquette mobile, figée (§ 10.1).

### 10.4 Retours du prototype de clic (10 décembre 2026)

Premier test joué sur `webapp/prototype/` (10 paliers) :

| Observation | Verdict | Réglage appliqué |
|---|---|---|
| 10 clics par rencontre | **trop court** — les combats coupent sans cesse | `ENCOUNTER_EVERY_M` : 10 → **20 m** (4 rencontres + gardien par palier) |
| Fatigue ressentie | **dès le 5ᵉ palier** | bourse de départ **250 or** (onboarding, § 7.6) pour acheter bâton + âme avant le 1ᵉʳ palier |
| Frénésie | **bien calibrée** | inchangée |
| Ratio marche / combat | **trop de combats** | découle de l'espacement à 20 m : la part de marche remonte à ~35–50 % |
| Âme errante | **très utile** | conservée ; le passif reste la soupape anti-fatigue |
| Portail | **faux** dans le prototype : on marchait encore 10 m après le franchissement | franchir **engage immédiatement le gardien**, comme `prepareGate` → `engageBoss` dans Android |
| Longueur de palier | Android : portail à 90 m, soit **900 pas** réels (les 1 000 pas des docs ne sont jamais atteints) | **variante A retenue** : portail et gardien à **100 m**, donc **1 000 pas** par palier, conformes aux docs, au simulateur et à l'économie |

**Conséquence pour la conception :** le postulat « 10 clics = 1 rencontre » (§ 3.2) est **invalidé par le ressenti** au profit de **20 clics = 1 rencontre**. Le ratio 1 m/clic reste bon ; c'est la densité de rencontres qui était trop élevée. La cible de durée de palier (§ 3.3) doit être revue en conséquence : moins de combats, donc un temps de palier dominé à parts proches par la marche et le combat.

**Longueur de palier — variante A (portail à 100 m).** L'app Android s'arrête au portail à 90 m puis engage le gardien sans marcher : un palier y vaut donc **900 pas réels**, alors que les docs et le simulateur en annoncent 1 000. La webapp ne reproduit pas cette anomalie : le portail est placé **en fin de palier, à 100 m**, et le franchir engage immédiatement le gardien. Conséquences : 100 clics par palier au départ (+11 %), 20 m d'approche après le dernier combat (80 m), rations et éclats à nouveau calculés sur 1 000 pas (5 rations et 2 éclats par palier), et cohérence restaurée avec `docs/equilibrage.md` et `docs/analyse-progression-025.md`. Le portail reste un repère de décision (engager / farmer / camper) et prime sur toute rencontre à 100 m.

Ces valeurs ont été **validées au second test le 10 décembre 2026** (20 clics entre rencontres, portail à 100 m, bourse de départ). Elles constituent la référence de tuning de P1 ; le prototype reste la démonstration de référence, pas la base de code du moteur.

### 10.5 P1 livré — tranche verticale (10 décembre 2026)

**Structure livrée** (tout sous `webapp/`) :

```
index.html                 page desktop 3 colonnes
css/                       tokens, layout, scene, panels, components, a11y
js/main.js                 chargement, boucle, câblage événements, autosave
js/core/                   loop, rng, events, format
js/game/                   state, engine, walk, combat, stats, camp, save
js/data/                   loader, balance (+ JSON exportés en P0)
js/ui/                     scene, hud, input, fx, audio
js/P1-CONTRACTS.md         contrat moteur ↔ UI
tests/engine.test.js       16 tests (npm test)
```

**Fonctionnel :** 10 paliers Cryptes, 4 rencontres à 20/40/60/80 m, portail à 100 m, gardien immédiat, palier suivant, combat auto avec critique et ferveur, frénésie, repli non punitif, bâton et âme errante, sauvegarde deux slots, export/import, écran de fin, clic scène exclu sur l'UI, clavier, `prefers-reduced-motion`.

**Vérifications :**
- `npm test` → **16/16** (déterminisme, save/reload, bornes, palier, farmer, achats, ressources) ;
- parcours navigateur headless (CDP) : 0 m → 4 combats → portail **à exactement 100 m** → franchissement → `mode Gardien` immédiat → victoire → **palier 2, distance 0**, aucune exception console ;
- achat et sauvegarde depuis l'UI sans compter de pas.

**Écarts assumés :** équilibrage de combat de démonstration (VIT = 1,4 + 0,12×(palier−1), gardien ×5 PV / ×1,6 ATQ), pas de capacités/pression/butin — c'est P2–P3. L'export moteur s'appelle `buyUpgradeAction` et est ré-exporté en `buyUpgrade` ; l'UI utilise le nom public.

**Lancer :** `cd webapp && python -m http.server 8000`, puis `http://localhost:8000/` (≥ 1280 × 720).

### 10.6 P2 livré — boucle de puissance (10 décembre 2026)

**Ajouts :** butin data-driven (`items.json`, 5 raretés, 6 emplacements), équipement et comparaison, inventaire 24, vente, forge (fusion), coffre 2 h, repos en rations, ressources par les pas (1 ration / 200 pas, 1 éclat / 500, plafonds 30/24), sauvegarde **v2** avec migration v1.

**Règle de défaite correction :** la webapp applique désormais la règle Android — **repli de 20 m** sur la grille (100 m → 80 m, 60 → 40, 20 → 0), `portalPassed = false`, PV à **60 %** après 2,5 s, rencontre non relancée. Le portail doit être repassé après une défaite contre le gardien.

**Équilibrage P2 retenu :** butin 35 % / gardien 100 %, pity rare tous les 5 combats, stats d'objet ×(1 + 0,12 × (niveau − 1)), vente 50 %, fusion 90 % (`60 + 40 × niveau`), coffre `50 + 25 × palier`, repos 2 rations pour 35 % des PV.

**Vérifications :** `npm test` → **38/38** ; parcours navigateur : coffre, butin, sélection, comparaison, équipement, verrouillage, vente refusée sur objet équipé, pas de pas comptés sur l'UI, aucune exception.

**Hors P2 (P3/V1) :** sets et bonus d'ensemble, XP/niveaux du héros, capacités/pression, buffs de consommables (les 16 objets sont exportés mais non utilisables), serments, exploits, codex.

### 10.7 Fusion révisée — alignée sur l'APK (11 décembre 2026)

La fusion webapp reprend la mécanique Android : **3 objets de même emplacement et même rareté → 1 objet de rareté supérieure**, gratuit, sans échec. L'objet cliqué est complété par les 2 meilleurs du groupe ; stats = somme × 0,90 ; `fusionLevel + 1` ; effet aléatoire si le résultat devient légendaire. Le panneau Forge à listes déroulantes est remplacé par un **filtre « Fusion »** dans l'inventaire : la grille n'affiche que les objets fusionnables, avec un badge du nombre d'objets, et un clic fusionne directement (option de confirmation désactivée par défaut). Schéma de sauvegarde **v3** (`fusionLevel`), migration automatique. Détail complet : `webapp/js/P2-CONTRACTS.md` § 8.

### 10.8 Séquence retenue : P3.1 → P3.5 → P3.2 → P3.3 → P4

P3 est découpé en vagues pour maîtriser le risque :

1. **P3.1 — Puissance** : effets d'objet, 26 sets (2/4/6), consommables. Contrat : `webapp/js/P3-CONTRACTS.md`.
2. **P3.5 — Habillage** : intégration des assets réels (paper-doll porté de `HeroLook.kt`, monstres, décors, typo, icônes, SFX, 8–12 pistes musicales), pour un **rendu quasi final** de la tranche. Contrat : `webapp/js/P3.5-CONTRACTS.md`.
3. **P3.2 — Menace** : XP/niveaux, capacités de gardien, pression, enrage, rencontres spéciales/élites.
4. **P3.3 — Chapitre I** : paliers 11–100, 8 biomes, serments, exploits, codex.
5. **P4 — Polish** : onboarding, accessibilité, performance, équilibrage, tests E2E.

L'habillage est placé **avant** P3.2/P3.3 : quand il arrive, l'équipement est complet (slots + sets) et le paper-doll peut être composé fidèlement ; le rendu valide le rythme et la lisibilité avant d'ajouter du contenu, et les risques lourds (musique, sprites, perf) sont traités tôt.

### 10.9 P3.5 livré — habillage (11 décembre 2026)

- Assets copiés dans `webapp/assets/` : polices, 43 couches de paper-doll, 758 sprites de monstres, 80 icônes, 138 tuiles de décor, 14 SFX WAV, **10 pistes musicales** (9,55 Mo, chargées à la demande).
- **Paper-doll** porté de `HeroLook.kt` : `human_m → body → legs → boots → head → shield → weapon`, 32 × 32 rendus ×4, cache par signature d'équipement. Équiper une armure change immédiatement le sprite.
- Scène Cryptes réelle : murs de briques, sol, arches, portail, torches ; ennemis réels (128 px, gardiens 160 px).
- Typo du jeu (Press Start 2P / Pixelify Sans), icônes d'objets, SFX réels, musique `crypts_1/2` au premier clic.
- `webapp/tools/validate_assets.mjs` : **698 icônes** référencées par les JSON vérifiées, toutes présentes.
- Poids initial mesuré : **≈ 0,4–0,6 Mo hors musique** (budget 1,5 Mo). 66/66 tests, 60 fps, aucune exception.
- Écarts : 14 WAV au lieu de 15 ; sprites manquants complétés depuis `guide-complet/mon/` (CC0) ; OGG non ré-encodés faute d'encodeur (Opus = P4).

---

## Annexe A — Formules à porter (référence)

Les formules complètes sont dans `docs/règles.md`. Les plus critiques :

```text
Distance        : 10 pas = 1 m ; 100 m = 1 palier = 1 000 pas.
Portail webapp   : portail et gardien à 100 m : franchir engage immédiatement le gardien ;
                  farmer repart à 0 m. (Android : portail à 90 m, soit 900 pas — divergence assumée.)
Marche          : 60 pas/s si réserve > 600, sinon 30 pas/s.
Rencontres      : tous les 10 m ; 8 % de rencontre spéciale.
Stats           : ATQ = 18 + 3(N−1) + 2×floor(P/10), etc.
Dégâts héros    : ATQ × U(0,9;1,1) ; critique ×(1,6 + critiqueDmg).
Intervalle      : max(180 ms, 1000 / (VIT × (1 + 0,004×F))).
XP              : round(120 × 1,09^(min(N,100)−1) × 1,045^max(0,N−100)).
Monstre         : PV 55 + 34(n−1) ; ATQ 6 + 2,2(n−1).
Profondeur      : 1,12^(P−10) monstres, 1,08^(P−10) gardiens, plafond 40.
Or              : (6 + 3n) × (1,6 si élite) × min(6, √profondeur) × (1 + 0,05×floor(P/10)).
Butin           : rareté × échelle de palier (plafond 16), niveau min(N+20, P+25).
Gardiens        : PV = DPS réf × 18 s × bouclier / mult PV ; ATQ = EHP réf / diviseur.
Pression        : sous 2/3 PV puis 50 % ; soins −50 % puis −75 % ; rampe 1→51.
```

Ces formules ne changent pas dans la conversion, sauf la ferveur et les sources de pas.

---

## Annexe B — Pseudo-code du clic et de la boucle

```js
// Clic de marche
function onStepClick(now) {
  if (state.mode === 'camp' || state.mode === 'special') return;
  if (state.mode === 'gate') { addFerveur(now, 0.5); return; }
  if (state.mode === 'fight' || state.mode === 'boss') { addFerveur(now, 1); return; }
  if (state.mode === 'chest') { addChestProgress(10); addFerveur(now, 0.5); return; }

  const m = effectiveMetersPerClick();      // 1 → 5 m
  state.stepsToday += m * 10;
  state.totalSteps += m * 10;
  addFerveur(now, 1);
  advanceDistance(m);                       // déclenche les rencontres, s'arrête à la borne
}

function addFerveur(now, base) {
  const dt = now - state.lastClickAt;
  let g = base;
  if (dt >= 120 && dt <= 350) g *= 1.25;
  else if (dt < 80 || dt > 600) g *= 0.5;
  state.ferveur = Math.min(100, state.ferveur + g);
  state.lastClickAt = now;
}

// Boucle
function frame(now) {
  const dt = Math.min(250, now - last);
  last = now;
  acc += dt;
  while (acc >= 50) { engine.tick(50); acc -= 50; }
  render(acc / 50);
  requestAnimationFrame(frame);
}
```

---

## Annexe C — Table de tuning du combo (à valider)

| Paramètre | Valeur proposée | Bornes |
|---|---:|---|
| Gain de ferveur par clic | 1,0 | 0,5–1,5 |
| Bonus de régularité | ×1,25 (120–350 ms) | ×1,0–1,5 |
| Malus spam | ×0,5 (< 80 ms) | ×0,25–0,75 |
| Malus clic isolé | ×0,5 (> 600 ms) | ×0,25–0,75 |
| Décroissance | 5 pts/s après 2 s | 3–8 pts/s |
| Distance de base | 1,0 m | 1,0–1,5 |
| Distance max | 5,0 m | 4,0–6,0 |
| Combo max | ×2,0 | ×1,5–2,5 |
| Frénésie | ×2,0 distance, +25 % VIT | ×1,5–3,0 |
| Durée frénésie | 12 s | 8–15 s |
| Cooldown frénésie | 60 s | 45–90 s |
| Retour de ferveur après frénésie | 50 | 30–60 |
| Plafond de cadence utile | 8 clics/s | 6–10 |

---

## Annexe D — Checklist de suppression Garmin / Santé Connect

À passer au grep sur le build webapp :

```text
Garmin, garmin
Santé Connect, Sante Connect, Health Connect, HealthConnect
READ_STEPS, READ_HEALTH_DATA_IN_BACKGROUND
Personal API, 2FA
synchronisation, synchroniser, resynchroniser, bouton de sync
pas réels, pas du téléphone, montre, téléphone
source de pas, changer de source, première connexion
garmin-config, garmin-diag
```

> Utiliser un grep insensible à la casse (`grep -i`) et vérifier les faux positifs
> (`async` ne doit pas être confondu avec `sync`).

Fichiers à ne pas copier dans `webapp/` :

- `manuel/images/garmin-config.jpg`, `garmin-diag.jpg`, `source_pas.jpg`, `source_sante_connect.jpg`.
- `android/app/src/main/res/drawable/ic_sync.xml` et toute icône de synchronisation.
- Les écrans `SyncDiagnostic.kt`, `GarminSyncWorker.kt`, `HealthConnectSource.kt`, `StepRepository.kt`, `GarminClient.kt`, `GarminRepository.kt`.
- Les textes de `values/strings.xml` liés à la synchronisation, à l'onboarding de source et au diagnostic.

Textes à réécrire :

- Le pitch et le README.
- Le manuel du joueur.
- La page confidentialité.
- Les fiches Play Store / promo (si publiées).
- La meta description de `index.html` (racine) si elle est conservée.

---

## Annexe E — Correspondance des écrans Android → webapp

| Écran Android | Devient dans la webapp |
|---|---|
| Onboarding « source de pas » | **Supprimé** ; onboarding clic / ferveur / camp |
| Réglages « Source de pas » | **Supprimé** |
| Diagnostic de synchronisation | **Supprimé** |
| Tableau de bord | Colonne gauche + barre haute |
| Scène | Colonne centrale (plus grande) |
| Camp | Onglet / overlay |
| Inventaire | Onglet |
| Codex | Onglet |
| Serments | Onglet |
| Exploits | Onglet |
| Stats | Onglet |
| Manuel | Lien externe ou panneau d'aide |
| Écran de fin | Modale plein écran |
| Widget / notifications | **Hors périmètre** |

---

## Conclusion

Le clic est un **bon remplacement** de la marche réelle, à condition de comprendre ce qu'il remplace : **la source de pas**, pas **le moteur de jeu**. Le moteur de La Marche des Âmes est solide, documenté et testé ; il peut être porté presque tel quel. Le clic apporte ce que la marche réelle ne pouvait pas offrir : une interaction immédiate, du game feel, et une raison de rester devant l'écran.

Les trois décisions qui font réussir ou échouer la conversion sont :

1. **Ajouter une couche passive** (compagnons) pour préserver l'idle.
2. **Garder 1 clic = 1 m comme base**, avec des améliorations et un combo borné.
3. **Assumer un rythme de session** (20–30 min, 5–8 sessions pour 100 paliers) plutôt que de simuler des journées de marche.

Avec ces trois décisions, le jeu est viable, cohérent, éthique (sans monétisation ni tracking) et techniquement réaliste. Sans elles, il devient un clicker fatigant qui a perdu son âme.

> « La défaite n'est qu'un détour. Vingt mètres en arrière, l'or coule encore. »
> — Et maintenant, c'est le clic qui fait avancer Kaelen.
