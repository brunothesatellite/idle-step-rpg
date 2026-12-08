#!/usr/bin/env python3
"""Vérifie que le manuel et le guide sont alignés sur les strings et la version.

À lancer après `:app:generateFullGuide` (ou après un build) :

    python tools/check_docs.py

Le script échoue si :
- un nom de créature du Codex ne correspond plus à `strings.xml` ;
- un nom présent dans `strings.xml` manque dans le guide ;
- le badge de version d'un document ne correspond pas à `build.gradle.kts`.
"""

from __future__ import annotations

import html
import re
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
BUILD_GRADLE = ROOT / "android" / "app" / "build.gradle.kts"

# Gardiens nommés qui ne viennent pas de content_creature_*.
SPECIAL_BOSS_NAMES = {
    "Géryon, le Triple",
    "Lom Lobon, le Vent",
    "Tiamat, la Mère",
}

DOCS = {
    "FR": {
        "strings": ROOT / "android" / "app" / "src" / "main" / "res" / "values-fr" / "strings.xml",
        "guide": ROOT / "guide-complet" / "index.html",
        "manual": ROOT / "manuel" / "index.html",
    },
    "EN": {
        "strings": ROOT / "android" / "app" / "src" / "main" / "res" / "values" / "strings.xml",
        "guide": ROOT / "guide-complet" / "en" / "index.html",
        "manual": ROOT / "manuel" / "en" / "index.html",
    },
}


def version() -> str:
    m = re.search(r'versionName\s*=\s*"([^"]+)"', BUILD_GRADLE.read_text(encoding="utf-8"))
    if not m:
        raise SystemExit("versionName introuvable dans build.gradle.kts")
    return m.group(1)


def labels(path: Path) -> dict[str, str]:
    root = ET.parse(path).getroot()
    out = {}
    for el in root.findall("string"):
        name = el.get("name") or ""
        if name.startswith("content_creature_"):
            value = "".join(el.itertext()).replace("\\'", "'")
            out[name] = html.unescape(value)
    return out


def guide_names(path: Path) -> set[str]:
    text = path.read_text(encoding="utf-8")
    blocks = re.findall(r'<div class="codex-mob(?: boss)?">.*?</div>', text, re.S)
    out = set()
    for block in blocks:
        m = re.search(r"<span>(.*?)</span>", block, re.S)
        if not m:
            continue
        name = html.unescape(re.sub(r"<[^>]+>", "", m.group(1))).strip()
        name = re.sub(r"\s*(paliers?\s+\d+.*|floors?\s+\d+.*)$", "", name, flags=re.I).strip()
        name = re.sub(r"\s+", " ", name)
        out.add(name)
    return out


def doc_version(path: Path) -> str | None:
    m = re.search(r"Version\s+(\d+\.\d+\.\d+)", path.read_text(encoding="utf-8"))
    return m.group(1) if m else None


def main() -> None:
    expected = version()
    errors: list[str] = []

    for lang, paths in DOCS.items():
        current = set(labels(paths["strings"]).values())
        names = guide_names(paths["guide"])
        stale = sorted(names - current - SPECIAL_BOSS_NAMES)
        missing = sorted(current - names)

        print(f"{lang}: {len(current)} noms de créatures, {len(names)} entrées Codex")
        if stale:
            errors.append(f"{lang}: {len(stale)} nom(s) du guide absents des strings")
            for name in stale[:20]:
                errors.append(f"  guide → {name}")
        if missing:
            errors.append(f"{lang}: {len(missing)} nom(s) des strings absents du guide")
            for name in missing[:20]:
                errors.append(f"  strings → {name}")

        for kind in ("guide", "manual"):
            found = doc_version(paths[kind])
            if found != expected:
                errors.append(f"{lang}: version {found or 'absente'} dans {kind}, attendu {expected}")

    if errors:
        print("\n".join(errors))
        raise SystemExit(1)

    print(f"Documents alignés sur la version {expected} et sur les strings.")


if __name__ == "__main__":
    main()
