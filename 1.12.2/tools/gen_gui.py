#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
生成复制台的 GUI 底图，完全照抄原版 1.12.2 容器界面的像素规范：
  面板：1px 黑边 + 左上 2px 白斜面 + 右下 2px (85,85,85) 斜面 + 198 填充
  槽位：18x18，上/左 1px (55,55,55)，下/右 1px 白，内部 139
  画布：256x256（Gui.drawTexturedModalRect 的 UV 写死除以 256）
"""
import os
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "src", "main", "resources", "assets", "replicatortable", "textures", "gui", "container")
os.makedirs(OUT, exist_ok=True)

PANEL = (198, 198, 198)
WHITE = (255, 255, 255)
BEVEL = (85, 85, 85)
BLACK = (0, 0, 0)
SLOT_DARK = (55, 55, 55)
SLOT_FILL = (139, 139, 139)

W, H = 176, 166


def panel(dr):
    dr.rectangle([0, 0, W - 1, H - 1], fill=PANEL, outline=BLACK)
    # 左上 2px 白斜面
    dr.line([1, 1, W - 2, 1], fill=WHITE)
    dr.line([1, 2, W - 2, 2], fill=WHITE)
    dr.line([1, 1, 1, H - 2], fill=WHITE)
    dr.line([2, 1, 2, H - 2], fill=WHITE)
    # 右下 2px 深斜面
    dr.line([1, H - 3, W - 2, H - 3], fill=BEVEL)
    dr.line([1, H - 2, W - 2, H - 2], fill=BEVEL)
    dr.line([W - 3, 1, W - 3, H - 2], fill=BEVEL)
    dr.line([W - 2, 1, W - 2, H - 2], fill=BEVEL)


def slot(dr, x, y):
    """原版凹槽：x,y 是凹槽左上角（= 物品格 - 1）"""
    dr.rectangle([x, y, x + 17, y + 17], fill=SLOT_FILL)
    dr.line([x, y, x + 17, y], fill=SLOT_DARK)
    dr.line([x, y, x, y + 17], fill=SLOT_DARK)
    dr.line([x, y + 17, x + 17, y + 17], fill=WHITE)
    dr.line([x + 17, y, x + 17, y + 17], fill=WHITE)


def build_gui():
    img = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    dr = ImageDraw.Draw(img)
    panel(dr)

    # 两个功能槽（物品格 44,47 / 116,47）
    slot(dr, 43, 46)
    slot(dr, 115, 46)

    # 玩家背包 3x9 + 快捷栏（物品格 8+18i, 84+18r / 142）
    for row in range(3):
        for col in range(9):
            slot(dr, 7 + col * 18, 83 + row * 18)
    for col in range(9):
        slot(dr, 7 + col * 18, 141)

    img.save(os.path.join(OUT, "replicator_table.png"))
    print("gui ok")


def build_arrow():
    """预留：箭头按钮现在是代码绘制，这张表只为兼容旧引用"""
    img = Image.new("RGBA", (256, 256), (0, 0, 0, 0))
    img.save(os.path.join(OUT, "arrow_buttons.png"))
    print("arrow ok")


if __name__ == "__main__":
    build_gui()
    build_arrow()
