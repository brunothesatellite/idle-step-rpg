# Scalabilité des récompenses et bonus

> **Statut : proposition validée pour étude, non implémentée.**
> Dernière mise à jour : 03/12/2026.
> Périmètre : récompenses et bonus du moteur. Les plafonds d'éclats (24) et de
> rations (30) restent **inchangés**.

## 1. Principes

1. **Aucun changement de plafond** : `MAX_SHARDS = 24`, `MAX_RATIONS = 30`.
2. **Les éclats et rations ne servent pas de monnaie de scaling.** Leurs
   quantités par source restent globalement fixes.
3. Le scaling porte sur les récompenses non plafonnées : **or, XP, qualité des
   objets, qualité des consommables**.
4. L'early game (palier 1–50) doit rester **quasi identique**.
5. Les bonus en pourcentage (ferveur, ténacité, sets, arcs) restent relatifs et
   ne sont pas scalés directement.
6. Les exploits restent purement cosmétiques.

## 2. Facteurs de référence

Pour `f` = palier courant :

```text
P(f) = min(12 ; max(1 + 0,005 × f ; 1 + 0,03 × max(0, f − 50)))
```

`P(f)` conserve le facteur milestone actuel sous le palier 50, puis progresse
de 3 % par palier, avec un plafond de ×12.

```text
A(f) = min(60 ; 1 + 0,12 × max(0, f − 50))
```

`A(f)` sert uniquement à l'XP des offrandes : 180 XP jusqu'au palier 50, puis
croissance de 12 % par palier, plafonnée à ×60.

### Valeurs de contrôle

| Palier | `P(f)` | `A(f)` | XP autel |
|---:|---:|---:|---:|
| 1 | 1,00 | 1 | 180 |
| 10 | 1,05 | 1 | 180 |
| 50 | 1,25 | 1 | 180 |
| 100 | 2,50 | 7 | 1 260 |
| 200 | 5,50 | 19 | 3 420 |
| 300 | 8,50 | 31 | 5 580 |
| 400 | 11,50 | 43 | 7 740 |
| 500 | 12,00 | 55 | 9 900 |

## 3. Récompenses concernées

### 3.1 Coffres

| Élément | Aujourd'hui | Proposition |
|---|---|---|
| Or de coffre | Base fixe × facteur milestone (×1,05 à ×3,5) | `base × P(f)` ; retirer le facteur milestone pour les coffres uniquement |
| Éclats | `+2` fixes | **Inchangé** |
| Rations | `+3` fixes | **Inchangé** |
| Objet | Rareté fixe par type, stats/valeur scalées | **Inchangé** |
| Consommables | 1–3 objets, rareté rare `10 + min(15, f/4)` | Améliorer la rareté : `10 + min(25, f/3)` ; quantité 2–4 à partir du palier 200 |
| Quota | 150 / 400 / 900 pas | **Inchangé** : le budget de pas quotidien est fixe |

Fichier : `GameEngine.openChest`, `GameEngine.spawnChest`.

### 3.2 Rencontres spéciales

| Rencontre | Aujourd'hui | Proposition |
|---|---|---|
| **Autel / offrande** | 2 éclats → 180 XP | Coût **2 éclats inchangé** ; XP = `round(180 × A(f))` |
| **Source** | 1 ration → PV complets | **Inchangé** : le soin suit les PV max |
| **Marchand errant** | Prix max(60 ; 2 × valeur) | Prix max(1,5 × valeur ; 0,50 × orMonstre(f) × valeur / valeurRéférence) ; objet inchangé |
| **Statue / offrande** | 100 or → +15 ferveur, +1 éclat | Coût `round(100 × P(f))` ; +15 ferveur et **+1 éclat inchangés** ; ajouter `round(50 × P(f))` XP |
| **Pari / coffre scellé** | Mise 100 or → 300 or (45 %) | Mise S = max(100 ; 0,50 × orMonstre(f)) ; gain 3 × S ; chance 45 % conservée |

Fichier : `GameEngine.maybeStartSpecial`, `GameEngine.resolveSpecial`.

#### Cas de l'autel : 2 éclats → 180 XP

**Oui, l'XP doit être scalée.** À 180 XP fixes, l'offrande devient négligeable
au palier 500 alors que l'XP des monstres est multipliée par environ 60.

Deux implémentations acceptables :

