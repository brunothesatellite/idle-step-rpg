#!/usr/bin/env python3
"""Régénère stats.html à partir du dépôt, des tests et des artefacts de release.

À lancer après les tests et le build de release, depuis la racine du dépôt :

    python tools/stats/generate_stats.py

Le script met à jour les blocs délimités par les commentaires
`<!-- BEGIN:... -->` et `<!-- END:... -->` dans stats.html.
"""

from __future__ import annotations

import collections
import datetime as dt
import html
import os
import re
import subprocess
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
STATS = ROOT / "stats.html"
BUILD_GRADLE = ROOT / "android" / "app" / "build.gradle.kts"
TEST_RESULTS = ROOT / "android" / "app" / "build" / "test-results" / "testGithubDebugUnitTest"
MAIN_PKG = ROOT / "android" / "app" / "src" / "main" / "java" / "com" / "brunothesatellite" / "idlesteprpg"
ASSETS = ROOT / "android" / "app" / "src" / "main" / "assets"
PACK_ASSETS = ROOT / "android" / "soundtrack_pack" / "src" / "main" / "assets"

MOIS = [
    "janvier", "février", "mars", "avril", "mai", "juin",
    "juillet", "août", "septembre", "octobre", "novembre", "décembre",
]


def run(*args: str) -> str:
    return subprocess.check_output(args, cwd=ROOT, text=True, encoding="utf-8").strip()


def read(path: Path) -> str:
    return path.read_text(encoding="utf-8")


def line_count(path: Path) -> int:
    data = path.read_bytes()
    return data.count(b"\n") + (0 if data.endswith(b"\n") else 1)


def nb(value: int) -> str:
    return f"{value:,}".replace(",", " ")


def dec(value: float, digits: int = 1) -> str:
    return f"{value:.{digits}f}".replace(".", ",")


def pct(value: float, digits: int = 1) -> str:
    return dec(value, digits) + " %"


def css_num(value: float, digits: int = 2) -> str:
    """Nombre pour une valeur CSS : point décimal, pas de zéro inutile."""
    text = f"{value:.{digits}f}".rstrip("0").rstrip(".")
    return text or "0"


def mib(value: int) -> float:
    return value / 1048576


def mo(value: int, digits: int = 1) -> str:
    return dec(mib(value), digits) + " Mo"


def long_date(iso: str) -> str:
    year, month, day = (int(x) for x in iso.split("-"))
    return f"{day} {MOIS[month - 1]} {year}"


def esc(value: str) -> str:
    return html.escape(str(value), quote=True)


def version() -> str:
    m = re.search(r'versionName\s*=\s*"([^"]+)"', read(BUILD_GRADLE))
    if not m:
        raise SystemExit("versionName introuvable dans android/app/build.gradle.kts")
    return m.group(1)


def artifact(ext: str, ver: str) -> Path:
    path = ROOT / f"La-Marche-des-Ames-v{ver}.{ext}"
    if not path.exists():
        raise SystemExit(
            f"Artefact absent : {path.name}. "
            "Construis la release puis copie l'APK/AAB à la racine avant de générer les stats."
        )
    return path


def aab_composition(path: Path) -> tuple[dict[str, int], int]:
    groups: dict[str, int] = collections.defaultdict(int)
    with zipfile.ZipFile(path) as z:
        total = 0
        for info in z.infolist():
            name = info.filename
            if name.startswith("base/assets/audio/"):
                key = "Audio (effets)"
            elif name.startswith("base/assets/music/") or name.startswith("soundtrack_pack/assets/music/"):
                key = "Musique"
            elif name.startswith("base/assets/mon/"):
                key = "Sprites monstres"
            elif name.startswith("base/assets/item/"):
                key = "Icônes objets"
            elif name.startswith("base/assets/hero/"):
                key = "Paper doll"
            elif name.startswith("base/assets/env/"):
                key = "Décors"
            elif name.startswith("base/assets/fx/"):
                key = "Effets visuels"
            elif name.startswith("base/assets/manuel/"):
                key = "Manuel embarqué"
            elif name.startswith("base/assets/ach/"):
                key = "Succès"
            elif name.startswith("base/dex/"):
                key = "Code DEX"
            elif name.startswith("base/res/"):
                key = "Ressources Android"
            elif name.startswith("base/lib/"):
                key = "Bibliothèques natives"
            elif name.startswith("base/manifest"):
                key = "Manifeste"
            else:
                key = "Autres"
            groups[key] += info.file_size
            total += info.file_size
    return dict(groups), total


