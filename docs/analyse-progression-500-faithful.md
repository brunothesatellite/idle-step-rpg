# Progression 1 → 500 — modèle de combat fidèle Gardiens 2.0

> Simulation : `tools/equilibrage/progression_sim_500.py`
> Combat de gardien : `tools/equilibrage/combat_faithful.py`
> Graines : 8 par profil et par rythme (5 000 / 8 000 / 15 000 pas/jour).

## 1. Ce qui est modélisé

Le modèle de progression reprend l'économie, le butin, l'XP, le camp,
l'équipement, les coffres, les fusions et les décisions des profils. Les
combats de gardien utilisent désormais :

- pression à **2/3 PV** puis **50 % PV** ;
- ATQ du gardien **×1,5** puis **×1,25** supplémentaire ;
- heal cut **50 %** puis **75 %** sur le vol de vie et la régénération ;
- ondes de choc télégraphiées de **15 %** puis **20 %** des PV max, avec la
  réduction de dégâts appliquée à moitié ;
- **heal lock 3 s** après capacité ou onde (vol de vie et régénération) ;
- auto-ration à **30 %** sous pression, une fois par combat ;
- potions de soin : cooldown global **3 s**, élixir **15 s**, heal cut des
  soins manuels plafonné à **50 %** ;
- phases du **100** (+15 % ATQ à 66 % et 33 %) et du **500** (+8 %/+12 %,
  capacités plus rapides) ;
- scaling du gardien sur la puissance effective du héros (**×1,60 PV /
  ×1,80 ATQ**).

Le modèle de progression inclut aussi les systèmes d'extension qui manquaient
à l'ancien script : **+35 % ATQ/PV et +5 % VIT par arc de 100 paliers**,
camp max **60** après le 101, niveaux d'objet **20 → 40** en continu, échelle
de butin plafonnée à **16** et croissance d'XP **1,045** après le niveau 100.

Hypothèses simplifiées : ferveur initiale à 100, une potion = 30 % PV max,
un élixir = 100 % PV max, pas de buffs de consommables, politique de soin
simple (élixir sous 28 %, potion sous 40 %). Les profils embarquent un
loadout de 2 à 6 potions et 1 à 3 élixirs par tentative.

## 2. Résultats

Avec le Pack A+B actif (8 graines par case) :

| Profil | 5 000 pas/j | 8 000 pas/j | 15 000 pas/j |
|---|---:|---:|---:|
| Passif minimal | 0/8, mur p. 23–24 | 0/8, mur p. 23–24 | 0/8, mur p. 23–24 |
| Normal | **8/8**, 167,1 j, 726 replis | **8/8**, 103,3 j, 672 replis | **7/8**, 54,8 j, 751 replis |
| Optimisé | **8/8**, 166,6 j, 313 replis | **8/8**, 103,6 j, 322 replis | **8/8**, 55,5 j, 357 replis |
| Hyper-optimisé | **8/8**, 187,7 j, 335 replis | **8/8**, 116,0 j, 263 replis | **8/8**, 62,2 j, 307 replis |

À 15 000 pas/jour, le niveau médian est de **187–191** ; le passif minimal
reste le seul profil bloqué, dès les paliers **23–24** (au lieu du 30 avant
le pack). Avec la rampe 51, un run de contrôle le repousse au **palier 27**,
mais il reste bloqué : c'est attendu pour un profil sans auto-optimisation
ni équipement.

### Comparaison avant / après Pack A+B (15 000 pas/jour)

`--legacy-boss` désactive pression, ondes, heal cut, cooldowns, phase du 100
et scaling de puissance, tout en gardant les mêmes systèmes d'extension.

| Profil | Legacy | Pack A+B | Écart |
|---|---:|---:|---:|
| Normal | 8/8, 45,6 j, **164 replis** | 7/8, 54,8 j, **751 replis** | +9,2 j, +587 replis |
| Optimisé | 8/8, 49,2 j, **107 replis** | 8/8, 55,5 j, **357 replis** | +6,3 j, +250 replis |
| Hyper-optimisé | 8/8, 57,2 j, **36 replis** | 8/8, 62,2 j, **307 replis** | +5,0 j, +271 replis |

