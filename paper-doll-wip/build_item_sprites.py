"""Génère les sprites portables par objet pour le paper doll.

Pour chaque objet équipable et chaque rareté, produit un PNG dans
android/app/src/main/assets/hero/items/<id>_<rarity>.png.

Le rendu vient de build_mockup.py : mêmes palettes, mêmes formes, mêmes
exceptions que la planche de validation.
"""

import re
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent
sys.path.insert(0, str(HERE))
import build_mockup as m

ASSETS = ROOT / "android/app/src/main/assets/hero/items"
MODEL = ROOT / "android/app/src/main/java/com/brunothesatellite/idlesteprpg/engine/Model.kt"
RARITIES = ["common", "uncommon", "rare", "epic", "legendary"]
SLOTS = {"weapon", "head", "body", "hands", "feet", "talisman"}


def parse_items():
    text = MODEL.read_text(encoding="utf-8")
    pattern = re.compile(
        r'Item\(\s*"([^"]+)",\s*"([^"]+)",\s*"([^"]+)",\s*"([^"]+)",\s*"([^"]+)"'
    )
    items = {}
    for ident, name, slot, rarity, icon in pattern.findall(text):
        if slot not in SLOTS or ident in items:
            continue
        icon_name = Path(icon).name
        items[ident] = (name, slot, icon_name)
    return items


def sprite_for(slot: str, name: str, icon: str, rarity: str):
    if slot == "body":
        return m.body_image(name, icon, rarity)
    if slot == "head":
        return m.head_image(name, icon, rarity)
    if slot == "feet":
        return m.feet_image(name, icon, rarity)
    if slot == "weapon":
        return m.weapon_image(name, icon, rarity)
    if slot == "hands":
        return m.hands_image(icon, rarity)
    if slot == "talisman":
        return m.talisman_image(icon, rarity)
    raise ValueError(slot)


def slug(text: str) -> str:
    import unicodedata

    normalized = unicodedata.normalize("NFKD", text.lower())
    normalized = "".join(c for c in normalized if not unicodedata.combining(c))
    return re.sub(r"[^a-z0-9]+", "_", normalized).strip("_")


def sprite_path(name: str, icon: str, slot: str, rarity: str) -> str:
    return f"{slug(name)}_{Path(icon).stem}_{slot}_{rarity}.png"


def main():
    items = parse_items()
    ASSETS.mkdir(parents=True, exist_ok=True)
    for old in ASSETS.glob("*.png"):
        old.unlink()
    written = set()
    for ident, (name, slot, icon) in sorted(items.items()):
        for rarity in RARITIES:
            image = sprite_for(slot, name, icon, rarity)
            filename = sprite_path(name, icon, slot, rarity)
            image.save(ASSETS / filename)
            written.add(filename)
    print(f"{len(written)} sprites générés pour {len(items)} objets dans {ASSETS}")


if __name__ == "__main__":
    main()
