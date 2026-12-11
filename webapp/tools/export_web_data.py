#!/usr/bin/env python3
"""Extrait le contenu du moteur Kotlin vers webapp/js/data/*.json.

Ce script est un extracteur autonome : il LIT les sources Kotlin de
`android/app/src/main/java/.../engine/*.kt` (lecture seule) et sérialise les
structures de contenu (biomes, pools, objets, sets, consommables, serments,
exploits) en JSON versionné. Aucun fichier hors de `webapp/` n'est écrit.

La lecture ne dépend pas du cwd : le dépôt est localisé à partir de
l'emplacement du script (webapp/tools/ -> webapp/ -> racine du dépôt).

Usage :
    python webapp/tools/export_web_data.py            # écrit webapp/js/data
    python webapp/tools/export_web_data.py --check    # génère en mémoire et vérifie
    python webapp/tools/export_web_data.py --out DIR  # répertoire de sortie

Le parseur est un petit analyseur d'expressions Kotlin (littéraux de chaînes,
listes `listOf`, maps `mapOf(... to ...)`, appels de constructeurs et `+`).
Il refuse explicitement les formes qu'il ne comprend pas plutôt que de produire
un JSON silencieusement faux.
"""

from __future__ import annotations

import argparse
import json
import re
import sys
from pathlib import Path

SCHEMA_VERSION = 1
ENGINE_REL = Path("android/app/src/main/java/com/brunothesatellite/idlesteprpg/engine")

SCRIPT = Path(__file__).resolve()
WEBAPP_DIR = SCRIPT.parent.parent
REPO_ROOT = WEBAPP_DIR.parent
DEFAULT_OUT = WEBAPP_DIR / "js" / "data"


# ---------------------------------------------------------------------------
# Lexer / parser minimal d'expressions Kotlin
# ---------------------------------------------------------------------------

class KotlinParseError(ValueError):
    pass


class Token:
    __slots__ = ("kind", "value")

    def __init__(self, kind: str, value):
        self.kind = kind
        self.value = value

    def __repr__(self) -> str:  # pragma: no cover - aide au diagnostic
        return f"Token({self.kind!r}, {self.value!r})"


_ESCAPES = {
    "n": "\n",
    "t": "\t",
    "r": "\r",
    '"': '"',
    "'": "'",
    "\\": "\\",
    "$": "$",
    "b": "\b",
    "f": "\f",
}


def _generate_tokens(text: str):
    i = 0
    n = len(text)
    while i < n:
        c = text[i]
        if c.isspace():
            i += 1
            continue
        if c == "/" and i + 1 < n and text[i + 1] == "/":
            i = text.find("\n", i)
            if i == -1:
                break
            continue
        if c == "/" and i + 1 < n and text[i + 1] == "*":
            end = text.find("*/", i + 2)
            if end == -1:
                raise KotlinParseError("commentaire /* non terminé")
            i = end + 2
            continue
        if c == '"':
            i += 1
            buf: list[str] = []
            while i < n:
                ch = text[i]
                if ch == "\\":
                    i += 1
                    if i >= n:
                        raise KotlinParseError("échappement de fin de fichier")
                    esc = text[i]
                    if esc == "u":
                        code = text[i + 1:i + 5]
                        if len(code) != 4:
                            raise KotlinParseError("échappement \\u invalide")
                        buf.append(chr(int(code, 16)))
                        i += 5
                        continue
                    buf.append(_ESCAPES.get(esc, esc))
                    i += 1
                    continue
                if ch == '"':
                    i += 1
                    break
                if ch == "$":
                    # Aucun littéral de contenu n'utilise l'interpolation ;
                    # on échoue plutôt que de produire une valeur fausse.
                    if i + 1 < n and text[i + 1] == "{":
                        raise KotlinParseError("interpolation ${...} non supportée")
                    buf.append(ch)
                    i += 1
                    continue
                buf.append(ch)
                i += 1
            else:
                raise KotlinParseError("chaîne non terminée")
            yield Token("str", "".join(buf))
            continue
        if c.isdigit():
            j = i
            while j < n and (text[j].isdigit() or text[j] == "_"):
                j += 1
            if j < n and text[j] == "." and j + 1 < n and text[j + 1].isdigit():
                j += 1
                while j < n and (text[j].isdigit() or text[j] == "_"):
                    j += 1
            if j < n and text[j] in "eE":
                k = j + 1
                if k < n and text[k] in "+-":
                    k += 1
                if k < n and text[k].isdigit():
                    j = k
                    while j < n and text[j].isdigit():
                        j += 1
            literal = text[i:j].replace("_", "")
            if j < n and text[j] in "LlfF":
                j += 1
            yield Token("num", literal)
            i = j
            continue
        if c.isalpha() or c == "_":
            j = i + 1
            while j < n and (text[j].isalnum() or text[j] == "_"):
                j += 1
            yield Token("id", text[i:j])
            i = j
            continue
        if text.startswith("->", i):
            yield Token("punct", "->")
            i += 2
            continue
        if c in "()[]{},.=+-":
            yield Token("punct", c)
            i += 1
            continue
        raise KotlinParseError(f"caractère inattendu {c!r} à l'offset {i}")
    yield Token("eof", None)


