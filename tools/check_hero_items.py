"""Vérifie que chaque objet de Model.kt possède ses sprites de paper doll.

Script volontairement sans dépendance externe : il compare les clés
`nom_icône_slot_rareté` calculées depuis `Item(...)` aux fichiers de
`android/app/src/main/assets/hero/items/`.

Lancer depuis la racine du dépôt :
    python tools/check_hero_items.py
"""

from pathlib import Path
import re
import sys
import unicodedata

ROOT = Path(__file__).resolve().parent.parent
MODEL = ROOT / "android/app/src/main/java/com/brunothesatellite/idlesteprpg/engine/Model.kt"
ASSETS = ROOT / "android/app/src/main/assets/hero/items"
RARITIES = ("common", "uncommon", "rare", "epic", "legendary")

ITEM_RE = re.compile(
    r'Item\(\s*"([^"]+)",\s*"([^"]+)",\s*"([^"]+)",\s*"([^"]+)",\s*"([^"]+)"'
)


def slug(value: str) -> str:
    normalized = unicodedata.normalize("NFKD", value.lower())
    normalized = "".join(char for char in normalized if not unicodedata.combining(char))
    return re.sub(r"[^a-z0-9]+", "_", normalized).strip("_")


def expected_keys() -> set[str]:
    if not MODEL.exists():
        raise SystemExit(f"Model introuvable : {MODEL}")
    text = MODEL.read_text(encoding="utf-8")
    expected = set()
    for _ident, name, slot, _rarity, icon in ITEM_RE.findall(text):
        if slot not in {"weapon", "head", "body", "hands", "feet", "talisman"}:
            continue
        base = name.split(" · ")[0]
        icon_stem = Path(icon).stem
        for rarity in RARITIES:
            expected.add(f"{slug(base)}_{icon_stem}_{slot}_{rarity}.png")
    return expected


def main() -> int:
    expected = expected_keys()
    actual = {path.name for path in ASSETS.glob("*.png")} if ASSETS.exists() else set()
    missing = sorted(expected - actual)
    extra = sorted(actual - expected)

    print(f"paper doll : {len(expected)} sprites attendus, {len(actual)} présents")
    if missing:
        print(f"MANQUANTS ({len(missing)}) :")
        for name in missing:
            print("  -", name)
    if extra:
        print(f"EXTRA ({len(extra)}) :")
        for name in extra:
            print("  -", name)

    if missing or extra:
        return 1
    print("paper doll : couverture complète")
    return 0


if __name__ == "__main__":
    sys.exit(main())
