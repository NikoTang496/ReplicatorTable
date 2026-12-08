# 复制台 ReplicatorTable —— 规格书 v1.0

> 目标版本：**1.12.2（Forge 14.23.5.2860）** 与 **1.20.1（Forge 47.4.29）**
> modid：`replicatortable`　中文名：复制台　英文名：Replicator Table
> 产物命名：`ReplicatorTable-1.12.2-0.1.0.jar` / `ReplicatorTable-1.20.1-0.1.0.jar`

---

## 1. 定位

一份**单件复制**的工作方块，用于「救档 + 收集去重」，不是生产机器。

要解决的真实问题：拔刀剑这类模组里，一把刀可以参与合成多把高级刀，全收集就得把同一把刀刷好几次。有了复制台，**一把刷一次，之后用经验复刻**。

**非目标**（明确不做）：

- 不做批量、不做整组复制（恒定 1 个）
- 不做样机登记 / 图鉴系统（必须把实物放进左槽，天然满足"只能复制自己拥有的物品"）
- 不做黑名单（默认空配置，任何物品都能复制，包括复制台自身、命令方块）
- 不做自动化（漏斗/管道无法驱动，只认玩家手动开 GUI）

---

## 2. 行为规格（状态机）

方块被右键 → 打开 GUI。GUI 无持久状态，**每个玩家一份独立容器**（铁砧式），方块本身不存物品。

### 2.1 槽位

| 槽 | 语义 | 可放 | 可取 | 备注 |
|---|---|---|---|---|
| 左槽（样机） | 要复制的物品 | 是（任意非空物品） | 是 | **不消耗**，复制后常驻 |
| 右槽（产物） | 复制结果 | **否** | 是（仅实体状态） | 空时渲染左槽物品的半透明"灰影"，表示"还没复制" |

### 2.2 按钮状态

按钮 = 中间的箭头（它是个真按钮，不是铁砧那种死箭头）。

| 条件 | 箭头 | 数字 | 可点 |
|---|---|---|---|
| 左槽空 | 灰、不可点 | 不显示 | 否 |
| 左槽有物品 + 右槽空 + 等级 ≥ 成本 | 正常 | **绿色**成本 | 是 |
| 左槽有物品 + 右槽空 + 等级 < 成本 | 正常 | **红色**成本 | 否 |
| 右槽有产物 | 正常 | 正常色 | **可点** → 有"按下去"的视觉/听觉反馈，但**不复制、不扣经验** |

### 2.3 点击行为（服务端权威，客户端只做表现）

1. 客户端发按钮包 → 服务端二次校验（左槽非空、右槽空、等级足够、未超次数上限、未在黑名单）。
2. 校验通过：扣经验 → 右槽写入 `左槽ItemStack.copy()`（数量强制 1）→ 播音效 + 粒子。
3. **左槽物品原样保留**。
4. 玩家从右槽取走产物后才能再次点击复制。

### 2.4 关闭 GUI

- 左槽物品：退回玩家背包；背包满 → 丢在方块脚下。
- 右槽产物：同上（退回背包，满则丢脚下）。
- 灰影不是物品，不参与退回。

### 2.5 复制语义（最重要的一条）

复制结果必须与样机**逐字节一致**：注册名、damage/meta、全部 NBT（1.20.1 也是 NBT，不是 DataComponents）、附魔、自定义名、耐久损耗、拔刀剑的 `bladeState` 全字段。

实现只允许 `ItemStack.copy()` + `setCount(1)`；**禁止** `new ItemStack(item, 1, meta)` 重建。

> 反例说明：某些拆解台就是按 item+meta 重建，把区分刀种的 NBT 丢了，才会出现"用一把刀拆出别的不参与合成的刀"。复制台不允许出现这种"串刀"。

---

## 3. 成本与涨价

### 3.1 基础成本

