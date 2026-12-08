# ReplicatorTable 方块贴图 · 双方案包

本包收录两套可选的 16×16 方块贴图：**星核祭坛**与**秘银机匣**。两套方案均提供正面、背面、顶面、底面和侧面预览；按下面的说明安装时，每次选择其中一套，不要把两套同名贴图混放。

适用于 README 中所列的 Minecraft **1.12.2 / 1.20.1** 资源路径。

## 方案一：星核祭坛 · 宝石与鎏金

![星核祭坛六面预览](01_starforge/preview_faces.png)

- 正面：凸起星核操作钮与状态灯。
- 背面：工作台木嵌片；左右角有延伸晶脉，衔接侧面能量纹样。
- 顶面：钻石切面；底面：铁座与黑曜石核心。
- 左右侧：共享 X 形晶脉与星核，分支细节不同；顶缘有暗色倒三角，四角有短暗色 L 形收边。

### 安装

1. 将 `01_starforge/textures/block/` 中的 `replicator_table_front.png`、`back.png`、`top.png`、`bottom.png`、`side_left.png`、`side_right.png` 复制到模组资源目录 `assets/replicatortable/textures/block/`。
2. 将 `01_starforge/models/block/replicator_table.json` 复制到 `assets/replicatortable/models/block/replicator_table.json`。
3. 原有 blockstate 可继续使用 `replicatortable:block/replicator_table`；east 绑定玩家视角左侧，west 绑定右侧，模型旋转后方向随方块朝向变化。

`replicator_table_side.png` 是兼容旧单侧模型的预览副本；使用左右分纹模型时请复制 `side_left` 与 `side_right`。

## 方案二：秘银机匣 · 冷钢与星紫

![秘银机匣六面预览](02_arcane_engine/preview_faces.png)

- 正面：星核操作钮与控制状态灯。
- 背面：工作台木嵌片。
- 顶面：钻石切面；底面：铁座与黑曜石核心。
- 左右侧共用一张奥术反应核心与能量回路纹样。

### 安装

1. 将 `02_arcane_engine/textures/block/` 中五张 `replicator_table_*.png` 复制到 `assets/replicatortable/textures/block/`。
2. 使用原贴图包中的 `models/replicator_table.json` 与 blockstate 配置；模型会将同一张 `replicator_table_side.png` 用于 east / west。

## 目录结构

```text
variants/
├─ README.md
├─ 01_starforge/
│  ├─ README.txt
│  ├─ preview_faces.png
│  ├─ models/block/replicator_table.json
│  └─ textures/block/       # 共面贴图、左右侧纹样及兼容 side 副本
└─ 02_arcane_engine/
   ├─ README.txt
   ├─ preview_faces.png
   └─ textures/block/       # 五面贴图
```
