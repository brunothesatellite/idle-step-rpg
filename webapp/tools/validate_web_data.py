#!/usr/bin/env python3
"""Valide webapp/js/data/*.json sans dépendance externe.

Contrôles :
- JSON valide, encodage UTF-8 sans BOM, retours à la ligne LF ;
- `schemaVersion` entier et provenance présente ;
- comptages attendus (48 biomes, 438 créatures, 201 gardiens, 26 sets,
  120 exploits, 24 serments, 16 consommables) ;
- unicité des IDs dans chaque catalogue ;
- cohérence des références : biome -> pools, pools -> catalogues,
  biome -> butin, sets -> biomes, gardiens de jalon -> catalogue ;
- icônes présentes dans les assets Android (si le dossier existe).

Usage :
    python webapp/tools/validate_web_data.py
    python webapp/tools/validate_web_data.py --dir webapp/js/data
"""

from __future__ import annotations

import argparse
import json
import sys
from pathlib import Path

SCRIPT = Path(__file__).resolve()
WEBAPP_DIR = SCRIPT.parent.parent
REPO_ROOT = WEBAPP_DIR.parent
DEFAULT_DATA_DIR = WEBAPP_DIR / "js" / "data"
ASSETS_DIR = REPO_ROOT / "android" / "app" / "src" / "main" / "assets"

SCHEMA_VERSION = 1
EXPECTED = {
    "biomes": 48,
    "creatures": 438,
    "guardians": 201,
    "sets": 26,
    "achievements": 120,
    "oaths": 24,
    "consumables": 16,
    "templates": 46,
}
FILES = (
    "biomes.json",
    "mobs.json",
    "bosses.json",
    "items.json",
    "consumables.json",
    "oaths.json",
    "achievements.json",
)


class Validation:
    def __init__(self) -> None:
        self.errors: list[str] = []
        self.warnings: list[str] = []

    def error(self, message: str) -> None:
        self.errors.append(message)

    def warn(self, message: str) -> None:
        self.warnings.append(message)

    def require(self, condition: bool, message: str) -> None:
        if not condition:
            self.error(message)

    def unique_ids(self, label: str, entries: list[dict],
                   id_field: str = "id") -> set[str]:
        seen: set[str] = set()
        for entry in entries:
            item_id = entry.get(id_field)
            if not isinstance(item_id, str) or not item_id:
                self.error(f"{label}: entrée sans {id_field} valide : {entry!r}")
                continue
            if item_id in seen:
                self.error(f"{label}: {id_field} en double « {item_id} »")
            seen.add(item_id)
        return seen


def load(data_dir: Path, name: str, check: Validation) -> dict:
    path = data_dir / name
    raw = path.read_bytes()
    if raw.startswith(b"\xef\xbb\xbf"):
        check.error(f"{name}: BOM UTF-8 interdit")
    if b"\r" in raw:
        check.error(f"{name}: retours à la ligne CRLF/CR détectés (LF attendu)")
    try:
        text = raw.decode("utf-8")
    except UnicodeDecodeError as exc:
        check.error(f"{name}: UTF-8 invalide ({exc})")
        return {}
    if not text.endswith("\n"):
        check.error(f"{name}: doit se terminer par un saut de ligne")
    if not text.startswith("{\n  \""):
        check.error(f"{name}: indentation 2 espaces attendue")
    try:
        document = json.loads(text)
    except json.JSONDecodeError as exc:
        check.error(f"{name}: JSON invalide ({exc})")
        return {}
    if not isinstance(document, dict):
        check.error(f"{name}: objet JSON racine attendu")
        return {}
    version = document.get("schemaVersion")
    check.require(
        isinstance(version, int) and version == SCHEMA_VERSION,
        f"{name}: schemaVersion {SCHEMA_VERSION} attendu, trouvé {version!r}",
    )
    source = document.get("source")
    check.require(isinstance(source, dict), f"{name}: champ source manquant")
    if isinstance(source, dict):
        for field in ("engineVersion", "engineFiles"):
            check.require(bool(source.get(field)), f"{name}: source.{field} manquant")
    return document


def validate_icons(check: Validation, label: str, entries: list[dict],
                   assets_dir: Path) -> None:
    if not assets_dir.is_dir():
        check.warn(f"{label}: assets absents ({assets_dir}), icônes non vérifiées")
        return
    missing = []
    for entry in entries:
        icon = entry.get("icon")
        if not isinstance(icon, str) or not icon:
            check.error(f"{label}: entrée sans icône : {entry.get('id')!r}")
            continue
        if not (assets_dir / icon).is_file():
            missing.append(icon)
    if missing:
        unique = sorted(set(missing))
        check.warn(
            f"{label}: {len(unique)} icône(s) absente(s) des assets : "
            + ", ".join(unique[:8]) + ("…" if len(unique) > 8 else "")
        )


