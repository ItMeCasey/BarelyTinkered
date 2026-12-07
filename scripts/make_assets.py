#!/usr/bin/env python3
"""Slice modular_gear_handoff sprite sheets and generate pixel-aligned GUIs, blocks, items, and armor layers."""
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
SRC = ROOT / "modular_gear_handoff" / "assets" / "transparent_pngs"
TEX = ROOT / "common" / "src" / "main" / "resources" / "assets" / "barelytinkered" / "textures"

PART_DIR = TEX / "item" / "part"
AUG_DIR = TEX / "item" / "augment"
ITEM_DIR = TEX / "item"
BLOCK_DIR = TEX / "block"
GUI_DIR = TEX / "gui"
ARMOR_DIR = TEX / "models" / "armor"

for d in (PART_DIR, AUG_DIR, ITEM_DIR, BLOCK_DIR, GUI_DIR, ARMOR_DIR):
    d.mkdir(parents=True, exist_ok=True)


def downsample_cell(img: Image.Image, box: tuple[int, int, int, int], size: int = 32, greyscale_norm: bool = False) -> Image.Image:
    crop = img.crop(box)
    # Trim transparent border to preserve maximum crispness, then fit inside (size - 2)x(size - 2) centered
    bbox = crop.getbbox()
    if bbox is None:
        return Image.new("RGBA", (size, size), (0, 0, 0, 0))
    trimmed = crop.crop(bbox)
    tw, th = trimmed.size
    target = size - 2
    scale = min(target / tw, target / th)
    nw = max(1, int(round(tw * scale)))
    nh = max(1, int(round(th * scale)))
    resized = trimmed.resize((nw, nh), Image.Resampling.NEAREST)
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    ox = (size - nw) // 2
    oy = (size - nh) // 2
    out.paste(resized, (ox, oy), resized)

    arr = np.array(out)
    # Clean semi-transparent anti-aliased fringe from upscaled source
    alpha = arr[:, :, 3]
    arr[alpha < 96] = [0, 0, 0, 0]
    arr[alpha >= 96, 3] = 255

    if greyscale_norm:
        mask = arr[:, :, 3] > 0
        if np.any(mask):
            lum = (0.299 * arr[:, :, 0] + 0.587 * arr[:, :, 1] + 0.114 * arr[:, :, 2]).astype(np.uint8)
            # Keep dark outlines dark, stretch interior highlights slightly for clean palette ramping
            arr[mask, 0] = lum[mask]
            arr[mask, 1] = lum[mask]
            arr[mask, 2] = lum[mask]
    return Image.fromarray(arr, "RGBA")


def slice_sheet(filename: str, cols: int, rows: int, names: list[list[str | None]], out_dir: Path, size: int = 32, greyscale_norm: bool = False):
    im = Image.open(SRC / filename).convert("RGBA")
    w, h = im.size
    cw, ch = w / cols, h / rows
    for r in range(rows):
        for c in range(cols):
            name = names[r][c]
            if not name:
                continue
            box = (int(round(c * cw)), int(round(r * ch)), int(round((c + 1) * cw)), int(round((r + 1) * ch)))
            sprite = downsample_cell(im, box, size=size, greyscale_norm=greyscale_norm)
            if name == "soul_snare":
                sprite = fix_soul_snare(sprite)
            sprite.save(out_dir / f"{name}.png")


def fix_soul_snare(im: Image.Image) -> Image.Image:
    """Fill the empty interior of Soul Snare's purple ring with a glowing spectral soul wisp."""
    arr = np.array(im)
    h, w, _ = arr.shape
    cx, cy = w / 2.0, h / 2.0
    for y in range(h):
        for x in range(w):
            r, g, b, a = arr[y, x]
            dist = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
            if (a == 0 and dist < 9.5) or (a > 0 and r > 235 and g > 235 and b > 235):
                # Swirl wisp shape
                dy = (y - cy) + 0.8 * np.sin((x - cx) * 0.6)
                wisp_d = ((x - cx) ** 2 + dy ** 2) ** 0.5
                if wisp_d < 3.0:
                    arr[y, x] = [210, 252, 255, 255]
                elif wisp_d < 5.2:
                    arr[y, x] = [105, 224, 248, 235]
                elif wisp_d < 7.6:
                    arr[y, x] = [74, 134, 212, 200]
                elif dist < 9.2:
                    arr[y, x] = [44, 34, 78, 160]
    return Image.fromarray(arr, "RGBA")


