"""Centre les icônes d'objet 32x32 dont le contenu est décalé.

Les tuiles DCSS de bijoux et de potions occupent parfois un quadrant 16x16
d'un canvas 32x32. Dans l'interface, le canvas est centré mais l'objet visible
reste dans un coin. Ce script recadre la bounding box alpha, agrandit au plus
proche voisin les petites tuiles (<= 16 px) et recolle le résultat au centre.
"""

from PIL import Image
import fnmatch
import os

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
TREES = [
    os.path.join(ROOT, "assets", "item"),
    os.path.join(ROOT, "android", "app", "src", "main", "assets", "item"),
]
PATTERNS = ("i-*.png", "ring-*.png", "amulet-*.png", "misc_*.png")


def centered(image: Image.Image) -> Image.Image:
    bbox = image.getbbox()
    if bbox is None:
        return image
    cropped = image.crop(bbox)
    width, height = cropped.size
    if max(width, height) <= 16:
        cropped = cropped.resize((width * 2, height * 2), Image.NEAREST)
    canvas = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    x = (32 - cropped.size[0]) // 2
    y = (32 - cropped.size[1]) // 2
    canvas.alpha_composite(cropped, (x, y))
    return canvas


def main() -> None:
    names = sorted({
        name
        for folder in TREES
        if os.path.isdir(folder)
        for name in os.listdir(folder)
        if any(fnmatch.fnmatch(name, pattern) for pattern in PATTERNS)
    })
    for name in names:
        rendered = None
        for folder in TREES:
            path = os.path.join(folder, name)
            if not os.path.isfile(path):
                continue
            image = Image.open(path).convert("RGBA")
            bbox = image.getbbox()
            if bbox is None:
                continue
            cx = (bbox[0] + bbox[2]) / 2
            cy = (bbox[1] + bbox[3]) / 2
            if abs(cx - 16) <= 1 and abs(cy - 16) <= 1:
                continue
            rendered = rendered or centered(image)
            rendered.save(path)
            print("centered", path)


if __name__ == "__main__":
    main()