- **30 级经验**，**纯等级减法**：65 级 → 35 级，35 级 → 5 级。不管各等级段所需经验点数不同。
- 前提：`experienceLevel >= cost`，否则按钮红色不可点。
- 扣等级时**保留等级条内进度**（35 级 90% → 5 级 90%）。
- 扣完后重算 `totalExperience`（1.12.2 `experienceTotal`），保证数据自洽：`Σ points(0..level-1) + progress × points(level)`。

### 3.2 涨价（config 默认关闭）

- 同一物品第 2 次 ×1.2、第 3 次 ×1.4、第 4 次 ×1.6…，**每次 +0.2，不封顶**（`escalationCap=0`）。
- 换算：30 / 36 / 42 / 48 / 54 / 60 …（四舍五入到整数等级）
- 计数作用域：**每玩家各自算**，存玩家持久 NBT。
- 计价键（`escalationMode`）：
  - `strict`（**默认**）：**价格按 item+meta 计**，**显示次数按完整 NBT 计** —— 改 NBT 既绕不过价格，又能看出"这把刀被复制过几次"。
  - `full`：价格也按完整 NBT 计（照字面，可被改 NBT 绕过）。
  - `item`：只看注册名+meta。

---

## 4. GUI 规格

底图 **176×166**（与铁砧同尺寸，两版本共用一张）。标题画在左上角。

| 元素 | x | y | 尺寸 | 说明 |
|---|---|---|---|---|
| 标题「复制台」 | 8 | 6 | — | 不居中，左上角习惯 |
| 左槽 | 44 | 47 | 18×18 | 样机 |
| 箭头按钮 | 76 | 43 | 34×20 | 含 2px 外框；按下时贴图下移 1px |
| 成本数字 | 按钮中心 | 按钮中心 | — | 绿色 `0x80FF20` / 红色 `0xFF5555`，带阴影 |
| 右槽 | 116 | 47 | 18×18 | 产物 / 灰影 |
| 玩家背包 | 8 | 84 | 3×9 | 18px 行距 |
| 快捷栏 | 8 | 142 | 1×9 | — |

**灰影渲染**：用左槽物品的图标，`alpha=0.35`，不画数量角标；hover 时**照常显示 tooltip**（方便玩家确认）；不可点击、不可拖、不可 Shift 快移、不被 JEI 当输入。

**箭头按钮三态贴图**：`arrow_idle`（正常）、`arrow_hover`（高亮描边）、`arrow_disabled`（去饱和）。三个都是 34×20。

---

## 5. 文本资源

`assets/replicatortable/lang/zh_cn.json` / `en_us.json`

| key | 中文 | 英文 |
|---|---|---|
| `block.replicatortable.replicator_table` | 复制台 | Replicator Table |
| `container.replicatortable.replicator_table` | 复制台 | Replicator Table |
| `itemGroup.replicatortable` | 复制台 | Replicator Table |
| `gui.replicatortable.cost` | `%s` | `%s` |
| `message.replicatortable.no_target` | 左槽没有物品 | Nothing to replicate |
| `message.replicatortable.output_busy` | 请先取走成品 | Take the output first |
| `message.replicatortable.not_enough_xp` | 经验不足 | Not enough experience |
| `jei.replicatortable.info` | 放入任意物品，消耗 30 级经验，得到完全相同的复制品（NBT 完整保留）。 | Put any item in, spend 30 levels, get an identical copy with full NBT. |

---

## 6. 配方

有序、3×3、允许左右镜像，产出 1 个复制台。

```
钻石   钻石   钻石
工作台 下界之星 工作台
铁块   黑曜石 铁块
```

| | 左 | 中 | 右 |
|---|---|---|---|
| 上 | 钻石 | 钻石 | 钻石 |
| 中 | 工作台 | **下界之星** | 工作台 |
| 下 | 铁块 | 黑曜石 | 铁块 |

- 1.12.2：`assets/replicatortable/recipes/replicator_table.json`（`minecraft:crafting_shaped`）
- 1.20.1：`data/replicatortable/recipes/replicator_table.json`（同上格式）
- 下界之星走**物品**而非 OreDictionary/tag（唯一、明确）。

---

## 7. 方块属性

