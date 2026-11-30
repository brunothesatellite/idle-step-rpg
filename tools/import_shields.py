"""Importe les boucliers standards de l'export DCSS Nov-2015 (CC0 1.0).

Sources :
- item/armour/shields/*.png
- player/hand2/*.png

Les fichiers sont copiés dans la bibliothèque `assets/` et dans les assets
Android. Une seule variante est recolorée (bouclier d'abîme violet).
"""

import colorsys
import io
import os
import urllib.request

from PIL import Image

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
BASE = "https://raw.githubusercontent.com/crawl/tiles/master/releases/Nov-2015/"

ITEMS = {
    "buckler1.png": "item/armour/shields/buckler1.png",
    "buckler2.png": "item/armour/shields/buckler2.png",
    "buckler3.png": "item/armour/shields/buckler3.png",
    "shield1.png": "item/armour/shields/shield1.png",
    "shield2.png": "item/armour/shields/shield2.png",
    "shield3.png": "item/armour/shields/shield3.png",
    "large_shield1.png": "item/armour/shields/large_shield1.png",
    "large_shield2.png": "item/armour/shields/large_shield2.png",
    "large_shield3.png": "item/armour/shields/large_shield3.png",
}

DOLLS = {
    "buckler_round.png": ("player/hand2/buckler_round.png", None),
    "buckler_rb.png": ("player/hand2/buckler_rb.png", None),
    "buckler_green.png": ("player/hand2/buckler_green.png", None),
    "shield_kite1.png": ("player/hand2/shield_kite1.png", None),
    "shield_kite4.png": ("player/hand2/shield_kite4.png", None),
    "shield_kite_abyss.png": ("player/hand2/shield_kite2.png", None),
    "lshield_long_red.png": ("player/hand2/lshield_long_red.png", None),
    "lshield_quartered.png": ("player/hand2/lshield_quartered.png", None),
    "lshield_gold.png": ("player/hand2/lshield_gold.png", None),
}


def download(path: str) -> Image.Image:
    with urllib.request.urlopen(BASE + path) as response:
        data = response.read()
    return Image.open(io.BytesIO(data)).convert("RGBA")


def recolor(image: Image.Image, hue_shift, sat_mult, val_mult) -> Image.Image:
    pixels = image.load()
    for y in range(image.size[1]):
        for x in range(image.size[0]):
            r, g, b, a = pixels[x, y]
            if a == 0:
                continue
            h, s, v = colorsys.rgb_to_hsv(r / 255.0, g / 255.0, b / 255.0)
            h = (h + hue_shift / 360.0) % 1.0
            s = max(0.0, min(1.0, s * sat_mult))
            v = max(0.0, min(1.0, v * val_mult))
            nr, ng, nb = colorsys.hsv_to_rgb(h, s, v)
            pixels[x, y] = (round(nr * 255), round(ng * 255), round(nb * 255), a)
    return image


def recolor_blue_to_purple(image: Image.Image) -> Image.Image:
    """Ne déplace que les bleus vers le violet, pour garder les bordures dorées."""
    pixels = image.load()
    for y in range(image.size[1]):
        for x in range(image.size[0]):
            r, g, b, a = pixels[x, y]
            if a == 0:
                continue
            h, s, v = colorsys.rgb_to_hsv(r / 255.0, g / 255.0, b / 255.0)
            if 0.45 <= h <= 0.78 and s > 0.25:
                h = (h + 0.18) % 1.0
                s = min(1.0, s * 1.10)
                v = max(0.0, v * 0.92)
                r, g, b = colorsys.hsv_to_rgb(h, s, v)
            pixels[x, y] = (round(r * 255), round(g * 255), round(b * 255), a)
    return image


def save_both(folder: str, name: str, image: Image.Image) -> None:
    for base in (os.path.join(ROOT, "assets", folder),
                 os.path.join(ROOT, "android", "app", "src", "main", "assets", folder)):
        os.makedirs(base, exist_ok=True)
        image.save(os.path.join(base, name))
        print("wrote", os.path.join(base, name))


def main() -> None:
    for name, source in ITEMS.items():
        save_both("item", name, download(source))
    for name, (source, transform) in DOLLS.items():
        image = download(source)
        if name == "shield_kite_abyss.png":
            image = recolor_blue_to_purple(image)
        elif transform:
            image = recolor(image, *transform)
        save_both("hero", name, image)


if __name__ == "__main__":
    main()