def draw_panel(draw: ImageDraw.ImageDraw, x: int, y: int, w: int, h: int, fill, light, dark, border=(24, 24, 28, 255)):
    draw.rectangle([x, y, x + w - 1, y + h - 1], fill=fill)
    # Outer border
    draw.rectangle([x, y, x + w - 1, y], fill=border)
    draw.rectangle([x, y + h - 1, x + w - 1, y + h - 1], fill=border)
    draw.rectangle([x, y, x, y + h - 1], fill=border)
    draw.rectangle([x + w - 1, y, x + w - 1, y + h - 1], fill=border)
    # Bevel highlights/shadows
    draw.line([x + 1, y + 1, x + w - 3, y + 1], fill=light)
    draw.line([x + 1, y + 1, x + 1, y + h - 3], fill=light)
    draw.line([x + 2, y + h - 2, x + w - 2, y + h - 2], fill=dark)
    draw.line([x + w - 2, y + 2, x + w - 2, y + h - 2], fill=dark)


def draw_slot(draw: ImageDraw.ImageDraw, x: int, y: int, w: int = 18, h: int = 18, bg=(58, 60, 66, 255), hi=(160, 164, 174, 255), sh=(30, 32, 36, 255)):
    # Standard Minecraft 18x18 slot with 16x16 inner area at (x+1, y+1)
    draw.rectangle([x, y, x + w - 1, y + h - 1], fill=bg)
    draw.line([x, y, x + w - 2, y], fill=sh)
    draw.line([x, y, x, y + h - 2], fill=sh)
    draw.line([x + 1, y + h - 1, x + w - 1, y + h - 1], fill=hi)
    draw.line([x + w - 1, y + 1, x + w - 1, y + h - 1], fill=hi)


def draw_player_inv(draw: ImageDraw.ImageDraw, ox: int = 7, oy: int = 83, bg=(68, 70, 76, 255)):
    for row in range(3):
        for col in range(9):
            draw_slot(draw, ox + col * 18, oy + row * 18, bg=bg)
    for col in range(9):
        draw_slot(draw, ox + col * 18, oy + 58, bg=bg)


def draw_arrow(draw: ImageDraw.ImageDraw, x: int, y: int, color=(130, 134, 142, 255), outline=(28, 30, 34, 255)):
    # 22x15 right arrow
    pts = [
        (x, y + 4), (x + 13, y + 4), (x + 13, y), (x + 21, y + 7),
        (x + 13, y + 14), (x + 13, y + 10), (x, y + 10)
    ]
    draw.polygon(pts, fill=color, outline=outline)