| 项 | 值 |
|---|---|
| 硬度 | 5.0 |
| 抗爆 | 6.0 |
| 采集工具 | 铁镐及以上（`mineable/pickaxe` + `needs_iron_tool`） |
| 发光 | 7（呼应下界之星） |
| 渲染 | 普通完整方块（无 TE），**带水平朝向** |
| 朝向 | `FACING`（north/east/south/west）。`getStateForPlacement` 取 `placer.getHorizontalFacing().getOpposite()`，即**正面始终朝向放置它的玩家**（与熔炉一致）；左右两侧随之固定在玩家视角的左右手边 |
| 掉落 | 自己 |
| 音效组 | 金属（`BlockSoundGroup.METAL` / 1.12.2 `SoundType.METAL`） |
| 是否阻挡 | 是 |

---

## 8. 配置项

两版本键名一致，默认值即"你现在描述的效果"。

| 键 | 默认 | 作用 |
|---|---|---|
| `costLevels` | `30` | 每次复制消耗的经验等级 |
| `escalationEnabled` | `false` | 同物品第 2 次起涨价 |
| `escalationMode` | `strict` | `strict` / `full` / `item`（见 3.2） |
| `escalationStep` | `0.2` | 每次涨价的倍率增量 |
| `escalationCap` | `0` | 倍率上限，`0` = 不封顶 |
| `maxCopiesPerItem` | `0` | 同一物品最多复制几次，`0` = 无限 |
| `blacklist` | `[]` | 禁止复制的物品 ID 列表，空 = 不限制 |
| `enableSounds` | `true` | 播放桶装水/倒水音效 |
| `enableParticles` | `true` | 生成淡宝蓝粒子 |
| `enableGhostPreview` | `true` | 右槽显示灰影 |
| `logConfigOnStart` | `true` | 启动时打印配置说明（见 9） |

文件位置：
- 1.12.2：`config/replicatortable.cfg`（Forge `Configuration`）
- 1.20.1：`config/replicatortable-common.toml`（`ForgeConfigSpec`）

---

## 9. 启动日志规格

启动时必须逐项打印**路径 + 键 + 默认/当前值 + 人话解释**，形如：

```
[ReplicatorTable] 配置文件: config/replicatortable-common.toml
[ReplicatorTable]   costLevels = 30            每次复制消耗的经验等级；等级不足时箭头变红不可点
[ReplicatorTable]   escalationEnabled = false  同一物品第 2 次起涨价（30→36→42→48…）
[ReplicatorTable]   escalationMode = strict    计价键：strict=按item+meta计价/按NBT显示次数
[ReplicatorTable]   escalationStep = 0.2       每多复制一次，倍率 +0.2
[ReplicatorTable]   escalationCap = 0          倍率上限，0=不封顶
[ReplicatorTable]   maxCopiesPerItem = 0       同一物品最多复制次数，0=无限
[ReplicatorTable]   blacklist = []             禁止复制的物品，空=不限制（含复制台自身）
[ReplicatorTable]   enableSounds = true        桶装水/倒水音效
[ReplicatorTable]   enableParticles = true     淡宝蓝粒子
[ReplicatorTable]   enableGhostPreview = true  右槽灰色预览
```

---

## 10. 资源与美术

### 10.1 方块贴图（16×16，**六面各不相同 + 水平朝向**）

贴图由配方材料位置决定，并把朝向绑定为"正面朝玩家"：

| 面 | 贴图内容 | 由谁决定 |
|---|---|---|
| `north` = **正面（朝玩家）** | 暗金属铭牌 + **星辉**徽记（淡宝蓝星核） | 中排 22 下界之星 |
| `south` = **背面** | 木质工作台面 + 外侧镶铁 + 台面横档 + 铁铆钉 | 中排 21/23 工作台 |
| `east`/`west` = **左右侧** | 钻石带 / 木带 / 铁带 **三层横向**色带（A 案） | 左右列的钻石-工作台-铁块 |
| `up` = 顶面 | 钻石台面 + 中央菱形宝石 + 四角钻石铆钉 | 上排 11/12/13 钻石 |
| `down` = 底面 | 铁底座 + 中央黑曜石座 | 下排 31/32/33 铁块+黑曜石 |

