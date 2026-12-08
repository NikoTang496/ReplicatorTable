#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
ReplicatorTable 方块贴图生成器 v4 —— 六面不一致 + 水平朝向（front/back 固定，左右带固定）

配方（3x3）:
    11 钻石   12 钻石   13 钻石      -> 顶面 top
    21 工作台 22 下界之星 23 工作台    -> 正面 front = 外侧镶铁的木工作台；背面 back = 星辉
    31 铁块   32 黑曜石 33 铁块       -> 底面 bottom
    左右两侧                         -> 钻石 / 工作台 / 铁 的纵向三色带

朝向：放置时正面朝向玩家（与熔炉一致），左右三色带随之固定在玩家视角的两侧。

输出:
  out/faces_<变体>_<面>.png
  out/iso_<变体>.png          等轴预览（左=正面、右=右侧带）
  out/contact_sheet.png
"""
import os
import random
from PIL import Image, ImageDraw, ImageFont

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "out")
os.makedirs(OUT, exist_ok=True)

C = {
    "S": (0x3E, 0x3E, 0x42),
    "d": (0x74, 0x74, 0x78),
    "I": (0xA2, 0xA2, 0xA6),
    "i": (0xC6, 0xC6, 0xCA),
    "H": (0xEC, 0xEC, 0xF0),
    "K": (0x1B, 0x6E, 0x7A),
    "D": (0x39, 0xB2, 0xBE),
    "L": (0x8C, 0xF2, 0xF7),
    "o": (0x18, 0x12, 0x2A),
    "O": (0x31, 0x28, 0x50),
    "p": (0x4B, 0x3E, 0x72),
    "w": (0x74, 0x55, 0x2E),
    "W": (0xA4, 0x7F, 0x4A),
    "x": (0xC6, 0x9D, 0x67),
    "q": (0x4E, 0x4E, 0x53),
    "m": (0xB2, 0x94, 0x44),
    "n": (0xE8, 0xD0, 0x7A),
    "N": (0xFF, 0xF7, 0xD0),
    "C": (0xA9, 0xE4, 0xF2),
}

STAR = [
    "....m....",
    "....n....",
    "....n....",
    "...nnn...",
    "mnnNNNnnm",
    "...nnn...",
    "....n....",
    "....n....",
    "....m....",
]


def new(fill="I"):
    return [[fill] * 16 for _ in range(16)]


def put(g, x, y, c):
    if 0 <= x < 16 and 0 <= y < 16:
        g[y][x] = c


def rect(g, x0, y0, x1, y1, c):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            put(g, x, y, c)


def speckle(g, base, alt, ratio, seed, box=(2, 2, 13, 13)):
    rnd = random.Random(seed)
    x0, y0, x1, y1 = box
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            if g[y][x] == base and rnd.random() < ratio:
                g[y][x] = alt


def frame(g):
    for x in range(16):
        put(g, x, 0, "S"); put(g, x, 15, "S")
    for y in range(16):
        put(g, 0, y, "S"); put(g, 15, y, "S")
    for i in range(1, 15):
        put(g, i, 1, "H"); put(g, 1, i, "H")
        put(g, i, 14, "d"); put(g, 14, i, "d")


def inner_bevel(g, dark, light):
    for i in range(2, 14):
        put(g, i, 2, dark); put(g, 2, i, dark)
        put(g, i, 13, light); put(g, 13, i, light)


def stamp(g, art, x0, y0, remap=None, accent=None):
    for dy, row in enumerate(art):
        for dx, ch in enumerate(row):
            if ch == ".":
                continue
            if remap and ch in remap:
                put(g, x0 + dx, y0 + dy, remap[ch])
            elif accent and ch == "N":
                put(g, x0 + dx, y0 + dy, accent)
            else:
                put(g, x0 + dx, y0 + dy, ch)


def wood(g, seed=21):
    rect(g, 2, 2, 13, 13, "W")
    speckle(g, "W", "x", 0.14, seed); speckle(g, "W", "w", 0.14, seed + 1)
    for x in (6, 9):
        for y in range(2, 14):
            if g[y][x] == "W":
                put(g, x, y, "w")


# ---------------- 面 ----------------
def face_top():
    """顶面 <- 上排 3 钻石"""
    g = new()
    frame(g)
    rect(g, 2, 2, 13, 13, "D")
    speckle(g, "D", "L", 0.10, 11); speckle(g, "D", "K", 0.10, 12)
    inner_bevel(g, "K", "L")
    for y in range(16):
        for x in range(16):
            d = abs(x - 7.5) + abs(y - 7.5)
            if d <= 2.0:
                put(g, x, y, "L")
            elif d <= 3.5:
                put(g, x, y, "K")
    put(g, 7, 6, "H"); put(g, 6, 7, "H")
    for (x, y) in ((3, 3), (12, 3), (3, 12), (12, 12)):
        put(g, x, y, "L")
    return g


def face_front():
    """正面 <- 中排 工作台：木面 + 外侧镶铁（朝向玩家）"""
    g = new()
    frame(g)
    wood(g, 61)
    inner_bevel(g, "w", "x")
    # 左右外侧镶铁
    for y in range(2, 14):
        put(g, 2, y, "d"); put(g, 3, y, "I")
        put(g, 13, y, "d"); put(g, 12, y, "I")
    for y in (2, 13):
        put(g, 3, y, "H"); put(g, 12, y, "H")
    # 上下铁条
    for x in range(4, 12):
        put(g, x, 2, "d"); put(g, x, 13, "d")
    # 台面横档（工作台面）
    for x in range(4, 12):
        put(g, x, 7, "w"); put(g, x, 8, "w")
    # 铆钉
    for (x, y) in ((4, 4), (11, 4), (4, 11), (11, 11)):
        put(g, x, y, "H")
    return g


def face_back_plate():
    """背面 <- 下界之星徽记（暗金属铭牌版）"""
    g = new()
    frame(g)
    wood(g, 71)
    inner_bevel(g, "w", "x")
    rect(g, 3, 3, 12, 12, "q")
    rect(g, 4, 4, 11, 11, "d")
    stamp(g, STAR, 3, 3, accent="C")
    return g


def face_back_wood():
    """背面 <- 下界之星徽记（木刻描金版）"""
    g = new()
    frame(g)
    wood(g, 81)
    inner_bevel(g, "w", "x")
    stamp(g, STAR, 3, 3, remap={"m": "w", "n": "x", "N": "N"})
    put(g, 7, 7, "C")
    return g


def face_side_band():
    """左右侧 <- 钻石 / 工作台 / 铁 的纵向三色带"""
    g = new()
    frame(g)
    rect(g, 2, 2, 13, 5, "D"); speckle(g, "D", "L", 0.14, 31, (2, 2, 13, 5))
    rect(g, 2, 6, 13, 9, "W"); speckle(g, "W", "x", 0.16, 32, (2, 6, 13, 9))
    rect(g, 2, 10, 13, 13, "I"); speckle(g, "I", "i", 0.18, 33, (2, 10, 13, 13))
    for x in range(2, 14):
        put(g, x, 6, "S"); put(g, x, 10, "S")
    for (x, y) in ((2, 2), (13, 2), (2, 13), (13, 13)):
        put(g, x, y, "H")
    return g


def face_bottom():
    """底面 <- 下排 铁块 黑曜石 铁块"""
    g = new()
    frame(g)
    rect(g, 2, 2, 13, 13, "I")
    speckle(g, "I", "i", 0.15, 41); speckle(g, "I", "d", 0.15, 42)
    inner_bevel(g, "d", "i")
    rect(g, 4, 4, 11, 11, "p")
    rect(g, 5, 5, 10, 10, "O")
    speckle(g, "O", "o", 0.28, 43, (5, 5, 10, 10))
    rect(g, 7, 7, 8, 8, "o")
    for (x, y) in ((3, 3), (12, 3), (3, 12), (12, 12)):
        put(g, x, y, "H")
    return g


def to_image(g):
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            v = C[g[y][x]]
            px[x, y] = (v[0], v[1], v[2], 255)
    return img


def build_variants():
    top = face_top()
    front = face_front()
    band = face_side_band()
    bottom = face_bottom()
    back_a = face_back_plate()
    back_b = face_back_wood()

    # 定稿：正面(朝玩家)=星辉铭牌，背面=镶铁工作台面，左右=横向三色带
    final = {"top": top, "bottom": bottom, "north": back_a, "south": front,
             "east": band, "west": band}
    return [
        ("FINAL", "正面星辉 · 背面镶铁工作台 · 左右三色带", final),
    ]


# ---------------- 等轴预览 ----------------
def _affine(p0, p1, p3, src):
    ux, uy = p1[0] - p0[0], p1[1] - p0[1]
    vx, vy = p3[0] - p0[0], p3[1] - p0[1]
    det = ux * vy - uy * vx
    if abs(det) < 1e-9:
        return None
    a, b, d, e = vy / det, -vx / det, -uy / det, ux / det
    a *= src; b *= src; d *= src; e *= src
    return (a, b, -(a * p0[0] + b * p0[1]), d, e, -(d * p0[0] + e * p0[1]))


def iso(faces, s=46):
    W, H = 2 * s + 12, int(2.6 * s) + 12
    canvas = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    cx, cy = W / 2, 7 + s / 2
    top_q = ((cx - s, cy), (cx, cy - s / 2), (cx + s, cy), (cx, cy + s / 2))
    left_q = ((cx - s, cy), (cx, cy + s / 2), (cx, cy + s / 2 + s), (cx - s, cy + s))
    right_q = ((cx, cy + s / 2), (cx + s, cy), (cx + s, cy + s), (cx, cy + s / 2 + s))
    for key, quad, dark in (("top", top_q, 1.0), ("north", left_q, 0.62), ("east", right_q, 0.80)):
        src = to_image(faces[key]).resize((64, 64), Image.NEAREST)
        data = _affine(quad[0], quad[1], quad[3], 64)
        face = src.transform((W, H), Image.AFFINE, data, resample=Image.NEAREST,
                             fillcolor=(0, 0, 0, 0))
        if dark < 1.0:
            r, gg, b, a = face.split()
            r = r.point(lambda v, k=dark: int(v * k))
            gg = gg.point(lambda v, k=dark: int(v * k))
            b = b.point(lambda v, k=dark: int(v * k))
            face = Image.merge("RGBA", (r, gg, b, a))
        m = Image.new("L", (W, H), 0)
        ImageDraw.Draw(m).polygon(quad, fill=255)
        layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        layer.paste(face, (0, 0), m)
        canvas.alpha_composite(layer)
    return canvas


def load_font(size, bold=False):
    cands = ([r"C:\Windows\Fonts\msyhbd.ttc"] if bold else []) + [
        r"C:\Windows\Fonts\msyh.ttc", r"C:\Windows\Fonts\simhei.ttf"]
    for p in cands:
        if os.path.exists(p):
            try:
                return ImageFont.truetype(p, size)
            except Exception:
                pass
    try:
        return ImageFont.load_default(size=size)
    except TypeError:
        return ImageFont.load_default()


def main():
    variants = build_variants()
    f_title = load_font(22, True)
    f_key = load_font(17, True)
    f_face = load_font(13)
    f_note = load_font(14)

    SCALE = 5
    tile = 16 * SCALE
    order = [("north", "正面(星辉·朝玩家)"), ("south", "背面(镶铁工作台)"),
             ("east", "右侧(三色带)"), ("west", "左侧(三色带)"), ("top", "顶面(钻石)"), ("bottom", "底面(铁+黑曜石)")]

    iso_w, iso_h = iso(variants[0][2]).size
    measure = ImageDraw.Draw(Image.new("RGB", (1, 1)))
    col_x, acc = [], 0
    for _name, label in order:
        col_x.append(acc)
        acc += max(tile + 12, int(measure.textlength(label, font=f_face)) + 16)
    cell_w = acc + iso_w + 20
    W = 28 + len(variants) * (cell_w + 28)
    H = 58 + 26 + tile + 24 + 60
    sheet = Image.new("RGB", (W, H), (0x26, 0x27, 0x2E))
    dr = ImageDraw.Draw(sheet)
    dr.text((28, 14), "ReplicatorTable 六面贴图 · 带水平朝向（5× 放大 + 等轴）",
            font=f_title, fill=(0xF0, 0xF0, 0xF6))
    dr.text((28, H - 30), "等轴视角：左面=正面（朝玩家）｜右面=右侧三色带｜上=顶面钻石台面｜底面=铁+黑曜石",
            font=f_note, fill=(0x92, 0x92, 0x9C))

    for vi, (key, desc, faces) in enumerate(variants):
        bx = 28 + vi * (cell_w + 28)
        by = 52
        dr.text((bx, by), f"{key}  {desc}", font=f_key, fill=(0xA9, 0xE4, 0xF2))
        ty = by + 24
        for fi, (name, label) in enumerate(order):
            img = to_image(faces[name])
            img.save(os.path.join(OUT, f"faces_{key}_{name}.png"))
            tx = bx + col_x[fi]
            dr.rectangle([tx - 2, ty - 2, tx + tile + 1, ty + tile + 1], fill=(0x1A, 0x1A, 0x20))
            sheet.paste(img.resize((tile, tile), Image.NEAREST), (tx, ty))
            dr.text((tx, ty + tile + 4), label, font=f_face, fill=(0xB8, 0xB8, 0xC2))
        cube = iso(faces)
        cube.save(os.path.join(OUT, f"iso_{key}.png"))
        sheet.paste(cube, (bx + acc + 4, ty), cube)

    out = os.path.join(OUT, "contact_sheet.png")
    sheet.save(out)
    print("wrote", out)

    # 定稿导出（可直接进 mod 资源目录的规范命名）
    FIN = os.path.join(OUT, "final")
    os.makedirs(FIN, exist_ok=True)
    faces = variants[0][2]
    mapping = {"front": "north", "back": "south", "side": "east",
               "top": "top", "bottom": "bottom"}
    for name, key in mapping.items():
        to_image(faces[key]).save(os.path.join(FIN, f"replicator_table_{name}.png"))
    print("wrote", FIN)


if __name__ == "__main__":
    main()