def make_guis():
    # 1. Part Bench (176x166 in 256x256)
    im = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    draw_panel(d, 0, 0, 176, 166, fill=(144, 140, 134, 255), light=(186, 182, 174, 255), dark=(94, 90, 86, 255))
    draw_panel(d, 7, 14, 162, 62, fill=(60, 58, 56, 255), light=(40, 38, 36, 255), dark=(92, 88, 84, 255), border=(32, 30, 28, 255))
    # Scrollable part grid frame on left (x=12..66, y=18..72 -> 3x3 18x18 buttons)
    draw_slot(d, 12, 18, 56, 54, bg=(42, 42, 46, 255), hi=(110, 110, 118, 255), sh=(24, 24, 28, 255))
    # Scrollbar track
    draw_slot(d, 70, 18, 8, 54, bg=(36, 36, 40, 255), hi=(100, 100, 108, 255), sh=(20, 20, 24, 255))
    # Material input slot at (88, 34) -> item at (89, 35)
    draw_slot(d, 88, 34)
    draw_arrow(d, 112, 35)
    # Output slot frame + slot at (141, 30, 26x26) -> item at (146, 35)
    draw_panel(d, 140, 29, 26, 26, fill=(116, 114, 110, 255), light=(162, 160, 154, 255), dark=(74, 72, 68, 255))
    draw_slot(d, 144, 33)
    draw_player_inv(d, 7, 83)
    im.save(GUI_DIR / "part_bench.png")

    # 2. Forging Anvil (176x166 in 256x256) - warm charcoal & forge-iron/ember palette
    im = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    draw_panel(d, 0, 0, 176, 166, fill=(108, 104, 106, 255), light=(148, 144, 148, 255), dark=(68, 64, 66, 255))
    draw_panel(d, 7, 14, 162, 62, fill=(52, 48, 50, 255), light=(34, 30, 32, 255), dark=(82, 76, 78, 255), border=(28, 24, 26, 255))
    # Part/Alloy selector grid (left 3x3)
    draw_slot(d, 11, 18, 56, 54, bg=(38, 34, 36, 255), hi=(96, 90, 92, 255), sh=(22, 18, 20, 255))
    draw_slot(d, 69, 18, 8, 54, bg=(32, 28, 30, 255), hi=(92, 86, 88, 255), sh=(18, 16, 18, 255))
    # Two ingot/alloy input slots at (82, 22) and (102, 22)
    draw_slot(d, 82, 22)
    draw_slot(d, 102, 22)
    # Hammer tool slot (82, 48) and Flux/Coal slot (102, 48)
    draw_slot(d, 82, 48, bg=(66, 54, 48, 255))
    draw_slot(d, 102, 48, bg=(66, 54, 48, 255))
    draw_arrow(d, 122, 35, color=(196, 112, 54, 255))
    draw_panel(d, 144, 29, 26, 26, fill=(104, 98, 100, 255), light=(148, 142, 144, 255), dark=(64, 60, 62, 255))
    draw_slot(d, 148, 33)
    draw_player_inv(d, 7, 83)
    im.save(GUI_DIR / "forging_anvil.png")

    # 3. Sewing Machine (176x166 in 256x256) - oak/linen/brass palette
    im = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    draw_panel(d, 0, 0, 176, 166, fill=(166, 142, 114, 255), light=(204, 182, 152, 255), dark=(114, 94, 70, 255))
    draw_panel(d, 7, 14, 162, 62, fill=(68, 58, 50, 255), light=(44, 36, 30, 255), dark=(102, 88, 76, 255), border=(34, 28, 22, 255))
    # Pattern selector grid
    draw_slot(d, 11, 18, 56, 54, bg=(46, 40, 36, 255), hi=(116, 104, 92, 255), sh=(28, 22, 18, 255))
    draw_slot(d, 69, 18, 8, 54, bg=(38, 32, 28, 255), hi=(108, 96, 84, 255), sh=(24, 18, 16, 255))
    # Cloth/leather input (82, 22), Spool/Thread (82, 48), Wax/Resin (102, 48)
    draw_slot(d, 82, 22, bg=(72, 64, 58, 255))
    draw_slot(d, 82, 48, bg=(72, 64, 58, 255))
    draw_slot(d, 102, 48, bg=(72, 64, 58, 255))
    draw_arrow(d, 122, 35, color=(202, 176, 98, 255))
    draw_panel(d, 144, 29, 26, 26, fill=(138, 118, 94, 255), light=(182, 160, 132, 255), dark=(88, 74, 58, 255))
    draw_slot(d, 148, 33)
    draw_player_inv(d, 7, 83, bg=(78, 72, 68, 255))
    im.save(GUI_DIR / "sewing_machine.png")

    # 4. Assembly Table (248x184 in 256x256: y=0..18 tabs, y=18..184 main 176x166 + right drawer 72x146)
    im = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    # 5 top tabs (26x18 each)
    for t in range(5):
        tx = 8 + t * 28
        draw_panel(d, tx, 2, 26, 18, fill=(154, 160, 168, 255), light=(198, 204, 212, 255), dark=(98, 104, 112, 255))
    # Main panel (0, 18, 176, 166)
    draw_panel(d, 0, 18, 176, 166, fill=(184, 188, 194, 255), light=(224, 228, 234, 255), dark=(124, 128, 136, 255))
    draw_panel(d, 7, 32, 162, 62, fill=(56, 68, 82, 255), light=(38, 46, 56, 255), dark=(84, 98, 116, 255), border=(28, 34, 42, 255))
    # 2x2 staging slots at (24, 40), (46, 40), (24, 62), (46, 62) -> item coords (+1, +1)
    for sy in (40, 62):
        for sx in (24, 46):
            draw_slot(d, sx, sy, bg=(42, 50, 60, 255), hi=(132, 144, 158, 255), sh=(22, 28, 34, 255))
    draw_arrow(d, 78, 53, color=(166, 174, 184, 255))
    # Output frame + slot at (120, 49)
    draw_panel(d, 116, 45, 26, 26, fill=(138, 144, 152, 255), light=(192, 198, 206, 255), dark=(84, 88, 96, 255))
    draw_slot(d, 120, 49, bg=(42, 50, 60, 255), hi=(132, 144, 158, 255), sh=(22, 28, 34, 255))
    draw_player_inv(d, 7, 101)
    # Right side stat/augment drawer (176, 26, 72, 150)
    draw_panel(d, 176, 26, 72, 150, fill=(170, 176, 184, 255), light=(214, 220, 228, 255), dark=(114, 120, 128, 255))
    draw_panel(d, 181, 32, 62, 138, fill=(50, 60, 74, 255), light=(34, 42, 52, 255), dark=(76, 90, 108, 255), border=(26, 32, 40, 255))
    im.save(GUI_DIR / "assembly_table.png")