- **已定稿**：V3a + 正背面互换 + 左右横向三色带（A 案）
- 定稿文件：贴图 `assets-src\out\final\replicator_table_{front,back,side,top,bottom}.png`；模型与状态 `assets-src\final\replicator_table.{model,blockstate,item}.json`
- 朝向只改模型旋转，不改贴图：模型里 `north` 固定为正面，blockstate 四个 variant 用 `y` 旋转 `0 / 90 / 180 / 270` 对应 `facing=north / east / south / west`（与熔炉同一套写法）
- 模型不能是 `block/cube_all`，用自绘 `block/block` 子模型，六面分别绑定贴图并带 `cullface`

### 10.2 GUI 底图

`gui/replicator_table.png`（176×166），铁砧风格：灰蓝底、槽位内凹阴影、三个按钮贴图。

### 10.3 粒子

- 颜色：淡宝蓝 `#A9E4F2` → RGB `(0.663, 0.894, 0.949)`
- 1.12.2：`EnumParticleTypes.REDSTONE`（可传 RGB）
- 1.20.1：`ParticleTypes.DUST` + `new DustParticleOptions(new Vector3f(0.663f, 0.894f, 0.949f), 1.0f)`
- 生成：方块上方 12 颗，随机水平偏移 ±0.35，初速向上 0.05，寿命 0.8s

### 10.4 音效

- 1.12.2：`SoundEvents.ITEM_BUCKET_FILL`（注水）+ `ITEM_BUCKET_EMPTY`（倒水），间隔 4 tick
- 1.20.1：`SoundEvents.BUCKET_FILL` + `BUCKET_EMPTY`

---

## 11. JEI 联动

1. **合成表**：由配方 JSON 自动进入 JEI，无需代码。
2. **信息页**：自定义分类「复制台」+ 1 条 dummy 配方 + 复制台方块作 catalyst，页面文字说明「放入任意物品 + 30 级经验 → 完全相同的复制品（NBT 完整保留）」。
3. 不做 ghost ingredient 拖拽（避免与灰影槽语义冲突）。

- 1.12.2：JEI **4.13.1.225**（`IModPlugin` + `IRecipeCategory` + `IModRegistry`）
- 1.20.1：JEI **15.75.0.244**（`IModPlugin` + `IRecipeCategory<T>` + `registerRecipes`）

---

## 12. 技术方案

### 12.1 1.12.2

| 项 | 方案 |
|---|---|
| 编译 | `javac`（JDK 8u512）+ MCP stable_39 类路径：`port/client-compat-mcp.jar` + `port/forge-mcp2.jar` |
| 依赖 | JEI 4.13.1.225（SRG 名 jar；类名在 SRG 中不变，可直接作编译类路径） |
| 重映射 | `SpecialSource` + `port/mcp2srg.srg`（4.3MB 完整映射）MCP→SRG |
| 打包 | `jar cf` + 小写化（沿用 `port/scripts/lowercase_jar.py`） |
| 运行端 | `E:\360最后太刀\.minecraft\versions\1.12.2`（Forge 14.23.5.2860，Java 8），**已开版本隔离**，mod 放 `versions\1.12.2\mods` |
| 无 TE | `Block extends Block`，GUI 靠 `IGuiHandler`，容器每玩家一份 |

### 12.2 1.20.1

| 项 | 方案 |
|---|---|
| 编译 | ForgeGradle 6 + Gradle 8.x + **JDK 17.0.21**（`C:\Users\ASUS\AppData\Local\Programs\Eclipse Adoptium\jdk-17.0.21.9-hotspot`） |
| Forge | **47.4.29**（已装） |
| 依赖 | JEI 15.75.0.244：`fg.deobf("mezz.jei:jei-1.20.1-forge:15.75.0.244")`，`maven.blamejared.com` |
| GUI | `MenuType` + `IForgeMenuType.create` + `SimpleMenuProvider`，`ContainerData` 同步 |
| 无 BE | 不注册 `BlockEntity`；GUI 用 `player.openMenu(new SimpleMenuProvider(...))` |
| 运行端 | `E:\360最后太刀\.minecraft\versions\1.20.1`（**已版本隔离**，mod 放 `versions\1.20.1\mods`） |

