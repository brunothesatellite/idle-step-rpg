# DungeonStep - La Marche des Âmes v0.35.0

> Le palier devient réellement long de 1 000 pas (portail à 100 m), et une rencontre ouverte au passage de minuit ne bloque plus la marche.

## Palier de 1 000 pas

- Le portail du gardien passe de **90 à 100 m** : un palier contient désormais **9 combats normaux** (10 à 90 m, dont deux `hard`) puis le gardien.
- **1 000 pas = 100 m = un palier complet**, gardien inclus. Le portail reste gratuit et ne consomme aucun pas.
- La jauge atteint **100 %** au portail, le compteur affiche `100 / 100 m` et le faux « 10 m restants » disparaît.
- Le farm d'un palier coûte désormais 1 000 pas, comme un palier normal.
- `FLOOR_METERS` (constante dupliquée et morte) est supprimé : `Balance.Target.GATE_METERS` est l'unique source de vérité, reprise par les trois simulateurs.

## Correctif rencontre au passage de minuit

- Une rencontre spéciale encore ouverte au reset quotidien pouvait laisser le mode `special` sans données : la marche restait figée malgré la réserve de pas.
- Le reset repasse maintenant en marche et saute le point déjà consommé.
- Les sauvegardes déjà bloquées sont **réparées au chargement**, sans perte de pas, de distance ni de palier.

## Équilibrage

- Simulation 900 → 1 000 pas sur 500 paliers : **+7,4 % à +12,7 % de jours** selon profil et rythme, **+10 % à +13 % de combats normaux**.
- Les profils prudents subissent moins de replis ; le profil normal en subit davantage à cause du second combat `hard` de 90 m.
- Option retenue : accepter l'allongement d'environ 10 % à budget de pas constant. Détail : `docs/analyse-progression-1000-pas.md`.

## Données et compatibilité

- **Sauvegarde v13 inchangée**, aucune migration.
- Une sauvegarde en mode portail reste lisible : le dernier palier peut se terminer à l'ancienne, les suivants passent à 1 000 pas.
- **326 tests** unitaires, lint Android OK, encodage propre, documents alignés.

## Installation

- **APK** : `La-Marche-des-Ames-v0.35.0.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.35.0.aab` pour Play.
- SHA-256 APK : 01587095D1B3CEBBF2B00CD4731270165B3E573F97E9193AA5C342B5624C36DA
- SHA-256 AAB : 530C67F6F7E767ED8CF142E714FCA0898FCDBC759042494F3CF1AD26DA15E803
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## English summary

Floor length is now **1,000 steps**: the guardian gate moved from 90 m to 100 m, adding a ninth normal fight (90 m) before the boss. The UI reaches 100% at the gate, farming a floor costs 1,000 steps, and `FLOOR_METERS` is gone in favor of a single `GATE_METERS` source. A special encounter left open at the daily reset no longer freezes movement: the reset resumes walking and existing stuck saves are repaired on load. Simulation over 500 floors shows +7.4% to +12.7% days depending on profile, with +10% to +13% normal fights. Save v13 is unchanged, 326 unit tests, green Android lint, clean encoding and docs checked. SHA-256 APK : 01587095D1B3CEBBF2B00CD4731270165B3E573F97E9193AA5C342B5624C36DA.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
