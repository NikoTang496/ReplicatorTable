#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""Generate two full-bleed, recipe-inspired ReplicatorTable texture variants."""
from pathlib import Path
import json
import sys
from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "variants"

PALETTES = {
    "01_starforge": {
        "title": "星核祭坛 · 宝石与鎏金",
        "ink": (28, 29, 39), "edge": (44, 43, 55), "steel": (82, 83, 95),
        "steel_hi": (157, 162, 174), "steel_light": (208, 211, 217),
        "gold_dark": (111, 76, 35), "gold": (190, 143, 57), "gold_hi": (245, 207, 112),
        "diamond_dark": (27, 105, 121), "diamond": (43, 174, 188), "diamond_hi": (142, 236, 237),
        "wood_dark": (91, 57, 34), "wood": (151, 103, 55), "wood_hi": (198, 148, 83),
        "obs_dark": (25, 20, 42), "obs": (54, 43, 83), "obs_hi": (115, 93, 161),
        "star": (241, 194, 77), "star_hi": (255, 238, 168), "core": (147, 226, 238),
    },
    "02_arcane_engine": {
        "title": "秘银机匣 · 冷钢与星紫",
        "ink": (20, 31, 42), "edge": (35, 54, 66), "steel": (68, 96, 108),
        "steel_hi": (130, 165, 171), "steel_light": (193, 214, 211),
        "gold_dark": (93, 62, 49), "gold": (173, 105, 72), "gold_hi": (232, 161, 113),
        "diamond_dark": (31, 103, 105), "diamond": (56, 170, 155), "diamond_hi": (155, 232, 196),
        "wood_dark": (69, 54, 47), "wood": (123, 86, 62), "wood_hi": (177, 130, 89),
        "obs_dark": (27, 23, 45), "obs": (52, 44, 83), "obs_hi": (110, 93, 160),
        "star": (178, 142, 234), "star_hi": (226, 207, 255), "core": (120, 224, 214),
    },
}


def canvas(color):
    im = Image.new("RGB", (16, 16), color)
    return im, ImageDraw.Draw(im)


def star_mark(draw, x0, y0, color):
    # Compact 7x7 nether-star glyph, legible at Minecraft texture scale.
    rows = ["...X...", "...X...", "..XXX..", "X.XXX.X", "XXXXXXX", "..XXX..", "...X..."]
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch == "X":
                draw.point((x0 + x, y0 + y), fill=color)


def face_top(p, style):
    # Shared obsidian/slate body with a centered diamond inlay, matching the other face medallions.
    base = p["obs_dark"] if style == 1 else p["ink"]
    im, d = canvas(base)
    d.polygon([(8, 2), (13, 7), (8, 13), (2, 7)], fill=p["diamond_dark"])
    d.polygon([(8, 3), (12, 7), (8, 11), (4, 7)], fill=p["diamond"])
    d.polygon([(8, 3), (8, 8), (4, 7)], fill=p["diamond_hi"])
    d.polygon([(8, 3), (12, 7), (8, 8)], fill=p["diamond"])
    d.polygon([(4, 7), (8, 8), (8, 11)], fill=p["diamond_dark"])
    d.polygon([(8, 8), (12, 7), (8, 11)], fill=p["diamond_hi"])
    d.line((1, 4, 3, 2), fill=p["obs_hi"] if style == 1 else p["steel_hi"])
    d.line((12, 13, 14, 11), fill=p["edge"])
    # Shared star/core spark appears on every face's central motif.
    d.point((7, 7), fill=p["star"]); d.point((8, 7), fill=p["core"])
    d.point((8, 8), fill=p["star_hi"])
    d.point((1, 1), fill=p["gold_hi"]); d.point((14, 14), fill=p["gold"])
    return im


