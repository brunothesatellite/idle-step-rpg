# Plan d'équilibrage — pression des consommables et auto-optimisation

> **Statut** : proposé, validé sur le besoin le 16 décembre 2026 (version 0.37.11). Aucun code modifié.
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
- [ ] Baseline complète avant tout réglage : lancer `passif_plus`, `passif_auto_game`, `normal`, `optimise`, `hyper` × 5k/8k/15k × ≥8 graines (outils et sorties prêts).

### Lot 1 — Auto-optimisation par build et réserves (statut : à faire)

C'est le levier principal pour la debug, sans impact sur la release (auto désactivée).

- [ ] Remplacer le score isolé par pièce par un score de build résultant : caps globaux (critique, VIT/plancher d'intervalle, réduction, vol de vie, dégâts gardiens, dégâts critiques), valeur marginale décroissante, effets et sets dès 2 pièces, arbitrage attaque/survie/soutien orienté gardien.
- [ ] Expliquer chaque remplacement dans le journal ou l'interface (« +X % EHP, +8 % vol de vie, −Y % DPS »).
- [ ] Boucliers toujours manuels ; équiper/recommander les sets sans les fusionner automatiquement ; protéger les pièces de set et effets utiles lors des fusions.
- [ ] Achat automatique encadré de `potion_soin` (et éventuellement `elixir_veilleur`) si l'auto est active, uniquement au-dessus d'une réserve d'or (proposition : 3× le coût de la prochaine amélioration de camp) et jusqu'à un stock cible (proposition : 5 potions de soin, 2 élixirs).
- [ ] Ne jamais consommer automatiquement de buffs offensifs à la place du joueur.

**Attendu** : réduire la pression debug de 1,64 à ≤1,3 consommable par tentative, sans toucher aux gardiens ; build avec vol de vie/DR/PV au lieu de stats gaspillées ; zéro effet sur la release.

### Lot 2 — Pression des gardiens, ciblée et conditionnelle (statut : après nouveau rapport debug)

À n'activer que si le Lot 1 ne suffit pas.

- [ ] `RÉGÉNÉRANT` : réduire légèrement le gain (PV ×1,15 → ×1,12 et/ou régénération 0,8 %/s → 0,5 %/s).
- [ ] `BERSERK` + `RACINES` : exclure `BERSERK` des capacités `RACINES` (comme les capacités lourdes), sinon passer `BERSERK` de ×1,30 à ×1,25.
- [ ] Conserver `BLINDÉ`, `VOLEUR`, `RAPIDE` et les autres combinaisons.
- [ ] Si et seulement si la moyenne reste >1,3 : auto-ration sous pression de 30 % à ~33–34 % des PV max ; puis reroll de modificateur par l'auto sur `RÉGÉNÉRANT`/`BERSERK` sous réserve d'or.
- [ ] Ne pas toucher aux PV des gardiens, au TTK 15–20 s, à `atkPower` global, aux dégâts des capacités ni aux rations de base.
- [ ] Pitié/ténacité inchangées par défaut ; n'accélérer la pitié (5 % → 6–7 %/défaite, cap 25 %) que si les simulations montrent des chaînes >3 défaites.

### Lot 3 — Économie des consommables et sorts (statut : à faire)

- [ ] Vérifier par simulation et en jeu réel que les revenus couvrent la consommation avec marge ; consommables = confort, pas pénurie.
- [ ] Camp : achat de potions de soin facilité (achat groupé ou couvert par l'auto-buy) sans changer les prix.
- [ ] Défaites : pas de remboursement générique ; si les pertes restent coûteuses après Lot 1+2, envisager un geste de consolation (ration automatique non consommée lors de la première défaite, ou 1 potion de soin rendue).
- [ ] Sorts : ne pas augmenter les coûts en pas ; `Givre`/`Brasier` doivent pouvoir remplacer 1–2 consommables, `Châtiment` reste la soupape quotidienne ; améliorer la visibilité si les données montrent qu'ils sont inutilisés.

### Lot 4 — Validation et suivi (statut : à faire)

| Étape | Vérification | Critère go |
|---|---|---|
| 1 | Simulateur après Lot 0 | baseline inchangée, nouveaux indicateurs stock/consommables présents |
| 2 | Simulateur après Lot 1 | `passif_auto_game` et `passif_plus` 8/8 finissent 500, stats gaspillées en baisse, pas de dégradation >+15 % |
| 3 | Rapport debug réel sur la même save | gardiens ≥80–85 %, moyenne ≤1,3, ≤2 sur une nette majorité, stock non nul, aucune chaîne >2–3 défaites |
| 4 | Lot 2 sur matrice complète + release témoin | 8/8 sur tous les profils garantis, ≤3 défaites consécutives, release dans 85–92 % / TTK 15–20 s / PV fin 15–35 % |
| 5 | Économie sur rapport réel | consommation ≤ revenus sur 7 jours, pas d'alerte de dérive |
| 6 | Non-régression | `normal`/`optimise`/`hyper` sans nouveau mur ; aucun gardien trivialisé sous 12 s ; normaux/élites inchangés |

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
| | | Lot 1 | |
| | | Rapport debug | |
| | | Lot 2 | |
| | | Lot 3 | |
| | | Validation finale | |
