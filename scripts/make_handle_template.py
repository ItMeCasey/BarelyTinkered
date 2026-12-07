#!/usr/bin/env python3
"""Writes the template for the handle sheet (modular_gear_handoff/art_brief/handles_template.png).

2 x 2 cells, each a 32 x 32 pixel canvas shown at 16x (512 px per cell, a 1024 x 1024 image, square cells so nothing gets squashed).
Each cell shows the exact stripe a handle must fill: a 45 degree diagonal, 6 pixels wide in every pixel row, running from the bottom left
to the top right. Every head in the game was drawn with a shaft of exactly this width, so both handles have to match it.
"""
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "modular_gear_handoff" / "art_brief"
PX = 16
CELL = 32 * PX
STRIPE_W = 6
Y_TOP, Y_BOTTOM = 3, 28          # the handle runs from row 28 (bottom left end) up to row 3 (top right end)
LABELS = ["01 tool_handle, version A (ribbed grip)", "02 long_shaft, version A (plain shaft)",
          "03 tool_handle, version B (ribbed grip)", "04 long_shaft, version B (plain shaft)"]


def stripe_pixels():
    """(x, y) of every pixel of the guide stripe: row y covers STRIPE_W pixels ending at x = 31 - y + 2."""
    px = []
    for y in range(Y_TOP, Y_BOTTOM + 1):
        right = 31 - y + 3
        for x in range(right - STRIPE_W + 1, right + 1):
            px.append((x, y))
    return px


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    img = Image.new("RGB", (2 * CELL, 2 * CELL), (255, 0, 255))
    d = ImageDraw.Draw(img)
    for i, label in enumerate(LABELS):
        x0, y0 = (i % 2) * CELL, (i // 2) * CELL
        d.rectangle([x0, y0, x0 + CELL - 1, y0 + CELL - 1], outline=(0, 0, 0), width=2)
        for g in range(0, 32, 8):
            d.line([x0 + g * PX, y0, x0 + g * PX, y0 + CELL], fill=(235, 120, 235))
            d.line([x0, y0 + g * PX, x0 + CELL, y0 + g * PX], fill=(235, 120, 235))
        for (x, y) in stripe_pixels():
            d.rectangle([x0 + x * PX, y0 + y * PX, x0 + x * PX + PX - 1, y0 + y * PX + PX - 1], fill=(120, 235, 245), outline=(40, 160, 175))
        d.text((x0 + 8, y0 + 6), label, fill=(0, 0, 0))
        d.text((x0 + 8, y0 + 20), "fill the cyan stripe, 6 pixels wide in every row", fill=(90, 0, 90))
    img.save(OUT / "handles_template.png")
    print(OUT / "handles_template.png", img.size)


if __name__ == "__main__":
    main()