def face_front(p, style):
    # This is the only face with a control. The button occupies the face itself;
    # there is deliberately no outer plate/rim around the block.
    bg = p["obs_dark"] if style == 1 else p["ink"]
    im, d = canvas(bg)
    if style == 1:
        # Obsidian altar surface with sparse engraved rays.
        d.rectangle((0, 0, 15, 2), fill=p["obs"])
        d.rectangle((0, 13, 15, 15), fill=p["obs"])
        for x in (1, 2, 13, 14):
            d.line((x, 4, x, 6), fill=p["obs_hi"] if x < 8 else p["obs"])
            d.line((x, 9, x, 11), fill=p["obs"] if x < 8 else p["obs_hi"])
        for x in (4, 6, 8, 10, 12):
            d.point((x, 1), fill=p["core"] if x == 8 else p["gold"])
        # Prominent raised star-button, with its own bevel (not a face-wide border).
        d.rectangle((3, 3, 12, 12), fill=p["gold_dark"])
        d.line((4, 3, 11, 3), fill=p["gold_hi"])
        d.line((3, 4, 3, 11), fill=p["gold"])
        d.line((4, 12, 12, 12), fill=p["ink"])
        d.line((12, 4, 12, 11), fill=p["ink"])
        d.rectangle((4, 4, 11, 11), fill=p["obs"])
        d.line((5, 4, 10, 4), fill=p["obs_hi"])
        star_mark(d, 5, 5, p["star"])
        d.point((7, 7), fill=p["star_hi"])
        d.point((8, 7), fill=p["core"])
        # A response slit below the control makes the face feel active.
        d.rectangle((6, 14, 9, 14), fill=p["ink"])
        d.line((6, 14, 8, 14), fill=p["core"])
    else:
        # Arcane circuit surface: traces run into an exposed central press-key.
        d.rectangle((0, 0, 15, 1), fill=p["ink"])
        d.rectangle((0, 14, 15, 15), fill=p["ink"])
        d.line((0, 3, 3, 3), fill=p["core"]); d.line((12, 3, 15, 3), fill=p["core"])
        d.line((0, 12, 3, 12), fill=p["gold"]); d.line((12, 12, 15, 12), fill=p["gold"])
        d.point((2, 4), fill=p["core"]); d.point((13, 4), fill=p["gold_hi"])
        d.point((2, 11), fill=p["gold_hi"]); d.point((13, 11), fill=p["core"])
        # Bright teal key, raised by a pale upper bevel and a deep lower shadow.
        d.rectangle((3, 3, 12, 12), fill=p["steel"])
        d.line((4, 3, 11, 3), fill=p["steel_light"])
        d.line((3, 4, 3, 11), fill=p["steel_hi"])
        d.line((4, 12, 12, 12), fill=p["ink"])
        d.line((12, 4, 12, 11), fill=p["ink"])
        d.rectangle((4, 4, 11, 11), fill=p["diamond"])
        d.line((5, 4, 10, 4), fill=p["diamond_hi"])
        star_mark(d, 5, 5, p["star"])
        d.point((7, 7), fill=p["star_hi"])
        d.point((8, 7), fill=p["core"])
        # Three status indicators clearly separate from the button glyph.
        d.point((5, 14), fill=p["gold_hi"])
        d.point((7, 14), fill=p["core"])
        d.point((9, 14), fill=p["star"])
    return im


def face_back(p, style):
    # A compact workbench inlay sits in the same obsidian/slate body as the front control.
    base = p["obs_dark"] if style == 1 else p["ink"]
    im, d = canvas(base)
    d.rectangle((3, 2, 12, 13), fill=p["wood_dark"])
    # Three broad, offset timber boards with shared upper-left light and lower-right shade.
    for x0, x1, col in ((4, 6, p["wood_hi"]), (7, 9, p["wood"]), (10, 11, p["wood_hi"])):
        d.rectangle((x0, 3, x1, 12), fill=col)
        d.line((x0, 3, x1, 3), fill=p["wood_hi"])
        d.line((x1, 4, x1, 12), fill=p["wood_dark"])
    d.line((4, 5, 6, 5), fill=p["wood_dark"])
    d.line((8, 7, 9, 7), fill=p["wood_hi"])
    d.line((10, 10, 11, 10), fill=p["wood_dark"])
    # Crafting grid at the center, with the same recipe-star core as the top and bottom.
    d.rectangle((5, 5, 10, 10), fill=p["wood_dark"])
    d.line((7, 5, 7, 10), fill=p["gold"])
    d.line((9, 5, 9, 10), fill=p["gold"])
    d.line((5, 7, 10, 7), fill=p["gold"])
    d.line((5, 9, 10, 9), fill=p["gold"])
    d.point((6, 6), fill=p["diamond_hi"] if style == 1 else p["core"])
    d.point((8, 8), fill=p["star"]); d.point((9, 8), fill=p["star_hi"])
    d.line((1, 2, 2, 1), fill=p["obs_hi"] if style == 1 else p["steel_hi"])
    d.line((13, 14, 14, 13), fill=p["edge"])
    if style == 1:
        # Short X-vein branches cross the four rear corners, blending side energy into the wood.
        for path in ((0, 0, 4, 4), (15, 0, 11, 4), (0, 15, 4, 11), (15, 15, 11, 11)):
            d.line(path, fill=p["obs"], width=4)
            d.line(path, fill=p["diamond_dark"], width=2)
            d.line(path, fill=p["diamond"], width=1)
        for xy in ((3, 3), (12, 3), (3, 12), (12, 12)):
            d.point(xy, fill=p["diamond_hi"])
        d.point((4, 3), fill=p["gold"]); d.point((11, 12), fill=p["gold"])
    return im


