# `legacy/` — Archive de la maquette web mobile

Ce dossier est destiné à recevoir l'**ancienne maquette web mobile** de *La Marche des Âmes*, conservée comme archive de référence pour la conversion en webapp desktop.

## Pourquoi ce dossier existe

Cette maquette est **obsolète** en tant que produit : elle simule des pas, affiche un cadre de téléphone (390 × 844) et intègre une fausse synchronisation Garmin / Santé Connect. La webapp desktop (`webapp/`) la remplace et n'en reprend que certains éléments :

- les **tokens CSS** et la direction artistique (or vieilli, braise, pixel art, paliers de ferveur) ;
- la **structure de scène** (parallaxe, portail, coffre, HUD, barre de progression) ;
- les **sprites, polices et SFX** de `assets/`.

Son JavaScript (`game.js`) **n'est pas** une base de portage : le moteur de référence est le code Kotlin (`android/.../engine/`), documenté dans `docs/`.

## Pourquoi les fichiers ne sont pas encore ici

La maquette est **actuellement publiée** sur
`https://brunothesatellite.github.io/idle-step-rpg/` (GitHub Pages servies depuis la racine du dépôt).

Déplacer `index.html`, `styles.css`, `game.js` et `assets/` vers ce dossier **maintenant** casserait cette URL. La migration est donc planifiée en trois temps (voir `webapp/PLAN-WEBAPP.md`, § 10.1) :

1. **P0 (fait)** : création de ce dossier et de cette note, sans déplacement de fichiers.
2. **Fin P1** : déplacement des fichiers de la maquette ici, puis bascule de la Pages vers `webapp/`.
3. **Après bascule** : mise à jour des liens « Web demo » du `README.md` racine.

## Contenu attendu après migration

```text
legacy/
  index.html        # maquette mobile (démo jouable, non maintenue)
  styles.css
  game.js
  assets/           # sprites, polices, SFX, musique de la démo
  README.md         # ce fichier
```

Aucun fichier de la maquette n'est supprimé : elle reste consultable comme référence visuelle.