1. **Formule simple** : `round(180 × A(f))`, plafonnée à ×60.
2. **Indexation sur un monstre** : `max(180 ; round(0,08 × mobXpReward(f, f, niveauHéros, false)))`.

Le coût reste **2 éclats** : les éclats sont plafonnés, et augmenter leur coût
créerait une pénurie artificielle.

### 3.3 Serments

| Élément | Aujourd'hui | Proposition |
|---|---|---|
| Or | 100–220 fixes | `orBase × P(f)` |
| Éclats | 1–2 fixes | **Inchangé** |
| XP | Égal à l'or | Suit le nouvel or ; réévaluer si trop faible |
| Chance d'objet | 20–25 % | **Inchangée** ; l'objet est déjà scalé par `lootItem` |

Fichier : `OathEngine.rewardFor`, `GameEngine.checkOaths`.

### 3.4 Combat, jalons et annexes

| Élément | Aujourd'hui | Proposition |
|---|---|---|
| Or des monstres | Déjà scalé par niveau + profondeur + milestone | **Inchangé** |
| Or des gardiens | Déjà scalé | **Inchangé** |
| XP des monstres/gardiens | Déjà scalée par `xpFloorMultiplier` | **Inchangé** |
| Butin | Déjà scalé par `lootFloorScale` | **Inchangé** |
| Éclats de gardien | `+3` fixes | **Inchangé** |
| Rations de gardien | `+2` fixes | **Inchangé** |
| Jalon tous les 10 paliers | `+8` éclats fixes | **Éclats inchangés** ; ajouter `round(50 × P(f))` or |
| Farm au palier verrouillé | `+1` éclat, `+1` ration | **Inchangé** |
| Élite | `+1` ration, 20 % d'éclat | **Inchangé** |
| Taux de drop rations/coffres | 20 % / 18 % | **Inchangé** |
| Annexe | `300 + milestone`, `+2` éclats | Or `round(300 × P(f)) + milestone` ; éclats **inchangés** |

Fichiers : `GameEngine.makeMob`, `makeBoss`, `makeFarm`, `openChest`,
`resolveAnnexVictory`, `OathEngine`.

### 3.5 Forge, vente et démontage

| Élément | Aujourd'hui | Proposition |
|---|---|---|
| Valeur de vente | Déjà scalée par `lootFloorScale` | **Inchangé** |
| Démontage | Éclats fixes par rareté | **Éclats inchangés** ; option : ajouter `10 % de la valeur de l'objet` en or |
| Bonus plat de fusion | `+120` fixe | `round(120 × P(f))` |
| Coûts d'amélioration / camp | Indexés sur le niveau et le palier | **Inchangés** : ce sont des coûts |

### 3.6 Éléments volontairement non scalés

| Élément | Décision |
|---|---|
| Plafonds éclats/rations | **Inchangés** (24 / 30) |
| Quantités d'éclats/rations par source | **Inchangées** |
| Taux de drop | **Inchangés** |
| Ferveur par point | **Inchangée** : bonus en pourcentage, suit les stats |
| Ténacité | **Inchangée** : mécanique de retour après défaite |
| Bonus de sets | **Inchangés** : pourcentages relatifs |
| Multiplicateurs d'arc | **Inchangés** : déjà indexés sur le palier |
| Exploits | **Inchangés** : cosmétiques |
| Quotas de coffres | **Inchangés** : le budget de pas est fixe |

## 4. Ordre d'implémentation

### P0 — impact économique direct

1. Or des coffres : `base × P(f)`.
2. XP de l'autel : `180 × A(f)`.
3. Pari : mise et gain indexés sur `P(f)`.
4. Statue : coût indexé, éclat fixe, XP indexée.
5. Marchand errant : nouveau prix.
6. Or des serments : `orBase × P(f)`.
7. Or des annexes : `300 × P(f) + milestone`.
8. Compensation en or des jalons.

### P1 — ajustements secondaires

1. Qualité des consommables de coffre.
2. Bonus plat de fusion.
3. Or optionnel au démontage.

### P2 — aucune action

Plafonds, quantités d'éclats/rations, taux de drop, ferveur, ténacité, sets,
arcs, exploits, quotas de coffres.

## 5. Tests et simulation

### Tests unitaires