class TokenStream:
    """Flux paresseux : on ne tokenise jamais au-delà de l'expression lue."""

    def __init__(self, text: str):
        self._iterator = _generate_tokens(text)
        self._buffer: list[Token] = []

    def peek(self, offset: int = 0) -> Token:
        while len(self._buffer) <= offset:
            self._buffer.append(next(self._iterator))
        return self._buffer[offset]

    def pop(self) -> Token:
        token = self.peek()
        self._buffer.pop(0)
        return token


class Parser:
    def __init__(self, stream: TokenStream):
        self.stream = stream

    def peek(self, offset: int = 0) -> Token:
        return self.stream.peek(offset)

    def take(self, kind: str | None = None, value=None) -> Token:
        tok = self.peek()
        if kind is not None and tok.kind != kind:
            raise KotlinParseError(f"attendu {kind}, trouvé {tok!r}")
        if value is not None and tok.value != value:
            raise KotlinParseError(f"attendu {value!r}, trouvé {tok!r}")
        return self.stream.pop()

    def parse(self):
        return self.parse_expr()

    def parse_expr(self):
        left = self.parse_unary()
        while self.peek().kind == "punct" and self.peek().value == "+":
            self.take()
            right = self.parse_unary()
            left = {"t": "bin", "op": "+", "l": left, "r": right}
        return left

    def parse_unary(self):
        tok = self.peek()
        if tok.kind == "punct" and tok.value == "-":
            self.take()
            value = self.parse_unary()
            if value["t"] != "num":
                raise KotlinParseError("moins unaire non numérique")
            return {"t": "num", "v": -value["v"]}
        return self.parse_primary()

    def parse_primary(self):
        tok = self.peek()
        if tok.kind == "str":
            self.take()
            return {"t": "str", "v": tok.value}
        if tok.kind == "num":
            self.take()
            return {"t": "num", "v": tok.value}
        if tok.kind == "id":
            self.take()
            name = tok.value
            while (self.peek().kind == "punct" and self.peek().value == "."
                   and self.peek(1).kind == "id"):
                self.take()
                name += "." + self.take("id").value
            if self.peek().kind == "punct" and self.peek().value == "(":
                return self.parse_call(name)
            return {"t": "ident", "v": name}
        if tok.kind == "punct" and tok.value == "(":
            self.take()
            node = self.parse_expr()
            self.take("punct", ")")
            return node
        if tok.kind == "punct" and tok.value == "[":
            self.take()
            items = self.parse_list_items("]")
            return {"t": "list", "items": items}
        raise KotlinParseError(f"expression inattendue {tok!r}")

    def parse_call(self, name: str):
        self.take("punct", "(")
        args: list[dict] = []
        while True:
            if self.peek().kind == "punct" and self.peek().value == ")":
                self.take()
                break
            if (self.peek().kind == "id" and self.peek(1).kind == "punct"
                    and self.peek(1).value == "="):
                arg_name = self.take("id").value
                self.take("punct", "=")
                value = self.parse_expr()
                args.append({"name": arg_name, "value": value})
            elif name == "mapOf":
                key = self.parse_expr()
                if self.peek().kind == "id" and self.peek().value == "to":
                    self.take()
                    value = self.parse_expr()
                    value = {"t": "pair", "k": key, "v": value}
                else:
                    value = key
                args.append({"name": None, "value": value})
            else:
                args.append({"name": None, "value": self.parse_expr()})
            if self.peek().kind == "punct" and self.peek().value == ",":
                self.take()
                continue
            self.take("punct", ")")
            break
        if name == "listOf":
            return {"t": "list", "items": [a["value"] for a in args]}
        if name == "mapOf":
            return {"t": "map", "pairs": [
                (a["value"]["k"], a["value"]["v"]) for a in args
            ]}
        return {"t": "call", "name": name, "args": args}

    def parse_list_items(self, closing: str) -> list:
        items: list[dict] = []
        while True:
            if self.peek().kind == "punct" and self.peek().value == closing:
                self.take()
                break
            items.append(self.parse_expr())
            if self.peek().kind == "punct" and self.peek().value == ",":
                self.take()
                continue
            self.take("punct", closing)
            break
        return items


