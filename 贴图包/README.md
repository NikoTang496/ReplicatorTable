# 复制台 · 方块贴图套件

ReplicatorTable 方块的**六面贴图 + 模型 + 生成脚本**。两个游戏版本（1.12.2 / 1.20.1）用的是同一套贴图，直接复制即用。

![五个面 8 倍放大](preview/faces_8x.png)

---

## 1. 设计原则

**六面各不相同，而且每个面由合成配方里对应位置的材料决定。**

配方（3×3）：

```
钻石    钻石    钻石
工作台  下界之星 工作台
铁块    黑曜石  铁块
```

把这张 3×3 当成方块的**纵剖面**：

| 配方位置 | 映射到 | 画了什么 |
|---|---|---|
| 上排 钻石 ×3（11/12/13） | **顶面** `top` | 钻石台面 + 中央菱形宝石 + 四角钻石铆钉 |
| 中排 22 下界之星 | **正面** `north`（朝玩家） | 暗金属铭牌 + 金色星辉 + 淡宝蓝星核 |
| 中排 21/23 工作台 | **背面** `south` | 木质台面 + 外侧镶铁 + 台面横档 + 铁铆钉 |
| 左右列 钻石/工作台/铁块 | **左右侧** `east` / `west` | 钻石带 / 木带 / 铁带 三层横向色带 |
| 下排 31/33 铁块 + 32 黑曜石 | **底面** `bottom` | 铁底座 + 中央黑曜石座 |

所以在游戏里：从上面看是钻石台面，从正面看是一枚星徽，两侧是分层材料条，底下是铁和黑曜石——**一眼能看出这台机器拿什么合成的**。

---

## 2. 每一面的像素构成

所有贴图 **16×16**，统一 1px 描边 + 左上高光 / 右下暗面的斜面，和原版方块同一套光照语言。

| 文件 | 元素 |
|---|---|
| `replicator_table_front.png` | 1px 深色边框 → 暗金属铭牌（`#4E4E53`）→ 内层 `#747478` → 9×9 四角星（`#E8D07A` 臂 + `#FFF7D0` 芯 + `#A9E4F2` 淡宝蓝中心） |
| `replicator_table_back.png` | 木纹底（`#A47F4A` / 暗纹 `#74552E`）→ 左右各 2px 铁条（`#A2A2A6` + `#747478`）→ 台面横档 → 四角铁铆钉 |
| `replicator_table_side.png` | 横向三带：钻石（`#39B2BE`）、木（`#A47F4A`）、铁（`#A2A2A6`），带间 1px 深缝 `#3E3E42` |
| `replicator_table_top.png` | 钻石台面（`#39B2BE`）→ 中央菱形宝石（亮面 `#8CF2F7`、暗边 `#1B6E7A`）→ 左上高光两格 → 四角钻石铆钉 |
| `replicator_table_bottom.png` | 铁底（`#A2A2A6`）→ 中央黑曜石座（`#4B3E72` 边 / `#31284F` 面 / 斑点 `#18122A`）→ 四角铁铆钉 |

调色板（脚本里的 `C` 字典，改色只改这里）：

```python
S  #3E3E42  描边/缝隙     d  #747478  铁暗      I  #A2A2A6  铁中
i  #C6C6CA  铁亮          H  #ECECF0  铁高光    K  #1B6E7A  钻暗
D  #39B2BE  钻中          L  #8CF2F7  钻亮      o  #18122A  黑曜石暗
O  #31284F  黑曜石中      p  #4B3E72  黑曜石亮  w  #74552E  木暗
W  #A47F4A  木中          x  #C69D67  木亮      q  #4E4E53  暗金属
m  #B29444  星暗          n  #E8D07A  星中      N  #FFF7D0  星亮
C  #A9E4F2  淡宝蓝（与粒子同色）
```

---

## 3. 朝向规则

- 方块有 **4 个水平朝向**（`facing` = north / east / south / west）。
- 放置时取 `placer.getHorizontalFacing().getOpposite()`，也就是**正面永远朝向放置它的玩家**（和熔炉一致）。
- 模型里 `north` 固定当作正面，`blockstate` 用 `y` 旋转把四个朝向映射到同一个模型：

```json
"facing=north": { "model": "replicatortable:block/replicator_table" },
"facing=east":  { "model": "replicatortable:block/replicator_table", "y": 90 },
"facing=south": { "model": "replicatortable:block/replicator_table", "y": 180 },
"facing=west":  { "model": "replicatortable:block/replicator_table", "y": 270 }
```

> ⚠️ 模型路径必须写 `replicatortable:block/replicator_table`（带 `block/`）。少了这层会去 `models/replicator_table.json` 找，结果是贴图缺失——两个版本都踩过一次。

