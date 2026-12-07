#!/usr/bin/env python3
"""Icons for the armor augments: the Night Optics lens recolored (hue shift of the round gem frame)."""
import colorsys
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
DIR = ROOT / "common" / "src" / "main" / "resources" / "assets" / "barelytinkered" / "textures" / "item" / "augment"
# name: (target hue in degrees, saturation scale, value scale)
ICONS = {"nourishing_weave": (35, 1.0, 1.0), "hunger_ward": (24, 0.75, 0.8), "aquatic_lung": (200, 1.0, 1.0),
         "ember_ward": (5, 1.0, 1.0), "swift_stride": (175, 0.55, 1.1), "spring_heel": (95, 0.9, 1.0), "flight_core": (270, 0.7, 1.15)}


def write_all():
    base = Image.open(DIR / "night_optics.png").convert("RGBA")
    for name, (hue, sat, val) in ICONS.items():
        out = base.copy()
        for y in range(out.height):
            for x in range(out.width):
                r, g, b, a = out.getpixel((x, y))
                if a:
                    h, s, v = colorsys.rgb_to_hsv(r / 255, g / 255, b / 255)
                    r2, g2, b2 = colorsys.hsv_to_rgb(hue / 360, min(1, s * sat), min(1, v * val))
                    out.putpixel((x, y), (round(r2 * 255), round(g2 * 255), round(b2 * 255), a))
        out.save(DIR / f"{name}.png")


if __name__ == "__main__":
    write_all()