def parse_expression_at(text: str, offset: int):
    return Parser(TokenStream(text[offset:])).parse()


def find_decl_offset(text: str, name: str) -> int:
    pattern = re.compile(
        r"(?<![A-Za-z0-9_])val\s+" + re.escape(name) + r"\b\s*(?::[^=\n]+)?=\s*"
    )
    match = pattern.search(text)
    if not match:
        raise KotlinParseError(f"déclaration `val {name}` introuvable")
    return match.end()


class KotlinSource:
    """Un fichier Kotlin + cache des déclarations `val` parsées."""

    def __init__(self, path: Path):
        self.path = path
        self.text = path.read_text(encoding="utf-8")
        self._decls: dict[str, object] = {}

    def decl(self, name: str):
        if name not in self._decls:
            node = parse_expression_at(self.text, find_decl_offset(self.text, name))
            self._decls[name] = node
        return self._decls[name]


def node_name(node) -> str:
    if node["t"] == "ident":
        return node["v"]
    if node["t"] == "call":
        return node["name"]
    return ""


def resolve(node, source: KotlinSource):
    """Résout les identifiants et concaténations (+) vers un nœud littéral."""
    if node["t"] == "ident":
        return resolve(source.decl(node["v"]), source)
    if node["t"] == "bin" and node["op"] == "+":
        left = resolve(node["l"], source)
        right = resolve(node["r"], source)
        if left["t"] == "list" and right["t"] == "list":
            return {"t": "list", "items": left["items"] + right["items"]}
        if left["t"] == "map" and right["t"] == "map":
            return {"t": "map", "pairs": left["pairs"] + right["pairs"]}
        raise KotlinParseError("concaténation non supportée hors listes/maps")
    if node["t"] == "list":
        return {"t": "list", "items": [resolve(i, source) for i in node["items"]]}
    if node["t"] == "map":
        return {"t": "map", "pairs": [
            (resolve(k, source), resolve(v, source)) for k, v in node["pairs"]
        ]}
    return node


# ---------------------------------------------------------------------------
# Helpers d'extraction
# ---------------------------------------------------------------------------

def call_args(node) -> list:
    if node["t"] != "call":
        raise KotlinParseError(f"appel attendu, trouvé {node['t']}")
    return node["args"]


def positional(node) -> list:
    return [a["value"] for a in call_args(node) if a["name"] is None]


def named(node) -> dict:
    return {a["name"]: a["value"] for a in call_args(node) if a["name"] is not None}


def literal(node):
    if node["t"] == "str":
        return node["v"]
    if node["t"] == "num":
        raw = node["v"]
        return float(raw) if ("." in raw or "e" in raw.lower()) else int(raw)
    if node["t"] == "ident":
        if node["v"] in ("true", "false"):
            return node["v"] == "true"
        return node["v"]
    raise KotlinParseError(f"littéral attendu, trouvé {node['t']}")


def list_literals(node) -> list:
    node = resolve(node, CURRENT_SOURCE)
    if node["t"] != "list":
        raise KotlinParseError(f"liste attendue, trouvé {node['t']}")
    return [literal(resolve(item, CURRENT_SOURCE)) for item in node["items"]]


def string_list(src: KotlinSource, name: str) -> list[str]:
    return [str(v) for v in list_literals(src.decl(name))]


CURRENT_SOURCE: KotlinSource  # défini dans main(), utilisé par list_literals