def face_side(p, style, orientation="left"):
    """Side identity panel: paired starforge flow patterns or the arcane reactor."""
    base = p["obs_dark"] if style == 1 else p["ink"]
    im, d = canvas(base)
    if style == 1:
        # Both sides share an X-shaped crystal-vein silhouette and central star core.
        for coords in ((0, 15, 15, 0), (0, 0, 15, 15)):
            d.line(coords, fill=p["obs"], width=8)
            d.line(coords, fill=p["diamond_dark"], width=5)
            d.line(coords, fill=p["diamond"], width=2)
            d.line(coords, fill=p["diamond_hi"], width=1)
        if orientation == "left":
            # Left face: short branches curl inward toward the core.
            d.line((3, 10, 1, 8), fill=p["obs_hi"], width=2)
            d.line((10, 5, 12, 7), fill=p["diamond_dark"], width=2)
            d.line((5, 12, 7, 14), fill=p["gold_dark"], width=1)
            d.point((1, 2), fill=p["gold_hi"]); d.point((14, 13), fill=p["gold"])
        else:
            # Right face: same vein, with a different pair of outward-running branches and sparks.
            d.line((4, 11, 2, 13), fill=p["obs_hi"], width=2)
            d.line((11, 4, 14, 6), fill=p["diamond_dark"], width=2)
            d.line((8, 13, 10, 15), fill=p["gold_dark"], width=1)
            d.point((14, 2), fill=p["gold_hi"]); d.point((1, 12), fill=p["gold"])
        star_mark(d, 5, 5, p["star"])
        d.point((7, 7), fill=p["star_hi"]); d.point((8, 7), fill=p["core"]); d.point((8, 8), fill=p["core"])
        # Fade the veins into the shared obsidian seam so they meet front/back/top/bottom cleanly.
        for n in range(16):
            d.point((n, 0), fill=base); d.point((n, 15), fill=base)
            d.point((0, n), fill=base); d.point((15, n), fill=base)
        # Large dark inverted triangle starts at the whole top edge and tapers toward the core.
        d.polygon([(0, 0), (15, 0), (8, 6)], fill=base)
        d.line((2, 1, 8, 6), fill=p["obs_hi"])
        d.line((13, 1, 8, 6), fill=p["ink"])
        d.point((8, 5), fill=p["obs"])
        # Short dark L-caps anchor each corner without drawing a full border.
        trim = tuple(max(0, int(channel * 0.5)) for channel in base)
        for x0, y0, sx, sy in ((0, 0, 1, 1), (15, 0, -1, 1), (0, 15, 1, -1), (15, 15, -1, -1)):
            for step in range(3):
                d.point((x0 + sx * step, y0), fill=trim)
                d.point((x0, y0 + sy * step), fill=trim)
            d.point((x0 + sx, y0 + sy), fill=p["obs"])
    else:
        # Compact reactor hub with branching circuit traces; no ingredient bands.
        d.line((0, 7, 4, 7), fill=p["diamond_dark"], width=2)
        d.line((11, 8, 15, 8), fill=p["diamond_dark"], width=2)
        d.line((7, 0, 7, 4), fill=p["diamond_dark"], width=2)
        d.line((8, 11, 8, 15), fill=p["diamond_dark"], width=2)
        d.line((1, 7, 4, 7), fill=p["core"])
        d.line((11, 8, 14, 8), fill=p["core"])
        d.line((7, 1, 7, 4), fill=p["core"])
        d.line((8, 11, 8, 14), fill=p["core"])
        d.polygon([(6, 3), (9, 3), (12, 6), (12, 9), (9, 12), (6, 12), (3, 9), (3, 6)], fill=p["steel"])
        d.line((6, 3, 8, 3), fill=p["steel_light"])
        d.line((3, 6, 3, 8), fill=p["steel_hi"])
        d.polygon([(6, 5), (9, 5), (10, 6), (10, 9), (9, 10), (6, 10), (5, 9), (5, 6)], fill=p["obs_dark"])
        star_mark(d, 5, 5, p["star"])
        d.point((7, 7), fill=p["star_hi"]); d.point((8, 7), fill=p["core"])
        for xy in ((1, 6), (14, 9), (6, 1), (9, 14)):
            d.point(xy, fill=p["gold_hi"])
        d.point((1, 1), fill=p["gold"]); d.point((14, 14), fill=p["gold"])
    return im


