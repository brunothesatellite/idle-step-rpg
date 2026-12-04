import base64
import io
from functools import lru_cache
from pathlib import Path

from PIL import Image, ImageChops, ImageFilter

HERE = Path(__file__).resolve().parent
root = HERE.parent
assets = root / "android" / "app" / "src" / "main" / "assets"


def data(path: str) -> str:
    raw = (assets / path).read_bytes()
    return "data:image/png;base64," + base64.b64encode(raw).decode("ascii")


def hero(name: str) -> str:
    return data("hero/" + name + ".png")


def item(name: str) -> str:
    filename = name if name.endswith(".png") else name + ".png"
    return data("item/" + filename)


def _luma(c) -> float:
    return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2]


def _boost_contrast(mapped):
    """Détache la palette du fond sombre sans ajouter de contour.

    Les icônes très sombres (Bouclier des cimes) sont d'abord éclaircies,
    puis toutes les palettes gagnent un contraste modéré autour de leur
    luminosité moyenne. La teinte et la saturation sont préservées.
    """
    lums = [_luma(c) for c in mapped]
    mean = sum(lums) / len(lums)
    if mean < 88:
        lift = 98 - mean
        mapped = [
            tuple(max(0, min(255, round(v + lift))) for v in c) for c in mapped
        ]
        lums = [_luma(c) for c in mapped]
        mean += lift
    strength = 1.3
    out = []
    for c, lum in zip(mapped, lums):
        target = mean + (lum - mean) * strength
        k = target / max(1.0, lum)
        out.append(tuple(max(0, min(255, round(v * k))) for v in c))
    return out


def _colors_with_counts(image, count=8):
    q = image.convert("RGB").quantize(colors=count, method=Image.Quantize.MEDIANCUT)
    raw = q.getpalette()
    ticks = q.getcolors(maxcolors=100000) or []
    result = []
    for n, index in sorted(ticks, reverse=True):
        rgb = tuple(raw[index * 3:index * 3 + 3])
        result.append((n, rgb))
    return sorted(result, key=lambda t: _luma(t[1]))


def _dominant_color(entries, min_luma=20):
    candidates = [t for t in entries if _luma(t[1]) > min_luma]
    return max(candidates, key=lambda t: t[0])[1] if candidates else entries[-1][1]


def _saturation(c):
    hi, lo = max(c), min(c)
    return 0 if hi == 0 else (hi - lo) / hi


