"""Redessine les glyphes « two » et « five » de Pixelify Sans en pixel-art lisible.

Les glyphes sont construits comme les autres chiffres de Pixelify Sans : union
de blocs 5x7 sur la grille pixel de la police (mêmes coordonnées de cellules
pour le poids Regular 400 et le poids Bold 700). Seuls « two » et « five » sont
modifiés ; leur avance (586 unités pour 1000 upem) et leurs roulements sont
conservés.

Usage :
    python tools/fix_pixelify_glyphs.py
"""
from __future__ import annotations

from fontTools.ttLib import TTFont
from fontTools.ttLib.tables import ttProgram
from fontTools.ttLib.tables._g_l_y_f import Glyph, GlyphCoordinates
from fontTools.ttLib.tables._g_v_a_r import TupleVariation

# Grille pixel de Pixelify Sans (upem = 1000).
# Regular (wght = 400) : 5 colonnes x 7 rangées.
XL = [60, 151, 241, 333, 423]
XR = [161, 251, 343, 433, 525]
YB = [-12, 78, 169, 260, 350, 440, 530]
YT = [88, 179, 270, 359, 450, 540, 631]

# Bold (wght = 700) : mêmes cellules, blocs plus épais.
XLB = [61, 149, 237, 326, 414]
XRB = [188, 276, 365, 453, 542]
YBB = [-11, 74, 160, 246, 331, 416, 501]
YTB = [125, 211, 297, 381, 467, 552, 638]

# Bitmaps des glyphes corrigés (7 rangées de haut en bas, 5 colonnes).
GLYPHS = {
    "two": [
        ".###.",
        "#...#",
        "....#",
        "...#.",
        "..#..",
        ".#...",
        "#####",
    ],
    "five": [
        ".###.",
        "#....",
        "#....",
        "####.",
        "....#",
        "....#",
        "#####",
    ],
}

FILES = [
    "android/app/src/main/res/font/pixelify_sans.ttf",
    "android/app/src/main/res/raw/pixelify_sans.woff2",
    "assets/fonts/pixelify-sans.woff2",
]


def cells_from_bitmap(rows: list[str]) -> list[tuple[int, int]]:
    cells = []
    for idx, row in enumerate(rows):
        r = 6 - idx
        for c, ch in enumerate(row):
            if ch == "#":
                cells.append((c, r))
    return cells


def union_outline(cells, x_l, x_r, y_b, y_t):
    """Trace le contour extérieur (horaire) de l'union des blocs pixel."""
    xs = sorted(set(x_l + x_r))
    ys = sorted(set(y_b + y_t))
    nx, ny = len(xs) - 1, len(ys) - 1
    grid = [[False] * ny for _ in range(nx)]
    for c, r in cells:
        for i in range(nx):
            if xs[i] >= x_l[c] and xs[i + 1] <= x_r[c]:
                for j in range(ny):
                    if ys[j] >= y_b[r] and ys[j + 1] <= y_t[r]:
                        grid[i][j] = True

    edges = []
    for i in range(nx):
        for j in range(ny):
            if not grid[i][j]:
                continue
            x0, x1 = xs[i], xs[i + 1]
            y0, y1 = ys[j], ys[j + 1]
            if j == 0 or not grid[i][j - 1]:
                edges.append(((x0, y0), (x1, y0)))
            if i == nx - 1 or not grid[i + 1][j]:
                edges.append(((x1, y0), (x1, y1)))
            if j == ny - 1 or not grid[i][j + 1]:
                edges.append(((x1, y1), (x0, y1)))
            if i == 0 or not grid[i - 1][j]:
                edges.append(((x0, y1), (x0, y0)))

    nxt = {}
    for a, b in edges:
        nxt.setdefault(a, []).append(b)
    loops = []
    while nxt:
        start = next(iter(nxt))
        loop = [start]
        cur = start
        while True:
            b = nxt[cur].pop()
            if not nxt[cur]:
                del nxt[cur]
            if b == start:
                break
            loop.append(b)
            cur = b
        changed = True
        while changed:
            changed = False
            m = len(loop)
            out = []
            for k in range(m):
                p, q, r = loop[(k - 1) % m], loop[k], loop[(k + 1) % m]
                collinear = (q[0] - p[0]) * (r[1] - q[1]) == (q[1] - p[1]) * (r[0] - q[0])
                if collinear:
                    changed = True
                    continue
                out.append(q)
            loop = out
        loops.append(loop[::-1])

    def signed_area(points):
        return sum(
            points[i][0] * points[(i + 1) % len(points)][1]
            - points[(i + 1) % len(points)][0] * points[i][1]
            for i in range(len(points))
        ) / 2

    loops.sort(key=lambda pts: -abs(signed_area(pts)))
    return loops


def flatten(loops):
    coords, ends = [], []
    for contour in loops:
        coords.extend(contour)
        ends.append(len(coords) - 1)
    return coords, ends


def patch_font(path: str) -> None:
    font = TTFont(path)
    flavor = font.flavor
    cmap = font.getBestCmap()

    for glyph_name, bitmap in GLYPHS.items():
        codepoint = ord("2" if glyph_name == "two" else "5")
        if cmap[codepoint] != glyph_name:
            raise SystemExit(
                f"{path}: cmap[{codepoint!r}] pointe sur {cmap[codepoint]!r}, "
                f"attendu {glyph_name!r}"
            )

        cells = cells_from_bitmap(bitmap)
        regular_loops = union_outline(cells, XL, XR, YB, YT)
        bold_loops = union_outline(cells, XLB, XRB, YBB, YTB)
        reg_pts, ends = flatten(regular_loops)
        bold_pts, _ = flatten(bold_loops)
        if len(reg_pts) != len(bold_pts):
            raise SystemExit(
                f"{path}: topologie Regular/Bold différente pour {glyph_name}"
            )

        old_glyph = font["glyf"][glyph_name]
        old_npoints = len(old_glyph.coordinates) if old_glyph.numberOfContours > 0 else 0
        old_phantom = [None, (17, 0), None, None]
        old_variations = font["gvar"].variations.get(glyph_name, [])
        if old_variations and len(old_variations[0].coordinates) == old_npoints + 4:
            old_phantom = list(old_variations[0].coordinates[-4:])

        glyph = Glyph()
        glyph.numberOfContours = len(regular_loops)
        glyph.coordinates = GlyphCoordinates(reg_pts)
        glyph.endPtsOfContours = ends
        glyph.flags = [1] * len(reg_pts)  # tous les points sont on-curve
        glyph.program = ttProgram.Program()
        glyph.program.fromBytecode(b"")
        glyph.recalcBounds(font["glyf"])
        font["glyf"][glyph_name] = glyph

        # Variation de graisse : deltas Regular -> Bold, points fantômes
        # conservés (avance et roulements variables identiques à l'origine).
        deltas = [
            (bx - rx, by - ry) for (rx, ry), (bx, by) in zip(reg_pts, bold_pts)
        ]
        variation = [(dx, dy) if (dx or dy) else None for dx, dy in deltas]
        variation += old_phantom
        font["gvar"].variations[glyph_name] = [
            TupleVariation({"wght": (0.0, 1.0, 1.0)}, variation)
        ]

        advance, lsb = font["hmtx"][glyph_name]
        if advance != 586 or lsb != 60:
            raise SystemExit(f"{path}: métriques inattendues {advance}/{lsb}")
        print(f"{path}: glyphe '{glyph_name}' mis à jour (advance={advance}, lsb={lsb})")

    font.flavor = flavor
    font.save(path)


def main() -> None:
    for path in FILES:
        patch_font(path)


if __name__ == "__main__":
    main()
