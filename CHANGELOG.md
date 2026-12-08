# Changelog

本项目遵循 [语义化版本](https://semver.org/lang/zh-CN/)。

## 0.1.2

### Added

- 项目采用 MIT 许可证，`LICENSE.txt` 随 jar 分发
- 512×512 项目图标（`icon.png`，随 jar 分发）与 1200×400 发布头图
- 仓库根补齐 `README.md`、`CHANGELOG.md`、`SHA256SUMS.txt`
- 1.12.2 的 `MANIFEST.MF` 补充 Specification / Implementation 版本字段

### Changed

- `mods.toml` 的 `license` 从 `All Rights Reserved` 改为 `MIT`，并补 `logoFile`
- `mcmod.info` 补 `logoFile`

### Removed

- 移除 1.12.2 GUI 打开时残留的调试日志（`[gui] display=...`）

## 0.1.1

### Added

- 方块贴图双方案：1.12.2 使用「星核祭坛」（左右分纹），1.20.1 使用「秘银机匣」（单侧共用）
- 贴图包独立打包，含生成脚本、预览图与双方案说明

### Changed

- JEI 信息页精简为一行

### Fixed

- 修正 blockstate 模型路径：1.12.2 不带 `block/`、1.20.1 必须带 `block/`（两版规则相反）

## 0.1.0

### Added

- 复制台方块：六面独立贴图、水平朝向（正面朝向放置者）
- 铁砧式界面：左槽样机、右槽灰色预览、箭头按钮、成本显示、自绘 tooltip
- 30 级经验消耗（纯等级减法，保留等级条进度）
- 复制结果与样机 NBT 完全一致（`ItemStack.copy()` 语义）
- Shift+左键搬运、关界面退回物品
- 注水/倒水音效、淡宝蓝粒子
- 11 项配置（价格、涨价、次数上限、黑名单、声光开关、启动日志）
- JEI 信息页
- 同时支持 Minecraft 1.12.2（Forge 14.23.5.2860）与 1.20.1（Forge 47.4.29）
