# 复制台 · ReplicatorTable

[![build](https://github.com/NikoTang496/ReplicatorTable/actions/workflows/build.yml/badge.svg)](https://github.com/NikoTang496/ReplicatorTable/actions/workflows/build.yml)

仓库：<https://github.com/NikoTang496/ReplicatorTable>　问题反馈：[Issues](https://github.com/NikoTang496/ReplicatorTable/issues)

一个单件复制的工作方块：把已经拿到的物品放进台子，消耗经验，得到一件**完全相同**的复制品（NBT、耐久、附魔、自定义名称完整保留）。

为「同一件物品要反复刷取」的场景准备——典型是拔刀剑这类收集向模组：一把基础刀要继续合成多把，全收集就得把同一把刀刷好几遍。

## 支持版本

| Minecraft | 加载器 | Mod 版本 | 贴图方案 |
|---|---|---|---|
| 1.12.2 | Forge 14.23.5.2860 | 0.1.2 | 星核祭坛（左右分纹） |
| 1.20.1 | Forge 47.4.29 | 0.1.2 | 秘银机匣（单侧共用） |

## 安装

把对应版本的 jar 放进 `mods/` 目录即可。JEI 为可选依赖（装了能看到配方与功能说明）。

## 用法

1. 放下复制台，右键打开界面。
2. 左槽放样机（不消耗），右槽显示灰色预览。
3. 点击中间箭头，支付 30 级经验，取走复制品。
4. 关界面时槽内物品退回背包；Shift+左键可在背包与左槽之间搬运。

## 配方

```text
钻石    钻石    钻石
工作台  下界之星  工作台
铁块    黑曜石   铁块
```

## 配置

| 版本 | 文件 |
|---|---|
| 1.12.2 | `config/replicatortable.cfg` |
| 1.20.1 | `config/replicatortable-common.toml` |

主要项：`costLevels`（默认 30）、`escalationEnabled`（默认关闭）、`escalationMode`、`escalationStep`、`escalationCap`、`maxCopiesPerItem`、`blacklist`、`enableSounds`、`enableParticles`、`enableGhostPreview`、`logConfigOnStart`。启动时会把配置位置与每项作用打印到日志。

## 构建

| 版本 | 方式 |
|---|---|
| 1.12.2 | `1.12.2/build.ps1`（javac + SpecialSource，MCP→SRG 重映射，离线可跑） |
| 1.20.1 | `1.20.1` 下 `gradle build`（ForgeGradle 6 + JDK 17） |

两版资源共用同一套贴图/模型/方块状态蓝图，差异见 `SPEC.md`；构建细节与 1.12.2 离线链的原因见 `docs/BUILD.md`。

## 已知事项

- 1.12.2 独占全屏 + OptiFine 下 Alt+Tab 可能卡渲染线程（原版行为 + OptiFine 已知问题），建议窗口模式或关闭 `pauseOnLostFocus`。
- 涨价与复制次数上限默认关闭，需要时在配置文件里开启。

## 许可证

MIT，见 [LICENSE](LICENSE)。

## 目录

```
1.12.2/     Forge 1.12.2 工程
1.20.1/     Forge 1.20.1 工程
贴图包/      方块贴图套件（含双方案 variants 与生成脚本）
release/    交付物、发布素材、发布准备分析
SPEC.md     设计规格与实装记录
```