### 12.3 两端差异速查

| 项 | 1.12.2 | 1.20.1 |
|---|---|---|
| NBT | `NBTTagCompound` | 仍是 NBT（1.20.5 才换 DataComponents） |
| 经验字段 | `experienceLevel` / `experience` / `experienceTotal` | `experienceLevel` / `experienceProgress` / `totalExperience` |
| 容器 | `Container` + `IInventory` + `Slot` | `AbstractContainerMenu` + `ContainerData` |
| GUI 绘制 | `GuiContainer` + `GlStateManager` | `AbstractContainerScreen` + `GuiGraphics` |
| 注册 | `GameRegistry` + `ModelRegistry` | `DeferredRegister` |
| 元数据 | `mods.toml` | `META-INF/mods.toml` |
| 资源包格式 | `pack_format 3` | `pack_format 15` |
| 音效名 | `ITEM_BUCKET_FILL` | `BUCKET_FILL` |
| 粒子 | `REDSTONE` + RGB | `DUST` + `DustParticleOptions` |
| 客户端包 | `SimpleNetworkWrapper` | `SimpleChannel` |

---

## 13. 目录结构

```
D:\1.7转1.12.2\复制台\
├─ SPEC.md                     ← 本文件
├─ assets-src\                 ← 贴图源（生成脚本 + 5 版预览）
│  ├─ gen_textures.py
│  └─ out\block_A..E.png / iso_A..E.png / contact_sheet.png
├─ 1.12.2\
│  ├─ src\main\java\com\replicatortable\...
│  ├─ src\main\resources\assets\replicatortable\...
│  ├─ src\main\resources\data\replicatortable\recipes\replicator_table.json
│  ├─ src\main\resources\mcmod.info
│  └─ build.ps1
└─ 1.20.1\
   ├─ src\main\java\com\replicatortable\...
   ├─ src\main\resources\...
   ├─ build.gradle / gradle.properties / settings.gradle
   └─ gradlew.bat
```

> 包名 `com.replicatortable`，**不写作者署名**（`mods.toml` / `mcmod.info` 的 authors 留空）。

---

## 14. 验收清单

**功能**

1. 放入刀 → 点箭头 → 右槽出现同款刀 → 取走；左槽刀仍在。
2. 经验：65 → 35、35 → 5；等级条内进度保留。
3. 29 级：数字红色、按钮不可点。
4. 右槽有产物时点击：无复制、无扣经验、有按下反馈。
5. 关 GUI：左右槽物品退回背包；背包满 → 丢脚下；无丢失、无崩溃。
6. 复制台自身可被复制（无黑名单）。
7. 服务端权威：改成创造模式仍扣经验？（**待定项，见 16**）

**NBT 一致性（重点）**

8. 1.12.2：取两把刀分别用 NBT 查看器比对全部 tag。
9. 1.20.1：`/data get entity @s SelectedItem` 比对 `bladeState` 的 `translationKey` / `modelName` / `killCount` / `proudSoul` / `isSealed` / `adjust` —— **全部一致**，且两把刀在 JEI/拆解台里表现为同一种刀。
10. 附魔书、自定义名物品、带耐久损耗的工具各复制一次，逐项比对。

**多人**

11. 两个玩家同时开同一台：各用各的经验、各拿各的东西，无串号。

**联动**

12. JEI 能看到合成表；自定义分类里有说明页。
13. 启动日志按 §9 输出 11 行配置说明。

**配置**

14. `escalationEnabled=true`：第 2/3/4 次分别 36/42/48；`strict` 模式下改 NBT 不改价。
15. `blacklist=["minecraft:command_block"]` 生效。
16. `maxCopiesPerItem=1` 生效。

