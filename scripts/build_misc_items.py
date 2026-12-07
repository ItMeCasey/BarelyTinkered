#!/usr/bin/env python3
"""Ingot and forging hammer art.

Ingots: the item model uses the vanilla iron ingot texture (referenced, not copied) and the item definition tints it with the
metal's color, so each ingot looks like a Minecraft ingot. The forging hammer is composed from the Tinkers' Construct hammer layers
(MIT, see THIRD_PARTY_NOTICES.txt) with a dark iron head.
"""
import json
from pathlib import Path

import build_gear_art as g

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "common" / "src" / "main" / "resources" / "assets" / "barelytinkered"
MATERIALS = ROOT / "common" / "src" / "main" / "resources" / "data" / "barelytinkered" / "barely_tinkered" / "materials"
INGOTS = ["brass", "bronze", "damascus_steel", "electrum", "nethersteel", "steel"]


def tint_int(hex_color):
    h = hex_color.lstrip("#")
    r, g_, b = (int(h[i:i + 2], 16) for i in (0, 2, 4))
    k = 255 / max(r, g_, b)
    return (min(255, round(r * k)) << 16) | (min(255, round(g_ * k)) << 8) | min(255, round(b * k))


def write_all():
    for name in INGOTS:
        palette = json.loads((MATERIALS / f"{name}.json").read_text(encoding="utf-8"))["color_palette"]
        item = f"{name}_ingot"
        g.write_json(ASSETS / "models" / "item" / f"{item}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "minecraft:item/iron_ingot"}})
        g.write_json(ASSETS / "items" / f"{item}.json", {"model": {"type": "minecraft:model", "model": f"barelytinkered:item/{item}",
                     "tints": [{"type": "minecraft:constant", "value": tint_int(palette["primary"])}]}})
        old = ASSETS / "textures" / "item" / f"{item}.png"
        if old.exists():
            old.unlink()
    own = g.own_layers()
    from PIL import Image
    comp = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for layer, role in g.GEARS["hammer"]:
        rgb = (150, 156, 170) if role == "HD" else g.TINT[role]
        comp.alpha_composite(g.tinted(g.load_layer(layer, own), rgb))
    comp.save(ASSETS / "textures" / "item" / "forging_hammer.png")


if __name__ == "__main__":
    write_all()