def mob_from_call(node) -> dict:
    args = positional(node)
    if len(args) < 2:
        raise KotlinParseError(f"MobTemplate incomplet : {node}")
    name = literal(args[0])
    icon = literal(args[1])
    mob_id = icon.rsplit("/", 1)[-1].rsplit(".", 1)[0]
    result = {
        "id": mob_id,
        "name": name,
        "icon": icon,
        "hpMult": float(literal(args[2])) if len(args) > 2 else 1.0,
        "atkMult": float(literal(args[3])) if len(args) > 3 else 1.0,
        "intervalMult": float(literal(args[4])) if len(args) > 4 else 1.0,
    }
    return result


def boss_from_call(node) -> dict:
    args = positional(node)
    if len(args) < 2:
        raise KotlinParseError(f"BossTemplate incomplet : {node}")
    name = literal(args[0])
    icon = literal(args[1])
    return {
        "id": icon.rsplit("/", 1)[-1].rsplit(".", 1)[0],
        "name": name,
        "icon": icon,
    }


def parse_pool(node, source: KotlinSource) -> dict:
    node = resolve(node, source)
    if node["t"] != "call" or node["name"] != "MobPool":
        raise KotlinParseError(f"MobPool attendu, trouvé {node}")
    fields = named(node)
    result = {}
    for key, ctor in (("easy", "MobTemplate"), ("mid", "MobTemplate"),
                      ("hard", "MobTemplate"), ("bosses", "BossTemplate")):
        if key not in fields:
            raise KotlinParseError(f"MobPool sans champ {key}")
        items = resolve(fields[key], source)
        if items["t"] != "list":
            raise KotlinParseError(f"{key} doit être une liste")
        parsed = []
        for item in items["items"]:
            if item["t"] != "call" or item["name"] != ctor:
                raise KotlinParseError(f"{key}: {ctor} attendu, trouvé {item}")
            parsed.append(mob_from_call(item) if ctor == "MobTemplate"
                          else boss_from_call(item))
        result[key] = parsed
    return result


def parse_item(node) -> dict:
    if node["t"] != "call" or node["name"] != "Item":
        raise KotlinParseError(f"Item attendu, trouvé {node}")
    pos = positional(node)
    fields = named(node)
    if len(pos) < 6:
        raise KotlinParseError(f"Item incomplet : {node}")
    result = {
        "id": literal(pos[0]),
        "name": literal(pos[1]),
        "slot": literal(pos[2]),
        "rarity": literal(pos[3]),
        "icon": literal(pos[4]),
        "level": int(literal(pos[5])),
    }
    for key, default in (
        ("atk", 0), ("hp", 0), ("vitPct", 0), ("critPct", 0),
        ("regen", 0.0), ("value", 0), ("effect", ""),
    ):
        result[key] = literal(fields[key]) if key in fields else default
    return result


def parse_consumable(node) -> dict:
    if node["t"] != "call" or node["name"] != "ConsumableTemplate":
        raise KotlinParseError(f"ConsumableTemplate attendu, trouvé {node}")
    pos = positional(node)
    fields = named(node)
    if len(pos) < 7:
        raise KotlinParseError(f"ConsumableTemplate incomplet : {node}")
    result = {
        "id": literal(pos[0]),
        "name": literal(pos[1]),
        "icon": literal(pos[2]),
        "rarity": literal(pos[3]),
        "description": literal(pos[4]),
        "effect": literal(pos[5]),
        "magnitude": float(literal(pos[6])),
    }
    extras = ("durationMs", "context", "value", "secondary")
    defaults = {"durationMs": 0, "context": "both", "value": 0, "secondary": 0.0}
    for offset, key in enumerate(extras):
        if key in fields:
            result[key] = literal(fields[key])
        elif 7 + offset < len(pos):
            # Arguments positionnels après `magnitude` (voir ConsumableTemplate).
            result[key] = literal(pos[7 + offset])
        else:
            result[key] = defaults[key]
    if isinstance(result["durationMs"], float):
        result["durationMs"] = int(result["durationMs"])
    return result