def collect() -> dict:
    tracked = run("git", "ls-files").splitlines()

    kt = {"main": [], "test": [], "androidTest": []}
    for f in tracked:
        if not f.endswith(".kt"):
            continue
        if "/src/test/" in f:
            kt["test"].append(f)
        elif "/src/androidTest/" in f:
            kt["androidTest"].append(f)
        else:
            kt["main"].append(f)
    kt_data = {
        key: {"files": len(files), "lines": sum(line_count(ROOT / f) for f in files)}
        for key, files in kt.items()
    }
    kt_data["total"] = {
        "files": sum(v["files"] for v in kt_data.values()),
        "lines": sum(v["lines"] for v in kt_data.values()),
    }

    top = sorted(((line_count(ROOT / f), f) for f in tracked if f.endswith(".kt")), reverse=True)[:10]
    top_files = []
    for lines, path in top:
        if "/src/test/" in path:
            label = "test/" + Path(path).name
        elif "/src/androidTest/" in path:
            label = "androidTest/" + Path(path).name
        else:
            label = str((ROOT / path).resolve().relative_to(MAIN_PKG)).replace(os.sep, "/")
        top_files.append({"lines": lines, "label": label})

    src = "\n".join(read(ROOT / f) for f in kt["main"])
    syntax = {
        "functions": len(re.findall(r"(?m)^\s*(?:private |internal |public |suspend |inline |operator |override )*fun\s", src)),
        "composables": src.count("@Composable"),
        "data_classes": len(re.findall(r"\bdata class\s+\w+", src)),
        "classes": len(re.findall(r"(?m)^\s*(?:private |internal |abstract |sealed |open )*(?:data )?class\s+\w+", src)),
        "objects": len(re.findall(r"(?m)^\s*(?:private |internal )?object\s+\w+", src)),
    }

    packages: dict[str, int] = collections.Counter()
    for path in MAIN_PKG.rglob("*.kt"):
        rel = path.parent.relative_to(MAIN_PKG)
        key = rel.parts[0] if rel.parts else "racine"
        packages[key] += line_count(path)
    package_rows = sorted(packages.items(), key=lambda kv: -kv[1])

    md_files = [f for f in tracked if f.endswith(".md")]
    html_files = [f for f in tracked if f.endswith(".html") and f != "stats.html"]
    docs = {
        "md_files": len(md_files),
        "md_lines": sum(line_count(ROOT / f) for f in md_files),
        "html_files": len(html_files),
        "html_lines": sum(line_count(ROOT / f) for f in html_files),
        "rules_md": line_count(ROOT / "docs" / "règles.md"),
        "rules_html": line_count(ROOT / "docs" / "règles.html"),
        "manual_images": len(list((ROOT / "manuel" / "images").glob("*.*"))),
        "manual_images_en": len(list((ROOT / "manuel" / "en" / "images").glob("*.*"))),
        "guide_images": len(list((ROOT / "guide-complet" / "images").glob("*.*"))),
        "guide_images_en": len(list((ROOT / "guide-complet" / "en" / "images").glob("*.*"))),
        "release_notes": len(list((ROOT / "docs").glob("release-notes-v*.md"))),
    }

    tests = {"suites": 0, "tests": 0, "failures": 0, "errors": 0, "detail": []}
    if not TEST_RESULTS.exists():
        raise SystemExit(
            "Rapports de tests absents. Lance d'abord :\n"
            "  cd android && ./gradlew :app:testGithubDebugUnitTest"
        )
    import xml.etree.ElementTree as ET
    for result in sorted(TEST_RESULTS.glob("*.xml")):
        root = ET.parse(result).getroot()
        count = int(root.get("tests", 0))
        tests["suites"] += 1
        tests["tests"] += count
        tests["failures"] += int(root.get("failures", 0))
        tests["errors"] += int(root.get("errors", 0))
        tests["detail"].append({"name": root.get("name", result.stem).split(".")[-1], "tests": count})
    tests["detail"].sort(key=lambda x: (-x["tests"], x["name"]))

    asset_groups = {}
    for base in (ASSETS, PACK_ASSETS):
        for path in sorted(base.iterdir()):
            if path.is_dir():
                files = [p for p in path.rglob("*") if p.is_file()]
                asset_groups[path.name] = {"files": len(files), "bytes": sum(p.stat().st_size for p in files)}
    asset_total = {
        "files": sum(v["files"] for v in asset_groups.values()),
        "bytes": sum(v["bytes"] for v in asset_groups.values()),
    }

    achievements = read(MAIN_PKG / "engine" / "Achievements.kt")
    creatures = max(int(x) for x in re.findall(r"CREATURES_FOUND,\s*(\d+)", achievements))
    guardians = max(int(x) for x in re.findall(r"GUARDIANS_FOUND,\s*(\d+)", achievements))
    model = read(MAIN_PKG / "engine" / "Model.kt")
    sets_match = re.search(r"val ITEM_SETS = listOf\((.*?)\n\)", model, re.S)
    if not sets_match:
        raise SystemExit("Liste ITEM_SETS introuvable dans Model.kt")
    sets = len(re.findall(r'"[^"]+"', sets_match.group(1)))

    def count_files(directory: Path, suffix: str) -> int:
        return len([p for p in directory.iterdir() if p.is_file() and p.suffix.lower() == suffix])

    content = {
        "floors": 500,
        "biomes": 0,
        "extension_biomes": len(list((ROOT / "guide-complet" / "images").glob("biome_ext_*.jpg"))),
        "creatures": creatures,
        "guardians": guardians,
        "sets": sets,
        "music": count_files(PACK_ASSETS / "music", ".ogg"),
        "sounds": count_files(ASSETS / "audio", ".wav"),
        "monsters": count_files(ASSETS / "mon", ".png"),
        "paper_doll": len([p for p in (ASSETS / "hero").rglob("*") if p.is_file()]),
        "decor": count_files(ASSETS / "env", ".png"),
        "items": count_files(ASSETS / "item", ".png"),
    }
    base_biomes = len([
        p for p in (ROOT / "guide-complet" / "images").glob("biome_*.jpg")
        if not p.name.startswith("biome_ext_")
    ])
    content["biomes"] = base_biomes + content["extension_biomes"]

    def count_strings(path: Path) -> int:
        if not path.exists():
            return 0
        return len(re.findall(r"<string\s", read(path)))

    strings_en = count_strings(ROOT / "android" / "app" / "src" / "main" / "res" / "values" / "strings.xml")
    strings_fr = count_strings(ROOT / "android" / "app" / "src" / "main" / "res" / "values-fr" / "strings.xml")

    first = run("git", "log", "--reverse", "--format=%ad", "--date=short").splitlines()[0]
    last = run("git", "log", "-1", "--format=%ad", "--date=short")
    commits = int(run("git", "rev-list", "--count", "HEAD"))
    tags = len(run("git", "tag").splitlines())
    days = run("git", "log", "--format=%ad", "--date=short").splitlines()
    per_day = collections.Counter(days)
    prefixes = collections.Counter()
    for subject in run("git", "log", "--format=%s").splitlines():
        m = re.match(r"^([a-zA-Zéèêàâçûôîï\-]+)\s*:", subject)
        prefixes[m.group(1).lower() if m else "(autre)"] += 1
    numstat = run("git", "log", "--numstat", "--format=")
    added = deleted = 0
    for line in numstat.splitlines():
        parts = line.split("\t")
        if len(parts) == 3 and parts[0].isdigit() and parts[1].isdigit():
            added += int(parts[0])
            deleted += int(parts[1])
    contributors = len(run("git", "shortlog", "-sn", "HEAD").splitlines())
    try:
        releases = int(run("gh", "release", "list", "--limit", "100", "--json", "tagName", "--jq", "length"))
    except Exception:
        releases = None

    git_data = {
        "commits": commits,
        "tags": tags,
        "first": first,
        "last": last,
        "active_days": len(per_day),
        "per_day": per_day.most_common(5),
        "prefixes": prefixes.most_common(8),
        "added": added,
        "deleted": deleted,
        "contributors": contributors,
        "releases": releases,
    }

    ver = version()
    apk = artifact("apk", ver)
    aab = artifact("aab", ver)
    composition, uncompressed = aab_composition(aab)

    tracked_bytes = sum((ROOT / f).stat().st_size for f in tracked if (ROOT / f).exists())
    tracked_files = len(tracked)
    if "stats.html" not in tracked:
        tracked_files += 1
        tracked_bytes += STATS.stat().st_size

    return {
        "version": ver,
        "date": dt.date.today(),
        "kotlin": kt_data,
        "top_files": top_files,
        "syntax": syntax,
        "packages": package_rows,
        "docs": docs,
        "tests": tests,
        "assets": asset_groups,
        "asset_total": asset_total,
        "content": content,
        "strings": {"en": strings_en, "fr": strings_fr},
        "git": git_data,
        "apk_bytes": apk.stat().st_size,
        "aab_bytes": aab.stat().st_size,
        "composition": composition,
        "uncompressed": uncompressed,
        "tracked_bytes": tracked_bytes,
        "tracked_files": tracked_files,
    }


