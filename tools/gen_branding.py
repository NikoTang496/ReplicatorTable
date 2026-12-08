#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""生成发布素材：512×512 图标、1200×400 头图（用两个版本的方块贴图渲染等轴立方体）。"""
import math
import os

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "release", "branding")
os.makedirs(OUT, exist_ok=True)

TEX_112 = os.path.join(ROOT, "1.12.2", "src", "main", "resources", "assets", "replicatortable", "textures", "block")
TEX_120 = os.path.join(ROOT, "1.20.1", "src", "main", "resources", "assets", "replicatortable", "textures", "block")


def load(path):
    return Image.open(path).convert("RGBA")


def affine(p0, p1, p3, src):
    ux, uy = p1[0] - p0[0], p1[1] - p0[1]
    vx, vy = p3[0] - p0[0], p3[1] - p0[1]
    det = ux * vy - uy * vx
    if abs(det) < 1e-9:
        return None
    a, b, d, e = vy / det, -vx / det, -uy / det, ux / det
    a *= src
    b *= src
    d *= src
    e *= src
    return (a, b, -(a * p0[0] + b * p0[1]), d, e, -(d * p0[0] + e * p0[1]))


def iso_cube(front, side, top, size=260, scale=17):
    """三面等轴立方体：左面=侧面，右面=正面（都做明暗处理）"""
    W = H = size
    canvas = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    s = size * 0.46
    cx, cy = W / 2, H * 0.30

    top_q = ((cx - s, cy), (cx, cy - s / 2), (cx + s, cy), (cx, cy + s / 2))
    left_q = ((cx - s, cy), (cx, cy + s / 2), (cx, cy + s / 2 + s), (cx - s, cy + s))
    right_q = ((cx, cy + s / 2), (cx + s, cy), (cx + s, cy + s), (cx, cy + s / 2 + s))

    for tex, quad, dark in ((top, top_q, 1.0), (side, left_q, 0.62), (front, right_q, 0.82)):
        src = tex.resize((64, 64), Image.NEAREST)
        data = affine(quad[0], quad[1], quad[3], 64)
        face = src.transform((W, H), Image.AFFINE, data, resample=Image.NEAREST, fillcolor=(0, 0, 0, 0))
        if dark < 1.0:
            r, g, b, a = face.split()
            r = r.point(lambda v, k=dark: int(v * k))
            g = g.point(lambda v, k=dark: int(v * k))
            b = b.point(lambda v, k=dark: int(v * k))
            face = Image.merge("RGBA", (r, g, b, a))
        mask = Image.new("L", (W, H), 0)
        ImageDraw.Draw(mask).polygon(quad, fill=255)
        layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        layer.paste(face, (0, 0), mask)
        canvas.alpha_composite(layer)
    return canvas


def vgrad(size, top_color, bottom_color):
    w, h = size
    img = Image.new("RGB", size)
    dr = ImageDraw.Draw(img)
    for y in range(h):
        t = y / max(1, h - 1)
        c = tuple(int(top_color[i] + (bottom_color[i] - top_color[i]) * t) for i in range(3))
        dr.line([0, y, w, y], fill=c)
    return img


def font(size, bold=False):
    for p in ((r"C:\Windows\Fonts\msyhbd.ttc" if bold else r"C:\Windows\Fonts\msyh.ttc"),
              r"C:\Windows\Fonts\msyh.ttc", r"C:\Windows\Fonts\simhei.ttf"):
        if os.path.exists(p):
            try:
                return ImageFont.truetype(p, size)
            except Exception:
                pass
    return ImageFont.load_default()


def build_icon():
    front = load(os.path.join(TEX_112, "replicator_table_front.png"))
    bg = vgrad((512, 512), (0x2B, 0x24, 0x3A), (0x12, 0x10, 0x18)).convert("RGBA")

    # 圆角内板
    panel = Image.new("RGBA", (512, 512), (0, 0, 0, 0))
    pd = ImageDraw.Draw(panel)
    pd.rounded_rectangle([28, 28, 483, 483], radius=46, fill=(0x1F, 0x1B, 0x2C, 255),
                         outline=(0x6A, 0x57, 0x9E, 255), width=4)
    bg.alpha_composite(panel)

    # 星徽放大 24 倍（16 -> 384）
    art = front.resize((384, 384), Image.NEAREST)
    glow = art.filter(ImageFilter.GaussianBlur(10))
    bg.alpha_composite(glow, (64, 58))
    bg.alpha_composite(art, (64, 64))

    # 四角小方块装饰
    d = ImageDraw.Draw(bg)
    for (x, y) in ((60, 60), (436, 60), (60, 436), (436, 436)):
        d.rectangle([x, y, x + 15, y + 15], fill=(0x8C, 0xF2, 0xF7, 255))

    bg.convert("RGB").save(os.path.join(OUT, "icon_512.png"))
    print("icon ok")


def build_banner():
    bg = vgrad((1200, 400), (0x24, 0x1E, 0x33), (0x0D, 0x0B, 0x13)).convert("RGBA")
    d = ImageDraw.Draw(bg)

    # 左侧网格底纹
    for x in range(0, 1200, 40):
        d.line([x, 0, x, 400], fill=(255, 255, 255, 8))
    for y in range(0, 400, 40):
        d.line([0, y, 1200, y], fill=(255, 255, 255, 8))

    cube = iso_cube(load(os.path.join(TEX_112, "replicator_table_front.png")),
                    load(os.path.join(TEX_112, "replicator_table_side_left.png")),
                    load(os.path.join(TEX_112, "replicator_table_top.png")), size=300, scale=20)
    shadow = Image.new("RGBA", cube.size, (0, 0, 0, 0))
    shadow.paste(cube, (0, 0), cube)
    bg.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(14)), (36, 96))
    bg.alpha_composite(cube, (36, 50))

    f_title = font(96, bold=True)
    f_sub = font(30)
    f_small = font(19)
    f_chip = font(18)

    d.text((430, 96), "复制台", font=f_title, fill=(0xF3, 0xF0, 0xFA))
    d.text((434, 208), "Replicator Table", font=f_sub, fill=(0xA9, 0xE4, 0xF2))
    d.text((434, 258), "放入样机，消耗经验，复制一件完全相同的物品", font=f_small, fill=(0xC9, 0xC4, 0xD8))

    chips = ["1.12.2 · Forge", "1.20.1 · Forge", "JEI 可选"]
    x = 434
    for text in chips:
        w = d.textlength(text, font=f_chip)
        d.rounded_rectangle([x, 306, x + w + 26, 344], radius=12,
                            fill=(0x2E, 0x28, 0x42, 255), outline=(0x6A, 0x57, 0x9E, 255), width=2)
        d.text((x + 13, 315), text, font=f_chip, fill=(0xDC, 0xD7, 0xEC))
        x += w + 40

    bg.convert("RGB").save(os.path.join(OUT, "banner_1200x400.png"))
    print("banner ok")


if __name__ == "__main__":
    build_icon()
    build_banner()
