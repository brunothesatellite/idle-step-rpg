"""Génère la page équipement du guide et l'insère dans les guides FR/EN.

La planche de validation (kaelen_planche.html) est copiée en page autonome
pour le guide. La colonne « ACTUEL » reçoit la version courante du projet.
"""

import re
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent
GUIDE = ROOT / "guide-complet"
PLANCHE = HERE / "kaelen_planche.html"
BUILD_GRADLE = ROOT / "android/app/build.gradle.kts"
VERSION = re.search(
    r'versionName\s*=\s*"([^"]+)"',
    BUILD_GRADLE.read_text(encoding="utf-8"),
).group(1)
START = "<!-- EQUIPMENT-ANNEX-START -->"
END = "<!-- EQUIPMENT-ANNEX-END -->"

FR_SECTION = """<!-- EQUIPMENT-ANNEX-START -->
<section id="equipement-annexe">
  <h2>Annexe — Équipement</h2>
  <p>Planche de contrôle du paper doll : chaque ligne montre Kaelen portant uniquement l'objet, dans les cinq raretés. La colonne <strong>0.29.1</strong> correspond au rendu actuel du jeu.</p>
  <p><a href="equipement.html" target="_blank" rel="noopener">Ouvrir la planche complète</a></p>
  <div style="border:1px solid #3a2d4b;border-radius:6px;overflow:hidden;background:#08060c;margin:12px 0">
    <iframe src="equipement.html" title="Planche des équipements" loading="lazy" style="width:100%;height:1200px;border:0;display:block"></iframe>
  </div>
  <p class="top"><a href="#top">Haut de page</a></p>
</section>
<!-- EQUIPMENT-ANNEX-END -->"""

EN_SECTION = """<!-- EQUIPMENT-ANNEX-START -->
<section id="equipment-appendix">
  <h2>Appendix — Equipment</h2>
  <p>Paper doll control sheet: each row shows Kaelen wearing only that item, across the five rarities. The <strong>0.29.1</strong> column is the current in-game look. Item names are shown as in the game data (French).</p>
  <p><a href="equipement.html" target="_blank" rel="noopener">Open the full sheet</a></p>
  <div style="border:1px solid #3a2d4b;border-radius:6px;overflow:hidden;background:#08060c;margin:12px 0">
    <iframe src="equipement.html" title="Equipment sheet" loading="lazy" style="width:100%;height:1200px;border:0;display:block"></iframe>
  </div>
  <p class="top"><a href="#top">Back to top</a></p>
</section>
<!-- EQUIPMENT-ANNEX-END -->"""

FR_SECTION = FR_SECTION.replace("0.29.1", VERSION)
EN_SECTION = EN_SECTION.replace("0.29.1", VERSION)


def english_planche(html: str) -> str:
    text = html.replace('lang="fr"', 'lang="en"')
    text = text.replace(
        "<title>Kaelen — matrice complète des équipements</title>",
        "<title>Kaelen — equipment sheet</title>",
    )
    text = text.replace(
        "<h1>KAELEN — MATRICE COMPLÈTE</h1>",
        "<h1>KAELEN — EQUIPMENT SHEET</h1>",
    )
    text = re.sub(
        r'<p class="sub">.*?</p>',
        '<p class="sub">One row per item. Each column shows Kaelen wearing <b>only that item</b>: '
        "the current look, then the five rarities with the same silhouette and matching colours. "
        "Gloves and gauntlets are worn on the free hand; talismans are small chest pendants. "
        "Item names are shown as in the game data (French).</p>",
        text,
        count=1,
        flags=re.S,
    )
    for fr, en in [
        ("Rareté :", "Rarity:"),
        (">Commun<", ">Common<"),
        (">Inhabituel<", ">Uncommon<"),
        (">Épique<", ">Epic<"),
        (">Légendaire<", ">Legendary<"),
        (">Commun ·", ">Common ·"),
        (">Inhabituel ·", ">Uncommon ·"),
        (">Épique ·", ">Epic ·"),
        (">Légendaire ·", ">Legendary ·"),
        (">COMMUN<", ">COMMON<"),
        (">INHABITUEL<", ">UNCOMMON<"),
        (">ÉPIQUE<", ">EPIC<"),
        (">LÉGENDAIRE<", ">LEGENDARY<"),
        (">Armes<", ">Weapons<"),
        (">Têtes<", ">Heads<"),
        (">Corps<", ">Bodies<"),
        (">Mains<", ">Hands<"),
        (">Pieds<", ">Feet<"),
        (" · ARME", " · WEAPON"),
        (" · TÊTE", " · HEAD"),
        (" · CORPS", " · BODY"),
        (" · MAINS", " · HANDS"),
        (" · PIEDS", " · FEET"),
        (" · TALISMAN", " · TALISMAN"),
    ]:
        text = text.replace(fr, en)
    text = re.sub(
        r'<div class="note">.*?</div>',
        '<div class="note"><b>Reading.</b> Rarity is a subtle tint on the two lightest tones of the item. '
        "Shields keep the recoloured paper-doll layers; over-detailed pieces (elven helm, gnoll mask) are "
        "reduced to three tones. The abyss carapace is the item icon moulded onto the torso, talismans are "
        "32 px pendants, and the engraved helm has small spikes. Fusion has no visual marker. No commit.</div>",
        text,
        count=1,
        flags=re.S,
    )
    return text.replace(">ACTUEL<", f">{VERSION}<")


def insert_annex(path: Path, section: str, toc_anchor: str, toc_text: str):
    if not path.exists():
        print("absent:", path)
        return
    text = path.read_text(encoding="utf-8")
    block = f"{START}\n{section}\n{END}" if not section.startswith(START) else section
    if START in text and END in text:
        text = re.sub(
            re.escape(START) + r".*?" + re.escape(END),
            block,
            text,
            count=1,
            flags=re.S,
        )
    else:
        text = text.replace("<footer>", block + "\n\n<footer>", 1)
    toc = f'<li><a href="#{toc_anchor}">{toc_text}</a></li>'
    if f'href="#{toc_anchor}"' not in text:
        text = text.replace(
            '<li><a href="#codex-annexe">Annexe : Codex complet</a></li>',
            '<li><a href="#codex-annexe">Annexe : Codex complet</a></li>\n    ' + toc,
            1,
        )
        text = text.replace(
            '<li><a href="#codex-annexe">Appendix: Complete Codex</a></li>',
            '<li><a href="#codex-annexe">Appendix: Complete Codex</a></li>\n    ' + toc,
            1,
        )
    path.write_text(text, encoding="utf-8")
    print("guide:", path)


def main():
    html = PLANCHE.read_text(encoding="utf-8")
    fr = html.replace(">ACTUEL<", f">{VERSION}<")
    (GUIDE / "equipement.html").write_text(fr, encoding="utf-8")
    print("page:", GUIDE / "equipement.html")

    en = english_planche(html)
    (GUIDE / "en" / "equipement.html").write_text(en, encoding="utf-8")
    print("page:", GUIDE / "en" / "equipement.html")

    insert_annex(
        GUIDE / "index.html", FR_SECTION, "equipement-annexe", "Annexe : Équipement"
    )
    insert_annex(
        GUIDE / "index.template.html",
        FR_SECTION,
        "equipement-annexe",
        "Annexe : Équipement",
    )
    insert_annex(
        GUIDE / "en" / "index.html",
        EN_SECTION,
        "equipment-appendix",
        "Appendix: Equipment",
    )
    insert_annex(
        GUIDE / "index.en.template.html",
        EN_SECTION,
        "equipment-appendix",
        "Appendix: Equipment",
    )


if __name__ == "__main__":
    main()