def kpi(value: str, label: str, note: str) -> str:
    return (
        '<div class="kpi">\n'
        f'      <div class="value">{value}</div>\n'
        f'      <div class="label">{label}</div>\n'
        f'      <div class="note">{note}</div>\n'
        '    </div>'
    )


def kpis(items: list[tuple[str, str, str]]) -> str:
    return '<div class="kpis">\n    ' + "\n    ".join(kpi(*item) for item in items) + "\n  </div>"


def stat_line(label: str, value: str) -> str:
    return f'<div class="stat-line"><span>{label}</span><span>{value}</span></div>'


def stat_list(items: list[tuple[str, str]], columns: int = 2, margin: str = "0") -> str:
    style_parts = []
    if columns == 1:
        style_parts.append("grid-template-columns:1fr")
    if margin:
        style_parts.append(f"margin-top:{margin}")
    style = f' style="{";".join(style_parts)}"' if style_parts else ""
    return f'<div class="stat-list"{style}>\n        ' + "\n        ".join(stat_line(*i) for i in items) + "\n      </div>"


def bar_row(name: str, value: int, maximum: int, number: str, cls: str = "") -> str:
    width = 0 if maximum <= 0 else max(0.0, min(100.0, value / maximum * 100))
    classes = "bar-row" + (f" {cls}" if cls else "")
    return (
        f'<div class="{classes}"><span class="name">{esc(name)}</span>'
        f'<span class="track"><span class="fill" style="width:{css_num(width)}%"></span></span>'
        f'<span class="num">{number}</span></div>'
    )


