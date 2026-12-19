# Cible de ressenti des gardiens et budget de consommables

Les rapports 0.37.11 montrent que la release récente satisfait le joueur avec environ 85–92 % de victoires de gardien et 1 à 2 potions par tentative, alors que l'alerte automatique « gardiens trop faciles » et la cible documentaire de 70–85 % poussent dans l'autre sens. La debug, à 64 % de victoires et 23 potions sur 14 tentatives dont 11 brûlées sur 5 défaites, donne au contraire un ressenti de puits à consommables. Nous décidons que le **ressenti de référence** est celui de la release récente, avec un **budget de consommables** de deux consommables par tentative au maximum et une moyenne inférieure ou égale à 1,3, et nous gelons les combats normaux, les élites ainsi que la courbe de temps de combat des gardiens (15–20 s). Les corrections passent d'abord par une auto-optimisation par build complet et une gestion encadrée des réserves, puis, seulement si nécessaire, par un lissage ciblé des modificateurs de gardien et du soutien.

## Options considérées

- Conserver la cible documentaire de 70–85 % de victoires pour tous les profils : rejeté, car elle contredit le ressenti validé sur la release et pousserait à rendre les gardiens plus durs alors que le problème est le coût en consommables.
- Garantir aussi le palier 500 aux profils passifs sans automatismes (`passif`, `passif_strict`, `passif_heal`, `passif_auto`) : rejeté, car ces profils servent de diagnostic du coût de l'absence d'optimisation ; ils doivent déclencher une aide claire au premier mur.
- Réduire les potions par une pénurie ou un plafond dur en combat : rejeté, car cela transforme le confort en mur ; les consommables restent un confort dont les revenus couvrent la consommation.

## Conséquences

- Le simulateur doit plafonner les consommables embarqués des profils cibles à deux par tentative et contrôler les revenus et le stock de consommables, sinon il ne peut pas détecter un futur mur.
- Les profils garantis sont `passif_plus`, `passif_auto_game`, `normal`, `optimise` et `hyper`, sur 5 000, 8 000 et 15 000 pas par jour avec au moins huit graines : 8/8 terminent le palier 500 sans **mur bloquant**, avec au plus +15 % de temps de fin par rapport aux références.
- La debug sert de témoin du **ressenti de référence** via `passif_auto_game` et la release via `optimise` ; `hyper` reste une borne haute.
- L'auto-optimisation évolue vers un score de build contextuel (caps, valeur marginale, effets, sets, arbitrage attaque/survie/soutien) avec explication des remplacements ; les boucliers restent manuels et les pièces de set ne sont pas fusionnées automatiquement.
- Les alertes doivent signaler la **pression de consommables par tentative**, la dérive de stock, les **stats gaspillées** et non plus seulement un taux de victoire supérieur à 90 %.

Statut : accepté le 16 décembre 2026 (version 0.37.11). Suivi : `docs/plan-equilibrage-consommables.md`.
