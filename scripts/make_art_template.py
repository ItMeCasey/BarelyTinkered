#!/usr/bin/env python3
"""Writes the template image for the aligned parts sprite sheet (modular_gear_handoff/art_brief/parts_template.png).

8 columns x 5 rows of 256px cells, each cell is a 32x32 pixel-art canvas at 8x. Every cell is labeled and carries guides:
a cyan line for the handle diagonal, a red ring at the socket where a head or guard attaches, a faint 8x8 pixel grid.
"""
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "modular_gear_handoff" / "art_brief"
CELL = 256
PX = CELL // 32
S1 = (21, 10)   # head socket for pickaxe, axe, shovel, hammer, warhammer, spear, javelin (top right of the diagonal)
S2 = (13, 18)   # blade socket for sword, scimitar, cleaver, throwing knife (lower, because blades are long)

# (label, guide) in row-major order. guide: ("diag", socket) | ("bow",) | ("crossbow",) | ("icon",) | ("blank",)
CELLS = [
    ("01 tool_handle (ends at S1)", ("diag", S1)), ("02 long_shaft (ends at S1)", ("diag", S1)),
    ("03 tool_handle (ends at S2)", ("diag", S2)), ("04 long_shaft (ends at S2)", ("diag", S2)),
    ("05 binding_collar at S1", ("diag", S1)), ("06 binding_collar at S2", ("diag", S2)),
    ("07 sword_crossguard at S2", ("diag", S2)), ("08 (leave empty)", ("blank",)),
    ("09 pickaxe_head", ("diag", S1)), ("10 axe_blade", ("diag", S1)),
    ("11 shovel_head", ("diag", S1)), ("12 heavy_plate (hammer head)", ("diag", S1)),
    ("13 warhammer_head", ("diag", S1)), ("14 warhammer_heavy_head", ("diag", S1)),
    ("15 spear_tip", ("diag", S1)), ("16 javelin_head", ("diag", S1)),
    ("17 sword_blade", ("diag", S2)), ("18 scimitar_blade", ("diag", S2)),
    ("19 cleaver_blade", ("diag", S2)), ("20 throwing_blade", ("diag", S2)),
    ("21 throwing_knife_head", ("diag", S2)), ("22 bow_limbs (both limbs)", ("bow",)),
    ("23 bowstring", ("bow",)), ("24 bow_grip", ("bow",)),
    ("25 crossbow_stock", ("crossbow",)), ("26 crossbow_prod", ("crossbow",)),
    ("27 crossbow_string", ("crossbow",)), ("28 arrow_shaft", ("diag", None)),
    ("29 arrow_tip", ("diag", None)), ("30 arrow_fletching", ("diag", None)),
    ("31 bolt_shaft", ("diag", None)), ("32 bolt_tip", ("diag", None)),
    ("33 bolt_fletching", ("diag", None)), ("34 helmet_core (item icon)", ("icon",)),
    ("35 chest_core (item icon)", ("icon",)), ("36 leggings_core (item icon)", ("icon",)),
    ("37 boots_core (item icon)", ("icon",)), ("38 armor_plate (item icon)", ("icon",)),
    ("39 armor_lining (item icon)", ("icon",)), ("40 (leave empty)", ("blank",)),
]


def cell_xy(index):
    return (index % 8) * CELL, (index // 8) * CELL


def draw_cell(d, index, label, guide):
    x0, y0 = cell_xy(index)
    d.rectangle([x0, y0, x0 + CELL - 1, y0 + CELL - 1], fill=(255, 0, 255), outline=(0, 0, 0))
    for g in range(0, 32, 8):                    # faint 8x8 pixel grid so sizes are readable
        d.line([x0 + g * PX, y0, x0 + g * PX, y0 + CELL], fill=(235, 120, 235))
        d.line([x0, y0 + g * PX, x0 + CELL, y0 + g * PX], fill=(235, 120, 235))
    kind = guide[0]
    if kind == "diag":
        sock = guide[1]
        handle_cell = label.split()[1] in ("tool_handle", "long_shaft")
        ammo = sock is None
        if handle_cell or ammo:
            d.line([x0, y0 + CELL - 1, x0 + CELL - 1, y0], fill=(0, 220, 230), width=2)
        else:   # a head, blade, guard or collar: the guide starts at the socket, nothing is drawn below it
            sx, sy = x0 + sock[0] * PX + PX // 2, y0 + sock[1] * PX + PX // 2
            d.line([sx, sy, x0 + CELL - 1, y0], fill=(0, 220, 230), width=2)
            d.text((x0 + 6, y0 + CELL - 14), "NO handle / grip / shaft below the ring", fill=(120, 0, 0))
        if sock:
            cx, cy = x0 + sock[0] * PX + PX // 2, y0 + sock[1] * PX + PX // 2
            d.ellipse([cx - 14, cy - 14, cx + 14, cy + 14], outline=(255, 0, 0), width=3)
            d.line([cx - 20, cy, cx + 20, cy], fill=(255, 0, 0), width=2)
            d.line([cx, cy - 20, cx, cy + 20], fill=(255, 0, 0), width=2)
    elif kind == "bow":
        d.line([x0 + 16 * PX, y0, x0 + 16 * PX, y0 + CELL], fill=(0, 220, 230), width=2)
    elif kind == "crossbow":
        d.line([x0, y0 + 16 * PX, x0 + CELL, y0 + 16 * PX], fill=(0, 220, 230), width=2)
    d.text((x0 + 6, y0 + 4), label, fill=(0, 0, 0))


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    img = Image.new("RGB", (8 * CELL, 5 * CELL), (255, 0, 255))
    d = ImageDraw.Draw(img)
    for i, (label, guide) in enumerate(CELLS):
        draw_cell(d, i, label, guide)
    img.save(OUT / "parts_template.png")
    print(OUT / "parts_template.png", img.size, len(CELLS), "cells")


if __name__ == "__main__":
    main()
