"""Génère les variantes recolorées des monstres qui partageaient leur
créature avec un gardien. Sortie : sprites RGBA 32x32 dans les assets du jeu
et dans la bibliothèque `assets/mon`. Les PNG sources sont CC0 1.0 (DCSS)."""

from PIL import Image
import colorsys
import os

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
APP_MON = os.path.join(ROOT, "android", "app", "src", "main", "assets", "mon")
LIB_MON = os.path.join(ROOT, "assets", "mon")

# fichier : (source, rotation de teinte en degrés, facteur saturation, facteur valeur)
VARIANTS = {
    "bone_dragon_ancient.png": ("bone_dragon.png", 22, 0.78, 0.90),
    "vampire_squire.png": ("vampire_knight.png", -28, 1.18, 1.05),
    "sun_demon_minor.png": ("sun_demon.png", -14, 0.82, 0.95),
    "brimstone_fiend_ash.png": ("brimstone_fiend.png", 26, 0.65, 0.92),
    "hell_sentinel_ember.png": ("hell_sentinel.png", -36, 1.25, 1.02),
    "crimson_imp_scarlet.png": ("crimson_imp.png", -12, 1.12, 1.06),
    "crystal_guardian_cracked.png": ("crystal_guardian.png", 42, 0.88, 0.94),
    "spellforged_servitor_rusted.png": ("spellforged_servitor.png", 34, 1.30, 0.88),
    "iron_golem_chipped.png": ("iron_golem.png", 12, 0.86, 0.90),
    "storm_dragon_young.png": ("storm_dragon.png", -22, 0.88, 1.12),
    "frost_giant_old.png": ("frost_giant.png", 16, 0.75, 0.94),
    "shadow_dragon_crawling.png": ("shadow_dragon.png", -20, 1.22, 0.85),
    "treant_mossy.png": ("treant.png", 12, 1.18, 0.95),
    "dryad_withered.png": ("dryad.png", 28, 0.68, 1.00),
    "thorn_hunter_faded.png": ("thorn_hunter.png", 32, 0.78, 1.00),
    "vine_stalker_brush.png": ("vine_stalker.png", 22, 1.02, 0.94),
    "death_ooze_putrid.png": ("death_ooze.png", 46, 1.10, 0.96),
    "ancient_zyme_minor.png": ("ancient_zyme.png", -32, 0.88, 1.10),
    "great_orb_of_eyes_small.png": ("great_orb_of_eyes.png", 26, 1.22, 0.90),
    "lurking_horror_hidden.png": ("lurking_horror.png", -36, 1.12, 0.90),
    "mermaid_abyss.png": ("mermaid.png", -42, 1.16, 0.90),
    "balrug_pit.png": ("balrug.png", 62, 0.90, 0.82),
    "iron_giant_lord.png": ("iron_giant.png", -32, 1.15, 0.95),
    "jormungandr_mother.png": ("jormungandr.png", 24, 1.18, 0.90),
}


def clamp(value: float) -> float:
    return max(0.0, min(1.0, value))


def recolor(source: str, hue_shift: float, sat_mult: float, val_mult: float) -> Image.Image:
    image = Image.open(os.path.join(APP_MON, source)).convert("RGBA")
    pixels = image.load()
    width, height = image.size
    for y in range(height):
        for x in range(width):
            r, g, b, a = pixels[x, y]
            if a == 0:
                continue
            h, s, v = colorsys.rgb_to_hsv(r / 255.0, g / 255.0, b / 255.0)
            h = (h + hue_shift / 360.0) % 1.0
            s = clamp(s * sat_mult)
            v = clamp(v * val_mult)
            nr, ng, nb = colorsys.hsv_to_rgb(h, s, v)
            pixels[x, y] = (round(nr * 255), round(ng * 255), round(nb * 255), a)
    return image


def main() -> None:
    for name, (source, hue, sat, val) in VARIANTS.items():
        target = os.path.join(APP_MON, name)
        if os.path.exists(target):
            print("skip", name)
            continue
        image = recolor(source, hue, sat, val)
        image.save(target)
        os.makedirs(LIB_MON, exist_ok=True)
        image.save(os.path.join(LIB_MON, name))
        print("wrote", name)


if __name__ == "__main__":
    main()