def _clean_palette(base_entries, icon_entries, saturated=False):
    """Palette simplifiée en trois tons pour les pièces trop détaillées.

    Le ton principal de la pièce est conservé, les ombres et reflets sont
    ramenés à deux tons de l'icône : moins de bruit, contour plus lisible.
    """
    base_main = _dominant_color(base_entries)
    main_luma = _luma(base_main)
    icon_colors = [c for _, c in icon_entries]
    if len(icon_colors) < 3:
        return [icon_colors[0]] * len(base_entries)
    icon_dark = icon_colors[1]
    if saturated:
        candidates = [c for c in icon_colors if _luma(c) > 20]
        icon_main = max(candidates, key=_saturation) if candidates else icon_colors[-2]
    else:
        icon_main = icon_colors[len(icon_colors) // 2]
    icon_light = icon_colors[-2]
    mapped = []
    for _, c in base_entries:
        lum = _luma(c)
        if lum < main_luma * 0.82:
            mapped.append(icon_dark)
        elif lum > main_luma * 1.14:
            mapped.append(icon_light)
        else:
            mapped.append(icon_main)
    return mapped


def _rarity_tint(colors, rarity, strength=0.45):
    if not rarity or rarity == "common" or not colors:
        return colors
    accent = tuple(int(RARITY_COLOR[rarity][i:i + 2], 16) for i in (1, 3, 5))
    for i in range(max(0, len(colors) - 2), len(colors)):
        colors[i] = tuple(
            round(strength * accent[j] + (1 - strength) * colors[i][j]) for j in range(3)
        )
    return colors


@lru_cache(maxsize=None)
def _recolor_layer(
    layer: str,
    icon: str,
    rarity: str | None = None,
    clean: bool = False,
    saturated: bool = False,
) -> Image.Image:
    """Recolore une couche du paper doll avec la palette d'une icône d'objet.

    `clean` utilise une palette de trois tons pour les pièces dont l'icône est
    trop détaillée (heaume elfique, masque de gnoll, rondaches).
    """
    base = Image.open(assets / "hero" / (layer + ".png")).convert("RGBA")
    ico = Image.open(assets / "item" / icon).convert("RGBA")
    bbox = ico.getbbox()
    if bbox:
        ico = ico.crop(bbox)

    base_entries = _colors_with_counts(base, 9)
    icon_entries = _colors_with_counts(ico, 7)
    if not base_entries or not icon_entries:
        return base
    base_colors = [c for _, c in base_entries]
    icon_colors = [c for _, c in icon_entries]
    if clean:
        mapped = _clean_palette(base_entries, icon_entries, saturated)
    else:
        base_rank = {c: i / max(1, len(base_colors) - 1) for i, c in enumerate(base_colors)}
        mapped = [
            icon_colors[round(base_rank[c] * (len(icon_colors) - 1))]
            for c in base_colors
        ]
    mapped = _boost_contrast(_rarity_tint(mapped, rarity))
    px = base.load()
    out = Image.new("RGBA", base.size, (0, 0, 0, 0))
    op = out.load()
    for y in range(base.height):
        for x in range(base.width):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            lum = 0.2126 * r + 0.7152 * g + 0.0722 * b
            nearest = min(range(len(base_colors)), key=lambda i: abs(_luma(base_colors[i]) - lum))
            nr, ng, nb = mapped[nearest]
            op[x, y] = (nr, ng, nb, a)
    if clean:
        out = out.resize((96, 96), Image.Resampling.NEAREST)
    return out


@lru_cache(maxsize=None)
def palette_swap(
    layer: str,
    icon: str,
    rarity: str | None = None,
    clean: bool = False,
    saturated: bool = False,
) -> str:
    out = _recolor_layer(layer, icon, rarity, clean, saturated)
    buf = io.BytesIO()
    out.save(buf, "PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


# Zones de la main libre dans human_m.png (32 px -> 96 px).


def _icon_palette(icon: str, count: int = 7):
    ico = Image.open(assets / "item" / icon).convert("RGBA")
    bbox = ico.getbbox()
    if bbox:
        ico = ico.crop(bbox)
    q = ico.convert("RGB").quantize(colors=count, method=Image.Quantize.MEDIANCUT)
    raw = q.getpalette()
    ticks = q.getcolors(maxcolors=100000) or []
    colors = sorted(
        (tuple(raw[index * 3:index * 3 + 3]) for _, index in ticks),
        key=_luma,
    )
    return _boost_contrast(colors) if colors else [(120, 120, 120)]


def _png_data(image: Image.Image) -> str:
    buf = io.BytesIO()
    image.save(buf, "PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def _fit96(image: Image.Image) -> Image.Image:
    if image.size == (96, 96):
        return image
    return image.resize((96, 96), Image.Resampling.NEAREST)


@lru_cache(maxsize=None)
def glove_image(icon: str, rarity: str, side: str = "right") -> Image.Image:
    """Gant/gantelet dessiné sur la main libre.

    Petit gantelet pixel : manchette évasée, paume, doigts suggérés par deux
    entailles, liseré sombre de séparation et reflet clair. La palette vient
    de l'icône de l'objet ; la rareté teinte les deux tons les plus clairs.
    """
    tones = _icon_palette(icon)
    dark = tones[0]
    mid = tones[len(tones) // 2]
    light = tones[-1]
    if rarity and rarity != "common":
        accent = tuple(int(RARITY_COLOR[rarity][i:i + 2], 16) for i in (1, 3, 5))
        blend = lambda c, k: tuple(round(k * accent[j] + (1 - k) * c[j]) for j in range(3))
        mid = blend(mid, 0.35)
        light = blend(light, 0.35)
    outline = tuple(max(0, round(v * 0.32)) for v in dark)
    cuff = tuple(max(0, round(v * 0.62)) for v in dark)

    mask = Image.new("L", (96, 96), 0)
    mp = mask.load()

    def fill(x0, y0, x1, y1):
        for y in range(y0, y1):
            for x in range(x0, x1):
                if 0 <= x < 96 and 0 <= y < 96:
                    mp[x, y] = 255

    # Manchette, paume et pouce : largeur réduite de moitié.
    fill(67, 45, 79, 51)
    fill(68, 49, 78, 61)
    fill(66, 51, 69, 58)
    # Deux entailles pour lire les doigts.
    for x0, x1 in ((71, 73), (74, 76)):
        for y in range(56, 62):
            mp[x0, y] = 0
            mp[x1 - 1, y] = 0

    sprite = Image.new("RGBA", (96, 96), (0, 0, 0, 0))
    sp = sprite.load()
    for y in range(96):
        for x in range(96):
            if not mp[x, y]:
                continue
            if y <= 46:
                c = light
            elif y <= 50:
                c = cuff if y < 50 else mid
            elif x <= 70 and y < 57:
                c = light
            elif y >= 59:
                c = tuple(round(0.75 * v) for v in mid)
            else:
                c = mid
            sp[x, y] = (*c, 255)

    # Liseré sombre d'un pixel, uniquement autour du gantelet.
    grown = mask.filter(ImageFilter.MaxFilter(3))
    edge = ImageChops.subtract(grown, mask)
    sprite.paste(outline + (255,), (0, 0), edge)

    if side == "left":
        sprite = sprite.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
    return sprite


@lru_cache(maxsize=None)
def glove_sprite(icon: str, rarity: str, side: str = "right") -> str:
    return _png_data(glove_image(icon, rarity, side))


@lru_cache(maxsize=None)
def buckler_image(shield_layer: str, icon: str, rarity: str) -> Image.Image:
    """Rondache : palette simplifiée, plus un cerclage et des rivets pour la ferrée."""
    base = _recolor_layer(shield_layer, icon, rarity, True, True).copy()
    if base.size != (96, 96):
        base = base.resize((96, 96), Image.Resampling.NEAREST)
    if icon.lower().startswith("buckler2"):
        tones = _icon_palette(icon, 7)
        metal = tones[-1]
        if rarity and rarity != "common":
            accent = tuple(int(RARITY_COLOR[rarity][i:i + 2], 16) for i in (1, 3, 5))
            metal = tuple(round(0.35 * accent[j] + 0.65 * metal[j]) for j in range(3))
        metal = (*metal, 255)
        mask = Image.open(assets / "hero" / (shield_layer + ".png")).convert("RGBA").getchannel("A")
        eroded = mask.filter(ImageFilter.MinFilter(3))
        rim = ImageChops.subtract(mask, eroded)
        detail = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
        px = detail.load()
        rp = rim.load()
        for y in range(32):
            for x in range(32):
                if rp[x, y]:
                    px[x, y] = metal
        for x, y in ((24, 15), (26, 15), (24, 19), (26, 19), (25, 17)):
            px[x, y] = metal
        base.alpha_composite(detail.resize((96, 96), Image.Resampling.NEAREST))
    return base


@lru_cache(maxsize=None)
def buckler_sprite(shield_layer: str, icon: str, rarity: str) -> str:
    return _png_data(buckler_image(shield_layer, icon, rarity))


def _tint_image(image: Image.Image, rarity: str | None, strength: float = 0.4) -> Image.Image:
    """Teinte les tons clairs d'une image importée (corps iconique)."""
    if not rarity or rarity == "common":
        return image
    accent = tuple(int(RARITY_COLOR[rarity][i:i + 2], 16) for i in (1, 3, 5))
    px = image.load()
    unique = {}
    for y in range(image.height):
        for x in range(image.width):
            r, g, b, a = px[x, y]
            if a:
                unique[(r, g, b)] = _luma((r, g, b))
    ordered = sorted(unique, key=lambda c: unique[c])
    light = set(ordered[int(len(ordered) * 0.62):]) if ordered else set()
    for y in range(image.height):
        for x in range(image.width):
            r, g, b, a = px[x, y]
            if a and (r, g, b) in light:
                px[x, y] = (
                    round(strength * accent[0] + (1 - strength) * r),
                    round(strength * accent[1] + (1 - strength) * g),
                    round(strength * accent[2] + (1 - strength) * b),
                    a,
                )
    return image


@lru_cache(maxsize=None)
def body_icon_image(icon: str, rarity: str, mask: str = "body_plate") -> Image.Image:
    """Carapace : l'icône de l'objet moulée sur la silhouette du torse."""
    im = Image.open(assets / "item" / icon).convert("RGBA")
    bbox = im.getbbox()
    if bbox:
        im = im.crop(bbox)
    im = _tint_image(im, rarity)
    mask_img = Image.open(assets / "hero" / (mask + ".png")).convert("RGBA")
    mask_img = mask_img.resize((96, 96), Image.Resampling.NEAREST)
    mbox = mask_img.getbbox()
    canvas = Image.new("RGBA", (96, 96), (0, 0, 0, 0))
    if mbox:
        mc = mask_img.crop(mbox)
        scaled = im.resize((max(1, mc.width), max(1, mc.height)), Image.Resampling.NEAREST)
        alpha = ImageChops.multiply(scaled.getchannel("A"), mc.getchannel("A"))
        scaled.putalpha(alpha)
        canvas.alpha_composite(scaled, (mbox[0], mbox[1]))
    return canvas


@lru_cache(maxsize=None)
def body_icon_sprite(icon: str, rarity: str, mask: str = "body_plate") -> str:
    return _png_data(body_icon_image(icon, rarity, mask))


@lru_cache(maxsize=None)
def talisman_image(icon: str, rarity: str) -> Image.Image:
    """Talisman simplifié : pendentif 32 px, épais et lisible une fois agrandi."""
    tones = _icon_palette(icon, 5)
    dark, mid, light = tones[0], tones[len(tones) // 2], tones[-1]

    def mix(a, b, k):
        return tuple(round(a[j] + (b[j] - a[j]) * k) for j in range(3))

    if rarity and rarity != "common":
        accent = tuple(int(RARITY_COLOR[rarity][i:i + 2], 16) for i in (1, 3, 5))
        mid = mix(mid, accent, 0.45)
        light = mix(light, accent, 0.45)
    shadow = mix(mid, dark, 0.45)

    canvas = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
    px = canvas.load()

    outer = [
        (16, 11),
        (15, 12), (16, 12), (17, 12),
        (14, 13), (15, 13), (16, 13), (17, 13), (18, 13),
        (14, 14), (15, 14), (16, 14), (17, 14), (18, 14),
        (14, 15), (15, 15), (16, 15), (17, 15), (18, 15),
        (15, 16), (16, 16), (17, 16),
        (16, 17),
    ]
    inner = [
        (16, 12),
        (15, 13), (16, 13), (17, 13),
        (15, 14), (16, 14), (17, 14),
        (15, 15), (16, 15), (17, 15),
        (16, 16),
    ]
    for x, y in outer:
        px[x, y] = (*dark, 255)
    for x, y in inner:
        px[x, y] = (*mid, 255)
    for x, y in [(17, 15), (16, 16), (17, 14)]:
        px[x, y] = (*shadow, 255)
    for x, y in [(15, 13), (16, 12)]:
        px[x, y] = (*light, 255)
    return canvas


@lru_cache(maxsize=None)
def talisman_sprite(icon: str, rarity: str) -> str:
    return _png_data(talisman_image(icon, rarity))


@lru_cache(maxsize=None)
def spiked_helm_image(icon: str, rarity: str) -> Image.Image:
    """Heaume gravé : petit heaume à piques, dessiné en 32 px."""
    img = _recolor_layer("head_helm_gray", icon, rarity).copy()
    if img.size != (32, 32):
        img = img.resize((32, 32), Image.Resampling.NEAREST)
    values = sorted((p[:3] for p in img.getdata() if p[3] > 0), key=_luma)
    if not values:
        return img
    dark, mid, light = values[0], values[len(values) // 2], values[-1]
    px = img.load()
    # Piques latéraux aux tempes et crête sommitale.
    for y in (4, 5):
        px[12, y] = (*mid, 255)
        px[11, y] = (*light, 255)
        px[19, y] = (*mid, 255)
        px[20, y] = (*light, 255)
    px[15, 0] = (*light, 255)
    px[16, 0] = (*light, 255)
    px[14, 1] = (*mid, 255)
    px[17, 1] = (*mid, 255)
    return img


@lru_cache(maxsize=None)
def spiked_helm_sprite(icon: str, rarity: str) -> str:
    return _png_data(spiked_helm_image(icon, rarity))


@lru_cache(maxsize=None)
def wearable(icon: str, slot: str, mask: str | None = None) -> str:
    """Transforme une icône en sprite portable 96x96.

    Pour le corps, la tête et les pieds, l'icône est masquée par la silhouette
    du layer de héros correspondant : prototype d'ancrage, pas art final.
    """
    filename = icon if icon.endswith(".png") else icon + ".png"
    im = Image.open(assets / "item" / filename).convert("RGBA")
    bbox = im.getbbox()
    if bbox:
        im = im.crop(bbox)
    is_shield = filename.startswith(("buckler", "shield", "large_shield"))
    canvas = Image.new("RGBA", (96, 96), (0, 0, 0, 0))
    if mask:
        mask_img = Image.open(assets / "hero" / (mask + ".png")).convert("RGBA").resize((96, 96), Image.Resampling.NEAREST)
        mbox = mask_img.getbbox()
        if mbox:
            m = mask_img.crop(mbox)
            scaled = im.resize((max(1, m.width), max(1, m.height)), Image.Resampling.NEAREST)
            alpha = ImageChops.multiply(scaled.getchannel("A"), m.getchannel("A"))
            scaled.putalpha(alpha)
            canvas.alpha_composite(scaled, (mbox[0], mbox[1]))
        out = io.BytesIO()
        canvas.save(out, "PNG")
        return "data:image/png;base64," + base64.b64encode(out.getvalue()).decode("ascii")
    if slot == "ARME":
        box, anchor = (54, 54), (69, 56)
    elif slot == "MAINS":
        box, anchor = ((38, 38), (27, 60)) if is_shield else ((18, 18), (73, 64))
    else:
        box, anchor = (17, 17), (48, 46)
    im.thumbnail(box, Image.Resampling.NEAREST)
    canvas.alpha_composite(im, (anchor[0] - im.width // 2, anchor[1] - im.height // 2))
    out = io.BytesIO()
    canvas.save(out, "PNG")
    return "data:image/png;base64," + base64.b64encode(out.getvalue()).decode("ascii")


RARITY_LABEL = {
    "common": "COMMUN",
    "uncommon": "INHABITUEL",
    "rare": "RARE",
    "epic": "ÉPIQUE",
    "legendary": "LÉGENDAIRE",
}
RARITY_COLOR = {
    "common": "#b9b3ad",
    "uncommon": "#8ed39b",
    "rare": "#6fb7ff",
    "epic": "#c79bff",
    "legendary": "#ffd36e",
}


def current_body(name: str, icon: str, rarity: str) -> str:
    n, i = name.lower(), icon.lower()
    if "robe" in n or "suaire" in n or "robe" in i:
        return "body_robe"
    if "ice_dragon" in i:
        return "body_metal_blue"
    if "shadow_dragon" in i:
        return "body_mesh_black"
    if "plate" in n or "harnois" in n or "carapace" in n or "plate" in i or "gold_dragon" in i:
        return "body_plate"
    if "maille" in n or "cotte" in n or "scale_mail" in i or "ring_mail" in i:
        return "body_mail_gray"
    if "cuir" in n or "peau" in n or "écorce" in n or "mousse" in n or "feuille" in n or "leather" in i or "animal_skin" in i:
        return "body_leather"
    if "tunique" in n or "manteau" in n or "veste" in n or "coat" in i:
        return "body_coat"
    if rarity == "legendary":
        return "aragorn"
    return "coat_red"


def current_head(name: str, icon: str, rarity: str) -> str:
    n, i = name.lower(), icon.lower()
    high = rarity in ("rare", "epic", "legendary")
    if "capuche" in n or "masque" in n or "hood" in i:
        return "head_hood"
    if "couronne" in n or "crown" in i:
        return "head_crown"
    if "elfique" in n:
        return "head_hood_green"
    if "art" in n:
        return "helm_plume"
    if "gravé" in n or "grave" in n or "cryptes" in n:
        return "head_helm_gray"
    if "plume" in n:
        return "helm_plume"
    if "heaume" in n or "casque" in n or "helmet" in i or "helm" in i:
        if rarity == "legendary":
            return "horned"
        return "head_helm_gray" if high else "helm_green"
    if rarity == "legendary":
        return "horned"
    return "head_helm_gray" if high else "helm_green"


def current_boots(name: str, icon: str, rarity: str) -> str:
    n, i = name.lower(), icon.lower()
    if "mousse" in n:
        return "middle_green"
    if "cime" in n or "givre" in n or "glace" in n:
        return "boots_metal"
    if "soie" in n or "limier" in n or "feuille" in n or "cuir" in n or "leather" in i:
        return "boots_leather"
    if "métal" in n or "fer" in n or "acier" in n or "metal" in i:
        return "boots_metal"
    if rarity in ("rare", "epic", "legendary"):
        return "middle_green"
    return "middle_brown2"


def current_legs(name: str, icon: str) -> str:
    n, i = name.lower(), icon.lower()
    if "plate" in n or "harnois" in n or "carapace" in n or "plate" in i or "gold_dragon" in i:
        return "legs_plate"
    if "maille" in n or "cotte" in n or "scale_mail" in i or "ring_mail" in i:
        return "legs_mail"
    if "robe" in n or "suaire" in n or "tunique" in n or "manteau" in n or "robe" in i or "coat" in i:
        return "legs_cloth"
    return "pants_brown"


def current_weapon(name: str, icon: str, rarity: str) -> str:
    n, i = name.lower(), icon.lower()
    high = rarity in ("rare", "epic", "legendary")
    if "staff" in i or "bâton" in n or "sceptre" in n:
        return "weapon_staff"
    if "dagger" in i or "dague" in n:
        return "weapon_dagger"
    if "axe" in i or "hache" in n:
        return "weapon_axe"
    if "mace" in i or "eveningstar" in i or "flail" in i or "masse" in n or "marteau" in n or "fléau" in n:
        return "weapon_mace"
    if "spear" in i or "lance" in i or "halberd" in i or "lance" in n or "hallebarde" in n:
        return "weapon_spear"
    if "whip" in i or "fouet" in n:
        return "weapon_whip"
    if "greatsword" in i or (high and ("épée" in n or "lame" in n)):
        return "weapon_greatsword"
    return "long_sword_slant" if high else "broadsword"


def is_two_handed(name: str, icon: str, rarity: str) -> bool:
    """Armes à deux mains : le gant est ignoré dans la maquette."""
    return current_weapon(name, icon, rarity) in (
        "weapon_greatsword",
        "weapon_staff",
        "weapon_spear",
    )


def current_shield(icon: str) -> str | None:
    i = icon.lower()
    if i.startswith("buckler1"):
        return "buckler_round"
    if i.startswith("buckler2"):
        return "buckler_rb"
    if i.startswith("buckler3"):
        return "buckler_green"
    if i.startswith("shield1"):
        return "shield_kite1"
    if i.startswith("shield2"):
        return "shield_kite4"
    if i.startswith("shield3"):
        return "shield_kite_abyss"
    if i.startswith("large_shield1"):
        return "lshield_long_red"
    if i.startswith("large_shield2"):
        return "lshield_quartered"
    if i.startswith("large_shield3"):
        return "lshield_gold"
    return None


def current_layers(items) -> list[str]:
    by_slot = {}
    for slot, icon, name, rarity in items:
        if icon:
            by_slot[slot] = (icon, name, rarity)
    body = by_slot.get("CORPS")
    head = by_slot.get("TÊTE")
    feet = by_slot.get("PIEDS")
    hands = by_slot.get("MAINS")
    weapon = by_slot.get("ARME")
    out = ["human_m"]
    if body:
        out.append(current_body(body[1], body[0], body[2]))
        out.append(current_legs(body[1], body[0]))
    if feet:
        out.append(current_boots(feet[1], feet[0], feet[2]))
    if head:
        out.append(current_head(head[1], head[0], head[2]))
    if hands:
        shield = current_shield(hands[0])
        if shield:
            out.append(shield)
    if weapon:
        out.append(current_weapon(weapon[1], weapon[0], weapon[2]))
    return out

combos = [
    {
        "title": "Commun — non fusionné",
        "rarity": "common",
        "fusion": 0,
        "layers": ("human_m", "body_leather", "legs_cloth", "middle_brown2", "helm_green", "buckler_round", "broadsword"),
        "items": [
            ("ARME", "short_sword1.png", "Épée courte", "common"),
            ("TÊTE", "helmet2.png", "Casque de cuir", "common"),
            ("CORPS", "animal_skin1.png", "Peau de bête", "uncommon"),
            ("MAINS", "buckler1.png", "Rondache de bois", "common"),
            ("PIEDS", "boots1_brown.png", "Bottes de cuir", "common"),
            ("TALISMAN", None, "—", "common"),
        ],
    },
    {
        "title": "Rare — Veilleur des Cryptes",
        "rarity": "rare",
        "fusion": 0,
        "layers": ("human_m", "body_plate", "legs_plate", "boots_leather", "head_helm_gray", "shield_kite1", "long_sword_slant"),
        "items": [
            ("ARME", "long_sword3.png", "Lame runique", "rare"),
            ("TÊTE", "helmet3.png", "Heaume gravé", "rare"),
            ("CORPS", "plate1.png", "Plate du gardien", "rare"),
            ("MAINS", "shield2.png", "Bouclier de braise", "rare"),
            ("PIEDS", "boots3_stripe.png", "Bottes de soie", "rare"),
            ("TALISMAN", "ring-regen.png", "Anneau d'âme", "epic"),
        ],
    },
    {
        "title": "Épique — Carapace d'Abîme",
        "rarity": "epic",
        "fusion": 0,
        "layers": ("human_m", "body_mesh_black", "legs_mail", "boots_leather", "horned", "shield_kite_abyss", "weapon_whip"),
        "items": [
            ("ARME", "bullwhip2.png", "Fouet de tentacule", "epic"),
            ("TÊTE", "helmet_art1.png", "Heaume d'art", "epic"),
            ("CORPS", "shadow_dragon_scale_mail.png", "Carapace d'abîme", "epic"),
            ("MAINS", "shield3.png", "Bouclier d'abîme", "epic"),
            ("PIEDS", "boots2_jackboots.png", "Bottes de limier", "rare"),
            ("TALISMAN", "misc_lantern.png", "Lanterne des âmes", "epic"),
        ],
    },
    {
        "title": "Légendaire — Seigneur d'Or",
        "rarity": "legendary",
        "fusion": 0,
        "layers": ("human_m", "body_plate", "legs_plate", "boots_metal", "head_crown", "lshield_gold", "weapon_greatsword"),
        "items": [
            ("ARME", "greatsword3.png", "Lame du trône", "legendary"),
            ("TÊTE", "helmet_art2.png", "Heaume d'or", "legendary"),
            ("CORPS", "gold_dragon_armour.png", "Harnois du trône", "legendary"),
            ("MAINS", "large_shield3.png", "Pavois écarlate", "legendary"),
            ("PIEDS", "boots2_jackboots.png", "Bottes de limier", "rare"),
            ("TALISMAN", "misc_box.png", "Coffret-reliquaire", "rare"),
        ],
    },
    {
        "title": "Gants + talisman simplifiés",
        "rarity": "epic",
        "fusion": 0,
        "layers": ("human_m", "body_mail_gray", "legs_mail", "boots_leather", "head_hood_green", "broadsword"),
        "glove": "glove2.png",
        "talisman": "amulet-regen.png",
        "items": [
            ("ARME", "short_sword1.png", "Épée courte", "common"),
            ("TÊTE", "elven_leather_helm.png", "Heaume elfique", "rare"),
            ("CORPS", "ring_mail1.png", "Cotte de mailles", "epic"),
            ("MAINS", "glove2.png", "Gantelets de fer", "rare"),
            ("PIEDS", "boots4_green.png", "Bottes de mousse", "uncommon"),
            ("TALISMAN", "amulet-regen.png", "Amulette d'âme", "epic"),
        ],
    },
]


def layer_html(layers):
    out = []
    for name in layers:
        out.append(f'<img class="sprite-layer" src="{hero(name)}" alt="">')
    return "\n".join(out)


FUSION_COLOR = {1: "#57d38c", 2: "#4fa3ff", 3: "#b46bff", 4: "#ffb347", 5: "#ff5b5b"}


def fusion_word(level: int) -> str:
    return {1: "I", 2: "II", 3: "III", 4: "IV", 5: "V"}.get(level, str(level))


def wear_html(items, default_fusion=0, fusions=None):
    fusions = fusions or {}
    by_slot = {slot: (icon, name, rarity) for slot, icon, name, rarity in items}
    out = [f'<img class="sprite-layer" src="{hero("human_m")}" alt="">']
    body = by_slot.get("CORPS")
    if body:
        out.append(f'<img class="sprite-layer" src="{hero(current_legs(body[1], body[0]))}" alt="">')
    order = ("CORPS", "PIEDS", "TÊTE", "MAINS", "ARME", "TALISMAN")
    for slot in order:
        entry = by_slot.get(slot)
        if not entry or not entry[0]:
            continue
        icon, name, rarity = entry
        mask = None
        if slot == "CORPS":
            mask = current_body(name, icon, rarity)
        elif slot == "TÊTE":
            mask = current_head(name, icon, rarity)
        elif slot == "PIEDS":
            mask = current_boots(name, icon, rarity)
        level = fusions.get(slot, default_fusion)
        css = f" fusion-{level}" if level else ""
        color = FUSION_COLOR.get(level, "transparent")
        out.append(
            f'<img class="wear{css}" style="--fusion-color:{color}" '
            f'src="{wearable(icon, slot, mask)}" alt="">'
        )
    return "\n".join(out)


CLEAN_ICONS = {
    "elven_leather_helm.png",
    "helmet4.png",
}
SHAPE_OVERRIDE = {
    "helmet4.png": "head_helm_gray",
}
SHAPE_OVERRIDE_NAMES = {
    "heaume des cryptes": "horned",
}
CARAPACE_ICON = "shadow_dragon_scale_mail.png"


def palette_html(items, default_fusion=0, fusions=None, shape_rarity=None):
    by_slot = {slot: (icon, name, rarity) for slot, icon, name, rarity in items}
    out = [f'<img class="sprite-layer" src="{hero("human_m")}" alt="">']

    def shape(rarity):
        return shape_rarity or rarity

    def add(layer, icon, rarity, clean=None, saturated=False):
        if not layer or not icon:
            return
        is_clean = (icon in CLEAN_ICONS) if clean is None else clean
        out.append(
            f'<img class="wear" src="{palette_swap(layer, icon, rarity, is_clean, saturated)}" alt="">'
        )

    body = by_slot.get("CORPS")
    if body:
        bicon, bname, brarity = body
        if bicon == CARAPACE_ICON:
            add(current_legs(bname, bicon), bicon, brarity)
            out.append(
                f'<img class="wear" src="{body_icon_sprite(bicon, brarity, "body_plate")}" alt="">'
            )
        else:
            add(current_legs(bname, bicon), bicon, brarity)
            add(
                SHAPE_OVERRIDE.get(bicon) or current_body(bname, bicon, shape(brarity)),
                bicon,
                brarity,
            )
    feet = by_slot.get("PIEDS")
    if feet:
        ficon, fname, frarity = feet
        add(current_boots(fname, ficon, shape(frarity)), ficon, frarity)
    head = by_slot.get("TÊTE")
    if head:
        hicon, hname, hrarity = head
        layer = (
            SHAPE_OVERRIDE_NAMES.get(hname.lower())
            or SHAPE_OVERRIDE.get(hicon)
            or current_head(hname, hicon, shape(hrarity))
        )
        if "gravé" in hname.lower():
            out.append(
                f'<img class="wear" src="{spiked_helm_sprite(hicon, hrarity)}" alt="">'
            )
        else:
            add(layer, hicon, hrarity)
    hands = by_slot.get("MAINS")
    if hands:
        hicon, hname, hrarity = hands
        shield = current_shield(hicon)
        arm = by_slot.get("ARME")
        blocked = bool(arm and is_two_handed(arm[1], arm[0], arm[2]))
        if shield:
            if hicon.lower().startswith("buckler"):
                out.append(
                    f'<img class="wear" src="{buckler_sprite(shield, hicon, hrarity)}" alt="">'
                )
            else:
                add(shield, hicon, hrarity)
        elif not blocked:
            out.append(f'<img class="wear" src="{glove_sprite(hicon, hrarity, "right")}" alt="">')
    weapon = by_slot.get("ARME")
    if weapon:
        wicon, wname, wrarity = weapon
        add(
            current_weapon(wname, wicon, shape(wrarity)),
            wicon,
            wrarity,
        )
    talisman = by_slot.get("TALISMAN")
    if talisman:
        ticon, _, trarity = talisman
        if ticon:
            out.append(f'<img class="wear" src="{talisman_sprite(ticon, trarity)}" alt="">')
    return "\n".join(out)


def _layer_image(layer: str, icon: str, rarity: str, clean: bool = False) -> Image.Image:
    return _fit96(_recolor_layer(layer, icon, rarity, clean))


def body_image(name: str, icon: str, rarity: str) -> Image.Image:
    out = Image.new("RGBA", (96, 96), (0, 0, 0, 0))
    out.alpha_composite(_layer_image(current_legs(name, icon), icon, rarity))
    if icon == CARAPACE_ICON:
        out.alpha_composite(body_icon_image(icon, rarity, "body_plate"))
    else:
        layer = SHAPE_OVERRIDE.get(icon) or current_body(name, icon, "rare")
        out.alpha_composite(_layer_image(layer, icon, rarity))
    return out


def head_image(name: str, icon: str, rarity: str) -> Image.Image:
    if "gravé" in name.lower():
        return _fit96(spiked_helm_image(icon, rarity))
    layer = (
        SHAPE_OVERRIDE_NAMES.get(name.lower())
        or SHAPE_OVERRIDE.get(icon)
        or current_head(name, icon, "rare")
    )
    return _layer_image(layer, icon, rarity, icon in CLEAN_ICONS)


def feet_image(name: str, icon: str, rarity: str) -> Image.Image:
    return _layer_image(current_boots(name, icon, "rare"), icon, rarity)


def weapon_image(name: str, icon: str, rarity: str) -> Image.Image:
    return _layer_image(current_weapon(name, icon, "rare"), icon, rarity)


def hands_image(icon: str, rarity: str) -> Image.Image:
    shield = current_shield(icon)
    if shield:
        if icon.lower().startswith("buckler"):
            return buckler_image(shield, icon, rarity)
        return _layer_image(shield, icon, rarity)
    return glove_image(icon, rarity)


def item_slot_html(slot, icon, name, rarity, fusion=0):
    color = RARITY_COLOR[rarity]
    if icon:
        icon_html = f'<img src="{item(icon)}" alt="">'
    else:
        icon_html = '<span class="empty-slot">—</span>'
    fusion_html = ""
    if fusion:
        fcolor = FUSION_COLOR.get(fusion, "transparent")
        fusion_html = f'<div class="slot-fusion" style="--fusion-color:{fcolor}">FUSION {fusion_word(fusion)}</div>'
    return f'''<div class="slot" style="--rarity-color:{color}">
      <div class="slot-icon">{icon_html}</div>
      <div class="slot-label">{slot}</div>
      <div class="slot-name">{name}</div>
      <div class="slot-rarity">{RARITY_LABEL[rarity]}</div>
      {fusion_html}
    </div>'''


def card_html(combo):
    rarity = combo["rarity"]
    fusion = combo.get("fusion", 0)
    fusions = combo.get("fusions", {})
    mixed = combo.get("mixed", False)
    color = RARITY_COLOR[rarity]
    top_fusion = max([fusion, *fusions.values()]) if fusions else fusion
    fusion_color = FUSION_COLOR.get(top_fusion, "transparent")
    classes = f'card rarity-{rarity}'
    fusion_chip = ""
    if mixed:
        fusion_chip = '<div class="fusion-chip" style="--fusion-color:#ffd36e">FUSIONS MIXTES</div>'
    elif fusion:
        fusion_chip = f'<div class="fusion-chip" style="--fusion-color:{fusion_color}">FUSION {fusion_word(fusion)}</div>'
    slots = "\n".join(
        item_slot_html(slot, icon, name, rar, fusions.get(slot, fusion))
        for slot, icon, name, rar in combo["items"]
    )
    current = current_layers(combo["items"])
    aura_style = ""
    return f'''<article class="{classes}" style="--rarity-color:{color};--fusion-color:{fusion_color}">
      <header>
        <div class="rarity-dot"></div>
        <h2>{combo["title"]}</h2>
        <span class="rarity-chip">{RARITY_LABEL[rarity]}</span>
      </header>
      <div class="compare">
        <div class="stage-block current-stage">
          <div class="stage-label">ACTUEL</div>
          <div class="hero-stage">
            <div class="hero-sprite">{layer_html(current)}</div>
          </div>
        </div>
        <div class="stage-block proposed-stage">
          <div class="stage-label">MAQUETTE</div>
          <div class="hero-stage">
            <div class="aura"{aura_style}></div>
            <div class="hero-sprite">{palette_html(combo["items"], fusion, fusions)}</div>
            {fusion_chip}
          </div>
        </div>
      </div>
      <div class="slots">{slots}</div>
    </article>'''


html = f'''<!doctype html>
<html lang="fr">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Kaelen — maquette paper doll</title>
<style>
  :root {{
    color-scheme: dark;
    --bg: #08060c;
    --panel: #171121;
    --panel2: #21182d;
    --line: #3a2d4b;
    --gold: #e8c27a;
    --gold-light: #f6dda6;
    --muted: #9587a8;
    --text: #f0e2c4;
  }}
  * {{ box-sizing: border-box; }}
  body {{
    margin: 0;
    padding: 28px 18px 48px;
    background:
      radial-gradient(900px 420px at 50% -10%, #2a1b0d 0%, transparent 60%),
      linear-gradient(180deg, #0b0810, #08060c);
    color: var(--text);
    font-family: ui-monospace, "Cascadia Mono", Consolas, monospace;
  }}
  .wrap {{ width: min(1180px, 100%); margin: 0 auto; }}
  h1 {{ margin: 0 0 6px; color: var(--gold-light); font-size: 24px; letter-spacing: .05em; }}
  .sub {{ margin: 0 0 10px; color: var(--muted); font-size: 12px; line-height: 1.5; }}
  .legend {{
    display: flex; flex-wrap: wrap; gap: 10px; margin: 14px 0 22px;
    padding: 10px 12px; border: 1px solid var(--line); background: rgba(23,17,33,.7);
    font-size: 11px; color: var(--muted);
  }}
  .legend b {{ color: var(--gold-light); }}
  .legend .swatch {{ display: inline-block; width: 9px; height: 9px; margin-right: 4px; transform: rotate(45deg); }}
  .grid {{ display: grid; grid-template-columns: repeat(auto-fit, minmax(345px, 1fr)); gap: 16px; }}
  .card {{
    position: relative; overflow: hidden;
    background: linear-gradient(180deg, var(--panel2), var(--panel));
    border: 1px solid var(--line);
    border-bottom: 3px solid var(--rarity-color);
    border-radius: 8px;
    padding: 12px;
    box-shadow: 0 0 0 1px rgba(0,0,0,.2), 0 10px 24px rgba(0,0,0,.25);
  }}
  .card.rarity-rare {{ border-color: color-mix(in srgb, var(--rarity-color) 45%, var(--line)); }}
  .card.rarity-epic {{ border-color: color-mix(in srgb, var(--rarity-color) 55%, var(--line)); }}
  .card.rarity-legendary {{ border-color: color-mix(in srgb, var(--rarity-color) 65%, var(--line)); }}
  header {{ display: flex; align-items: center; gap: 7px; min-height: 24px; }}
  h2 {{ flex: 1; margin: 0; color: var(--gold-light); font-size: 11px; line-height: 1.35; }}
  .rarity-dot {{ width: 7px; height: 7px; transform: rotate(45deg); background: var(--rarity-color); box-shadow: 0 0 8px var(--rarity-color); }}
  .rarity-chip {{ font-size: 8px; letter-spacing: .08em; color: var(--rarity-color); border: 1px solid color-mix(in srgb, var(--rarity-color) 55%, transparent); padding: 2px 4px; border-radius: 3px; }}
  .compare {{ display: grid; grid-template-columns: 1fr 1fr; gap: 8px; margin: 10px 0 12px; }}
  .stage-block {{ min-width: 0; }}
  .stage-label {{ text-align: center; margin-bottom: 4px; font-size: 8px; letter-spacing: .12em; color: var(--muted); }}
  .hero-stage {{
    position: relative; width: 100%; aspect-ratio: 1 / 1; margin: 0;
    display: flex; align-items: center; justify-content: center;
    background: radial-gradient(circle at 50% 45%, #251b32 0%, #100c17 60%, #0a0710 100%);
    border: 1px solid rgba(232,194,122,.14);
    border-radius: 5px; overflow: hidden;
  }}
  .current-stage .hero-stage {{
    background: radial-gradient(circle at 50% 45%, #1d1824 0%, #0d0a12 60%, #08060b 100%);
    border-color: rgba(149,135,168,.16);
  }}
  .aura {{
    position: absolute; width: 62%; height: 62%; border-radius: 50%;
    background: radial-gradient(circle, color-mix(in srgb, var(--rarity-color) 20%, transparent) 0%, transparent 68%);
    filter: blur(8px); opacity: .85;
  }}
  .hero-sprite {{ position: relative; width: 82%; height: 82%; }}
  .sprite-layer, .wear {{ position: absolute; inset: 0; width: 100%; height: 100%; object-fit: contain; image-rendering: pixelated; }}
  .hand-overlay {{ position: absolute; image-rendering: pixelated; border-radius: 3px; background: rgba(10,7,16,.55); border: 1px solid rgba(232,194,122,.35); padding: 1px; }}
  .glove-overlay {{ right: 2%; bottom: 24%; width: 16%; box-shadow: 0 0 12px rgba(142,211,155,.35); }}
  .talisman-overlay {{ left: 44%; top: 47%; width: 11%; box-shadow: 0 0 14px rgba(199,155,255,.45); border-radius: 50%; }}
  .fusion-chip {{
    position: absolute; top: 7px; right: 7px; z-index: 3;
    font-size: 8px; letter-spacing: .08em; color: var(--fusion-color);
    border: 1px solid color-mix(in srgb, var(--fusion-color) 65%, transparent);
    background: rgba(8,6,12,.75); padding: 3px 5px; border-radius: 3px;
    text-shadow: 0 0 8px var(--fusion-color);
  }}
  .proposed-stage.fusion-1 .hero-sprite {{ filter: drop-shadow(0 0 4px var(--fusion-color)); }}
  .proposed-stage.fusion-3 .hero-sprite {{ filter: drop-shadow(0 0 7px var(--fusion-color)) drop-shadow(0 0 14px color-mix(in srgb, var(--fusion-color) 55%, transparent)); }}
  .proposed-stage.fusion-5 .hero-sprite {{ filter: drop-shadow(0 0 9px var(--fusion-color)) drop-shadow(0 0 22px color-mix(in srgb, var(--fusion-color) 70%, transparent)); }}
  .proposed-stage.fusion-5 .aura {{ background: radial-gradient(circle, color-mix(in srgb, var(--fusion-color) 28%, transparent) 0%, transparent 70%); animation: pulse 2.4s ease-in-out infinite; }}
  @keyframes pulse {{ 0%,100% {{ opacity: .6; transform: scale(.94); }} 50% {{ opacity: 1; transform: scale(1.05); }} }}
  .slots {{ display: grid; grid-template-columns: repeat(3, 1fr); gap: 6px; }}
  .slot {{
    min-width: 0; padding: 5px 4px 4px; text-align: center;
    background: rgba(8,6,12,.45); border: 1px solid color-mix(in srgb, var(--rarity-color) 40%, var(--line)); border-radius: 4px;
  }}
  .slot-icon {{ width: 38px; height: 38px; margin: 0 auto 3px; display: flex; align-items: center; justify-content: center; }}
  .slot-icon img {{ width: 100%; height: 100%; object-fit: contain; image-rendering: pixelated; filter: drop-shadow(0 0 4px color-mix(in srgb, var(--rarity-color) 28%, transparent)); }}
  .empty-slot {{ color: #5e526d; font-size: 16px; }}
  .slot-label {{ font-size: 7px; letter-spacing: .08em; color: var(--muted); }}
  .slot-name {{ margin-top: 2px; min-height: 19px; font-size: 7.6px; line-height: 1.25; color: var(--text); white-space: normal; overflow: visible; }}
  .slot-rarity {{ margin-top: 2px; font-size: 7px; color: var(--rarity-color); }}
  .slot-fusion {{ margin-top: 2px; font-size: 6.2px; letter-spacing: .04em; color: var(--fusion-color); text-shadow: 0 0 6px color-mix(in srgb, var(--fusion-color) 55%, transparent); }}
  .note {{ margin-top: 26px; padding: 12px 14px; border-left: 3px solid var(--gold); background: rgba(232,194,122,.06); color: var(--muted); font-size: 11px; line-height: 1.6; }}
  .note b {{ color: var(--gold-light); }}
  @media (max-width: 420px) {{
    body {{ padding: 18px 10px 34px; }}
    .grid {{ grid-template-columns: 1fr; }}
    .slots {{ grid-template-columns: repeat(2, 1fr); }}
  }}
</style>
</head>
<body>
<div class="wrap">
  <h1>KAELEN — MAQUETTE PAPER DOLL</h1>
  <p class="sub">Pour chaque combinaison : à gauche le rendu <b>actuel</b> du jeu, à droite la <b>maquette</b> avec l’objet exact et la rareté. Les sprites du héros et les icônes sont les vrais assets.</p>

  <div class="legend">
    <span><b>Rareté :</b></span>
    <span><i class="swatch" style="background:#b9b3ad"></i>Commun</span>
    <span><i class="swatch" style="background:#8ed39b"></i>Inhabituel</span>
    <span><i class="swatch" style="background:#6fb7ff"></i>Rare</span>
    <span><i class="swatch" style="background:#c79bff"></i>Épique</span>
    <span><i class="swatch" style="background:#ffd36e"></i>Légendaire</span>
  </div>

  <div class="grid">
    {''.join(card_html(c) for c in combos)}
  </div>

  <div class="note">
    <b>Lecture de la maquette.</b> <b>ACTUEL</b> utilise les heuristiques de `HeroLook`. <b>MAQUETTE</b> conserve la silhouette et le pixel art du paper doll d’origine, mais recolore chaque couche avec la palette de l’objet. La rareté se lit par une <b>teinte discrète sur les reflets</b> de la pièce : gris commun, vert inhabituel, bleu rare, violet épique, or légendaire. Les <b>gants et gantelets</b> sont dessinés sur la main libre ; ils sont ignorés avec un bouclier ou une arme à deux mains. La fusion n’a plus de marqueur visuel. Aucun asset n’a été ajouté au jeu et rien n’a été commité.
  </div>
</div>
</body>
</html>'''

out = HERE / "kaelen_mockup.html"
out.write_text(html, encoding="utf-8")
print(out)
