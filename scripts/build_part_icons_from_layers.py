#!/usr/bin/env python3
"""Part item icons from Tinkers' Construct (MIT) and our own layers in the same style.

Where Tinkers' Construct has a part item of its own (tool handle, tough handle, tool binding, large plate, bowstring, maille and the four
armor plating pieces) its icon is used as it is. Where it does not (it has no pickaxe head or sword blade part icon, only generic ones),
the part is drawn as the layer or layers it contributes to a finished tool, centered. The armor lining keeps the pad drawn for it.

  python scripts/build_part_icons_from_layers.py preview   # writes a before/after sheet to $BT_PREVIEW
  python scripts/build_part_icons_from_layers.py           # writes the icons into the mod's textures
"""
import os
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
ART = ROOT / "modular_gear_handoff" / "art_brief"
TIC, OWN = ART / "tinkers_layers", ART / "own_layers"
TIC_PARTS = ART / "tinkers_parts"
PARTS = ROOT / "common" / "src" / "main" / "resources" / "assets" / "barelytinkered" / "textures" / "item" / "part"

# part id -> layers drawn together (a name starting with "own:" is one of our own layers)
LAYERS = {
    "pickaxe_head": ["pickaxe__head"],
    "tool_handle": ["tic:tool_handle"],
    "binding_collar": ["tic:tool_binding"],
    "axe_blade": ["hand_axe__head"],
    "shovel_head": ["own:shovel_head"],
    "heavy_plate": ["tic:large_plate"],
    "warhammer_head": ["vein_hammer__head", "vein_hammer__front"],
    "warhammer_heavy_head": ["vein_hammer__head", "vein_hammer__front"],
    "spear_tip": ["javelin__head", "javelin__guard"],
    "javelin_head": ["javelin__head", "javelin__guard"],
    "long_shaft": ["tic:tough_handle"],
    "sword_blade": ["sword__blade"],
    "sword_crossguard": ["sword__guard"],
    "scimitar_blade": ["own:scimitar_blade"],
    "cleaver_blade": ["cleaver__head"],
    "throwing_blade": ["dagger__blade", "dagger__crossguard"],
    "throwing_knife_head": ["dagger__blade", "dagger__crossguard"],
    "bow_limb": ["longbow__limb_top"],
    "bowstring": ["tic:bowstring"],
    "armor_plate": ["tic:maille"],
    "helmet_core": ["tic:plating_helmet"],
    "chest_core": ["tic:plating_chestplate"],
    "leggings_core": ["tic:plating_leggings"],
    "boots_core": ["tic:plating_boots"],
    "crossbow_stock": ["crossbow__body"],
    "crossbow_prod": ["crossbow__limb"],
    "arrow_shaft": ["ammo__arrow_shaft"],
    "arrow_tip": ["ammo__arrow_head"],
    "bolt_shaft": ["own:bolt_shaft"],
    "bolt_tip": ["own:bolt_head"],
}


def layer(name):
    if name.startswith("tic:"):
        path = TIC_PARTS / f"{name[4:]}.png"
    elif name.startswith("own:"):
        path = OWN / f"{name[4:]}.png"
    else:
        path = TIC / f"{name}.png"
    return Image.open(path).convert("RGBA")


def icon(part):
    out = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for name in LAYERS[part]:
        out.alpha_composite(layer(name))
    if any(n.startswith("tic:") for n in LAYERS[part]):
        return out                      # Tinkers' Construct's own part icons are already framed
    box = out.getbbox()                 # layers sit where they sit on a finished tool, so center them
    if box:
        piece = out.crop(box)
        out = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        out.alpha_composite(piece, ((16 - piece.width) // 2, (16 - piece.height) // 2))
    return out


def main():
    if len(sys.argv) > 1 and sys.argv[1] == "preview":
        names = list(LAYERS)
        scale, cols = 8, 8
        cell = 16 * scale + 16
        rows = (len(names) + cols - 1) // cols
        sheet = Image.new("RGBA", (cols * cell * 2, rows * cell), (60, 62, 72, 255))
        for i, part in enumerate(names):
            x, y = (i % cols) * cell * 2, (i // cols) * cell
            old = Image.open(PARTS / f"{part}.png").convert("RGBA").resize((16 * scale, 16 * scale), Image.NEAREST)
            new = icon(part).resize((16 * scale, 16 * scale), Image.NEAREST)
            sheet.alpha_composite(old, (x + 8, y + 8))
            sheet.alpha_composite(new, (x + cell + 8, y + 8))
        sheet.save(os.environ.get("BT_PREVIEW", "parts_preview.png"))
        return
    for part in LAYERS:
        icon(part).save(PARTS / f"{part}.png")
    print("wrote", len(LAYERS), "part icons")


if __name__ == "__main__":
    main()