def face_bottom(p, style):
    # Iron foot as a compact inset in the shared dark body, echoing the top diamond's shape.
    base = p["obs_dark"] if style == 1 else p["ink"]
    im, d = canvas(base)
    d.polygon([(5, 2), (10, 2), (13, 5), (13, 10), (10, 13), (5, 13), (2, 10), (2, 5)], fill=p["steel"])
    d.line((5, 2, 9, 2), fill=p["steel_light"])
    d.line((2, 5, 2, 9), fill=p["steel_hi"])
    d.line((5, 13, 10, 13), fill=p["edge"])
    d.polygon([(5, 4), (10, 4), (11, 6), (11, 9), (9, 11), (6, 11), (4, 9), (4, 6)], fill=p["obs"])
    d.line((5, 4, 9, 4), fill=p["obs_hi"])
    d.line((4, 6, 4, 8), fill=p["obs_hi"])
    d.point((7, 7), fill=p["diamond_hi"] if style == 1 else p["star"])
    d.point((8, 7), fill=p["core"])
    d.point((8, 8), fill=p["star_hi"])
    d.point((1, 1), fill=p["gold_hi"]); d.point((14, 14), fill=p["gold"])
    return im


def make_faces(p, style):
    return {
        "front": face_front(p, style), "back": face_back(p, style),
        "side": face_side(p, style), "top": face_top(p, style),
        "bottom": face_bottom(p, style),
    }


def load_font(size, bold=False):
    candidates = ([r"C:\Windows\Fonts\msyhbd.ttc"] if bold else []) + [r"C:\Windows\Fonts\msyh.ttc", r"C:\Windows\Fonts\simhei.ttf"]
    for path in candidates:
        try:
            return ImageFont.truetype(path, size)
        except OSError:
            pass
    return ImageFont.load_default()


def preview(folder, title, faces):
    if "side_right" in faces:
        labels = [("front", "正面 · 星核操作钮"), ("back", "背面 · 工作台"), ("side", "左侧 · 星流导入"), ("side_right", "右侧 · 星裂导出"), ("top", "顶面 · 钻石"), ("bottom", "底面 · 铁与黑曜石")]
    else:
        labels = [("front", "正面 · 星核操作钮"), ("back", "背面 · 工作台"), ("side", "侧面 · 奥术反应核心"), ("top", "顶面 · 钻石"), ("bottom", "底面 · 铁与黑曜石")]
    scale, gap = 8, 20
    cellw = 16 * scale + gap
    w, h = 24 + len(labels) * cellw, 198
    im = Image.new("RGB", (w, h), (27, 30, 39))
    d = ImageDraw.Draw(im)
    d.text((20, 10), title, font=load_font(19, True), fill=(232, 237, 245))
    for i, (key, label) in enumerate(labels):
        x = 20 + i * cellw
        im.paste(faces[key].resize((16 * scale, 16 * scale), Image.Resampling.NEAREST), (x, 42))
        d.rectangle((x - 2, 40, x + 16 * scale + 1, 42 + 16 * scale + 1), outline=(11, 13, 18), width=2)
        d.text((x, 44 + 16 * scale), label, font=load_font(12), fill=(200, 207, 218))
    im.save(folder / "preview_faces.png")