def make_block_textures():
    # Simple, crisp 16x16 Minecraft-style block textures for all 4 stations
    def tex(name: str, fn):
        im = Image.new("RGBA", (16, 16), (0, 0, 0, 255))
        fn(im, ImageDraw.Draw(im))
        im.save(BLOCK_DIR / f"{name}.png")

    def oak_base(d: ImageDraw.ImageDraw):
        d.rectangle([0, 0, 15, 15], fill=(156, 121, 74, 255))
        for y in range(0, 16, 4):
            d.line([0, y, 15, y], fill=(116, 86, 48, 255))
        d.rectangle([0, 0, 15, 15], outline=(92, 68, 36, 255))

    # Part Bench
    def pb_top(im, d):
        oak_base(d)
        d.rectangle([2, 2, 13, 13], fill=(182, 146, 96, 255), outline=(104, 78, 42, 255))
        d.line([4, 4, 11, 11], fill=(82, 62, 34, 255))
        d.line([11, 4, 4, 11], fill=(82, 62, 34, 255))
    tex("part_bench_top", pb_top)
    tex("part_bench_side", lambda im, d: (oak_base(d), d.rectangle([2, 3, 13, 12], fill=(134, 102, 60, 255))))

    # Assembly Table
    def at_top(im, d):
        d.rectangle([0, 0, 15, 15], fill=(74, 88, 106, 255), outline=(44, 52, 64, 255))
        d.rectangle([2, 2, 13, 13], fill=(158, 164, 174, 255), outline=(60, 72, 86, 255))
        d.rectangle([4, 4, 11, 11], fill=(56, 68, 82, 255))
        d.rectangle([6, 6, 9, 9], fill=(114, 190, 224, 255))
    tex("assembly_table_top", at_top)
    def at_side(im, d):
        d.rectangle([0, 0, 15, 15], fill=(104, 108, 116, 255), outline=(52, 56, 64, 255))
        d.rectangle([0, 0, 15, 3], fill=(166, 172, 182, 255))
        d.rectangle([3, 6, 12, 13], fill=(56, 68, 82, 255))
    tex("assembly_table_side", at_side)

    # Forging Anvil
    def fa_top(im, d):
        d.rectangle([0, 0, 15, 15], fill=(64, 60, 62, 255), outline=(34, 32, 34, 255))
        d.rectangle([2, 3, 13, 12], fill=(96, 92, 96, 255), outline=(42, 40, 42, 255))
        d.rectangle([5, 6, 10, 9], fill=(226, 114, 38, 255))
    tex("forging_anvil_top", fa_top)
    def fa_side(im, d):
        d.rectangle([0, 0, 15, 15], fill=(74, 70, 72, 255), outline=(38, 36, 38, 255))
        d.rectangle([0, 0, 15, 3], fill=(112, 108, 112, 255))
        d.rectangle([4, 8, 11, 13], fill=(42, 28, 24, 255))
        d.rectangle([5, 10, 10, 12], fill=(238, 126, 44, 255))
    tex("forging_anvil_side", fa_side)

    # Sewing Machine
    def sm_top(im, d):
        oak_base(d)
        d.rectangle([2, 2, 13, 13], fill=(192, 178, 154, 255), outline=(120, 98, 74, 255))
        d.rectangle([5, 5, 10, 10], fill=(178, 68, 68, 255))
        d.line([2, 8, 13, 8], fill=(220, 214, 200, 255))
    tex("sewing_machine_top", sm_top)
    def sm_side(im, d):
        oak_base(d)
        d.rectangle([3, 5, 12, 12], fill=(184, 168, 144, 255), outline=(94, 74, 52, 255))
        d.rectangle([6, 7, 9, 10], fill=(208, 174, 76, 255))
    tex("sewing_machine_side", sm_side)


