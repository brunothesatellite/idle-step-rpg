# La Marche des Âmes — reste à faire

> **Mise à jour 0.34** : le pack Gardiens 2.0, la rampe pression/puissance
> 1 → 51 et les cooldowns de potions sont livrés. Les rappels « gardiens »
> ci-dessous datent de la v0.21.2 ; la référence actuelle est
> [`plan-equilibrage-gardiens.md`](plan-equilibrage-gardiens.md) et
> [`règles.md`](règles.md).

> **État au 04/12/2026 — v0.29.1** (`versionCode 80`, branche `main`).
> Le paper doll par objet est implémenté : voir la **section 0**.
> Le backlog des sections 1 à 9 date de v0.21.2 et reste à reprendre après
> validation du chantier paper doll.
>
> Rappels : absence = **30 % des pas du jour** (réglable), **4 min simulées** ;
> suite unitaire verte ; lint complet à repasser avant release.
> Équilibrage : [`plan-equilibrage.md`](plan-equilibrage.md), [`equilibrage.md`](equilibrage.md)
> et [`validation-equilibrage.md`](validation-equilibrage.md).
> Localisation : [`langue.md`](langue.md).

Légende effort : **S** < 1 h · **M** 1–3 h · **L** 3–8 h · **XL** plusieurs jours.

---

## 0. Paper doll par objet — état au 04/12/2026

### Livré

- **315 sprites portables** générés par objet et rareté dans
  `android/app/src/main/assets/hero/items/` (clé `nom_icône_slot_rareté`).
- **Rendu par objet** activé dans `HeroLook.kt` ; l'ancien rendu à couches
  génériques est conservé derrière `USE_LEGACY_PAPER_DOLL` (actuellement `false`).
  Passer le drapeau à `true` réactive l'ancien paper doll sans redéploiement.
- **Widget** : il utilise les nouveaux sprites et n'est redessiné que lorsque le
  visuel de l'équipement change (signature basée sur le sprite réel).
- **Persistance** : la sauvegarde d'un changement d'équipement ne dépend plus
  uniquement du sprite ; une empreinte de l'identité et des statistiques est
  utilisée, même quand deux objets se ressemblent visuellement.
- **Robustesse** : couche transparente si un sprite manque, repli pantalon si
  le corps est absent, normalisation des doublons de slot au chargement.
- **Validation** : `tools/check_hero_items.py` vérifie les 315 sprites en CI ;
  `HeroLookTest` couvre l'ordre des couches, les gants, le bouclier, le corps
  vide, le talisman et l'empreinte de persistance.
- **Équipement manuel protégé** : les slots équipés à la main sont mémorisés
  (`manualEquipSlots`) et l'auto-optimisation ne les remplace plus.
  « Équiper le meilleur » et la réactivation de l'auto-optimisation remettent
  l'optimisation en charge de tous les slots.
- **Correctif de concurrence** dans `GameRepository` : un tick pouvait écraser
  un changement d'équipement ; les mutations lisent désormais l'état sous le
  mutex. Sauvegarde immédiate après changement d'équipement.
- **Guide** : annexe « Équipement » ajoutée après le Codex en FR et EN, avec la
  planche complète et la colonne renommée **0.29.1**.
- **Tests** : suite unitaire verte, dont un test dédié à l'exemption des slots
  équipés manuellement.
- **APK debug** installé sur le téléphone (`com.brunothesatellite.idlesteprpg.debug`).

Commits de référence : `136616d` (paper doll + annexe), `51541dc` (équipement
manuel, widget, concurrence).

### Reste à faire

1. **Validation téléphone (priorité)** : avec l'auto-optimisation active,
   équiper successivement chaque slot et vérifier que le paper doll et le
   widget changent immédiatement, puis que le choix survit à un redémarrage.
2. **Guide en ligne** : contrôler l'annexe sur
   <https://brunothesatellite.github.io/idle-step-rpg/guide-complet/> et la
   version EN après déploiement Pages ; vérifier l'iframe sur mobile.
   Si l'iframe est trop limitante, intégrer la planche directement dans le guide.