def write_starforge_model(folder):
    """Write a block model that assigns distinct textures to the player's left/right sides."""
    model = {
        "parent": "block/block",
        "textures": {
            "particle": "replicatortable:block/replicator_table_front",
            "front": "replicatortable:block/replicator_table_front",
            "back": "replicatortable:block/replicator_table_back",
            "side_left": "replicatortable:block/replicator_table_side_left",
            "side_right": "replicatortable:block/replicator_table_side_right",
            "top": "replicatortable:block/replicator_table_top",
            "bottom": "replicatortable:block/replicator_table_bottom",
        },
        "elements": [{
            "from": [0, 0, 0], "to": [16, 16, 16],
            "faces": {
                "down": {"texture": "#bottom", "cullface": "down"},
                "up": {"texture": "#top", "cullface": "up"},
                "north": {"texture": "#front", "cullface": "north"},
                "south": {"texture": "#back", "cullface": "south"},
                # With north/front facing the player, east is the viewer's left and west is right.
                "east": {"texture": "#side_left", "cullface": "east"},
                "west": {"texture": "#side_right", "cullface": "west"},
            },
        }],
    }
    model_dir = folder / "models" / "block"
    model_dir.mkdir(parents=True, exist_ok=True)
    (model_dir / "replicator_table.json").write_text(json.dumps(model, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def update_sides_only():
    """Regenerate only Starforge left/right side textures, preview, and paired model."""
    name, p = next(iter(PALETTES.items()))
    folder = OUT / name
    tex = folder / "textures" / "block"
    faces = {}
    for face in ("front", "back", "top", "bottom"):
        with Image.open(tex / f"replicator_table_{face}.png") as source:
            faces[face] = source.convert("RGB")
    left = face_side(p, 1, "left")
    right = face_side(p, 1, "right")
    left.save(tex / "replicator_table_side_left.png", optimize=True)
    right.save(tex / "replicator_table_side_right.png", optimize=True)
    # Keep the legacy single-side filename as a left-side compatibility copy.
    left.save(tex / "replicator_table_side.png", optimize=True)
    faces["side"] = left
    faces["side_right"] = right
    write_starforge_model(folder)
    preview(folder, f"ReplicatorTable · {p['title']} · 16×16", faces)
    print(f"updated Starforge left/right sides only: {folder}")


def update_starforge_back_only():
    """Regenerate the Starforge back and preview, preserving all other face textures."""
    name, p = next(iter(PALETTES.items()))
    folder = OUT / name
    tex = folder / "textures" / "block"
    faces = {}
    for face in ("front", "top", "bottom"):
        with Image.open(tex / f"replicator_table_{face}.png") as source:
            faces[face] = source.convert("RGB")
    faces["back"] = face_back(p, 1)
    faces["side"] = Image.open(tex / "replicator_table_side_left.png").convert("RGB")
    faces["side_right"] = Image.open(tex / "replicator_table_side_right.png").convert("RGB")
    faces["back"].save(tex / "replicator_table_back.png", optimize=True)
    preview(folder, f"ReplicatorTable · {p['title']} · 16×16", faces)
    print(f"updated Starforge back only: {folder}")


def main():
    for index, (name, p) in enumerate(PALETTES.items(), start=1):
        folder = OUT / name
        tex = folder / "textures" / "block"
        tex.mkdir(parents=True, exist_ok=True)
        faces = make_faces(p, index)
        if index == 1:
            left = face_side(p, index, "left")
            right = face_side(p, index, "right")
            left.save(tex / "replicator_table_side_left.png", optimize=True)
            right.save(tex / "replicator_table_side_right.png", optimize=True)
            left.save(tex / "replicator_table_side.png", optimize=True)
            faces["side"] = left
            faces["side_right"] = right
            write_starforge_model(folder)
        for face, im in faces.items():
            if face == "side_right":
                continue
            im.save(tex / f"replicator_table_{face}.png", optimize=True)
        preview(folder, f"ReplicatorTable · {p['title']} · 16×16", faces)
        if index == 1:
            readme = (
                f"{p['title']}\n\n"
                "front/back/top/bottom 贴图复制到 assets/replicatortable/textures/block/。\n"
                "side_left 与 side_right 也复制到 textures/block/；从正面看，east=左侧星流导入，west=右侧星裂导出。\n"
                "将本目录 models/block/replicator_table.json 复制到 assets/replicatortable/models/block/；blockstate 仍引用 replicatortable:block/replicator_table。\n"
                "replicator_table_side.png 是旧单侧模型的兼容副本；左右分纹使用 side_left/side_right。\n"
                "左右均采用 X 形晶脉+星核主形态，侧边顶缘有暗色倒三角、四角有短暗色L形收边；背面左右角延伸晶脉，其他面保持原样。\n"
                "适用于 README.md 所述的方块资源结构。\n")
        else:
            readme = (
                f"{p['title']}\n\n"
                "五张贴图可直接复制到 assets/replicatortable/textures/block/。\n"
                "side 贴图由模型同时用于 east 与 west；其余面为 front/back/top/bottom。\n"
                "适用于 README.md 所述的模型与 blockstate 资源路径。\n")
        (folder / "README.txt").write_text(readme, encoding="utf-8")
        print(f"generated {folder}")


if __name__ == "__main__":
    if "--back-only" in sys.argv:
        update_starforge_back_only()
    elif "--side-only" in sys.argv:
        update_sides_only()
    else:
        main()