Le Pack A+B ne bloque donc pas les profils actifs, mais il multiplie les
replis par **3 à 8** et ajoute **9 à 20 % de jours**. L'essentiel de ce coût
est concentré sur les **gardiens 23–30** et sur le **100** : les murs
précoces (p. 25–30) totalisent plusieurs centaines de replis par run, alors
que le legacy n'en a presque aucun. Le boss final 500 reste à 100 % de
victoires dans les deux modèles (pression exclue).

### Expérience de ramp (15 000 pas/jour, 8 graines)

| Variante | Normal | Optimisé | Hyper | Lecture |
|---|---:|---:|---:|---|
| Actuel (plein partout) | 7/8, 54,8 j, 751 r. | 8/8, 55,5 j, 357 r. | 8/8, 62,2 j, 307 r. | murs p. 23–30 |
| Pression ramp 51 | 8/8, 54,6 j, 670 r. | 8/8, 53,3 j, 276 r. | 8/8, 59,2 j, 188 r. | early corrigé, murs p. 50–70 |
| Puissance ramp 51 | 8/8, 55,7 j, 742 r. | 8/8, 53,8 j, 341 r. | 8/8, 59,6 j, 172 r. | early non corrigé |
| **Pression + puissance 51** | **8/8, 53,6 j, 617 r.** | **8/8, 52,8 j, 281 r.** | **8/8, 59,5 j, 200 r.** | **early corrigé, 100/500 intacts** |
| Pression + puissance 31 | 8/8, 55,7 j, 752 r. | 8/8, 55,5 j, 357 r. | 8/8, 62,8 j, 268 r. | insuffisant |
| Pression + puissance 81 | 8/8, 51,4 j, 487 r. | 8/8, 52,1 j, 210 r. | 8/8, 58,8 j, 152 r. | très confortable, pression pleine retardée |
| Legacy | 8/8, 45,6 j, 164 r. | 8/8, 49,2 j, 107 r. | 8/8, 57,2 j, 36 r. | référence sans pack |

- Au palier 29, le normal passe de **~226 replis/run** à moins de **5/run**
  avec la rampe 51 ; la rampe 31 ne corrige pas le mur.
- La rampe de puissance seule ne suffit pas : c'est bien la pression qui
  cause le mur précoce.
- La rampe 51 conserve la pression pleine au **100** et n'affecte pas le
  **500** ; la rampe 81 est plus douce mais décale la pleine pression au 81.

## 3. Calibration sur le rapport `(9)`

Le modèle a été recalé sur les combats réels du 99/100 :

- 100 perdu à ferveur 23 avec un seul élixir : **12,3 %** de victoires
  simulées ; avec deux potions de soin en plus : **75,7 %**. Le rapport réel
  (défaite à −649 PV avec l'élixir) est donc cohérent avec un problème de
  soins/ferveur, pas de PV du boss.
- 99 perdu avec `VOLEUR` à 72 % PV : le modèle donne une victoire
  confortable, alors que le combat réel a été perdu. C'est le point où le
  modèle est le plus optimiste (RNG, ferveur et durée réelle).

## 4. Lecture

1. **La progression reste faisable** pour les profils actifs : normal 8/8
   à 5k/8k et 7/8 à 15k, optimisé et hyper 8/8 partout.
2. **Le coût est surtout précoce** : les gardiens 23–30 concentrent des
   centaines de replis (p. 29 : ~226 replis/run pour le normal) alors que le
   legacy n'en a presque pas. La pression appliquée dès le palier 1 est donc
   le principal irritant de progression ; elle est beaucoup plus lourde que
   le mur du 100.
3. **Le 100 reste un mur local** : dans la table TTK à 15k, le taux de
   victoire du gardien 100 passe de **7 %** (normal) / **60 %** (optimisé) /
   **98 %** (hyper) contre **100 %** en legacy. C'est cohérent avec le
   rapport `(9)` : une défaite à −649 PV avec ferveur 23 et un seul élixir ;
   avec deux potions, le modèle remonte à ~76 %.
4. **Le boss final 500 n'est pas affecté** : pression exclue, 100 % de
   victoires dans les deux modèles.
5. **Recommandation retenue** : rampe **pression + puissance jusqu'au palier
   51**, implémentée dans le jeu. Elle supprime les murs p. 23–30, remet le
   normal à 8/8, garde la pression pleine au 100 et laisse le 500 intact.
   La rampe **81/81** est documentée comme variante de confort pour plus
   tard (elle adoucit aussi 51–80 mais retarde la pression pleine au 81) ;
   la rampe 31 est insuffisante.