3. **Release** : construire l'AAB/APK release, incrémenter `versionCode` et
   `versionName`, rédiger les notes, taguer et publier. Les AAB v0.29.0 et
   v0.29.1 non suivis à la racine sont à archiver ou supprimer.
4. **UX auto-optimisation** : vérifier que l'exemption des slots manuels est
   compréhensible ; ajouter une mention dans les réglages si nécessaire.
5. **Qualité** : lint complet et, si le temps le permet, test UI du changement
   d'équipement et du widget.
6. **Nettoyage** : conserver `paper-doll-wip/` (scripts et maquettes) ; les
   anciens assets génériques restent utiles au rendu legacy.
7. **Arme à deux mains + bouclier (backlog)** : l'équipement autorise encore
   les deux ; le paper doll masque les gants avec une arme à deux mains mais
   affiche quand même le bouclier. Cas visuel à traiter plus tard, sans bloquer
   la validation du nouveau set.

---

## 1. Priorité immédiate

| # | Sujet | Détail | Effort |
|---|---|---|---|
| 1 | **Playtest 0.21.2** | Fiche : [`playtest-0.21.2.md`](playtest-0.21.2.md). Vérifier l'écran de fin, l'export HTML, les gardiens 36/50/75/100, la pitié et les potions à risque. | 7–14 j |
| 2 | **Release publiée** | `v0.21.2` sur GitHub avec APK + AAB ; APK release et debug installés sur le téléphone. | fait |

---

## 2. Équilibrage

### Livré — lots 1 à 10 (0.20.1 → 0.21.0), lot 5 calibré (0.21.1)

- **XP** : `1,09^niveau`, récompenses linéaires par palier, rattrapage ×1,25.
- **Objets** : butin ×1 à ×6, raretés cibles, upgrades additifs +4 % (20 niveaux max), caps VIT/effets, fusion 90 %.
- **Camp et sets** : bonus en pourcentage, coût indexé sur le palier, plafond 30 niveaux.
- **Rations** : cap 30, revenus renforcés, auto-ration 40 %/45 %, repos gratuit 2×20 %, farm +10 % PV, farm de gardien +1 éclat/+1 ration (5/jour).
- **Gardiens** : niveau palier +1, bouclier 35 %/3 s/8 s, phase 2 télégraphiée, enrage 25 s (+15 %/5 s, cap 60 %), pitié −1 %/défaite (cap −3 %), portail à 100 m.
- **Butin** : rare garanti tous les 5 kills, set tous les 10 gardiens, 1 non identifié sur 10 maximum.
- **Biomes** : budget de menace, RAPIDE/BERSERK exclus avec les capacités lourdes.
- **Fin de jeu** : Trône brisé +15 % → +35 %, gardiens renforcés, boss final et fin unique au palier 100, mode sans fin, télémétrie locale.
- **Correctif 0.20.10** : minimum d'intervalle d'attaque **180 ms** enfin branché (le code utilisait 300 ms, ce qui rendait la VIT inutile au-delà de ~2,4) ; `GATE_METERS` dédupliqué.
- **Écran de fin 0.21.0 (lot 10)** : diorama avec la statue réelle, l'aura dorée et le gardien déchu ; dossier du héros, progression, télémétrie, gardiens 81–100, économie, équipement, collections et jalons ; **export HTML** autonome avec la fonte pixel embarquée. Aperçu debug dans les réglages.

### Reste

- **Porte A** : franchie. La courbe `code` reproduit `makeMob`/`makeBoss` (biome, bouclier, enrage, pitié, capacités, modificateurs, Trône brisé).
- **Porte D** : `reference` 44–60 % et TTK 16–20 s aux paliers 36/50/75/100. Pitié (−3 % max) et potions à risque arbitrées en 0.21.2 (56–79 %, jamais 100 %). Écarts connus : `under` 0–37 %, `reference_high` 100 % (sur-stuff assumé).
- **Portes E/F** : playtest 7 jours (Phase A), puis 14 jours (Phase B) avec journal quotidien.
- Aucune famine ni dead-end : vérifier depuis 0 ration/0 éclat sur plusieurs jours.

