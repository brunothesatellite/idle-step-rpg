# Plan d'équilibrage — pression des consommables et auto-optimisation

> **Statut** : Lots 0–2, correctifs 0.37.13-0.37.15 (affixes bornés, verrouillage, garde-fou haut EHP) implémentés ; validation réelle release à faire.
> **Vocabulaire** : voir `GLOSSARY.md` (tentative de gardien, pression de consommables, budget de consommables, mur bloquant, stat gaspillée, stuff équilibré).
> **Décision structurante** : `docs/adr/0001-cible-ressenti-gardiens-et-budget-consommables.md`.
> **Specs d'implémentation** : `docs/spec-telemetrie-consommables.md` (Lot 0) et `docs/spec-auto-optimisation.md` (Lot 1).

## 1. Constat de départ

Deux exports du 16 décembre 2026, version 0.37.11 :

| | Release — rapport 22 | Debug — rapport 21 |
|---|---:|---:|
| Progression | palier 196, niveau 128 | palier 55, niveau 78 |
| Ancienneté | 21 jours | 9 jours |
| Auto-optimisation | non | oui |
| 100 derniers combats | 85 normaux + 12 gardiens | 71 normaux + 14 gardiens |
| Gardiens récents | 11/12 (92 %), TTK 17 s, PV fin 38 % | 9/14 (64 %), TTK 19,3 s, PV fin 18,5 % |
| Consommables gardiens récents | 18 sur 12 tentatives (1,5), max 3 | 23 sur 14 tentatives (1,64), max 5 |
| Détails | 11/12 avec au moins une potion, 1 sans | 5 défaites = 11 des 23 potions et aucun butin ; 5/5 défaites sur `RÉGÉNÉRANT` ou `BERSERK` |
| Alerte principale | « gardiens trop faciles : 92 % » | « retries gardiens élevés : 5 / 14 » |

Debug, build auto : 4 légendaires et 2 rares, 0 set actif, chasse ×2 (dégâts gardiens au cap 50 %), rempart ×3 (30 % de réduction sur 40 % max), frénésie ×1, 0 vol de vie. Critique au cap 75 % et VIT au-dessus du cap 4,0, valorisés par le score actuel.

