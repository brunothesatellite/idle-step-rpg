# Analyse 900 → 1 000 pas par palier

> Comparaison des paliers de 90 m (900 pas) et 100 m (1 000 pas).
> 10 décembre 2026 · 500 paliers · 5 graines par couple profil × rythme.

## 1. Méthode

- Simulateur : `tools/equilibrage/progression_sim_500.py`.
- L'ancien palier se rejoue avec `--gate-meters 90`, le nouveau est le défaut
  (`Balance.Target.GATE_METERS = 100`).
- Profils : `normal`, `optimise`, `hyper`.
- Rythmes : 8 000 et 15 000 pas/jour.
- Médianes sur 5 graines. Les 30 runs terminent le palier 500 dans les deux cas.
- Commande type :

```bash
python tools/equilibrage/progression_sim_500.py --seeds 5 \
  --profiles normal,optimise,hyper --steps 8000,15000 --out prog1000.json
python tools/equilibrage/progression_sim_500.py --seeds 5 \
  --profiles normal,optimise,hyper --steps 8000,15000 \
  --gate-meters 90 --out prog900.json
```

## 2. Vérification du palier

Sur le profil passif (sans farm ni coffre), les premiers paliers valent
exactement 1 000 pas, contre 900 pas avant :

| Palier | 900 pas | 1 000 pas |
|---|---:|---:|
| 1 | 900 | 1 000 |
| 2 | 900 | 1 000 |
| 3 | 1 300 (replis) | 1 000 |

Le segment 90→100 m ajoute un neuvième combat normal (`hard`) puis le portail.

## 3. Résultats

| Profil | Pas/j | Jours 900 | Jours 1 000 | Δ jours | Δ % | Replis 900 → 1 000 |
|---|---:|---:|---:|---:|---:|---:|
| Normal | 8 000 | 98,4 | 110,4 | +12,0 | +12,2 % | 513 → 595 (+16,0 %) |
| Normal | 15 000 | 53,1 | 58,5 | +5,4 | +10,2 % | 533 → 620 (+16,3 %) |
| Optimisé | 8 000 | 99,1 | 108,2 | +9,1 | +9,2 % | 213 → 171 (−19,7 %) |
| Optimisé | 15 000 | 54,8 | 59,6 | +4,8 | +8,8 % | 351 → 274 (−21,9 %) |
| Hyper-optimisé | 8 000 | 114,7 | 123,2 | +8,5 | +7,4 % | 218 → 168 (−22,9 %) |
| Hyper-optimisé | 15 000 | 60,0 | 67,6 | +7,6 | +12,7 % | 201 → 196 (−2,5 %) |

| Indicateur (médiane) | 900 pas | 1 000 pas | Écart |
|---|---:|---:|---:|
| Pas totaux / run | 784 650 – 915 050 | 862 450 – 1 012 800 | +7,5 % à +12,7 % |
| Combats normaux | 4 158 – 5 097 | 4 714 – 5 693 | +10 % à +13 % |
| Coffres | 763 – 933 | 868 – 1 013 | +9 % à +15 % |
| Or gagné | 124 – 160 M | 131 – 168 M | +4,4 % à +5,4 % |
| Tentatives de gardien | 698 – 941 | 691 – 939 | stable ou en baisse |
| Farms de gardien | 62 – 152 | 61 – 153 | quasi inchangé |
| Farms pré-boss | 10 – 35 | 5 – 30 | en baisse |
| TTK gardien final (hyper) | 12,9 s | 15,9 s | allongement ponctuel |

## 4. Lecture

1. Le calendrier s'allonge de **7 à 13 %** : +5 à +12 jours à 8 000 pas/j,
   +5 à +8 jours à 15 000 pas/j. C'est cohérent avec les +11,1 % de pas
   théoriques (450 000 → 500 000 pour 500 paliers), atténués ou aggravés par
   les combats et les replis.
2. Le neuvième combat à 90 m est un **second combat `hard`** avant le gardien.
   Il rapporte +12,5 % d'XP/or/butin par palier, mais il pénalise le profil
   `normal` (+16 % de replis) alors qu'il aide les profils prudents
   (−20 % de replis à 8 000 pas/j).
3. Le nombre de gardiens par pas baisse d'environ 10 %, sans changer le nombre
   de gardiens par palier ; les tentatives restent stables ou baissent avec
   moins de replis.
4. Le niveau final ne bouge presque pas (+0 à +2) : la courbe d'XP absorbe
   les combats supplémentaires.
5. Le palier de 1 000 pas aligne enfin le jeu sur l'affichage « 500 000 pas »
   pour les 500 paliers.

## 5. Décision

Option A retenue : **accepter l'allongement d'environ 10 %** à budget de pas
constant. Le palier est porté à 100 m et 1 000 pas. Aucune compensation de
récompenses n'est appliquée. Le profil `normal` est à surveiller : si ses replis
deviennent gênants en playtest, adoucir le tier du combat de 90 m avant de
toucher aux récompenses globales.

## 6. Limites

- 5 graines, trois profils actifs ; le profil passif strict n'atteint pas 500.
- Portail auto-engagé dans la simulation, sorts à coût de pas non modélisés.
- Les chiffres servent à l'arbitrage de design, pas de garantie joueur.
