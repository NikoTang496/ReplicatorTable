# 复制台 ReplicatorTable 0.1.2

单件复制的工作方块：放入样机、消耗经验等级，得到一件 **NBT 完全一致**的复制品。

| 文件 | 游戏版本 | 加载器 | 大小 | SHA256(前 16) |
|---|---|---|---|---|
| `ReplicatorTable-1.12.2-0.1.2.jar` | 1.12.2 | Forge 14.23.5.2860 | 37.3 KB | `1256526E4C61` |
| `ReplicatorTable-1.20.1-0.1.2.jar` | 1.20.1 | Forge 47.4.29 | 39.3 KB | `3B511F8072B1` |

modid：`replicatortable`　中文名：复制台　英文名：Replicator Table

## 安装

| 版本 | 放置目录（该实例已开版本隔离） |
|---|---|
| 1.12.2 | `E:\360最后太刀\.minecraft\versions\1.12.2\mods` |
| 1.20.1 | `E:\360最后太刀\.minecraft\versions\1.20.1\mods` |

可选依赖：JEI（1.12.2 用 4.13.1.x，1.20.1 用 15.x）——装了就有信息页，不装不影响功能。

## 配方

```
钻石   钻石   钻石
工作台 下界之星 工作台
铁块   黑曜石 铁块
```

产物 1 个复制台。方块硬度 5 / 抗爆 6 / 铁镐 / 发光 7，六面不同贴图，正面朝向放置者。

**两版贴图方案不同**（`贴图包\variants\` 提供两套）：

| 版本 | 方案 | 侧面 |
|---|---|---|
| 1.12.2 | 星核祭坛（宝石与鎏金） | 左右分纹 `side_left` / `side_right` |
| 1.20.1 | 秘银机匣（冷钢与星紫） | 单侧共用 `side` |

## 用法

1. 放下方块，右键打开界面（铁砧式）。
2. 左槽放样机（**不消耗**），右槽会在你点击前显示**灰色预览**。
3. 中间箭头按钮：绿色数字 = 需要的经验等级；经验不够变红且不可点；右槽有货时点击只给反馈不复制。
4. 点箭头 → 扣等级（65→35、35→5，等级条内进度保留）、右槽产出、注水声 + 淡宝蓝粒子。
5. 关界面时左右槽物品退回背包，背包满则丢脚下。Shift+左键可在背包与左槽之间搬运。

## 配置

| 版本 | 配置文件 | 默认值 |
|---|---|---|
| 1.12.2 | `config/replicatortable.cfg` | 30 级/次，涨价关闭 |
| 1.20.1 | `config/replicatortable-common.toml` | 同上 |

键名一致：`costLevels`、`escalationEnabled`、`escalationMode`（strict/full/item）、`escalationStep`、`escalationCap`、`maxCopiesPerItem`、`blacklist`、`enableSounds`、`enableParticles`、`enableGhostPreview`、`logConfigOnStart`。
启动时会把这些项连同作用打印到日志。

## 变更（0.1.2）

- 采用 MIT 许可证，`LICENSE.txt` 随 jar 分发
- 新增 512×512 图标（`icon.png` 随 jar 分发）与 1200×400 发布头图（见 `branding/`）
- `mods.toml` 的 `license` 由 `All Rights Reserved` 改为 `MIT`，补 `logoFile`；`mcmod.info` 补 `logoFile`
- 1.12.2 的 `MANIFEST.MF` 补 Specification / Implementation 字段
- 移除 GUI 残留调试日志
- 生成 `SHA256SUMS.txt`，仓库根补齐 `README.md` / `CHANGELOG.md`

## 变更（0.1.1）

- 贴图改为双方案：**1.12.2 = 星核祭坛**（左右分纹），**1.20.1 = 秘银机匣**（单侧共用）
- 修正 blockstate 模型路径（1.12.2 不带 `block/`、1.20.1 带 `block/`，两版规则相反）
- JEI 信息页精简为一行

## 已验证（实机）

- 放置不闪退；六面贴图 / 朝向正确
- GUI 对齐（底图为 256×256 图集，槽位按原版 -1 规则）
- 灰影、tooltip 层级、Shift 搬运、关界面退货
- 30 级扣经验、注水/倒水音效、淡宝蓝粒子
- 复制品 NBT 完整（拔刀剑 `bladeState` 逐字段一致）

## 已知事项

- 1.12.2 + OptiFine 在**独占全屏**下 Alt+Tab 可能卡渲染线程（原版行为 + OptiFine 已知问题）；建议 `fullscreen:false` 或关掉 `pauseOnLostFocus`。
- 涨价功能默认关闭；`strict` 模式按 `item` 计价、按完整 NBT 计次，改 NBT 绕不过价格。
- 复制品可以再当样机（1 个 + 30 级 = 继续复制），这是设计本身。

## 构建

| 版本 | 方式 |
|---|---|
| 1.12.2 | `1.12.2\build.ps1`（javac + SpecialSource MCP→SRG，全离线） |
| 1.20.1 | `1.20.1` 下 `gradle build`（ForgeGradle 6 + JDK 17） |

设计文档见 `SPEC.md`（含配方映射、GUI 像素规范、SRG 重映射踩坑记录）。