---

## 3. Robustesse et qualité

| # | Sujet | État / détail | Effort |
|---|---|---|---|
| P0-1 | Préavis de coffre | Fenêtre 3 h, worker 2 h, test unitaire. À observer en réel. | S |
| P0-2 | Fuseau / heure d'été | `ensureDay` ignore une date antérieure (testé). Vérification manuelle restante. | S |
| P0-3 | Migrations explicites | v7 en place. N'écrire une migration que lors d'un vrai changement de schéma. | M |
| P0-4 | Tests UI | 7 tests existants (coffre, onboarding, consommables, spécial, identification, fusion). Étendre au camp, à la forge, à l'absence, aux réglages, à l'import. | M |
| P0-5 | Crash local | Pas de journal de crash exportable. | M |
| P0-6 | Chaîne de build | Gradle 8.11.1 ne fonctionne qu'avec un JDK 17/21. Avec le JDK 24/25 par défaut, `testGithubDebugUnitTest` échoue (`Type T not present`). Utiliser le JBR 21 (`~/.jdks/jbr-21.0.11`) ou monter Gradle/AGP/Kotlin. | S |

---

## 4. Produit et contenu

### 4.1 Inventaire

| Sujet | Détail | Effort |
|---|---|---|
| Sélection multiple | Vente/démontage en lot ; aujourd'hui objet par objet. | M |
| Meilleure alternative | Comparer à la meilleure pièce du sac, pas seulement à l'objet équipé. | M |
| Loadouts | Ensembles favoris et changement rapide. | L |
| Seuil de vente auto | Vendre les communs sous un niveau donné. | S |
| Recherche dans le coffre | Pas de recherche ni de filtre. | S |

### 4.2 Combat et rencontres

| Sujet | Détail | Effort |
|---|---|---|
| Fréquence des rencontres | Cooldown pour éviter les répétitions rapprochées. | S |
| Télégraphe du gardien | Annoncer l'attaque spéciale avant impact. | M |
| Troisième phase de gardien | Ajouter une phase et l'équilibrer. | L |
| Animations de combat | Victoire/défaite, butin qui vole, soin de vampirisme, dégâts réduits. | L |
| Modificateurs supplémentaires | Invocateur, bouclier, etc. | M |

### 4.3 Contenu et endgame

| Sujet | Détail | Effort |
|---|---|---|
| Écran de fin enrichi (lot 10) | Livré en 0.21.0 ; à valider visuellement sur téléphone via l'aperçu debug. | S |
| Succès et statistiques de vie | Compteurs existants, pas d'écran dédié. | L |
| Serments hebdomadaires | Journaliers uniquement ; ajouter séries et reroll. | M |
| Économie de fin de jeu | Puits d'or, coûts d'artisanat, plafonds. | L |
| Transitions de biome | Décors/météo existants ; transitions animées à faire. | M |
| Tutoriel contextuel | Aides des 10 premiers mètres, premier combat, premier coffre, premier gardien. | M |

---

## 5. Localisation — livrée, maintenance

- **FR/EN** : interface, journal, Codex, notifications, widget, mise à jour, manuel et contenus dynamiques.
- **Manuel** : 36 captures EN + sélecteur FR/EN ; manuel en ligne en 0.20.0.
- **Kit Play EN** : 5 captures, textes, feature graphic, notes.
- **Promo EN** : pitch et captures.

Restant :

| Sujet | Détail | Effort |
|---|---|---|
| Captures Play FR | À refaire sur la version actuelle (backlog). | M |
| Captures manuel FR | À rafraîchir après les évolutions UI. | M |
| Dates EN | Choix en-US `mm/dd/yyyy` assumé ; à réévaluer si besoin. | S |
| Pluriels | `(s)` conservé ; passer à `<plurals>` si nécessaire. | M |
| Widget | Validé visuellement FR/EN ; à revérifier après chaque évolution. | S |