左右两条三色带会跟着朝向一起转，所以它们始终固定在“站在正面时视角的左右手边”。

模型本体是一个 16×16×16 的整块，六面各绑一张贴图并带 `cullface`：

```json
"elements": [{ "from": [0,0,0], "to": [16,16,16],
  "faces": {
    "down":  { "texture": "#bottom", "cullface": "down"  },
    "up":    { "texture": "#top",    "cullface": "up"    },
    "north": { "texture": "#front",  "cullface": "north" },
    "south": { "texture": "#back",   "cullface": "south" },
    "west":  { "texture": "#side",   "cullface": "west"  },
    "east":  { "texture": "#side",   "cullface": "east"  }
  }}]
```

---

## 4. 文件清单

```
贴图包/
├─ README.md                       ← 本文件
├─ textures/block/
│  ├─ replicator_table_front.png   正面（星辉，朝玩家）
│  ├─ replicator_table_back.png    背面（工作台 + 镶铁）
│  ├─ replicator_table_side.png    左右侧（三色带，东西共用）
│  ├─ replicator_table_top.png     顶面（钻石台面）
│  └─ replicator_table_bottom.png  底面（铁 + 黑曜石）
├─ models/
│  ├─ replicator_table.json        方块模型（六面绑图 + cullface）
│  └─ replicator_table_item.json   物品栏模型（parent 指向方块模型）
├─ blockstates/
│  └─ replicator_table.json        四朝向 → 同一模型 + y 旋转
├─ preview/
│  ├─ faces_8x.png                 五个面 8 倍放大（上面那张图）
│  ├─ faces_all.png                五面 + 等轴观感拼图
│  └─ cube_iso.png                 等轴立方体（左=正面，右=右侧）
└─ tools/
   └─ gen_textures.py              生成脚本（改色/改图案后重跑即可）
```

放进模组（两个版本路径完全一样）：

```
assets/replicatortable/textures/block/*.png
assets/replicatortable/models/block/replicator_table.json
assets/replicatortable/models/item/replicator_table.json
assets/replicatortable/blockstates/replicator_table.json
```

---

## 5. 改图 / 重生成

```bash
python tools/gen_textures.py
```

脚本会输出 `out/final/replicator_table_*.png`（规范命名的五张）以及预览图。想改：

| 想改什么 | 改哪里 |
|---|---|
| 整体配色 | 脚本顶部 `C = {...}` 调色板 |
| 某一面的图案 | 对应函数 `face_top()` / `face_front()` / `face_back_plate()` / `face_side_band()` / `face_bottom()` |
| 星徽大小/形状 | `STAR` 那段 9×9 字符画（`.` 透明，`m`/`n`/`N` 星的三层色） |
| 斜面厚度 | `frame()`（外框）与 `recess()` / `inner_bevel()`（内斜面） |
| 三色带比例 | `face_side_band()` 里三条 `rect()` 的 y 范围 |

脚本里 `build_variants()` 现在只返回一个 `FINAL` 变体（正面星辉 / 背面镶铁 / 左右三色带），当时的另外两版（四面同款星徽、背面木刻星）还可以从历史里恢复。

---

## 6. 两个版本的差异

| 项 | 1.12.2 | 1.20.1 |
|---|---|---|
| 贴图路径 | `assets/replicatortable/textures/block/` | 同左 |
| 模型 JSON 结构 | 相同 | 相同 |
| blockstate 写法 | 相同（`variants` + `y`） | 同左 |
| 差异点 | 无 | 无 |

> 注意：这一包**只含方块贴图**。GUI 底图是另一套东西——1.12.2 的 `Gui.drawTexturedModalRect` 把 UV 写死成 `1/256`，所以 GUI 贴图必须是 **256×256 图集**（内容放左上 176×166），和 16×16 的方块贴图不是一回事。

---

## 7. 双方案分配（0.1.1 起）

`variants/` 里有两套可选贴图，当前成品按版本分配：

| 版本 | 方案 | 侧面 | 说明 |
|---|---|---|---|
| **1.12.2** | 星核祭坛（`variants/01_starforge`） | 左右分纹 `side_left` / `side_right` | 模型里 `east`→`side_left`、`west`→`side_right` |
| **1.20.1** | 秘银机匣（`variants/02_arcane_engine`） | 单侧共用 `side` | 沿用原模型 |

![两版对照](preview/variants_compare.png)

### 两个版本 blockstate 写法不同（很重要）

| 版本 | `"model"` 取值 |
|---|---|
| 1.12.2 | `replicatortable:replicator_table`（不带 `block/`，加载器会自动补） |
| 1.20.1 | `replicatortable:block/replicator_table`（必须写全） |

写反就是 `FileNotFoundException`：1.12.2 会去找 `models/block/block/...`，1.20.1 会去找 `models/...`（少了 `block/`）。