def make_misc_items():
    def save16(name: str, fn):
        im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        fn(ImageDraw.Draw(im))
        im.save(ITEM_DIR / f"{name}.png")

    # Ingot helper
    def draw_ingot(d, hi, mid, sh, out):
        pts = [(2, 10), (6, 5), (12, 5), (14, 7), (14, 10), (9, 13), (3, 13)]
        d.polygon(pts, fill=mid, outline=out)
        d.line([6, 6, 11, 6], fill=hi)
        d.line([4, 9, 8, 6], fill=hi)
        d.line([4, 12, 9, 12], fill=sh)
        d.line([10, 12, 13, 9], fill=sh)

    alloys = {
        "bronze_ingot": ((236, 184, 112, 255), (196, 128, 66, 255), (126, 72, 34, 255), (56, 30, 14, 255)),
        "steel_ingot": ((170, 180, 194, 255), (104, 112, 126, 255), (58, 64, 74, 255), (26, 28, 34, 255)),
        "brass_ingot": ((248, 224, 126, 255), (212, 174, 68, 255), (138, 104, 34, 255), (64, 46, 16, 255)),
        "electrum_ingot": ((254, 248, 178, 255), (232, 212, 106, 255), (156, 134, 58, 255), (72, 62, 26, 255)),
        "damascus_steel_ingot": ((196, 206, 218, 255), (122, 134, 148, 255), (64, 72, 84, 255), (24, 28, 36, 255)),
        "nethersteel_ingot": ((176, 104, 118, 255), (106, 56, 68, 255), (56, 28, 36, 255), (26, 14, 18, 255)),
    }
    for name, cols in alloys.items():
        save16(name, lambda d, cols=cols: draw_ingot(d, *cols))

    # Forging Hammer
    def hammer(d):
        d.line([3, 12, 9, 6], fill=(138, 92, 48, 255), width=2)
        d.rectangle([7, 2, 13, 7], fill=(116, 124, 136, 255), outline=(34, 38, 46, 255))
        d.line([8, 3, 12, 3], fill=(184, 194, 208, 255))
    save16("forging_hammer", hammer)

    # Thread Spool
    def spool(d):
        d.rectangle([4, 2, 11, 4], fill=(164, 118, 72, 255), outline=(72, 48, 26, 255))
        d.rectangle([4, 11, 11, 13], fill=(164, 118, 72, 255), outline=(72, 48, 26, 255))
        d.rectangle([5, 5, 10, 10], fill=(236, 232, 224, 255))
        d.line([6, 6, 9, 6], fill=(200, 196, 188, 255))
        d.line([6, 8, 9, 8], fill=(200, 196, 188, 255))
    save16("thread_spool", spool)

    # Beeswax / Resin
    def wax(d):
        pts = [(4, 11), (4, 6), (7, 4), (11, 5), (12, 9), (9, 12)]
        d.polygon(pts, fill=(234, 178, 52, 255), outline=(112, 68, 16, 255))
        d.line([6, 6, 9, 6], fill=(252, 224, 116, 255))
    save16("beeswax_resin", wax)

    # Extraction Catalyst
    def catalyst(d):
        pts = [(8, 2), (13, 7), (8, 14), (3, 7)]
        d.polygon(pts, fill=(96, 212, 232, 255), outline=(28, 76, 96, 255))
        d.line([8, 4, 10, 7], fill=(200, 248, 255, 255))
        d.rectangle([6, 6, 9, 9], fill=(180, 244, 255, 255))
    save16("extraction_catalyst", catalyst)

    # Broken overlay (cracked X badge)
    def broken(d):
        d.line([3, 3, 12, 12], fill=(220, 48, 48, 220), width=2)
        d.line([12, 3, 3, 12], fill=(220, 48, 48, 220), width=2)
    save16("broken_overlay", broken)


