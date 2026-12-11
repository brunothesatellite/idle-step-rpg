# Licences du projet

## Code, textes et direction artistique

**MIT License — © 2026 brunothesatellite.**

Le code de la maquette (`index.html`, `styles.css`, `game.js`), les spécifications fonctionnelles, le README et la direction artistique originale (mise en scène, interface, coffre SVG) sont distribués sous **licence MIT**. Le texte intégral est dans [`LICENSE`](LICENSE).

Vous pouvez utiliser, modifier, distribuer et vendre des copies du code, à condition de conserver la mention de copyright et le texte de la licence. Le logiciel est fourni sans garantie.

> Le code source de la maquette est une démonstration de game design. Les ressources tierces conservent leurs propres licences, décrites ci-dessous.

## Pixel art — CC0 1.0

Les sprites de **Dungeon Crawl Stone Soup** utilisés dans `assets/hero`, `assets/mon`, `assets/env`, `assets/item` et `assets/fx` sont issus de l'export `releases/Nov-2015` du dépôt <https://github.com/crawl/tiles> et publiés sous **CC0 1.0 Universal**.

- Texte intégral : [`licenses/CC0-1.0.txt`](licenses/CC0-1.0.txt)
- Détail des fichiers utilisés et des artistes : [`assets/CREDITS.md`](assets/CREDITS.md)
- Les tuiles listées comme étant sous licence incertaine dans le dépôt source n'ont pas été utilisées.

## Sons 8 bits - CC0 1.0

Les effets sonores de `assets/audio` et `android/app/src/main/assets/audio` sont
**générés proceduralement pour ce projet** (aucun asset externe) et publiés sous
**CC0 1.0 Universal**. Voir `assets/audio/LICENSE.txt`.

## Polices - SIL Open Font License 1.1

- **Pixelify Sans** — Copyright 2021 The Pixelify Sans Project Authors.
- **Press Start 2P** — Copyright 2012 The Press Start 2P Project Authors (cody@zone38.net), avec le nom réservé « Press Start 2P ».

Les deux polices sont distribuées sous **SIL Open Font License 1.1**. Les textes complets et les mentions de copyright sont inclus dans :

- [`assets/fonts/licenses/OFL-PixelifySans.txt`](assets/fonts/licenses/OFL-PixelifySans.txt)
- [`assets/fonts/licenses/OFL-PressStart2P.txt`](assets/fonts/licenses/OFL-PressStart2P.txt)

## Icône d'interface - Material Icons (Apache 2.0)

L'icône de synchronisation `android/app/src/main/res/drawable/ic_sync.xml` est dérivée de **Material Icons** (Google), publiée sous **Apache License 2.0** :
<https://github.com/google/material-design-icons>. Elle est utilisée uniquement comme indicateur de synchronisation dans l'interface.

## Musiques d'ambiance - CC0 1.0

Les **16 pistes d'ambiance** de `assets/music/` et `android/soundtrack_pack/src/main/assets/music/` sont **générées pour ce projet** par `tools/generate_music.py` (deux variantes de 3 minutes pour chacun des 8 biomes). Aucun sample externe n'est utilisé. Elles sont publiées sous **CC0 1.0 Universal** et peuvent être réutilisées librement.

## Récapitulatif

| Élément | Titulaire / source | Licence | Usage dans le dépôt |
|---|---|---|---|
| Code de la maquette | brunothesatellite | MIT | `index.html`, `styles.css`, `game.js` |
| Spécifications et textes | brunothesatellite | MIT | `docs/`, `README.md` |
| Tuiles pixel art | Dungeon Crawl Stone Soup contributors | CC0 1.0 | `assets/` |
| Sons 8 bits | brunothesatellite (générés) | CC0 1.0 | `assets/audio/` |
| Musiques d'ambiance | brunothesatellite (générées) | CC0 1.0 | `assets/music/` |
| Pixelify Sans | The Pixelify Sans Project Authors | OFL 1.1 | `assets/fonts/` |
| Press Start 2P | The Press Start 2P Project Authors | OFL 1.1 | `assets/fonts/` |
| Icône sync | Google Material Icons | Apache 2.0 | `android/app/src/main/res/drawable/ic_sync.xml` |

*Dernière mise à jour : novembre 2026.*
