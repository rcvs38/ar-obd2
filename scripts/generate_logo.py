# -*- coding: utf-8 -*-
"""
AR-OBD2 â€” Ã–zel 3D Logo Ãœretici
================================
Parlak yuvarlak kÃ¶ÅŸeli Turkuaz (#00B4BE) zemin, Ã¼st solda kalÄ±n beyaz 3D "AR",
Ã¼st saÄŸda parlak KÄ±rmÄ±zÄ± 3D SUV ikonu, altta ortalanmÄ±ÅŸ kalÄ±n beyaz 3D "OBD2".

Ãœretilenler:
  assets/ar_obd2_logo.png            1024x1024 (uygulama iÃ§i + tanÄ±tÄ±m)
  assets/ar_obd2_icon.png            512x512   (Windows/masaÃ¼stÃ¼)
  assets/ar_obd2_icon.ico            Ã§ok boyutlu Windows .ico
  android/.../drawable-nodpi/ar_logo.png
  android/.../mipmap-*/ic_launcher.png + ic_launcher_round.png
  android/.../mipmap-*/ic_launcher_foreground.png (adaptive)
  preview/ar_obd2_logo.png

KullanÄ±m:  python scripts/generate_logo.py
"""
from __future__ import annotations

import os

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
SIZE = 1024
SS = 4                      # supersampling (anti-aliasing)
S = SIZE * SS

TURQ_LIGHT = (38, 209, 220)
TURQ = (0, 180, 190)        # #00B4BE
TURQ_DARK = (0, 138, 148)
RED_LIGHT = (255, 94, 74)
RED = (229, 34, 40)         # parlak kÄ±rmÄ±zÄ±
RED_DARK = (150, 12, 18)
WHITE = (255, 255, 255)

FONT_CANDIDATES = [
    r"C:\Windows\Fonts\ariblk.ttf",
    r"C:\Windows\Fonts\seguibl.ttf",
    r"C:\Windows\Fonts\arialbd.ttf",
    "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf",
]


def _font(px: int) -> ImageFont.FreeTypeFont:
    for p in FONT_CANDIDATES:
        if os.path.exists(p):
            return ImageFont.truetype(p, px)
    return ImageFont.load_default()


def rounded_mask(size: int, radius: int) -> Image.Image:
    m = Image.new("L", (size, size), 0)
    d = ImageDraw.Draw(m)
    d.rounded_rectangle((0, 0, size - 1, size - 1), radius=radius, fill=255)
    return m


def vertical_gradient(size, top: tuple, bottom: tuple) -> Image.Image:
    if isinstance(size, int):
        w = h = size
    else:
        w, h = size
    g = Image.new("RGB", (1, h))
    for y in range(h):
        t = y / max(1, h - 1)
        g.putpixel((0, y), tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(3)))
    return g.resize((w, h))


def text_bbox(draw: ImageDraw.ImageDraw, text: str, font) -> tuple[int, int]:
    l, t, r, b = draw.textbbox((0, 0), text, font=font)
    return r - l, b - t