---

## 6. Technique

| Sujet | État / détail | Effort |
|---|---|---|
| Room | Non fait ; JSON versionné + `.bak`. Décision à prendre. | XL |
| R8 / minification | Désactivés ; activer, tester kotlinx.serialization, fournir `mapping.txt`. | M |
| Gradle | Wrapper 8.11.1 en fin de support et limité au JDK 21 ; monter Gradle/AGP/Kotlin et rebuild. | M |
| Tests Garmin | 401, 403, 429, vide, JSON invalide, coupure réseau, fuseau. | M |
| Lint / dette Kotlin | Pas de ktlint/detekt ; warnings Canvas à traiter. | M |
| Performance | 10 Hz de recomposition, deep copies, sauvegardes JSON ; profiler. | M |
| WorkManager | Sync + maintenance ; ajouter coffres, backoff, intervalles adaptatifs. | M |
| Sécurité | Vérifier les exports, `FLAG_SECURE`, captures. | S |
| Sauvegarde | Export/import + aperçu + `.bak` ; rotation horodatée à ajouter. | M |
| Accessibilité | Audit TalkBack, contrastes, focus, taille 200 %. | L |
| Grands écrans | Pas de layout tablette/paysage. | L |
| Play Store | Kit EN prêt ; AAB 0.21.2 et captures FR à faire. | M |
| Mise à jour in-app | Livrée ; vérification périodique en arrière-plan à ajouter. | S |
| APK GitHub slim + pack musique | Proposition de conception : [`github-music-pack.md`](github-music-pack.md). Non implémenté ; backlog. | XL |

---

## 7. Documentation

| Sujet | État |
|---|---|
| README bilingue | À jour (0.21.2, FR puis EN) |
| Manuel FR/EN | Généré au build (0.21.2), en ligne 0.20.0 |
| `langue.md` | État i18n finalisé |
| `plan-equilibrage.md` | Lots 0-10 livrés ; lot 5 calibré |
| `equilibrage.md` | Analyse + cibles 1 → 100 (base 0.20.9) |
| `validation-equilibrage.md` | Plan de validation et portes A–F |
| `ecran-fin-v2.html` | Base visuelle validée du lot 10 (implémentée en 0.21.0) |
| `CHANGELOG.md` | v0.21.2 ajouté |
| `playtest-0.21.2.md` | Fiche de suivi du playtest (journal, exports, critères) |
| `release-notes-v0.21.2.md` | Notes de la release GitHub v0.21.2 |
| Spécification vs écarts | À resynchroniser |
| Guide de récupération | À compléter (clé perdue, téléphone changé, sauvegarde corrompue) |

---

## 8. Ordre recommandé

1. **Playtest 0.21.2** : suivre [`playtest-0.21.2.md`](playtest-0.21.2.md), exports J+3/J+7/J+14.
2. **Bilan porte E** : 7 jours, puis décision pour les 14 jours (porte F).
3. **Qualité** : tests UI, R8, Gradle/JDK, perf, accessibilité.
4. **Backlog produit** : inventaire, combat, endgame, tutoriel.
5. **Localisation** : captures FR Play/manuel, décisions dates/pluriels.

---

## 9. Critères d'acceptation transverses

- Aucun pas compté deux fois, même après changement de fuseau ou réimport.
- Toute action destructive demande confirmation.
- Toute erreur réseau a une action de sortie (réessayer, remplacer la clé, plus tard).
- L'app reste utilisable hors ligne et sans clé Garmin.
- Aucune notification si l'utilisateur les a désactivées.
- Aucune régression des données lors d'une mise à jour d'APK.
- Tests verts (**151 unitaires**, 7 UI existants) et lint OK avant chaque release.
- FR et EN restent cohérents : aucune chaîne française résiduelle en mode EN.
- Un gardien ne doit jamais tomber en 2-3 coups ; les potions accélèrent sans garantir la victoire.
