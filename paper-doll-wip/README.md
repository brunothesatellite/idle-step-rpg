# Paper doll WIP

Maquettes de travail pour l'apparence de Kaelen. **Hors release** : ces fichiers ne sont pas utilisés par le jeu.

## Fichiers

- `kaelen_mockup.html` — 5 cartes de comparaison ACTUEL / MAQUETTE.
- `kaelen_planche.html` — matrice des 63 équipements × (ACTUEL + 5 raretés).
- `build_mockup.py` — génère `kaelen_mockup.html` (sprites, palettes, gants, talismans).
- `build_planche.py` — lit `Model.kt`, génère `kaelen_planche.html` et importe `build_mockup.py`.

## Régénérer

Depuis n'importe quel dossier :

```powershell
python "D:\VS Code\idle-step-rpg\paper-doll-wip\build_planche.py"
```

`build_planche.py` régénère les deux HTML. Les scripts lisent les assets du jeu dans `../android/app/src/main/assets` et écrivent à côté d'eux, dans ce dossier.

## Choix de rendu

- Rareté : teinte discrète sur les deux tons les plus clairs de la pièce, sans cabochon ni contour coloré.
- Fusion : plus aucun marqueur visuel.
- Tête : même silhouette pour toutes les raretés d'une ligne (référence « rare »), seules les couleurs changent.
- Gants/gantelets : gantelet pixel étroit sur la main libre ; ignoré avec un bouclier ou une arme à deux mains.
- Boucliers : couches du paper doll recolorées ; les rondaches utilisent une palette simplifiée, la rondache ferrée garde un cerclage et des rivets.
- Talismans : petit pendentif pixel 32 px au torse.
- Pièces trop détaillées : heaume elfique et masque de gnoll simplifiés en trois tons ; carapace d'abîme moulée depuis son icône sur le torse ; heaume gravé avec de petites piques.