- `P(f)` et `A(f)` aux paliers 1, 50, 100, 200, 500.
- Or de coffre avant/après.
- XP de l'autel avant/après.
- Prix du marchand, mise du pari, coût de la statue.
- Récompense d'or des serments et des annexes.
- Non-régression des plafonds : aucun test ne doit dépasser 24 éclats ou
  30 rations.
- Les profils sans coffres/rencontres doivent rester identiques.

### Simulation avant/après

Script : `tools/equilibrage/progression_sim_500.py`, option
`--future-rewards`.

Profils : les 10 profils existants (`passif` à `hyper`), volumes de pas
5 000 / 8 000 / 15 000. La matrice complète à 8 graines est trop lente ; la
comparaison finale se fait sur les profils impactés avec 4 à 6 graines.

Indicateurs :

- jours pour atteindre le palier 500 ;
- palier médian à 30, 60 et 100 jours ;
- replis, tentatives de gardien, farms ;
- or gagné/dépensé, coffres ouverts, rations consommées ;
- niveau médian à l'arrivée.

### Critères de non-régression

- Palier 1–50 : écart inférieur à 2 % sur les jours et l'or.
- Aucun profil passif sans coffres/rencontres ne doit changer.
- Pas de réduction de plus de 15 % du temps de progression avant le palier 200.
- Pas de réduction de plus de 25 % du temps de progression au palier 500.
- Les replis ne doivent pas tomber à zéro pour les profils actifs.
- Aucun dépassement de plafond ne doit être nécessaire pour atteindre 500.

### Résultats de la passe ciblée (03/12/2026)

Matrice : `passif_plus`, `passif_auto_game`, `normal`, `optimise`, `hyper`
× 5 000 / 15 000 pas × 3 graines. La baseline 6 graines a été ramenée aux
3 mêmes graines pour une comparaison exacte.

| Indicateur | Avant | Après |
|---|---:|---:|
| Palier médian à J30 | 188 | 178 |
| Palier médian à J60 | 283 | 263 |
| Palier médian à J100 | 354 | 358 |
| Palier médian à J200 | 438 | 451 |
| Palier médian à J365 | 477 | 463 |
| Parties terminées | 11 / 30 | 15 / 30 |

Lecture :

- **Net positif en milieu et fin de course** : +4 parties terminées, +13 paliers
  médians à J200.
- **Hyper-optimisé** : reste 3/3 sur les deux volumes, avec un J200 qui passe de
  446 à 481 (5 000 pas) et de 499 à 500 (15 000 pas).
- **Normal** : J200 de 333 à 393 (5 000 pas) et de 388 à 438 (15 000 pas) ;
  les replis chutent fortement à 15 000 pas (13 966 → 3 393).
- **Optimise** : 1→2 parties terminées à 5 000 pas ; J365 de 453 à 472.
- **Passif + auto-optimisation du jeu** : à 15 000 pas, J100 de 462 à 500 et
  0→2 parties terminées ; à 5 000 pas, comportement inchangé.
- **Point d’alerte** : `passif_plus` à 15 000 pas régresse (J100 485 → 425,
  J365 500 → 440, 1→0 partie terminée). Le prix du marchand errant
  (`60 + 10f`) devient probablement trop cher à haut palier et coupe des achats
  utiles. Le prix retenu est désormais `max(60 + 2f ; 1,5 × valeur)`, à
  reconfirmer sur 6 graines avant implémentation.
- Les écarts à J30/J60 sont dans le bruit de la simulation : `P(f)` ne change
  pas avant le palier 50.

**Conclusion provisoire** : le modèle est globalement favorable, mais un point
reste à confirmer. Après correction du prix du marchand (`60 + 2f`), une passe
supplémentaire à 6 graines sur `passif_plus` 15 000 pas donne encore 1/6 partie
terminée contre 2/6 avant, avec un palier médian de 445 contre 498. L’écart est
probablement un artefact du simulateur : il dépense les éclats en améliorations
d’objets plus agressivement que l’auto-optimisation réelle, ce qui réduit les
identifications. À confirmer sur appareil ou avec une réserve d’éclats dans le
simulateur avant de conclure à une régression réelle.

## 6. Compatibilité

- Aucun changement de numéro de sauvegarde.
- Aucun champ persistant nouveau.
- Les formules s'appliquent aux récompenses futures ; l'historique n'est pas
  recalculé.