---

## 15. 已知的可接受行为（不是 bug）

- 复制品本身还能当样机 → 1 个物品 + 30 级 = 继续 1 个，本质是"经验换任意物品"，这是设计本身。
- 复制台可复制自己 → 30 级换一个台子，等价交换。
- 命令方块等创造物品只要手上有就能复制 → 已确认不做黑名单。

---

## 16. 已定案（原待定项）

1. **作者名**：不署名。包名 `com.replicatortable`；`mods.toml` / `mcmod.info` 的 authors 留空。
2. **创造模式**：**不免经验**，创造档同样扣 30 级。
3. **方块贴图**：已出 5 版（`assets-src\out\contact_sheet.png`），待甲方选型。
4. **`mcmod.info`**：做（1.12.2，供 MC百科 收录）。
5. **文件名格式**：`<英文名>-<游戏版本>-<mod版本>.jar`，即
   `ReplicatorTable-1.12.2-0.1.0.jar`、`ReplicatorTable-1.20.1-0.1.0.jar`；
   内部 `modId=replicatortable`、`version=0.1.0`、`displayName=Replicator Table`（中文「复制台」）。

---

## 17. 1.12.2 实装记录（0.1.0）

### 构建链（全离线）

| 步骤 | 命令/工具 |
|---|---|
| 编译 | `javac`（JDK 8u512）+ `client-compat-mcp.jar`（已带 Forge 补丁的 MCP 命名客户端） + `forge-mcp2.jar` + JEI + log4j-api + guava |
| 重映射 | `SpecialSource` + `mcp2srg.srg`（MCP → SRG，4.3MB 完整表） |
| 打包 | `jar cf`，资源与 class 一起进包 |
| 一键脚本 | `1.12.2\build.ps1`（已带 UTF-8 BOM，Windows PowerShell 5.1 也能跑） |

产物：`1.12.2\dist\ReplicatorTable-1.12.2-0.1.0.jar`（30.3 KB）

### 代码结构

```
com.replicatortable
├─ ReplicatorTableMod        注册方块/物品/创造页/GUI handler/模型
├─ block.BlockReplicatorTable  FACING 四向、放置时正面朝玩家、右键开界面
├─ container.ContainerReplicatorTable  左槽+右槽、成本同步、enchantItem 执行复制、关界面退货
├─ config.ModConfig          11 项配置 + 启动日志
├─ util.Escalation           每玩家计次（item 键 / NBT-SHA1 键，strict 双轨）
├─ util.SoundScheduler       注水声后 4 tick 播倒水声
├─ client.GuiHandler / ClientGuiFactory / GuiReplicatorTable
└─ jei.ReplicatorTableJEIPlugin   JEI 说明页（addDescription）
```

### 交互实现要点

- 按钮点击走**原版附魔包**（`PlayerControllerMP#sendEnchantPacket` → `Container#enchantItem`），不新增自定义网络包
- 成本用 `IContainerListener#sendWindowProperty` 同步（`FIELD_COST = 0`）
- 灰色预览是客户端根据左槽渲染的半透明 item（alpha 0.35），不是物品
- 右槽 `isItemValid=false`、`canTakeStack` 仅在有货时为真

### 实机验证（E:\360最后太刀，Forge 14.23.5.2860，Java 8）

- 启动日志：`Forge Mod Loader has successfully loaded 34 mods`，`replicatortable` 在列
- 配置生成：`versions\1.12.2\config\replicatortable.cfg`，11 行说明按规格打印
- 模型/状态：`replicatortable` 相关错误 0 条
- 配方：无解析错误（日志里的 `tofucraft:*` 配方报错是这个包原有的，与本模组无关）
---

## 18. 1.12.2 定稿补充（0.1.0 收尾）

### 18.1 GUI 三处硬坑（都已验证）