def make_armor_layers():
    """Create crisp greyscale 64x32 biped armor layer templates for dynamic material palette tinting."""
    for layer_idx in (1, 2):
        im = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
        d = ImageDraw.Draw(im)
        if layer_idx == 1:
            # Helmet (0..32, 0..16), Chestplate torso+arms (16..56, 16..32), Boots (0..16, 16..32)
            d.rectangle([0, 0, 31, 15], fill=(168, 168, 168, 255), outline=(64, 64, 64, 255))
            d.rectangle([8, 4, 15, 7], fill=(0, 0, 0, 0))  # eye opening on helmet front
            d.rectangle([16, 16, 55, 31], fill=(156, 156, 156, 255), outline=(64, 64, 64, 255))
            d.rectangle([0, 22, 15, 31], fill=(148, 148, 148, 255), outline=(64, 64, 64, 255))
        else:
            # Leggings (0..40, 16..32)
            d.rectangle([0, 16, 39, 31], fill=(154, 154, 154, 255), outline=(64, 64, 64, 255))
        im.save(ARMOR_DIR / f"modular_layer_{layer_idx}.png")


def main():
    slice_sheet("01_tool_weapon_parts_3x3.png", 3, 3, [
        ["tool_handle", "long_shaft", "binding_collar"],
        ["sword_crossguard", "pickaxe_head", "axe_blade"],
        ["shovel_head", "sword_blade", "heavy_plate"],
    ], PART_DIR, size=32, greyscale_norm=True)

    slice_sheet("02_armor_parts_3x2.png", 3, 3, [
        ["helmet_core", "chest_core", "leggings_core"],
        ["boots_core", "armor_plate", "armor_lining"],
        [None, None, None],
    ], PART_DIR, size=32, greyscale_norm=True)

    slice_sheet("03_ranged_throwable_parts_3x3.png", 3, 3, [
        ["bow_limb", "bowstring", "crossbow_stock"],
        ["crossbow_prod", "arrow_shaft", "throwing_knife_head"],
        ["bow_frame_preview", "bolt_shaft", "javelin_head"],
    ], PART_DIR, size=32, greyscale_norm=True)

    slice_sheet("04_melee_blades_projectile_tips_3x3.png", 3, 3, [
        ["cleaver_blade", "scimitar_blade", "spear_tip"],
        ["warhammer_head", "arrow_tip", "throwing_blade"],
        ["warhammer_heavy_head", "bolt_tip", "halberd_blade"],
    ], PART_DIR, size=32, greyscale_norm=True)

    slice_sheet("05_socket_augments_4x3.png", 4, 4, [
        ["silken_mesh", "prospector_lens", "thermal_core", "blasting_charge"],
        ["vein_resonator", "telescopic_shaft", "serrated_edge", "siphoning_fang"],
        ["kinetic_capacitor", "soul_snare", "night_optics", "magnet_coil"],
        [None, None, None, None],
    ], AUG_DIR, size=32, greyscale_norm=False)

    make_guis()
    make_block_textures()
    make_misc_items()
    make_armor_layers()
    print("Generated all sliced part/augment textures, GUIs, blocks, items, and armor layers.")


if __name__ == "__main__":
    main()
