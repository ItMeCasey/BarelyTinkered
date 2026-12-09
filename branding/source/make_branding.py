#!/usr/bin/env python3
"""Barely Tinkered logo and banners, in the same look as the other Barely mods: dark navy, gold pixel title, framed icon.

  python branding/source/make_branding.py

Writes branding/icon/icon_{32,64,128,256,512,1024}.png and branding/banners/{banner,social}.png.
The sprites are the mod's own tool icons (Tinkers' Construct layers, MIT) put together by scripts/build_gear_art.py.
"""
import sys
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent.parent
sys.path.insert(0, str(ROOT / "scripts"))
sys.path.insert(0, str(Path(__file__).resolve().parent))
import build_gear_art as g  # noqa: E402

FONTS = Path("C:/Windows/Fonts")
BG0, BG1, EDGE = (15, 14, 26), (26, 24, 48), (46, 42, 70)
GOLD, GOLD_HI, GOLD_LO = (242, 179, 61), (255, 226, 140), (178, 116, 32)
TEXT, MUTED = (244, 242, 255), (169, 164, 200)

# test tints for the sprites: iron head, wooden handle
HEAD, HANDLE = (176, 184, 202), (205, 150, 98)


def sprite(gear, head=HEAD, handle=HANDLE):
    own = g.own_layers()
    comp = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for layer, role in g.GEARS[gear]:
        rgb = head if role == "HD" else (handle if role == "H" else g.TINT[role])
        comp.alpha_composite(g.tinted(g.load_layer(layer, own), rgb))
    return comp


def big(im, scale):
    return im.resize((im.width * scale, im.height * scale), Image.NEAREST)


def outlined(im, scale, color=(12, 10, 20, 255)):
    """Scaled sprite with a one sprite-pixel dark outline."""
    pad = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    pad.alpha_composite(im, (1, 1))
    src = pad.load()
    out = pad.copy()
    px = out.load()
    for y in range(18):
        for x in range(18):
            if src[x, y][3] == 0:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < 18 and 0 <= ny < 18 and src[nx, ny][3] > 0:
                        px[x, y] = color
                        break
    return big(out, scale)


def backdrop(w, h):
    im = Image.new("RGB", (w, h), BG0)
    px = im.load()
    for y in range(h):
        for x in range(w):
            t = (x / w * 0.6 + y / h * 0.4)
            px[x, y] = tuple(round(BG1[i] * (1 - t) + BG0[i] * t) for i in range(3))
    glow = Image.new("RGB", (w, h), (0, 0, 0))
    d = ImageDraw.Draw(glow)
    d.ellipse((-w * 0.15, h * 0.05, w * 0.45, h * 1.0), fill=(70, 50, 14))
    glow = glow.filter(ImageFilter.GaussianBlur(h * 0.25))
    im = Image.composite(im, im, Image.new("L", (w, h), 255))
    im = Image.fromarray(__import__("numpy").clip(__import__("numpy").asarray(im).astype(int) + __import__("numpy").asarray(glow).astype(int) // 2, 0, 255).astype("uint8"))
    d = ImageDraw.Draw(im, "RGBA")
    for x in range(0, w, 32):
        d.line((x, 0, x, h), fill=(255, 255, 255, 9))
    for y in range(0, h, 32):
        d.line((0, y, w, y), fill=(255, 255, 255, 9))
    return im


def pixel_title(text, s):
    """Title in the shared 5x7 pixel font with the gold bevel and a soft drop shadow, the same as the other Barely mods."""
    from pixel_font import BEVEL, FONT
    glyphs = []
    for ch in text.upper():
        glyphs.append(FONT.get(ch, FONT["?"]))
        glyphs.append(None)
    w = sum(len(gl[0]) if gl else 1 for gl in glyphs)
    out = Image.new("RGBA", ((w + 1) * s, 8 * s), (0, 0, 0, 0))
    d = ImageDraw.Draw(out)

    def hexrgb(h):
        h = h.lstrip("#")
        return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))

    for pass_name in ("shadow", "face"):
        x = 0
        for gl in glyphs:
            if gl is None:
                x += 1
                continue
            for y, row in enumerate(gl):
                for i, c in enumerate(row):
                    if c != "#":
                        continue
                    if pass_name == "shadow":
                        ox, oy = round((x + i) * s + s * 0.6), round(y * s + s * 0.6)
                        d.rectangle((ox, oy, ox + s - 1, oy + s - 1), fill=(0, 0, 0, 140))
                    else:
                        d.rectangle(((x + i) * s, y * s, (x + i) * s + s - 1, y * s + s - 1), fill=hexrgb(BEVEL[y]) + (255,))
            x += len(gl[0])
    return out


