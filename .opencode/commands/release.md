---
description: Prépare ou publie une release ; version en argument ou choisie automatiquement
agent: release
subagent: false
---

Exécute la procédure de release de l'agent `release`.

Version demandée : "$ARGUMENTS"

- Si la valeur ci-dessus contient une version (avec ou sans `v`), utilise-la
  après validation du format `X.Y.Z` et vérification qu'elle est strictement
  supérieure à la dernière release publiée.
- Si elle est vide, choisis toi-même la prochaine version selon la procédure de
  l'agent : dernier tag/release, commits depuis cette version, puis SemVer
  (rupture → majeure, fonctionnalité → mineure, correctifs/refactor/docs/tests
  → patch). **Ne demande pas le numéro à l'utilisateur.**
- Annonce le numéro retenu et sa justification, puis enchaîne le préflight et
  les phases de préparation sans bloquer sur le choix de version.
- Conserve les confirmations obligatoires avant push, tag, publication GitHub
  et Play.
- Si la valeur fournie est invalide, arrête-toi et indique le format attendu :
  `X.Y.Z` ou `vX.Y.Z`.
