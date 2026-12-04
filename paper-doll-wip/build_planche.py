import re
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
root = HERE.parent

sys.path.insert(0, str(HERE))
import build_mockup as m

model = (root / "android/app/src/main/java/com/brunothesatellite/idlesteprpg/engine/Model.kt").read_text(encoding="utf-8")
pattern = re.compile(r'Item\(\s*"([^"]+)",\s*"([^"]+)",\s*"([^"]+)",\s*"([^"]+)",\s*"([^"]+)"')
SLOTS = ["weapon", "head", "body", "hands", "feet", "talisman"]
SLOT_FR = {"weapon": "ARME", "head": "TÊTE", "body": "CORPS", "hands": "MAINS", "feet": "PIEDS", "talisman": "TALISMAN"}
SLOT_LABEL = {"weapon": "Armes", "head": "Têtes", "body": "Corps", "hands": "Mains", "feet": "Pieds", "talisman": "Talismans"}
RARITIES = ["common", "uncommon", "rare", "epic", "legendary"]
RARITY_FR = {"common": "Commun", "uncommon": "Inhabituel", "rare": "Rare", "epic": "Épique", "legendary": "Légendaire"}

catalog = []
seen = set()
for ident, name, slot, rarity, icon in pattern.findall(model):
    if slot not in SLOTS:
        continue
    icon_name = Path(icon).name
    key = (slot, icon_name, name)
    if key in seen:
        continue
    seen.add(key)
    catalog.append((slot, icon_name, name, rarity))
catalog.sort(key=lambda x: (SLOTS.index(x[0]), x[2].lower()))


def stage(items, label, fusion=0, current=False, shape_rarity=None):
    sprite = (
        m.layer_html(m.current_layers(items))
        if current
        else m.palette_html(items, fusion, shape_rarity=shape_rarity)
    )
    return f'<div class="cell"><div class="stage"><div class="sprite">{sprite}</div></div><div class="cell-label">{label}</div></div>'


def item_row(slot, icon, name, rarity):
    slot_fr = SLOT_FR[slot]
    base = [(slot_fr, icon, name, rarity)]
    cells = [stage(base, "ACTUEL", current=True)]
    for r in RARITIES:
        cells.append(
            stage([(slot_fr, icon, name, r)], RARITY_FR[r], shape_rarity="rare")
        )
    header = f'''<div class="row-head"><img src="{m.item(icon)}" alt=""><div><div class="item-name">{name}</div><div class="item-meta">{RARITY_FR[rarity]} · {slot_fr}</div></div></div>'''
    return f'<div class="row">{header}{"".join(cells)}</div>'


sections = ""
for slot in SLOTS:
    rows = [x for x in catalog if x[0] == slot]
    if not rows:
        continue
    sections += f'<section><h2>{SLOT_LABEL[slot]}</h2><div class="table">'
    sections += '<div class="row header-row"><div class="row-head">ÉQUIPEMENT</div>' + ''.join(
        f'<div class="cell-label">{x}</div>' for x in ["ACTUEL", "COMMUN", "INHABITUEL", "RARE", "ÉPIQUE", "LÉGENDAIRE"]
    ) + '</div>'
    sections += ''.join(item_row(*x) for x in rows) + '</div></section>'