def draw_3d_text(base: Image.Image, text: str, center_xy, px: int,
                 fill=WHITE, depth: int = 26, shadow_alpha: int = 120,
                 tracking: int = 0) -> None:
    """KalÄ±n 3D (extrÃ¼zyon + yumuÅŸak gÃ¶lge + parlak Ã¼st kenar) yazÄ±."""
    font = _font(px)
    d = ImageDraw.Draw(base)
    if tracking <= 0:
        w, h = text_bbox(d, text, font)
        x = int(center_xy[0] - w / 2)
        y = int(center_xy[1] - h / 2)
        draws = [(text, x, y)]
    else:
        # harf harf, ek aralÄ±k (tracking) ile
        widths = [text_bbox(d, ch, font)[0] for ch in text]
        total = sum(widths) + tracking * (len(text) - 1)
        x = int(center_xy[0] - total / 2)
        _, h = text_bbox(d, text, font)
        y = int(center_xy[1] - h / 2)
        draws = []
        for ch, cw in zip(text, widths):
            draws.append((ch, x, y))
            x += cw + tracking

    # 1) yumuÅŸak gÃ¶lge
    sh = Image.new("RGBA", base.size, (0, 0, 0, 0))
    sdraw = ImageDraw.Draw(sh)
    for ch, x, y in draws:
        sdraw.text((x + depth * 0.35, y + depth * 1.1), ch, font=font,
                   fill=(0, 40, 55, shadow_alpha))
    sh = sh.filter(ImageFilter.GaussianBlur(px * 0.055))
    base.alpha_composite(sh)

    # 2) ekstrÃ¼zyon (derinlik) â€” koyu turkuazdan koyuya
    for i in range(depth, 0, -1):
        t = i / depth
        col = (int(0 + 18 * (1 - t)), int(70 + 45 * (1 - t)), int(84 + 52 * (1 - t)), 255)
        for ch, x, y in draws:
            d.text((x, y + i), ch, font=font, fill=col)

    # 3) Ã¼st yÃ¼z
    for ch, x, y in draws:
        d.text((x, y), ch, font=font, fill=fill)

    # 4) iÃ§ parlak kenar (Ã¼stten hafif Ä±ÅŸÄ±k)
    hl = Image.new("RGBA", base.size, (0, 0, 0, 0))
    hdraw = ImageDraw.Draw(hl)
    for ch, x, y in draws:
        hdraw.text((x, y - max(2, px // 90)), ch, font=font, fill=(255, 255, 255, 70))
    hl = hl.filter(ImageFilter.GaussianBlur(px * 0.012))
    base.alpha_composite(hl)


def draw_suv(base: Image.Image, cx: int, cy: int, scale: float) -> None:
    """Parlak kÄ±rmÄ±zÄ± 3D SUV ikonu (gÃ¶lge + ekstrÃ¼zyon + cam + tekerlek)."""
    def poly(pts, fill):
        return [(cx + (x - 500) * scale, cy + (y - 300) * scale) for x, y in pts]

    # gÃ¶lge
    sh = Image.new("RGBA", base.size, (0, 0, 0, 0))
    ImageDraw.Draw(sh).polygon(poly([
        (140, 300), (180, 210), (300, 190), (340, 140), (640, 140),
        (700, 195), (860, 225), (880, 300), (860, 390), (170, 390),
    ], None), fill=(0, 30, 45, 120))
    sh = sh.filter(ImageFilter.GaussianBlur(16 * scale))
    base.alpha_composite(sh, (0, int(20 * scale)))

    body = [
        (150, 376), (152, 300), (196, 238), (300, 230), (352, 156),
        (652, 156), (712, 230), (856, 264), (876, 312), (870, 376),
        (792, 398), (700, 398), (686, 360), (322, 360), (306, 398), (214, 398),
    ]
    # ekstrÃ¼zyon / 3D alt gÃ¶vde
    for i in range(22, 0, -1):
        t = i / 22
        col = (int(RED_DARK[0] * (0.55 + 0.45 * t)), int(RED_DARK[1] * (0.55 + 0.45 * t)),
               int(RED_DARK[2] * (0.55 + 0.45 * t)), 255)
        ImageDraw.Draw(base).polygon(
            poly([(x, y + i * 0.9) for x, y in body], None), fill=col)

    # gÃ¶vde gradyanÄ± (Ã¼st aÃ§Ä±k â†’ alt koyu)
    body_mask = Image.new("L", base.size, 0)
    ImageDraw.Draw(body_mask).polygon(poly(body, None), fill=255)
    grad = vertical_gradient(base.size, RED_LIGHT, RED_DARK).convert("RGBA")
    base.paste(grad, (0, 0), body_mask)

    d = ImageDraw.Draw(base)
    # Ã¼st gÃ¶vde parlaklÄ±ÄŸÄ±
    d.polygon(poly([(160, 306), (202, 250), (300, 243), (352, 172), (642, 172),
                    (698, 242), (840, 278), (848, 306), (160, 306)], None),
              fill=(255, 120, 105, 130))

    # camlar (buzlu beyaz)
    d.polygon(poly([(372, 174), (452, 174), (452, 284), (330, 284), (330, 252)], None),
              fill=(226, 250, 255, 235))
    d.polygon(poly([(474, 174), (566, 174), (612, 246), (612, 284), (474, 284)], None),
              fill=(226, 250, 255, 235))
    d.line(poly([(462, 170), (462, 288)], None), fill=(180, 20, 26, 255),
           width=int(8 * scale))
    # kapÄ± Ã§izgisi
    d.line(poly([(630, 284), (630, 350)], None), fill=(160, 16, 22, 200),
           width=int(6 * scale))
    # far
    hl = poly([(810, 286), (858, 286), (858, 316), (810, 316)], None)
    d.rounded_rectangle((hl[0][0], hl[0][1], hl[2][0], hl[2][1]),
                        radius=int(12 * scale), fill=(255, 240, 170, 255))
    # tampon / alt ÅŸerit
    d.line(poly([(166, 350), (300, 350)], None), fill=(255, 255, 255, 90),
           width=int(8 * scale))

    # tekerlekler
    for wx in (268, 742):
        r = 72 * scale
        d.ellipse((cx + (wx - 500) * scale - r, cy + (398 - 300) * scale - r,
                   cx + (wx - 500) * scale + r, cy + (398 - 300) * scale + r),
                  fill=(26, 32, 44, 255))
        d.ellipse((cx + (wx - 500) * scale - r * 0.45, cy + (398 - 300) * scale - r * 0.45,
                   cx + (wx - 500) * scale + r * 0.45, cy + (398 - 300) * scale + r * 0.45),
                  fill=(190, 200, 215, 255))
        d.ellipse((cx + (wx - 500) * scale - r * 0.2, cy + (398 - 300) * scale - r * 0.2,
                   cx + (wx - 500) * scale + r * 0.2, cy + (398 - 300) * scale + r * 0.2),
                  fill=(90, 100, 118, 255))


def build_logo(px: int = SIZE) -> Image.Image:
    """Åeffaf arka planlÄ±, yuvarlak kÃ¶ÅŸeli turkuaz logo (RGBA)."""
    big = px * SS
    canvas = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    mask = rounded_mask(big, int(big * 0.225))

    # zemin: dikey turkuaz gradyan
    bg = vertical_gradient(big, TURQ_LIGHT, TURQ_DARK).convert("RGBA")
    # merkezden hafif parlaklÄ±k
    glow = Image.new("L", (big, big), 0)
    ImageDraw.Draw(glow).ellipse((-big * 0.25, -big * 0.35, big * 0.95, big * 0.55), fill=70)
    glow = glow.filter(ImageFilter.GaussianBlur(big * 0.06))
    bg = Image.composite(Image.new("RGBA", (big, big), (255, 255, 255, 255)), bg, glow)
    canvas.paste(bg, (0, 0), mask)

    # cam parlamasÄ± (Ã¼st yarÄ±)
    gloss = Image.new("RGBA", (big, big), (0, 0, 0, 0))
    ImageDraw.Draw(gloss).ellipse((-big * 0.12, -big * 0.55, big * 1.12, big * 0.42),
                                  fill=(255, 255, 255, 52))
    gloss = gloss.filter(ImageFilter.GaussianBlur(big * 0.02))
    gloss.putalpha(Image.composite(gloss.getchannel("A"), Image.new("L", (big, big), 0), mask))
    canvas.alpha_composite(gloss)

    # iÃ§ beyaz Ã§erÃ§eve
    ImageDraw.Draw(canvas).rounded_rectangle(
        (int(big * 0.028), int(big * 0.028), int(big * 0.972), int(big * 0.972)),
        radius=int(big * 0.20), outline=(255, 255, 255, 115), width=max(4, int(big * 0.010)))

    # "AR" Ã¼st sol
    draw_3d_text(canvas, "AR", (big * 0.290, big * 0.330), int(big * 0.245),
                 depth=int(big * 0.030), tracking=int(big * 0.045), shadow_alpha=85)
    # SUV Ã¼st saÄŸ (parlak kÄ±rmÄ±zÄ±, "AR" ile aynÄ± hizada)
    draw_suv(canvas, int(big * 0.735), int(big * 0.325), big / 1024 * 0.475)
    # "OBD2" alt orta
    draw_3d_text(canvas, "OBD2", (big * 0.500, big * 0.720), int(big * 0.240), depth=int(big * 0.028))

    # keskinleÅŸtir + kÃ¼Ã§Ã¼lt
    out = canvas.resize((px, px), Image.LANCZOS)
    return out


def round_icon(img: Image.Image) -> Image.Image:
    px = img.size[0]
    m = Image.new("L", (px, px), 0)
    ImageDraw.Draw(m).ellipse((0, 0, px - 1, px - 1), fill=255)
    out = Image.new("RGBA", (px, px), (0, 0, 0, 0))
    out.paste(img, (0, 0), m)
    return out


def adaptive_foreground(img: Image.Image, px: int = 432) -> Image.Image:
    """Adaptive icon (108dp) gÃ¼venli alan: logoyu %68 oranÄ±nda ortala."""
    out = Image.new("RGBA", (px, px), (0, 0, 0, 0))
    inner = int(px * 0.68)
    out.alpha_composite(img.resize((inner, inner), Image.LANCZOS),
                        ((px - inner) // 2, (px - inner) // 2))
    return out


def main() -> None:
    logo = build_logo(SIZE)

    def save(img, rel):
        p = os.path.join(ROOT, rel)
        os.makedirs(os.path.dirname(p), exist_ok=True)
        img.save(p)
        print("  yazildi:", rel, img.size)

    save(logo, "assets/ar_obd2_logo.png")
    save(logo.resize((512, 512), Image.LANCZOS), "assets/ar_obd2_icon.png")
    save(logo.resize((512, 512), Image.LANCZOS), "preview/ar_obd2_logo.png")
    save(logo, "android/app/src/main/res/drawable-nodpi/ar_logo.png")

    # Windows .ico (Ã§ok boyutlu)
    ico_path = os.path.join(ROOT, "assets", "ar_obd2_icon.ico")
    logo.save(ico_path, sizes=[(16, 16), (24, 24), (32, 32), (48, 48), (64, 64),
                               (128, 128), (256, 256)])
    print("  yazildi: assets/ar_obd2_icon.ico")

    # Android mipmap'ler
    mip = {
        "mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192,
    }
    for dpi, px in mip.items():
        base = f"android/app/src/main/res/mipmap-{dpi}"
        save(logo.resize((px, px), Image.LANCZOS), f"{base}/ic_launcher.png")
        save(round_icon(logo.resize((px, px), Image.LANCZOS)), f"{base}/ic_launcher_round.png")
        save(adaptive_foreground(logo, max(px, 108)), f"{base}/ic_launcher_foreground.png")

    # MasaÃ¼stÃ¼ kurulum klasÃ¶rÃ¼
    dst_dir = os.path.join(os.path.expanduser("~"), "Desktop", "AR-OBD2_KURULUM")
    if os.path.isdir(dst_dir):
        logo.save(os.path.join(dst_dir, "ar_obd2_logo.png"))
        print("  yazildi: Desktop/AR-OBD2_KURULUM/ar_obd2_logo.png")

    print("Logo Ã¼retimi tamam.")


if __name__ == "__main__":
    main()