def parse_oath(node) -> dict:
    if node["t"] != "call" or node["name"] != "OathDef":
        raise KotlinParseError(f"OathDef attendu, trouvé {node}")
    pos = positional(node)
    fields = named(node)
    if len(pos) < 6:
        raise KotlinParseError(f"OathDef incomplet : {node}")
    result = {
        "id": literal(pos[0]),
        "family": str(literal(pos[1])).split(".")[-1],
        "titleFr": literal(pos[2]),
        "titleEn": literal(pos[3]),
        "metric": str(literal(pos[4])).split(".")[-1],
        "baseTarget": int(literal(pos[5])),
        "scale": str(literal(pos[6])).split(".")[-1] if len(pos) > 6 else "NONE",
    }
    return result


def parse_achievement(node) -> dict:
    # Les exploits sont construits via le helper local d(...).
    if node["t"] != "call" or node["name"] != "d":
        raise KotlinParseError(f"appel d(...) attendu, trouvé {node}")
    pos = positional(node)
    fields = named(node)
    if len(pos) < 6:
        raise KotlinParseError(f"d(...) incomplet : {node}")
    return {
        "id": literal(pos[0]),
        "category": str(literal(pos[1])).split(".")[-1],
        "titleFr": literal(pos[2]),
        "titleEn": literal(pos[3]),
        "metric": str(literal(pos[4])).split(".")[-1],
        "target": int(literal(pos[5])),
        "capstone": bool(literal(fields["capstone"])) if "capstone" in fields else False,
        "hidden": bool(literal(fields["hidden"])) if "hidden" in fields else False,
    }


def dedupe_by_id(items: list[dict], label: str) -> tuple[list[dict], list[dict]]:
    """Déduplique en conservant l'ordre ; échoue si un id désigne deux entrées."""
    unique: list[dict] = []
    seen: dict[str, dict] = {}
    conflicts: list[dict] = []
    for item in items:
        item_id = item["id"]
        if item_id in seen:
            if seen[item_id] != item:
                conflicts.append({"left": seen[item_id], "right": item})
            continue
        seen[item_id] = item
        unique.append(item)
    if conflicts:
        details = "\n".join(
            f"  {c['left']} != {c['right']}" for c in conflicts[:10]
        )
        raise KotlinParseError(
            f"{len(conflicts)} conflit(s) d'ID dans {label} :\n{details}"
        )
    return unique, conflicts


def ordered_unique(values: list[str]) -> list[str]:
    seen: set[str] = set()
    result: list[str] = []
    for value in values:
        if value not in seen:
            seen.add(value)
            result.append(value)
    return result


def engine_version() -> str:
    build_file = REPO_ROOT / "android" / "app" / "build.gradle.kts"
    try:
        text = build_file.read_text(encoding="utf-8")
    except OSError:
        return "unknown"
    match = re.search(r'versionName\s*=\s*"([^"]+)"', text)
    return match.group(1) if match else "unknown"


# ---------------------------------------------------------------------------
# Construction des documents
# ---------------------------------------------------------------------------