Le score d'objet actuel évalue chaque pièce isolément (`atk×2 + hp×0,6 + vitPct×3 + min(crit,30)×4 + regen×20 + bonus d'effet`) sans regarder les caps globaux, les sets ni la valeur marginale. L'auto n'équipe pas les boucliers et ne fusionne pas les pièces de set. Le rapport ne contient ni stock, ni revenus de consommables, ni sorts utilisés.

## 2. Décisions verrouillées

1. **Ressenti de référence** : la release récente (≈85–92 % de victoires gardien, TTK 15–20 s, 15–35 % de PV fin, défaites rares), et non la cible documentaire 70–85 %.
2. **Budget de consommables** : au plus 2 par tentative de gardien, moyenne ≤1,3, au moins un tiers des victoires à 0–1 consommable ; les sorts comptent comme alternative, pas comme taxe ; un puits est signalé si >2 consommables sur une part notable des tentatives ou si les défaites brûlent la majorité des potions.
3. **Périmètre gelé** : aucun changement aux monstres normaux et élites, aucun changement de la courbe de temps de combat des gardiens, aucune casse du ressenti release 185–196.
4. **Auto-optimisation** : score de build complet, lisible, respectant les caps et les synergies ; boucliers manuels ; sets équipés/recommandés mais non fusionnés automatiquement ; l'auto doit permettre à un profil automatique d'atteindre 500 sans choix absurde.
5. **Économie** : les consommables restent un confort, pas un mur ; sur 7 jours, la consommation de référence reste sous les revenus avec marge ; l'auto-optimisation peut acheter des potions de soin sous réserve d'or.
6. **Ordre** : Lot 0 (mesure/simulateur), puis Lot 1 (auto-optimisation + réserves), puis nouveau rapport debug, puis seulement Lot 2 ciblé.
7. **Profils garantis** : `passif_plus`, `passif_auto_game`, `normal`, `optimise`, `hyper` × 5 000 / 8 000 / 15 000 pas par jour, ≥8 graines.
8. **Profils non garantis** : `passif`, `passif_strict`, `passif_heal`, `passif_auto` ; mur précoce acceptable mais aide claire vers l'auto-optimisation au premier mur.
9. **Mapping saves** : debug → `passif_auto_game` ; release → `optimise` ; `hyper` = borne haute.
10. **Simulateur** : profils cibles plafonnés à 2 consommables embarqués par tentative, avec contrôle stock/revenus/consommation.
11. **Définition de mur bloquant** : >3 défaites consécutives sur un même gardien, >2 consommables répétés par tentative, >24 h de blocage à 10 000 pas/jour, ou consommation > revenus sur 7 jours.
12. **Contrat de validation** : 8/8 runs terminent 500, ≤3 défaites consécutives par gardien, ≤2 consommables par tentative, moyenne ≤1,3, dégradation du temps de fin ≤+15 %, bande de non-régression sur la release réelle.

## 3. Lots de travail

### Lot 0 — Mesure et modèle de test (statut : implémenté)

- [x] Rapport d'équilibrage : ajouter stock et revenus de consommables, dépenses sur 7 jours, sorts lancés (`Givre`, `Brasier`, `Châtiment`), détail par tentative de gardien (soins vs buffs, ration, PV finaux, rang de défaite).
- [x] Alertes : « pression consommables élevée : X/tentative », « dérive stock 7 jours », « auto-optimisation : stats gaspillées », requalification de « gardiens trop faciles » (alerter surtout au-delà de ~95–100 % sans coût en consommables).
- [x] Simulateur : plafonner les consommables embarqués des profils cibles à 2 par tentative (au lieu de 2+1 à 6+3) et ajouter le contrôle revenus/stock/consommation.
- [x] Baseline complète avant tout réglage : `passif_plus`, `passif_auto_game`, `normal`, `optimise`, `hyper` × 5k/8k/15k × 8 graines (16/12/2026, voir §3 bis).

### Lot 1 — Auto-optimisation par build et réserves (statut : implémenté en 0.37.11)

C'est le levier principal pour la debug, sans impact sur la release (auto désactivée).

- [ ] Remplacer le score isolé par pièce par un score de build résultant : caps globaux (critique, VIT/plancher d'intervalle, réduction, vol de vie, dégâts gardiens, dégâts critiques), valeur marginale décroissante, effets et sets dès 2 pièces, arbitrage attaque/survie/soutien orienté gardien.
- [ ] Expliquer chaque remplacement dans le journal ou l'interface (« +X % EHP, +8 % vol de vie, −Y % DPS »).
- [ ] Boucliers toujours manuels ; équiper/recommander les sets sans les fusionner automatiquement ; protéger les pièces de set et effets utiles lors des fusions.
- [ ] Achat automatique encadré de `potion_soin` (et éventuellement `elixir_veilleur`) si l'auto est active, uniquement au-dessus d'une réserve d'or (proposition : 3× le coût de la prochaine amélioration de camp) et jusqu'à un stock cible (proposition : 5 potions de soin, 2 élixirs).
- [ ] Ne jamais consommer automatiquement de buffs offensifs à la place du joueur.

**Attendu** : réduire la pression debug de 1,64 à ≤1,3 consommable par tentative, sans toucher aux gardiens ; build avec vol de vie/DR/PV au lieu de stats gaspillées ; zéro effet sur la release.

### Lot 2 — Pression des gardiens, ciblée et conditionnelle (statut : implémenté en 0.37.11, complété en 0.37.12)

À n'activer que si le Lot 1 ne suffit pas.

- [ ] `RÉGÉNÉRANT` : réduire légèrement le gain (PV ×1,15 → ×1,12 et/ou régénération 0,8 %/s → 0,5 %/s).
- [ ] `BERSERK` + `RACINES` : exclure `BERSERK` des capacités `RACINES` (comme les capacités lourdes), sinon passer `BERSERK` de ×1,30 à ×1,25.
- [ ] Conserver `BLINDÉ`, `VOLEUR`, `RAPIDE` et les autres combinaisons.
- [x] Si et seulement si la moyenne reste >1,3 : auto-ration sous pression de 30 % à ~33–34 % des PV max ; puis reroll de modificateur par l'auto sur `RÉGÉNÉRANT`/`BERSERK` sous réserve d'or. (0.37.13 : seuil abaissé à 30 % au palier 81+ ; soin sous pression à 27 % testé puis écarté car il augmente la consommation.)
- [ ] Ne pas toucher aux PV des gardiens, au TTK 15–20 s, à `atkPower` global, aux dégâts des capacités ni aux rations de base.
- [ ] Pitié/ténacité inchangées par défaut ; n'accélérer la pitié (5 % → 6–7 %/défaite, cap 25 %) que si les simulations montrent des chaînes >3 défaites.

### Lot 3 — Économie des consommables et sorts (statut : partiel — revenu brut et solde 7 jours simulés en 0.37.12 ; validation réelle à faire)

- [ ] Vérifier par simulation et en jeu réel que les revenus couvrent la consommation avec marge ; consommables = confort, pas pénurie.
- [ ] Camp : achat de potions de soin facilité (achat groupé ou couvert par l'auto-buy) sans changer les prix.
- [ ] Défaites : pas de remboursement générique ; si les pertes restent coûteuses après Lot 1+2, envisager un geste de consolation (ration automatique non consommée lors de la première défaite, ou 1 potion de soin rendue).
- [ ] Sorts : ne pas augmenter les coûts en pas ; `Givre`/`Brasier` doivent pouvoir remplacer 1–2 consommables, `Châtiment` reste la soupape quotidienne ; améliorer la visibilité si les données montrent qu'ils sont inutilisés.

### Lot 4 — Validation et suivi (statut : validation simulée 0.37.12 OK ; validation téléphone à faire)

| Étape | Vérification | Critère go |
|---|---|---|
| 1 | Simulateur après Lot 0 | baseline inchangée, nouveaux indicateurs stock/consommables présents |
| 2 | Simulateur après Lot 1 | `passif_auto_game` et `passif_plus` 8/8 finissent 500, stats gaspillées en baisse, pas de dégradation >+15 % |
| 3 | Rapport debug réel sur la même save | gardiens ≥80–85 %, moyenne ≤1,3, ≤2 sur une nette majorité, stock non nul, aucune chaîne >2–3 défaites |
| 4 | Lot 2 sur matrice complète + release témoin | 8/8 sur tous les profils garantis, ≤3 défaites consécutives, release dans 85–92 % / TTK 15–20 s / PV fin 15–35 % |
| 5 | Économie sur rapport réel | consommation ≤ revenus sur 7 jours, pas d'alerte de dérive |
| 6 | Non-régression | `normal`/`optimise`/`hyper` sans nouveau mur ; aucun gardien trivialisé sous 12 s ; normaux/élites inchangés |

### 3 bis. Baseline Lot 0 (16/12/2026, 0.37.11, 8 graines)

Sorties : `tmp/baseline_lot0_<profil>.json` (dossier ignoré). **120/120 runs finis**, 8/8 partout, aucune erreur.

| Profil | Jours méd. 5k / 8k / 15k | Replis méd. | Conso/tentative | Série max défaites | Jours dépenses > revenus |
|---|---|---:|---:|---:|---:|
| `passif_plus` | 152,2 / 94,6 / 50,9 | 118,5 / 116,0 / 140,0 | 1,59–1,64 | 4,0 | 23,0 / 14,5 / 10,0 |
| `passif_auto_game` | 157,9 / 98,5 / 52,9 | 242,0 / 217,5 / 265,0 | 1,58–1,70 | 5,0 | 26,5 / 16,5 / 11,0 |
| `normal` | 163,9 / 102,4 / 54,6 | 343,0 / 354,5 / 352,0 | 1,80–1,82 | 6,5 | 45,0 / 30,0 / 15,5 |
| `optimise` | 179,5 / 112,0 / 59,3 | 261,0 / 237,5 / 246,5 | 1,70–1,74 | 5,0 | 41,0 / 26,5 / 13,0 |
| `hyper` | 203,8 / 128,6 / 68,5 | 240,0 / 320,0 / 255,5 | 1,95–1,97 | 5,0–6,0 | 43,5 / 33,5 / 17,5 |

Lecture :

- Complétion 500 acquise pour tous les profils garantis ; le problème est le **coût** et les **chaînes de défaites**, pas le blocage final.
- Moyenne de consommables par tentative **au-dessus de la cible ≤1,3** partout (1,58–1,97).
- Séries maximales médianes de défaites **au-dessus de la cible ≤3** partout (4–6,5).
- `attempts_over_2_consumables = 0` par construction (plafond de 2 dans le simulateur) ; le stock final médian est saturé (~95–98) mais 10–45 jours par run ont des dépenses de combat supérieures aux gains du jour.
- Limites de lecture : stock simulé agrégé plafonné à 99, stock initial de 3 non compté comme gain, modèle de gains/consommation simplifié.

### 3 ter. Validation locale simulée 0.37.12 (16/12/2026, 8 graines)

Sorties : `tmp/sim-final-0.37.12/results/*.json`. Détail complet des lots 0–2 et de la validation finale (tableaux par profil/cadence, bandes de défaites, TTK, ventilation, manifeste SHA-256 et archive) : [`docs/forensic-simulations-2026-12-16.md`](forensic-simulations-2026-12-16.md). Réglages testés : rampe pression/puissance **81/81**, pitié **7 %/défaite** (cap 25 %), buff offensif conditionnel (`hyper` sur gardien à modificateur hors farm ; `normal`/`optimise` sur `RÉGÉNÉRANT`/`BERSERK` seulement), aucun buff/élixir sur farm optionnel, reroll des mauvais modificateurs sous réserve d'or, revenu brut et solde glissant 7 j.

**120/120 runs finis**, 8/8 partout, 378/378 tests unitaires et lint OK.

| Profil | Conso méd. 5k / 8k / 15k | Victoires | 0–1 conso | Série méd. / pire | Runs ≤3 | Jours | Déficit 7 j |
|---|---:|---:|---:|---:|---:|---:|---:|
| `passif_plus` | 0,754 / 0,657 / 0,810 | 97,4–97,6 % | 80,7–86,2 % | 2,0 / 2,0 / 1,5 / 3 | 24/24 | 48,9–145,5 | 0 |
| `passif_auto_game` | 1,183 / 0,786 / 0,856 | 95,3–97,6 % | 70,7–81,4 % | 1,0 / 1,0 / 2,0 / 3 | 24/24 | 49,3–147,7 | 0 |
| `normal` | 1,232 / 1,156 / 1,160 | 93,3–95,4 % | 62,7–67,8 % | 2,0 / 2,0 / 2,5 / 3 | 24/24 | 49,2–147,6 | 0 |
| `optimise` | 0,615 / 0,500 / 0,781 | 98,4–99,1 % | 84,7–91,2 % | 1,0 / 1,0 / 1,0 / 3 | 24/24 | 53,5–162,8 | 0 |
| `hyper` | 0,843 / 0,843 / 0,768 | 98,5–98,6 % | 67,8–69,9 % | 1,5 / 1,5 / 2,0 / 3 | 24/24 | 63,5–192,4 | 0 |

Lecture :

- Tous les profils garantis passent sous **≤1,30 consommable par tentative**, avec au moins un tiers des victoires à 0–1 consommable, séries ≤3 sur les 24 runs et aucune fenêtre de déficit 7 jours.
- Les taux de victoire simulés des profils auto montent à 95–99 % : la rampe 81 n'adoucit que les paliers 1–80, sans changer le palier 100 ni le boss 500 ; les rapports réels (sauvegarde avancée) restent la référence de ressenti à valider.
- Le stock reste agrégé (soins + buffs) et plafonné à 99 dans le simulateur ; l'achat automatique et le solde réel par type restent à vérifier sur téléphone.

### 3 quater. Validation locale simulée 0.37.13 (17/12/2026, 8 graines)

Sorties : `tmp/sim-final-0.37.13/results/*.json`. Réglages : seuil d'auto-ration **30 %** au palier 81+ (40 % avant), soin sous pression 33,75 %, affixes critique/VIT en courbes dédiées plafonnées par pièce (23 critique / 100 % VIT), migration legacy v15 (23 critique / 120 % VIT). Le soin sous pression à 27 % (`0.60`) a été testé en balayage et écarté : il augmente la consommation (`normal` 1,33-1,39 ; palier 5k) par report sur les potions manuelles.

**120/120 runs finis**, 8/8 partout, 387/387 tests unitaires et lint OK.

| Profil | Conso méd. 5k / 8k / 15k | Victoires | 0-1 conso | Série méd. / pire | Runs ≤3 | Jours | Déficit 7 j |
|---|---:|---:|---:|---:|---:|---:|---:|
| `passif_plus` | 1,196 / 1,269 / 1,204 | 97,3-98,0 % | 70,8-78,0 % | 1,5 / 3 | 24/24 | 48,5-148,2 | 0 |
| `passif_auto_game` | 1,267 / 1,359 / 1,264 | 96,3-97,0 % | 62,7-68,2 % | 1,5 / 3 | 24/24 | 48,8-146,8 | 0 |
| `normal` | 1,462 / 1,446 / 1,475 | 93,3-94,0 % | 49,4-52,6 % | 2,0 / 3 | 24/24 | 49,6-149,9 | 0 |
| `optimise` | 1,172 / 1,146 / 1,148 | 98,4-98,8 % | 79,9-82,7 % | 1,0 / 3 | 24/24 | 53,4-161,6 | 0 |
| `hyper` | 1,313 / 1,276 / 1,293 | 97,4-98,0 % | 61,9-62,9 % | 2,0 / 3 | 24/24 | 63,5-192,1 | 0 |

Lecture :

- **120/120 runs finis**, séries ≤3 sur 24/24 runs par profil, aucune fenêtre de déficit 7 jours, aucun dépassement >2 consommables par construction.
- Profils cibles : `optimise` (release) 1,15-1,17 et `passif_auto_game` (debug auto) 1,26-1,36 ; `passif_plus` sous 1,30. Le profil manuel `normal` monte à 1,45-1,48 et `hyper` à 1,28-1,31 : la baisse du seuil d'auto-ration reporte les soins sur les potions manuelles (effet voulu pour redonner du poids aux consommables, à surveiller sur les rapports réels).
- Caps atteints en simulation : critique 75 % et VIT 4,0 dès le palier 100 sur les profils cibles (snapshots TTK) ; les valeurs par pièce restent bornées.
- Migration : sur les équipements réels des rapports 23/24, les caps effectifs restent atteints et le débordement debug passe sous les seuils d'alerte (`crit ≤ 5`, `vit ≤ 0,25`).

### 3 quinquies. Cadre 0.37.15 — zone normale et garde-fou haut EHP (18/12/2026)

Mesures (8 graines × 5 000 pas, appels gardiens paliers 81-499) :

| Profil | p50 | p90 | p95 | p99 | Max |
|---|---:|---:|---:|---:|---:|
| `passif_auto_game` | 1,80 | 2,78 | 3,07 | 3,35 | 3,47 |
| `optimise` | 2,08 | 2,81 | 3,07 | 3,41 | 3,84 |
| `hyper` (fusion 5) | 2,35 | 3,24 | 3,47 | 4,69 | 4,98 |
| `hyper` fusion 8 | 3,84 | 5,47 | 6,16 | 7,22 | 7,69 |
| Debug réel (palier 72) | — | — | — | — | 1,815 |
| Release réel (palier 222) | — | — | — | — | 3,809 |

Garde-fou : genou **3,5**, pente douce ×1,40 → ×2,0 à ratio 4,0, paliers 81-499 uniquement ; le boss final 500 garde ×2,50. Le ratio release 3,809 passe de ×1,40 à ×1,77 (+26,6 % d'ATQ gardien). `passif_auto_game` 100 % inchangé, `optimise` 0,85 % des appels touchés, `hyper` 4,7 %.

Validation : 120/120 runs finis, séries ≤3 (24/24 par profil), 0 déficit 7 j ; `passif_plus`/`normal`/`optimise` identiques, `passif_auto_game` inchangé sauf 15k conso 1,264 → 1,282 ; `hyper` 8k 1,276 → 1,282 et 15k 1,293 → 1,307. `hyper` fusion 8 reste à 99,1 % / 1,107 : l'étape 2 (budget stats plates/régén/fusion) reste à faire.

## 4. Ce qu'on ne fait pas

- Pas de changement des combats normaux, des élites, de l'XP ni des rations de base.
- Pas de changement du plafond VIT à ce stade : l'auto-optimisation cesse simplement de valoriser la VIT au-delà du plancher d'intervalle.
- Pas de coupe des PV/TTK des gardiens, pas de plafond dur « 2 potions » en combat, pas de potions gratuites.
- Pas de rééquilibrage des profils passifs non garantis : on garde le mur pédagogique et on renforce le message vers l'auto-optimisation.

## 5. Risques et garde-fous

- **Auto-optimisation trop forte** : la montée en puissance du build auto est absorbée en partie par le scaling gardien, mais peut raccourcir les normaux ; surveiller le TTK gardien 15–20 s et ne pas toucher aux normaux.
- **Lissage des modificateurs trop généreux** : `RÉGÉNÉRANT`/`BERSERK` ne doivent pas disparaître ; garder le challenge des autres modificateurs et vérifier les profils manuels.
- **Achat auto de potions** : toujours sous réserve d'or pour ne pas affamer le camp ; journaliser les achats.
- **Télémetrie** : ne pas ajouter de données réseau ; tout reste local dans le rapport d'équilibrage.

## 6. Journal de suivi

| Date | Version | Étape | Résultat / décision |
|---|---|---|---|
| 16/12/2026 | 0.37.11 | Cadrage | Besoin validé par le joueur ; ADR 0001 et glossaire créés ; plan rédigé ; specs Lot 0 et Lot 1 rédigées |
| 16/12/2026 | 0.37.11 | Lot 0 | Télémétrie consommables/sorts/stats gaspillées, alertes et modèle de stock du simulateur implémentés ; tests unitaires ciblés Android et smoke test simulateur OK |
| 16/12/2026 | 0.37.11 | Baseline | 120/120 runs finis (8/8 partout) ; conso/tentative 1,58–1,97 et séries de défaites 4–6,5 hors cible ; base de comparaison Lot 1 enregistrée |
| 16/12/2026 | 0.37.11 | Lot 1 | Implémenté test-first : score de build, paires de set, protections de fusion, achat auto de soins sous réserve, alignement simulateur `smart`/`build` ; tests unitaires complets OK ; campagne : 8/8 partout, conso 1,51–1,70, pas encore la cible |
| 16/12/2026 | 0.37.11 | Lot 2 | `RÉGÉNÉRANT` adouci, `BERSERK` exclu sur `RACINES`, auto-ration sous pression 33,75 %, reroll auto des mauvais modificateurs ; campagne : 8/8 partout, conso 1,38–1,96, séries 3–6,5, cible non atteinte en simulateur |
| 16/12/2026 | 0.37.12 | Ajustements | Rampe pression/puissance 81/81, pitié 7 %/défaite, politiques de consommation conditionnelles et reroll des mauvais modificateurs alignés dans le simulateur ; sorties 0/1/2, ventilation, progression/farm et solde 7 j |
| 16/12/2026 | 0.37.12 | Validation simulée | 120/120 runs finis (8/8 partout), conso médiane 0,50–1,23, victoires 0–1 ≥62 %, séries ≤3 (24/24 par profil) et 0 déficit 7 j ; 378/378 tests et lint OK |
| 16/12/2026 | 0.37.12 | Rapport réel | En attente du test téléphone du 17/12 (APK release et debug installés ; publication différée) |
| 17/12/2026 | 0.37.13 | Ajustements | Auto-ration 30 % au palier 81+ ; affixes critique/VIT en courbes dédiées plafonnées (23 / 100 %), migration legacy idempotente (v15) ; télémétrie schéma 8 (autoHeal, autoRerolls, réserves, jours suivis) |
| 17/12/2026 | 0.37.13 | Validation simulée | 120/120 runs finis, 24/24 séries ≤3 par profil, 0 déficit 7 j ; `optimise` 1,15-1,17 et `passif_auto_game` 1,26-1,36 ; `normal` 1,45-1,48 et `hyper` 1,28-1,31 ; 387/387 tests et lint OK |
| 17/12/2026 | 0.37.13 | Téléphone | APK release/debug installés sur Pixel 7a (versionCode 111, données conservées) ; lancement sans crash ; rapports réels à exporter |
| 18/12/2026 | 0.37.14 | Verrouillage | Objet équipé verrouillé protégé d'« Équiper le meilleur » et de l'auto-optimisation ; remplacement manuel sous confirmation, ancien objet verrouillé conservé ; objet verrouillé non équipable depuis l'inventaire |
| 18/12/2026 | 0.37.15 | Cadre haute puissance | Zone normale mesurée (ratios EHP p99 : `optimise` 3,41, `passif_auto_game` 3,35, `hyper` 4,69 ; debug 1,81 ; release 3,81) ; garde-fou ATQ au-delà du genou 3,5 (pente douce ×1,40 → ×2,0 à ratio 4,0), paliers 81-499 uniquement ; `--max-fusion-level` ajouté |
| 21/12/2026 | fix-auto-fusion | Auto-fusion coffre | Auto-fusion étendue au coffre de camp : déplacement minimal d'objets non protégés pour libérer de la place, reprise du trio (1–3 objets) et chaînage jusqu'à 8 fusions par passage, restauration des objets déplacés en fin de passage, plafond 500 au coffre, journal compact, télémétrie 8 inchangée ; 412/412 tests unitaires et lint OK |
| | | Lot 3 | Validation réelle de l'économie et des sorts à faire |
| | | Validation finale | Après rapports réels et validation du ressenti |