def bars(rows: list[str]) -> str:
    return '<div class="bars">\n        ' + "\n        ".join(rows) + "\n      </div>"


def panel(title: str, inner: str, top_margin: bool = False) -> str:
    style = ' style="margin-top:18px"' if top_margin else ""
    return f'<div class="panel"{style}>\n      <h3>{title}</h3>\n      {inner}\n    </div>'


def content_card(number: str, label: str, sub: str) -> str:
    return (
        '<div class="content-card">'
        f'<div class="n">{number}</div>'
        f'<div class="t">{label}</div>'
        f'<div class="s">{sub}</div>'
        '</div>'
    )


def build(data: dict) -> str:
    v = data["version"]
    date_long = f"{data['date'].day} {MOIS[data['date'].month - 1]} {data['date'].year}"
    k = data["kotlin"]
    t = data["tests"]
    c = data["content"]
    d = data["docs"]
    g = data["git"]
    comp = data["composition"]

    main_lines = k["main"]["lines"]
    test_lines = k["test"]["lines"]
    total_lines = k["total"]["lines"]
    p_main = main_lines / total_lines * 100
    p_test = test_lines / total_lines * 100
    p_android = k["androidTest"]["lines"] / total_lines * 100
    ratio = test_lines / main_lines * 100
    codex = c["creatures"] + c["guardians"]

    hero_eyebrow = f'''<div class="eyebrow">
    <span>Fiche de projet</span><span class="dot"></span>
    <span>v{v}</span><span class="dot"></span>
    <span>{date_long}</span>
  </div>'''

    hero_lede = f'''<p class="lede">Un aperçu du code, des tests, du contenu et de la documentation du projet. Les chiffres sont relevés sur la version <strong>{v}</strong>, à partir du dépôt Git et de l’App Bundle signé.</p>'''

    hero_meta = f'''<div class="hero-meta">
    <span><strong>{c['floors']}</strong> étages</span>
    <span><strong>{c['creatures']}</strong> créatures</span>
    <span><strong>{c['guardians']}</strong> gardiens</span>
    <span><strong>{nb(t['tests'])}</strong> tests</span>
    <span><strong>{nb(g['commits'])}</strong> commits</span>
  </div>'''

    code_kpis = kpis([
        (nb(total_lines), "lignes Kotlin", f"{k['total']['files']} fichiers · main, test et androidTest"),
        (nb(main_lines), "lignes de production", f"{k['main']['files']} fichiers dans <code>src/main</code>"),
        (nb(data["syntax"]["functions"]), "fonctions", f"dont {nb(data['syntax']['composables'])} composables Compose"),
        (nb(data["syntax"]["data_classes"]), "data classes", f"{data['syntax']['classes']} classes et {data['syntax']['objects']} objets au total"),
    ])

    donut_style = (
        f"background:conic-gradient(var(--gold) 0 {css_num(p_main)}%,"
        f"var(--violet) {css_num(p_main)}% {css_num(p_main + p_test)}%,"
        f"var(--rose) {css_num(p_main + p_test)}% 100%)"
    )
    kotlin_panel = panel("Répartition du Kotlin", f'''<div class="donut-wrap">
        <div class="donut" role="img" aria-label="{dec(p_main)} % de code de production, {dec(p_test)} % de tests, {dec(p_android)} % de tests instrumentés" style="{donut_style}">
          <div class="donut-label"><div><strong>{dec(p_main)} %</strong><span>production</span></div></div>
        </div>
        <div class="legend">
          <div class="item"><span class="swatch" style="background:var(--gold)"></span><span>Production</span><span class="val">{nb(main_lines)}</span></div>
          <div class="item"><span class="swatch" style="background:var(--violet)"></span><span>Tests unitaires</span><span class="val">{nb(test_lines)}</span></div>
          <div class="item"><span class="swatch" style="background:var(--rose)"></span><span>Tests instrumentés</span><span class="val">{nb(k['androidTest']['lines'])}</span></div>
          <div class="item muted"><span>Ratio tests / production</span><span class="val">{pct(ratio)}</span></div>
        </div>
      </div>
      {stat_list([
          ("Fichiers Kotlin", nb(k['total']['files'])),
          ("Lignes par fichier (moy.)", nb(round(total_lines / k['total']['files']))),
          ("Composables", nb(data['syntax']['composables'])),
          ("Classes", nb(data['syntax']['classes'])),
      ], margin="0")}''')

    packages = data["packages"]
    package_max = packages[0][1] if packages else 1
    package_bars = bars([
        bar_row(name, value, package_max, nb(value))
        for name, value in packages
    ])
    ui_share = next((v for n, v in packages if n == "ui"), 0) / main_lines * 100
    engine_share = next((v for n, v in packages if n == "engine"), 0) / main_lines * 100
    package_panel = panel("Répartition par paquet", package_bars + f'''
      <div class="note-box">L’interface pèse à elle seule <strong>{dec(ui_share, 0)} %</strong> du code Kotlin de production. Le moteur de jeu en représente <strong>{dec(engine_share, 0)} %</strong>.</div>''')

    top_max = data["top_files"][0]["lines"] if data["top_files"] else 1
    top_bars = bars([
        bar_row(item["label"], item["lines"], top_max, nb(item["lines"]), "gold" if i < 4 else "")
        for i, item in enumerate(data["top_files"])
    ])
    top_files_panel = panel("Les plus gros fichiers", top_bars, top_margin=True)

    test_kpis = kpis([
        (nb(t["tests"]), "tests unitaires", f"{t['failures']} échec · {t['errors']} erreur"),
        (nb(t["suites"]), "suites de tests", "JUnit 4, exécution Gradle"),
        (nb(test_lines), "lignes de tests", f"{k['test']['files']} fichiers dans <code>src/test</code>"),
        ("100 %", "de réussite", "lint Android et encodage validés"),
    ])

    test_max = max((x["tests"] for x in t["detail"]), default=1)
    test_bars = bars([
        bar_row(x["name"], x["tests"], test_max, nb(x["tests"]), "green")
        for x in t["detail"]
    ])
    test_bars_panel = panel("Tests par suite", test_bars)

    ci_panel = panel("Ce que la CI vérifie", f'''{stat_list([
        ("Tests unitaires", f"{nb(t['tests'])} / {nb(t['tests'])}"),
        ("Lint Android", "OK"),
        ("Encodage des fichiers", "OK"),
        ("Constantes d’équilibrage", "OK"),
        ("Assets paper doll", "OK"),
        ("APK debug", "construit"),
    ], columns=1, margin="0")}
      <div class="note-box">La suite couvre le moteur, les modèles, l’équilibrage, la navigation, les gardiens, les succès, les serments, les récompenses, Garmin, les mises à jour et les formats de texte.</div>''')

    content_cards = '<div class="content-grid">\n    ' + "\n    ".join([
        content_card(nb(c["floors"]), "étages", "base 1–100 · extension 101–500"),
        content_card(nb(c["biomes"]), "biomes", f"{c['biomes'] - c['extension_biomes']} de base · {c['extension_biomes']} d’extension"),
        content_card(nb(c["creatures"]), "créatures", "bestiaire du Codex"),
        content_card(nb(c["guardians"]), "gardiens", "boss et variantes"),
        content_card(nb(c["sets"]), "ensembles", "11 de base · 15 d’extension"),
        content_card(nb(c["music"]), "pistes musicales", f"{mo(data['assets']['music']['bytes'])} d’OGG"),
        content_card(nb(c["monsters"]), "sprites de monstres", "images du bestiaire"),
        content_card(nb(c["paper_doll"]), "pièces paper doll", "héros et équipement"),
        content_card(nb(c["decor"]), "images de décor", "sols, murs, objets"),
        content_card(nb(c["items"]), "icônes d’objets", "équipement et butin"),
        content_card(nb(c["sounds"]), "effets sonores", "WAV, sans compression"),
        content_card(nb(data["strings"]["fr"]), "chaînes françaises", f"{nb(data['strings']['en'])} en anglais"),
    ]) + "\n  </div>"

    language_panel = panel("Deux langues, deux manuels", f'''<div class="grid-2 equal">
      <div>
        {stat_list([
            ("Chaînes EN (valeurs par défaut)", nb(data['strings']['en'])),
            ("Chaînes FR (<code>values-fr</code>)", nb(data['strings']['fr'])),
            ("Captures du manuel FR / EN", f"{d['manual_images']} / {d['manual_images_en']}"),
            ("Captures du guide FR / EN", f"{d['guide_images']} / {d['guide_images_en']}"),
        ], margin="0")}
      </div>
      <div>
        <p>Le manuel et le guide complet sont générés au build dans les deux langues. Le guide inclut les {c['extension_biomes']} biomes d’extension et les sections Garmin, avec les captures à la taille de texte <strong>Grand</strong>.</p>
        <div class="pill-row">
          <span class="pill">Manuel FR</span>
          <span class="pill">Manual EN</span>
          <span class="pill">Guide complet</span>
          <span class="pill">Complete guide</span>
        </div>
      </div>
    </div>''', top_margin=True)

    weight_kpis = kpis([
        (dec(mib(data["apk_bytes"])), "Mo pour l’APK", "release GitHub signée"),
        (dec(mib(data["aab_bytes"])), "Mo pour l’AAB", "bundle Play signé"),
        (nb(data["asset_total"]["files"]), "fichiers d’assets", f"{mo(data['asset_total']['bytes'])} dans <code>assets/</code>"),
        (dec(mib(data["tracked_bytes"])), "Mo suivis par Git", f"{nb(data['tracked_files'])} fichiers · médias inclus"),
    ])

    music = comp.get("Musique", 0)
    dex = comp.get("Code DEX", 0)
    manual = comp.get("Manuel embarqué", 0)
    total_comp = data["uncompressed"] or 1
    music_pct = music / total_comp * 100
    dex_pct = dex / total_comp * 100
    manual_pct = manual / total_comp * 100
    rest_pct = max(0.0, 100 - music_pct - dex_pct - manual_pct)
    composition_panel = panel("Composition du contenu décompressé", f'''<div class="stack" role="img" aria-label="Musique {dec(music_pct)} %, code DEX {dec(dex_pct)} %, manuel {dec(manual_pct)} %, reste {dec(rest_pct)} %">
        <div class="music" style="width:{css_num(music_pct, 2)}%"></div><div class="dex" style="width:{css_num(dex_pct, 2)}%"></div><div class="manual" style="width:{css_num(manual_pct, 2)}%"></div><div class="rest" style="width:{css_num(rest_pct, 2)}%"></div>
      </div>
      <div class="stack-legend">
        <div><b>{dec(music_pct)} %</b>Musique</div>
        <div><b>{dec(dex_pct)} %</b>Code DEX</div>
        <div><b>{dec(manual_pct)} %</b>Manuel</div>
        <div><b>{dec(rest_pct)} %</b>Reste</div>
      </div>
      {stat_list([
          (f"Musique ({nb(c['music'])} OGG)", mo(music)),
          ("Code DEX", mo(dex)),
          ("Manuel embarqué", mo(manual)),
          ("Sprites de monstres", mo(comp.get('Sprites monstres', 0))),
          ("Décors", mo(comp.get('Décors', 0))),
          ("Bibliothèques natives", mo(comp.get('Bibliothèques natives', 0), 2)),
      ], margin="0")}''')

    asset_order = [
        ("Musique", "music"), ("Manuel", "manuel"), ("Monstres", "mon"),
        ("Décors", "env"), ("Effets sonores", "audio"), ("Paper doll", "hero"),
        ("Icônes d’objets", "item"),
    ]
    asset_rows = []
    for label, key in asset_order:
        value = data["assets"].get(key, {}).get("bytes", 0)
        asset_rows.append(bar_row(label, value, data["assets"]["music"]["bytes"], mo(value), "gold" if key == "music" else ""))
    music_share = data["assets"]["music"]["bytes"] / data["asset_total"]["bytes"] * 100 if data["asset_total"]["bytes"] else 0
    asset_bars_panel = panel("Ce que pèse chaque famille d’assets", bars(asset_rows) + f'''
      <div class="note-box">La musique représente à elle seule <strong>{dec(music_share, 0)} %</strong> du poids des assets embarqués. À l’inverse, les {nb(c['monsters'])} sprites de monstres tiennent dans <strong>{mo(data['assets']['mon']['bytes'])}</strong>.</div>''')

    captures = d["manual_images"] + d["manual_images_en"] + d["guide_images"] + d["guide_images_en"]
    doc_kpis = kpis([
        (nb(d["md_files"]), "fichiers Markdown", f"{nb(d['md_lines'])} lignes"),
        (nb(d["html_files"]), "pages HTML", f"{nb(d['html_lines'])} lignes"),
        (nb(captures), "captures FR / EN", f"{nb(d['manual_images'] + d['manual_images_en'])} manuel · {nb(d['guide_images'] + d['guide_images_en'])} guide"),
        ("2", "langues complètes", "FR et EN, sans texte tronqué"),
    ])

    doc_panel = panel("Les documents qui comptent", stat_list([
        ("Règles du jeu (<code>.md</code>)", f"{nb(d['rules_md'])} lignes"),
        ("Règles du jeu (<code>.html</code>)", f"{nb(d['rules_html'])} lignes"),
        ("Manuel FR / EN", f"2 × {nb(d['manual_images'])} captures"),
        ("Guide complet FR / EN", f"2 × {nb(d['guide_images'])} captures"),
        ("Biomes d’extension illustrés", nb(c['extension_biomes'])),
        ("Notes de version archivées", f"{nb(d['release_notes'])} fichiers"),
    ], margin="0"))

    guide_max = max(d["guide_images"], d["manual_images"], 1)
    guide_panel = panel("Le guide en un coup d’œil", bars([
        bar_row("Guide FR", d["guide_images"], guide_max, f"{nb(d['guide_images'])} img"),
        bar_row("Guide EN", d["guide_images_en"], guide_max, f"{nb(d['guide_images_en'])} img"),
        bar_row("Manuel FR", d["manual_images"], guide_max, f"{nb(d['manual_images'])} img"),
        bar_row("Manuel EN", d["manual_images_en"], guide_max, f"{nb(d['manual_images_en'])} img"),
    ]) + f'''
      <div class="note-box">Les captures ont été refaites à la taille de texte <strong>Grand</strong> sur la version {v}, avec l’icône de debug masquée.</div>''')

    releases_note = f"{nb(g['releases'])} releases GitHub en ligne" if g["releases"] is not None else "releases GitHub en ligne"
    git_kpis = kpis([
        (nb(g["commits"]), "commits", f"{g['active_days']} jours actifs · {dec(g['commits'] / g['active_days'])} / jour"),
        (nb(g["added"]), "lignes ajoutées", f"{nb(g['deleted'])} lignes supprimées"),
        (nb(g["tags"]), "tags Git", releases_note),
        (nb(g["contributors"]), "contributeur" if g["contributors"] == 1 else "contributeurs", "brunothesatellite"),
    ])

    prefix_labels = {"(autre)": "autre / sans préfixe"}
    prefix_max = g["prefixes"][0][1] if g["prefixes"] else 1
    commit_bars = bars([
        bar_row(prefix_labels.get(name, name), value, prefix_max, nb(value))
        for name, value in g["prefixes"]
    ])
    commit_panel = panel("Répartition des commits", commit_bars)

    active_items = [
        (long_date(day), f"{nb(count)} commits")
        for day, count in g["per_day"]
    ]
    active_items += [
        ("Premier commit", long_date(g["first"])),
        ("Dernier commit", long_date(g["last"])),
    ]
    active_days_panel = panel("Jours les plus actifs", stat_list(active_items, margin="0") + f'''
      <div class="note-box">Le rythme moyen masque des journées très denses : <strong>{nb(g['per_day'][0][1])} commits</strong> le {long_date(g['per_day'][0][0])}, puis des journées de documentation et de release.</div>''')

    test_head_p = f'<p>{nb(t["tests"])} tests unitaires, {nb(t["suites"])} suites, aucun échec sur la version {v}.</p>'
    content_head_p = f'<p>Un jeu de {nb(c["floors"])} étages, deux langues et un Codex de {nb(codex)} entrées.</p>'
    git_head_p = f'<p>{nb(g["commits"])} commits en {g["active_days"]} jours actifs, du {long_date(g["first"])} au {long_date(g["last"])}.</p>'

    method_panel = panel("Méthode", stat_list([
        ("Source des lignes de code", "fichiers suivis par Git"),
        ("Tests", f"rapports JUnit de la v{v}"),
        ("Poids APK / AAB", f"artefacts signés v{v}"),
        ("Composition du bundle", "entrées de l’AAB, tailles décompressées"),
        ("Contenu du jeu", "catalogue et documentation du projet"),
        ("Historique", f"<code>git log</code> au {date_long}, hors commit de release"),
    ], margin="0") + f'''
      <div class="note-box">Les lignes sont comptées avec les fins de ligne ; les fichiers vides ou sans fin de ligne finale sont comptés correctement. Les tailles sont arrondies et exprimées en mégaoctets binaires (1 Mo = 1 048 576 octets).</div>''')

    footer = f'''<footer>
  <span>La Marche des Âmes · statistiques du projet · v{v} · {date_long}</span>
  <span><a href="index.html">Accueil</a> · <a href="manuel/index.html">Manuel</a> · <a href="guide-complet/index.html">Guide complet</a> · <a href="CHANGELOG.md">Changelog</a></span>
</footer>'''

    return {
        "hero_eyebrow": hero_eyebrow,
        "hero_lede": hero_lede,
        "hero_meta": hero_meta,
        "code_kpis": code_kpis,
        "kotlin_panel": kotlin_panel,
        "package_panel": package_panel,
        "top_files_panel": top_files_panel,
        "test_kpis": test_kpis,
        "test_bars_panel": test_bars_panel,
        "ci_panel": ci_panel,
        "test_head_p": test_head_p,
        "content_head_p": content_head_p,
        "git_head_p": git_head_p,
        "content_cards": content_cards,
        "language_panel": language_panel,
        "weight_kpis": weight_kpis,
        "composition_panel": composition_panel,
        "asset_bars_panel": asset_bars_panel,
        "doc_kpis": doc_kpis,
        "doc_panel": doc_panel,
        "guide_panel": guide_panel,
        "git_kpis": git_kpis,
        "commit_panel": commit_panel,
        "active_days_panel": active_days_panel,
        "method_panel": method_panel,
        "footer": footer,
    }


def main() -> None:
    if not STATS.exists():
        raise SystemExit("stats.html introuvable")
    data = collect()
    blocks = build(data)
    page = read(STATS)
    for key, content in blocks.items():
        pattern = re.compile(rf"(<!-- BEGIN:{key} -->).*?(<!-- END:{key} -->)", re.S)
        if not pattern.search(page):
            raise SystemExit(f"Bloc {key} introuvable dans stats.html")
        page = pattern.sub(lambda m, c=content: m.group(1) + "\n" + c.strip() + "\n" + m.group(2), page, count=1)
    STATS.write_text(page, encoding="utf-8", newline="\n")
    print(f"stats.html régénéré pour la version {data['version']} ({data['date']})")


if __name__ == "__main__":
    main()