| 坑 | 现象 | 原因 | 解法 |
|---|---|---|---|
| GUI 贴图 UV | 底图内容整体放大 1.4545 倍、格子对不上 | `Gui.drawTexturedModalRect` 的 UV 缩放写死为 `0.00390625F`（1/256），贴图必须是 256×256 图集 | 画布改 256×256，面板占左上 176×166 |
| 深度层 | 灰色遮罩不生效，只有方块因 GL 染色变黑 | `RenderItem` 把物品画在 z=100，`Gui.drawRect` 在 z=0，遮罩被物品自身盖住 | 画遮罩前 `GlStateManager.translate(0,0,200)` |
| 提示框层级 | 提示框被物品压住 | 画在前景层，晚于物品但仍受 z 影响 | 改到 `drawScreen` 里 `super.drawScreen(...)` 之后画，坐标用屏幕绝对坐标 |

### 18.2 原版像素规范（从 anvil.png 实测）

- 面板：1px `#000000` 边框 + 左上 **2px** `#FFFFFF` 斜面 + 右下 **2px** `#555555` 斜面 + `#C6C6C6` 填充
- 槽位 18×18：上/左 1px `#373737`、下/右 1px `#FFFFFF`、内部 `#8B8B8B`
- 槽位左上角 = 物品格坐标 **-1**（背包首格 (7,83)、快捷栏 (7,141)）
- 标题居中，y=6，颜色 `0x404040`

### 18.3 SRG 重映射规则（写代码时必须遵守）

- 继承来的字段/方法**不能直接 `this.xxx()`**：javac 会把 owner 记成本类，`mcp2srg.srg` 里没有该条目 → 运行时 `NoSuchMethodError` / `NoSuchFieldError`
  - 方法：用 `super.xxx(...)`
  - 字段：给本类加 owner 别名映射（见 `lib/extra.srg`）
- `Gui` 的 `mc` / `fontRenderer` / `itemRender` 根本不在映射表里，一律改走 `Minecraft.getMinecraft()`、`MC.fontRenderer`、`MC.getRenderItem()`
- 打包后必须跑 `tools/audit_remap.ps1`，把残留的 MCP 名引用清零
- 枚举常量（`EnumFacing.NORTH`、`SoundCategory.BLOCKS`、`EnumParticleTypes.REDSTONE`、`ITooltipFlag.TooltipFlags`）在 SRG 中保留原名，属正常

### 18.4 交互补充

- `transferStackInSlot`：背包 ↔ 左槽、左/右槽 → 背包（用 `super.mergeItemStack`）
- 提示框自绘（`ItemStack.getTooltip`），按悬停物缓存，避免每帧解析 NBT
- 灰影 = 物品 alpha 0.55 + z=200 处的 `0xA0C6C6C6` + `0x34000000` 两层遮罩

### 18.5 实机验收（E:\360最后太刀）

放置不闪退、GUI 对齐、shift 搬运、灰影、复制 NBT 一致、30 级扣经验、关界面退货、提示框层级 —— 全部通过。
---

## 19. 1.20.1 实装记录（0.1.0）

### 19.1 工程与构建

- `build.gradle`：ForgeGradle `[6.0,6.2)` + `mappings channel: 'official', version: '1.20.1'` + Forge `1.20.1-47.4.29`，JDK 17
- 依赖顺序刻意排成 `mavenCentral → blamejared(JEI) → maven.minecraftforge.net`：
  - `maven.minecraftforge.net` 直连约 6 KB/s（3 MB 的 userdev 要 50 分钟）
  - BMCLAPI 镜像对 Forge 件很快，但其 CDN 节点会 `Connection reset`，Gradle 把它当**硬错误**不会回退，所以只能用来手工预置，不能留在 repositories 里
  - 预置到 `~/.gradle/caches/forge_gradle/maven_downloader/` 的件：forge userdev/universal/sources、mcp_config、client-srg/extra/slim
- 产物：`1.20.1\build\libs\ReplicatorTable-1.20.1-0.1.0.jar`

### 19.2 代码对应关系