def build_documents() -> dict[str, dict]:
    global CURRENT_SOURCE

    engine_dir = REPO_ROOT / ENGINE_REL
    model = KotlinSource(engine_dir / "Model.kt")
    oaths = KotlinSource(engine_dir / "OathEngine.kt")
    achievements = KotlinSource(engine_dir / "Achievements.kt")
    CURRENT_SOURCE = model

    source_meta = {
        "engineVersion": engine_version(),
        "engineFiles": [
            "Model.kt", "Balance.kt", "Rewards.kt", "OathEngine.kt",
            "Achievements.kt", "AnnexContent.kt", "GameEngine.kt",
        ],
    }

    # --- Biomes -----------------------------------------------------------
    biomes_ast = resolve(model.decl("BIOMES"), model)
    if biomes_ast["t"] != "list":
        raise KotlinParseError("BIOMES doit être une liste")
    biome_defs = []
    for entry in biomes_ast["items"]:
        if entry["t"] != "call" or entry["name"] != "BiomeDefinition":
            raise KotlinParseError(f"BiomeDefinition attendu, trouvé {entry}")
        args = positional(entry)
        if len(args) < 4:
            raise KotlinParseError(f"BiomeDefinition incomplet : {entry}")
        biome_defs.append({
            "key": literal(args[0]),
            "name": literal(args[1]),
            "fromFloor": int(literal(args[2])),
            "title": literal(args[3]),
        })
    if len(biome_defs) != 48:
        raise KotlinParseError(f"48 biomes attendus, {len(biome_defs)} trouvés")

    # --- Pools de créatures et gardiens -----------------------------------
    pools_ast = resolve(model.decl("BIOME_POOLS"), model)
    if pools_ast["t"] != "map":
        raise KotlinParseError("BIOME_POOLS doit être une map")
    pools: dict[str, dict] = {}
    for key_node, value_node in pools_ast["pairs"]:
        key = str(literal(resolve(key_node, model)))
        pools[key] = parse_pool(value_node, model)

    biome_keys = [b["key"] for b in biome_defs]
    missing_pools = [k for k in biome_keys if k not in pools]
    if missing_pools:
        raise KotlinParseError(f"biomes sans pool : {missing_pools}")
    extra_pools = [k for k in pools if k not in biome_keys]
    if extra_pools:
        raise KotlinParseError(f"pools sans biome : {extra_pools}")

    all_mobs: list[dict] = []
    all_bosses: list[dict] = []
    mob_pools: dict[str, dict] = {}
    boss_pools: dict[str, list[str]] = {}
    for biome in biome_defs:
        key = biome["key"]
        pool = pools[key]
        mob_pools[key] = {
            "easy": [m["id"] for m in pool["easy"]],
            "mid": [m["id"] for m in pool["mid"]],
            "hard": [m["id"] for m in pool["hard"]],
        }
        boss_pools[key] = [b["id"] for b in pool["bosses"]]
        for tier in ("easy", "mid", "hard"):
            all_mobs.extend(pool[tier])
        all_bosses.extend(pool["bosses"])

    # Gardiens de jalon (hors rotation des pools).
    special_ast = resolve(model.decl("SPECIAL_BOSSES"), model)
    if special_ast["t"] != "list":
        raise KotlinParseError("SPECIAL_BOSSES doit être une liste")
    specials = []
    for entry in special_ast["items"]:
        if entry["t"] != "call" or entry["name"] != "BossTemplate":
            raise KotlinParseError(f"BossTemplate attendu, trouvé {entry}")
        specials.append(boss_from_call(entry))
    all_bosses.extend(specials)

    def parse_when_ints(section: str) -> dict[str, int | None]:
        return {
            name: (None if value == "null" else int(value))
            for name, value in re.findall(r'"([^"]+)"\s*->\s*(null|\d+)', section)
        }

    floor_section = model.text.split("fun specialBossFloor", 1)[1].split(
        "fun specialBossStep", 1)[0]
    step_section = model.text.split("fun specialBossStep", 1)[1].split(
        "fun allMobTemplates", 1)[0]
    special_floors = parse_when_ints(floor_section)
    special_steps = parse_when_ints(step_section)
    special_entries = []
    for boss in specials:
        if boss["name"] not in special_floors:
            raise KotlinParseError(f"palier manquant pour {boss['name']}")
        special_entries.append({
            **boss,
            "floor": special_floors[boss["name"]],
            "step": special_steps.get(boss["name"]),
        })

    creatures, _ = dedupe_by_id(all_mobs, "creatures")
    guardians, _ = dedupe_by_id(all_bosses, "gardiens")

    # --- Objets -----------------------------------------------------------
    loot_map_ast = resolve(model.decl("BIOME_LOOT"), model)
    if loot_map_ast["t"] != "map":
        raise KotlinParseError("BIOME_LOOT doit être une map")
    items_by_biome: dict[str, list[str]] = {}
    item_catalog_calls: list[dict] = []
    for key_node, value_node in loot_map_ast["pairs"]:
        key = str(literal(resolve(key_node, model)))
        entries = resolve(value_node, model)
        if entries["t"] != "list":
            raise KotlinParseError(f"BIOME_LOOT[{key}] doit être une liste")
        parsed = [parse_item(entry) for entry in entries["items"]]
        item_catalog_calls.extend(parsed)
        items_by_biome[key] = [item["id"] for item in parsed]

    generic_ast = resolve(model.decl("GENERIC_LOOT"), model)
    if generic_ast["t"] != "list":
        raise KotlinParseError("GENERIC_LOOT doit être une liste")
    generic_items = [parse_item(entry) for entry in generic_ast["items"]]
    items_by_biome["generic"] = [item["id"] for item in generic_items]
    item_catalog_calls.extend(generic_items)
    item_templates, _ = dedupe_by_id(item_catalog_calls, "objets")

    set_ids = string_list(model, "ITEM_SETS")
    if len(set_ids) != 26:
        raise KotlinParseError(f"26 sets attendus, {len(set_ids)} trouvés")

    label_section = model.text.split("fun setLabel", 1)[1].split(
        "fun setBonusDescription", 1)[0]
    set_labels = dict(re.findall(r'"([^"]+)"\s*->\s*"([^"]*)"', label_section))

    bonus_section = model.text.split("fun setBonusDescription", 1)[1].split(
        "fun titleFor", 1)[0]
    bonus_map: dict[str, tuple[str, str, str]] = {}
    for match in re.finditer(
        r'"([^"]+)"\s*->\s*if \(pieces >= 6\)\s*"([^"]*)"\s*'
        r'else if \(pieces >= 4\)\s*"([^"]*)"\s*else\s*"([^"]*)"',
        bonus_section,
    ):
        bonus_map[match.group(1)] = (match.group(2), match.group(3), match.group(4))
    missing_bonuses = [s for s in set_ids if s not in bonus_map]
    if missing_bonuses:
        raise KotlinParseError(f"bonus de set manquants : {missing_bonuses}")

    biome_sets_ast = resolve(model.decl("BIOME_SETS"), model)
    if biome_sets_ast["t"] != "map":
        raise KotlinParseError("BIOME_SETS doit être une map")
    sets_by_biome: dict[str, list[str]] = {}
    for key_node, value_node in biome_sets_ast["pairs"]:
        key = str(literal(resolve(key_node, model)))
        values = resolve(value_node, model)
        if values["t"] != "list":
            raise KotlinParseError(f"BIOME_SETS[{key}] doit être une liste")
        sets_by_biome[key] = [str(literal(resolve(v, model))) for v in values["items"]]

    effect_ids = string_list(model, "ITEM_EFFECTS")
    effect_label_section = model.text.split("fun effectLabel", 1)[1].split(
        "fun effectDescription", 1)[0]
    effect_desc_section = model.text.split("fun effectDescription", 1)[1].split(
        "fun itemScore", 1)[0]
    effect_labels = dict(re.findall(r'"([^"]+)"\s*->\s*"([^"]*)"', effect_label_section))
    effect_descriptions = dict(
        re.findall(r'"([^"]+)"\s*->\s*"([^"]*)"', effect_desc_section)
    )

    # --- Consommables -----------------------------------------------------
    consumables_ast = resolve(model.decl("CONSUMABLES"), model)
    if consumables_ast["t"] != "list":
        raise KotlinParseError("CONSUMABLES doit être une liste")
    consumables = [parse_consumable(entry) for entry in consumables_ast["items"]]

    # --- Serments ---------------------------------------------------------
    CURRENT_SOURCE = oaths
    oath_ast = resolve(oaths.decl("ALL"), oaths)
    if oath_ast["t"] != "list":
        raise KotlinParseError("OathEngine.ALL doit être une liste")
    oath_defs = [parse_oath(entry) for entry in oath_ast["items"]]
    reward_section = oaths.text.split("private fun baseRewardFor", 1)[1].split(
        "fun ensure", 1)[0]
    oath_rewards = {}
    for family, args in re.findall(
        r"OathFamily\.(\w+)\s*->\s*OathReward\(([^)]*)\)", reward_section
    ):
        values = [v.strip() for v in args.split(",")]
        oath_rewards[family] = {
            "gold": int(values[0]),
            "shards": int(values[1]),
            "itemChance": float(values[2]) if len(values) > 2 else 0.0,
        }
    pool_version_match = re.search(
        r"const val POOL_VERSION\s*=\s*(\d+)", oaths.text
    )
    pool_version = int(pool_version_match.group(1)) if pool_version_match else 1

    # --- Exploits ---------------------------------------------------------
    CURRENT_SOURCE = achievements
    ach_ast = resolve(achievements.decl("ALL"), achievements)
    if ach_ast["t"] != "list":
        raise KotlinParseError("Achievements.ALL doit être une liste")
    ach_defs = [parse_achievement(entry) for entry in ach_ast["items"]]
    category_section = achievements.text.split("enum class AchievementCategory", 1)[1].split(
        "enum class AchievementMetric", 1)[0]
    category_icons = dict(re.findall(r'(\w+)\("([^"]*)"\)', category_section))
    meta_match = re.search(r'const val META_ID\s*=\s*"([^"]+)"', achievements.text)
    meta_id = meta_match.group(1) if meta_match else ""

    # --- Assemblage -------------------------------------------------------
    documents: dict[str, dict] = {}

    documents["biomes.json"] = {
        "schemaVersion": SCHEMA_VERSION,
        "source": source_meta,
        "biomes": [
            {
                **biome,
                "poolKey": biome["key"],
                "lootBiome": biome["key"] if biome["key"] in items_by_biome else "generic",
                "setFamilies": sets_by_biome.get(biome["key"], []),
            }
            for biome in biome_defs
        ],
        "counts": {"biomes": len(biome_defs)},
    }

    documents["mobs.json"] = {
        "schemaVersion": SCHEMA_VERSION,
        "source": source_meta,
        "creatures": creatures,
        "pools": mob_pools,
        "counts": {"creatures": len(creatures)},
    }

    documents["bosses.json"] = {
        "schemaVersion": SCHEMA_VERSION,
        "source": source_meta,
        "guardians": guardians,
        "pools": boss_pools,
        "special": special_entries,
        "counts": {"guardians": len(guardians)},
    }

    documents["items.json"] = {
        "schemaVersion": SCHEMA_VERSION,
        "source": source_meta,
        "templates": item_templates,
        "byBiome": items_by_biome,
        "sets": [
            {
                "id": set_id,
                "label": set_labels.get(set_id, ""),
                "biomes": sorted(
                    key for key, values in sets_by_biome.items() if set_id in values
                ),
                "bonuses": {
                    "2": bonus_map[set_id][2],
                    "4": bonus_map[set_id][1],
                    "6": bonus_map[set_id][0],
                },
            }
            for set_id in set_ids
        ],
        "effects": [
            {
                "id": effect,
                "label": effect_labels.get(effect, ""),
                "description": effect_descriptions.get(effect, ""),
            }
            for effect in effect_ids
        ],
        "counts": {"templates": len(item_templates), "sets": len(set_ids)},
    }

    documents["consumables.json"] = {
        "schemaVersion": SCHEMA_VERSION,
        "source": source_meta,
        "consumables": consumables,
        "counts": {"consumables": len(consumables)},
    }

    documents["oaths.json"] = {
        "schemaVersion": SCHEMA_VERSION,
        "source": source_meta,
        "poolVersion": pool_version,
        "oaths": oath_defs,
        "rewards": oath_rewards,
        "counts": {"oaths": len(oath_defs)},
    }

    documents["achievements.json"] = {
        "schemaVersion": SCHEMA_VERSION,
        "source": source_meta,
        "metaId": meta_id,
        "categoryIcons": category_icons,
        "achievements": ach_defs,
        "counts": {"achievements": len(ach_defs)},
    }

    return documents


def dump_json(document: dict) -> str:
    text = json.dumps(document, ensure_ascii=False, indent=2)
    return text.replace("\r\n", "\n").replace("\r", "\n") + "\n"


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("--out", type=Path, default=DEFAULT_OUT,
                        help="répertoire de sortie (défaut : webapp/js/data)")
    parser.add_argument("--check", action="store_true",
                        help="ne rien écrire : construit et résume seulement")
    args = parser.parse_args(argv)

    try:
        documents = build_documents()
    except KotlinParseError as exc:
        print(f"ERREUR d'extraction : {exc}", file=sys.stderr)
        return 2

    out_dir: Path = args.out
    if not args.check:
        out_dir.mkdir(parents=True, exist_ok=True)
        for name, document in documents.items():
            (out_dir / name).write_text(dump_json(document), encoding="utf-8",
                                        newline="\n")

    summary = []
    for name, document in documents.items():
        count = document.get("counts", {})
        details = ", ".join(f"{k}={v}" for k, v in count.items())
        summary.append(f"  {name:<22} {details}")
    print("Export webapp — contenu extrait du moteur Kotlin")
    print("\n".join(summary))
    if not args.check:
        print(f"Écrit dans : {out_dir}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