def frame_icon(size):
    """The logo: a dark framed tile with the pickaxe, the way the other Barely mods frame theirs."""
    im = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    u = size // 32
    d.rectangle((0, 0, size - 1, size - 1), fill=(34, 30, 60, 255))
    d.rectangle((u * 2, u * 2, size - 1 - u * 2, size - 1 - u * 2), fill=(15, 13, 26, 255))
    d.rectangle((u * 3, u * 3, size - 1 - u * 3, size - 1 - u * 3), fill=(24, 22, 40, 255))
    # warm glow behind the sprite
    glow = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    ImageDraw.Draw(glow).ellipse((size * 0.18, size * 0.18, size * 0.82, size * 0.82), fill=(120, 80, 20, 150))
    glow = glow.filter(ImageFilter.GaussianBlur(size * 0.12))
    im.alpha_composite(glow)
    spr = outlined(sprite("pickaxe"), (size - u * 8) // 18)
    im.alpha_composite(spr, ((size - spr.width) // 2, (size - spr.height) // 2))
    return im


def row(gears, scale, gap):
    sprites = [outlined(sprite(n), scale) for n in gears]
    w = sum(s.width for s in sprites) + gap * (len(sprites) - 1)
    out = Image.new("RGBA", (w, sprites[0].height), (0, 0, 0, 0))
    x = 0
    for s in sprites:
        out.alpha_composite(s, (x, 0))
        x += s.width + gap
    return out


def pill(im, x, y, text, font, on=False):
    d0 = ImageDraw.Draw(im)
    w = int(d0.textlength(text, font=font)) + 28
    h = font.size + 14
    layer = Image.new("RGBA", im.size, (0, 0, 0, 0))
    ld = ImageDraw.Draw(layer)
    ld.rounded_rectangle((x, y, x + w, y + h), radius=h // 2, fill=GOLD + (255,) if on else (255, 255, 255, 14), outline=GOLD if on else EDGE, width=2)
    im.alpha_composite(layer)
    ImageDraw.Draw(im).text((x + 14, y + 6), text, font=font, fill=BG0 if on else MUTED)
    return x + w + 12


def banner(w, h, social=False):
    im = backdrop(w, h).convert("RGBA")
    k = 1.0 if not social else 1.35
    icon = frame_icon(int(h * (0.62 if not social else 0.50)))
    ix = int(h * 0.18) if not social else 70
    iy = (h - icon.height) // 2
    im.alpha_composite(icon, (ix, iy))
    tx = ix + icon.width + (int(h * 0.12) if not social else 50)
    ty = int(h * 0.12) if not social else int(h * 0.30)
    title = pixel_title("BARELY TINKERED", 7 if not social else 8)
    im.alpha_composite(title, (tx, ty))
    d = ImageDraw.Draw(im)
    body = ImageFont.truetype(str(FONTS / "bahnschrift.ttf"), int(28 * k))
    small = ImageFont.truetype(str(FONTS / "bahnschrift.ttf"), int(20 * k))
    d.text((tx, ty + title.height + 10), "Build gear from parts. Pick every material.", font=body, fill=MUTED)
    px = tx
    py = ty + title.height + 10 + int(50 * k)
    labels = (("Forge + NeoForge", True), ("22 augments", False), ("ModJS + KubeJS", False)) if not social else (("Forge + NeoForge", True), ("22 augments", False), ("ModJS + KubeJS", False))
    for label, on in labels:
        px = pill(im, px, py, label, small, on)
    if not social:
        tools = row(["warhammer", "sword", "bow"], 7, 10)
        im.alpha_composite(tools, (w - tools.width - int(h * 0.15), (h - tools.height) // 2))
    else:
        tools = row(["warhammer", "sword", "scimitar", "bow"], 9, 16)
        im.alpha_composite(tools, (tx, py + 80))
    return im.convert("RGB")


def main():
    icon = frame_icon(1024)
    for s in (1024, 512, 256, 128, 64, 32):
        (ROOT / "branding" / "icon").mkdir(parents=True, exist_ok=True)
        icon.resize((s, s), Image.NEAREST if s >= 1024 else Image.LANCZOS).save(ROOT / "branding" / "icon" / f"icon_{s}.png")
    (ROOT / "branding" / "banners").mkdir(parents=True, exist_ok=True)
    banner(1600, 300).save(ROOT / "branding" / "banners" / "banner.png")
    banner(1280, 640, social=True).save(ROOT / "branding" / "banners" / "social.png")
    print("wrote branding")


if __name__ == "__main__":
    main()