| 1.12.2 | 1.20.1 |
|---|---|
| `BlockHorizontal.FACING`（自建 PropertyEnum） | `BlockStateProperties.HORIZONTAL_FACING` |
| `player.openGui(...)` | `NetworkHooks.openScreen(ServerPlayer, MenuProvider, BlockPos)` |
| `Container` + `getField` | `AbstractContainerMenu` + `ContainerData` |
| `Container#enchantItem`（附魔包） | `AbstractContainerMenu#clickMenuButton`（`handleInventoryButtonClick`） |
| `GuiContainer` + `GlStateManager` | `AbstractContainerScreen` + `GuiGraphics.pose()` |
| `EnumParticleTypes.REDSTONE` + RGB | `DustParticleOptions(Vector3f, float)` |
| `SoundEvents.ITEM_BUCKET_FILL/EMPTY` | `SoundEvents.BUCKET_FILL/BUCKET_EMPTY` |
| `player.getEntityData()+PERSISTED_NBT_TAG` | `player.getPersistentData()` |
| JEI 4 `addDescription` | JEI 15 `IRecipeRegistration.addIngredientInfo` |
| `assets/<modid>/recipes` | `data/<modid>/recipes` + `loot_tables` + `tags` |
| `mods.toml`(mcmod.info) | `META-INF/mods.toml` + `pack_format 15` |

### 19.3 两处踩坑

1. `Player` 在 1.20.1 只有 `openMenu(MenuProvider)`，没有带 `BlockPos` 的重载；要用 `NetworkHooks.openScreen(serverPlayer, provider, pos)` 才能把坐标写进网络包，否则 `IForgeMenuType` 里 `buf.readBlockPos()` 会读越界。
2. **blockstate 模型路径**：`"model": "replicatortable:replicator_table"` 会解析成 `models/replicator_table.json`，而模型实际在 `models/block/` 下，必须写 `replicatortable:block/replicator_table`。这个错误 1.12.2 和 1.20.1 两份 blockstate 都有（1.12.2 表现为方块贴图缺失），已同时修正。

### 19.4 实机验收（E:\360最后太刀，1.20.1 + JEI 15.75 + SlashBlade Resharped 1.8.62）

放置、GUI 对齐、灰影、tooltip、Shift 搬运、30 级扣经验、NBT 完整复制、关界面退货 —— 全部通过。
---

## 20. 双方案贴图（v0.1.1 贴图更新）

按 `贴图包\variants\README.md` 的方案分配：

| 版本 | 方案 | 贴图 | 模型 |
|---|---|---|---|
| **1.12.2** | 星核祭坛（宝石与鎏金） | front / back / top / bottom + **side_left / side_right**（左右分纹） | 用 `01_starforge` 的模型：`east` 绑 `side_left`、`west` 绑 `side_right` |
| **1.20.1** | 秘银机匣（冷钢与星紫） | front / back / side / top / bottom（五张，east/west 共用 `side`） | 沿用原模型 |

### 20.1 blockstate 的模型路径规则（两版不同，踩过两次）

| 版本 | blockstate 里 `model` 该写什么 | 实际解析到 |
|---|---|---|
| 1.12.2 | `replicatortable:replicator_table`（**不带** `block/`） | `models/block/replicator_table.json`（VariantLoader 会自动补 `block/`） |
| 1.20.1 | `replicatortable:block/replicator_table`（**必须带** `block/`） | `models/block/replicator_table.json`（全路径，不自动补） |

写反的表现：
- 1.12.2 写带前缀 → `FileNotFoundException: replicatortable:models/block/block/replicator_table.json`
- 1.20.1 写不带前缀 → `FileNotFoundException: replicatortable:models/replicator_table.json`

### 20.2 侧面的两种模型形态

- 左右分纹（星核祭坛）：模型里 `east`/`west` 各绑一张贴图。因为 blockstate 靠 `y` 旋转复用同一模型，所以**旋转后左右会自动互换**，表现为“站在正面时左手的纹样始终在左手边”。
- 单侧共用（秘银机匣）：`east`/`west` 都绑 `#side`，两侧同纹。