def validate(data_dir: Path) -> Validation:
    check = Validation()
    docs = {name: load(data_dir, name, check) for name in FILES}
    if any(not doc for doc in docs.values()):
        return check

    biomes = docs["biomes.json"].get("biomes", [])
    mobs = docs["mobs.json"]
    bosses = docs["bosses.json"]
    items = docs["items.json"]
    consumables = docs["consumables.json"].get("consumables", [])
    oaths = docs["oaths.json"].get("oaths", [])
    achievements = docs["achievements.json"].get("achievements", [])

    # --- Comptages --------------------------------------------------------
    counts = {
        "biomes": len(biomes),
        "creatures": len(mobs.get("creatures", [])),
        "guardians": len(bosses.get("guardians", [])),
        "sets": len(items.get("sets", [])),
        "achievements": len(achievements),
        "oaths": len(oaths),
        "consumables": len(consumables),
        "templates": len(items.get("templates", [])),
    }
    for key, expected in EXPECTED.items():
        check.require(
            counts[key] == expected,
            f"comptage {key}: {expected} attendu, {counts[key]} trouvé",
        )

    # Les champs counts doivent refléter la réalité.
    declared = {
        "biomes": docs["biomes.json"].get("counts", {}).get("biomes"),
        "creatures": mobs.get("counts", {}).get("creatures"),
        "guardians": bosses.get("counts", {}).get("guardians"),
        "sets": items.get("counts", {}).get("sets"),
        "templates": items.get("counts", {}).get("templates"),
        "consumables": docs["consumables.json"].get("counts", {}).get("consumables"),
        "oaths": docs["oaths.json"].get("counts", {}).get("oaths"),
        "achievements": docs["achievements.json"].get("counts", {}).get("achievements"),
    }
    for key, expected in EXPECTED.items():
        check.require(
            declared[key] == counts[key],
            f"{key}: champ counts={declared[key]!r} incohérent avec {counts[key]}",
        )

    # --- Unicité des IDs --------------------------------------------------
    biome_ids = check.unique_ids("biomes", biomes, "key")
    creature_ids = check.unique_ids("créatures", mobs.get("creatures", []))
    guardian_ids = check.unique_ids("gardiens", bosses.get("guardians", []))
    template_ids = check.unique_ids("objets", items.get("templates", []))
    set_ids = check.unique_ids("sets", items.get("sets", []))
    consumable_ids = check.unique_ids("consommables", consumables)
    oath_ids = check.unique_ids("serments", oaths)
    achievement_ids = check.unique_ids("exploits", achievements)

    # --- Références biomes -> pools --------------------------------------
    mob_pools = mobs.get("pools", {})
    boss_pools = bosses.get("pools", {})
    check.require(
        set(mob_pools) == biome_ids,
        f"mobs.pools != biomes (manquants {sorted(biome_ids - set(mob_pools))}, "
        f"en trop {sorted(set(mob_pools) - biome_ids)})",
    )
    check.require(
        set(boss_pools) == biome_ids,
        f"bosses.pools != biomes (manquants {sorted(biome_ids - set(boss_pools))}, "
        f"en trop {sorted(set(boss_pools) - biome_ids)})",
    )

    for biome in biomes:
        key = biome.get("key")
        if biome.get("poolKey") != key:
            check.error(f"biome {key}: poolKey doit référencer le biome")
        if biome.get("key") not in mob_pools:
            check.error(f"biome {key}: pool de créatures manquant")
        if biome.get("key") not in boss_pools:
            check.error(f"biome {key}: pool de gardiens manquant")
        tiers = mob_pools.get(key, {})
        if not isinstance(tiers, dict):
            check.error(f"biome {key}: mobs.pools doit être un objet")
            continue
        total = 0
        for tier in ("easy", "mid", "hard"):
            refs = tiers.get(tier)
            if not isinstance(refs, list) or not refs:
                check.error(f"biome {key}: tier {tier} vide ou manquant")
                continue
            total += len(refs)
            for ref in refs:
                if ref not in creature_ids:
                    check.error(f"biome {key}: créature inconnue « {ref} » ({tier})")
        if total == 0:
            check.error(f"biome {key}: aucune créature")
        boss_refs = boss_pools.get(key, [])
        if not isinstance(boss_refs, list) or not boss_refs:
            check.error(f"biome {key}: aucun gardien")
        else:
            for ref in boss_refs:
                if ref not in guardian_ids:
                    check.error(f"biome {key}: gardien inconnu « {ref} »")

    # --- Butin ------------------------------------------------------------
    by_biome = items.get("byBiome", {})
    check.require("generic" in by_biome, "items.byBiome doit contenir « generic »")
    for key, refs in by_biome.items():
        if key != "generic" and key not in biome_ids:
            check.error(f"items.byBiome: biome inconnu « {key} »")
        for ref in refs:
            if ref not in template_ids:
                check.error(f"items.byBiome[{key}]: objet inconnu « {ref} »")
    for biome in biomes:
        loot_biome = biome.get("lootBiome")
        if loot_biome not in by_biome:
            check.error(f"biome {biome.get('key')}: lootBiome inconnu « {loot_biome} »")

    # --- Sets et effets ---------------------------------------------------
    family_ids = {
        str(family)
        for biome in biomes for family in biome.get("setFamilies", [])
    }
    for set_id in family_ids:
        if set_id not in set_ids:
            check.error(f"biome.setFamilies: set inconnu « {set_id} »")
    for entry in items.get("sets", []):
        for biome_key in entry.get("biomes", []):
            if biome_key not in biome_ids:
                check.error(f"set {entry.get('id')}: biome inconnu « {biome_key} »")
        bonuses = entry.get("bonuses")
        if not isinstance(bonuses, dict) or not all(p in bonuses for p in ("2", "4", "6")):
            check.error(f"set {entry.get('id')}: bonus 2/4/6 manquants")
        if not entry.get("label"):
            check.error(f"set {entry.get('id')}: libellé vide")
    effect_ids = check.unique_ids("effets", items.get("effects", []))

    # --- Gardiens de jalon ------------------------------------------------
    specials = bosses.get("special", [])
    special_ids = check.unique_ids("gardiens de jalon", specials)
    for special in specials:
        if special.get("id") not in guardian_ids:
            check.error(f"gardien de jalon {special.get('id')} absent du catalogue")
        floor = special.get("floor")
        if not isinstance(floor, int) or floor < 1:
            check.error(f"gardien de jalon {special.get('id')}: palier invalide")
        step = special.get("step")
        if step is not None and (not isinstance(step, int) or step < 1):
            check.error(f"gardien de jalon {special.get('id')}: step invalide")

    # --- Serments ---------------------------------------------------------
    rewards = docs["oaths.json"].get("rewards", {})
    families = {str(oath.get("family")) for oath in oaths}
    for family in families:
        if family not in rewards:
            check.error(f"serments: récompense manquante pour la famille {family}")
    for family in rewards:
        if family not in families:
            check.error(f"serments: récompense orpheline pour la famille {family}")

    # --- Exploits ---------------------------------------------------------
    category_icons = docs["achievements.json"].get("categoryIcons", {})
    categories = {str(ach.get("category")) for ach in achievements}
    for category in categories:
        if category not in category_icons:
            check.error(f"exploits: icône manquante pour la catégorie {category}")
    meta_id = docs["achievements.json"].get("metaId")
    if meta_id and meta_id not in achievement_ids:
        check.error(f"exploits: metaId « {meta_id} » absent du catalogue")

    # --- Consommables -----------------------------------------------------
    for entry in consumables:
        if not entry.get("description") or not entry.get("effect"):
            check.error(f"consommable {entry.get('id')}: description/effet vide")
        if not isinstance(entry.get("durationMs"), int):
            check.error(f"consommable {entry.get('id')}: durationMs non entier")

    # --- Icônes -----------------------------------------------------------
    validate_icons(check, "créatures", mobs.get("creatures", []), ASSETS_DIR)
    validate_icons(check, "gardiens", bosses.get("guardians", []), ASSETS_DIR)
    validate_icons(check, "objets", items.get("templates", []), ASSETS_DIR)
    validate_icons(check, "consommables", consumables, ASSETS_DIR)

    # Champs synthétiques utiles au portage.
    check.require(oath_ids == {str(o.get("id")) for o in oaths}, "serments: IDs instables")
    check.require(
        achievement_ids == {str(a.get("id")) for a in achievements},
        "exploits: IDs instables",
    )

    return check


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--dir", type=Path, default=DEFAULT_DATA_DIR,
                        help="répertoire des JSON (défaut : webapp/js/data)")
    args = parser.parse_args(argv)

    data_dir: Path = args.dir
    if not data_dir.is_dir():
        print(f"ERREUR : répertoire introuvable : {data_dir}", file=sys.stderr)
        return 2

    check = validate(data_dir)
    for warning in check.warnings:
        print(f"AVERTISSEMENT : {warning}")
    if check.errors:
        print(f"ÉCHEC : {len(check.errors)} erreur(s)", file=sys.stderr)
        for error in check.errors:
            print(f"  - {error}", file=sys.stderr)
        return 1

    print(f"OK — {len(FILES)} fichiers JSON valides dans {data_dir}")
    print(
        "  biomes={biomes} créatures={creatures} gardiens={guardians} "
        "sets={sets} objets={templates} consommables={consumables} "
        "serments={oaths} exploits={achievements}".format(**EXPECTED)
    )
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