html = f'''<!doctype html>
<html lang="fr">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Kaelen — matrice complète des équipements</title>
<style>
:root{{color-scheme:dark;--bg:#08060c;--panel:#171121;--panel2:#21182d;--line:#3a2d4b;--gold:#e8c27a;--gold-light:#f6dda6;--muted:#9587a8;--text:#f0e2c4}}
*{{box-sizing:border-box}}
body{{margin:0;padding:24px 14px 50px;background:radial-gradient(900px 420px at 50% -10%,#2a1b0d 0%,transparent 60%),linear-gradient(180deg,#0b0810,#08060c);color:var(--text);font-family:ui-monospace,"Cascadia Mono",Consolas,monospace}}
.wrap{{width:min(1500px,100%);margin:0 auto}}
h1{{margin:0 0 6px;color:var(--gold-light);font-size:22px}}
h2{{margin:20px 0 8px;color:var(--gold);font-size:11px;letter-spacing:.12em;text-transform:uppercase}}
.sub{{margin:0 0 14px;color:var(--muted);font-size:10px;line-height:1.5}}
.legend{{display:flex;flex-wrap:wrap;gap:9px;margin:12px 0 18px;padding:9px 11px;border:1px solid var(--line);background:rgba(23,17,33,.7);font-size:9px;color:var(--muted)}}
.legend b{{color:var(--gold-light)}} .sw{{display:inline-block;width:8px;height:8px;margin-right:4px;transform:rotate(45deg)}}
.table{{width:max-content;max-width:100%;overflow-x:auto;border:1px solid var(--line);background:rgba(23,17,33,.3);padding:5px}}
.row{{display:grid;grid-template-columns:190px repeat(6,82px);gap:4px;align-items:center;border-bottom:1px solid rgba(58,45,75,.5);padding:4px 0;min-width:700px}}
.header-row{{position:sticky;top:0;z-index:10;background:#171121;border-bottom:1px solid var(--line)}}
.row-head{{display:flex;align-items:center;gap:7px;min-width:0;padding-left:4px}}
.row-head img{{width:32px;height:32px;object-fit:contain;image-rendering:pixelated;border:1px solid var(--line);background:rgba(8,6,12,.5)}}
.header-row .row-head{{font-size:8px;color:var(--muted);letter-spacing:.08em}}
.item-name{{font-size:8px;color:var(--text);white-space:nowrap;overflow:hidden;text-overflow:ellipsis;max-width:135px}}
.item-meta{{font-size:7px;color:var(--muted);margin-top:2px}}
.cell{{text-align:center;min-width:0}}
.stage{{width:76px;height:76px;margin:0 auto;position:relative;background:radial-gradient(circle at 50% 45%,#251b32 0%,#0d0914 70%);border:1px solid var(--line);border-radius:4px;overflow:hidden}}
.sprite{{position:absolute;inset:0;width:100%;height:100%}}
.sprite-layer,.wear{{position:absolute;inset:0;width:100%;height:100%;object-fit:contain;image-rendering:pixelated}}
.cell-label{{font-size:6.7px;color:var(--muted);margin-top:3px;min-height:17px}}
.note{{margin-top:22px;padding:11px 13px;border-left:3px solid var(--gold);background:rgba(232,194,122,.06);color:var(--muted);font-size:10px;line-height:1.6}}
</style>
</head>
<body>
<div class="wrap">
<h1>KAELEN — MATRICE COMPLÈTE</h1>
<p class="sub">Une ligne par équipement. Chaque colonne montre Kaelen portant <b>uniquement cet objet</b> : rendu actuel, puis les cinq raretés avec la même silhouette et les colorations correspondantes. Les gants et gantelets sont rendus sur la main libre ; les talismans sont de petits bijoux portés au torse.</p>
<div class="legend">
  <span><b>Rareté :</b></span><span><i class="sw" style="background:#b9b3ad"></i>Commun</span><span><i class="sw" style="background:#8ed39b"></i>Inhabituel</span><span><i class="sw" style="background:#6fb7ff"></i>Rare</span><span><i class="sw" style="background:#c79bff"></i>Épique</span><span><i class="sw" style="background:#ffd36e"></i>Légendaire</span>
</div>
{sections}
<div class="note"><b>Lecture.</b> La rareté est une <b>teinte discrète sur les reflets</b> de la pièce. Les boucliers restent les couches du paper doll recolorées ; les pièces trop détaillées (heaume elfique, masque de gnoll) sont simplifiées en trois tons. La carapace d’abîme reprend l’icône moulée sur le torse, les talismans sont des pendentifs 32 px et le heaume gravé porte de petites piques. La fusion n’a plus de marqueur visuel. Aucun commit.</div>
</div>
</body>
</html>'''

(HERE / "kaelen_planche.html").write_text(html, encoding="utf-8")
print(HERE / "kaelen_planche.html")
print("items", len(catalog))
