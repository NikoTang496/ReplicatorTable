# 构建说明

两个版本的工程放在同一仓库的两个目录里，构建方式不同。

## 1.20.1（Forge 47.4.29）

标准 ForgeGradle 6 工程，CI 会自动构建。

```bash
cd 1.20.1
gradle build --no-daemon
# 产物：build/libs/ReplicatorTable-1.20.1-<version>.jar
```

要求：JDK 17、Gradle 8.7（`build.gradle` 里用 `mappings channel: 'official', version: '1.20.1'`）。

> 若 `maven.minecraftforge.net` 很慢，可先手动把
> `forge-1.20.1-47.4.29-userdev.jar`、`mcp_config-1.20.1-*.zip`、`client-1.20.1-*-srg.jar`
> 预热到 `~/.gradle/caches/forge_gradle/maven_downloader/` 对应坐标目录。

## 1.12.2（Forge 14.23.5.2860）

这套工程用的是**离线 javac + SpecialSource 重映射**，没有走 Gradle，原因见下：

1. 1.12.2 的 MCP 环境由 MDK 生成，本项目在本地保留了一份
   `client-compat-mcp.jar`（MCP 命名、已带 Forge 补丁）+ `forge-mcp2.jar`；
2. 代码按 MCP 名写，编译后用 `mcp2srg.srg` 把引用改写成 SRG 名，运行时才能对上；
3. 继承成员（`EntityLivingBase.getHorizontalFacing`、`BlockPos.getX` 等）在映射表里没有 owner 别名，
   需要在 `lib/extra.srg` 里补，否则运行时会 `NoSuchMethodError`。

```powershell
powershell -ExecutionPolicy Bypass -File 1.12.2/build.ps1 `
  -Jdk      "C:\path\to\jdk8\bin" `
  -McpJar   "C:\path\to\client-compat-mcp.jar" `
  -ForgeJar "C:\path\to\forge-mcp2.jar" `
  -SrgDir   "C:\path\to\srg-dir" `
  -JeiJar   "C:\path\to\1.12.2-jei_4.13.1.225.jar"
# 产物：1.12.2/dist/ReplicatorTable-1.12.2-<version>.jar
```

参数也可用环境变量给：`MC_JDK8`、`MC_MCP_JAR`、`MC_FORGE_JAR`、`MC_SRG_DIR`、`MC_JEI_JAR`、`MC_LOG4J_JAR`、`MC_GUAVA_JAR`。

- `-SrgDir` 需要包含：`mcp2srg.srg`、`SpecialSource-1.11.0-shaded.jar`、`client-srg.jar`、`forge-srg.jar`
- 不传 `-JeiJar` 且找不到 JEI 时，脚本会自动跳过 `jei` 包的源码（jar 里就没有信息页），不会中断构建
- 版本号默认从 `ReplicatorTableMod.VERSION` 读取，也可用 `-Version 1.2.3` 覆盖
- `jdk8` 与 MCP jar 约 15 MB，未入库；这些是 MCP 环境产物，可从本机 Forge 1.12.2 安装 + MDK 生成，或向仓库作者索取

### 为什么没上 CI

这套链依赖本地预置的 MCP/Forge jar（共约 15 MB，不适合入库）。如果要改成 CI 可构建，
可以给 1.12.2 单独写一份 ForgeGradle 2.3 + Gradle 4.10 的 `build.gradle`，让 FG 自动完成
deobf/重映射；目前尚未迁移。

## 打包检查清单

- `mods.toml` / `mcmod.info` 里的 `version` 与文件名一致
- `icon.png`、`LICENSE.txt` 在 jar 根目录
- `blockstate` 的模型路径：1.12.2 不带 `block/`，1.20.1 必须带
- 装进客户端跑一遍：放置、开界面、复制、Shift 搬运、关界面退货