[中文](README.md) | [English](README.en.md)

# Sheep Mod Loader

[![持续集成](https://github.com/sheep-loader/sheep-loader/actions/workflows/ci.yml/badge.svg)](https://github.com/sheep-loader/sheep-loader/actions/workflows/ci.yml)
[![发布版本](https://img.shields.io/github/v/release/sheep-loader/sheep-loader)](https://github.com/sheep-loader/sheep-loader/releases/latest)
[![许可证](https://img.shields.io/badge/license-GPL--3.0--or--later%20%7C%20Sheep%20Authorized-blue)](LICENSE)

《文明时代 3》PC 端模组加载器（当前版本 **1.0.0**，首个 1.0 正式版）。

支持 Mixin/ASM 字节码、数据/资源/语言覆盖、声明式规则、JavaScript 脚本、代码模组与 Scene2D 自定义界面；安装后只新增 `sheep-mod/`，不改原版游戏文件。加载器通过 `sheep-mod/.sheep/bin/` 下的脚本启动，原版 Steam 启动入口保持原样。

- **下载**：[GitHub 发布版本](https://github.com/sheep-loader/sheep-loader/releases/latest) 提供安装包、源码包及对应 `.sha256` 校验文件；本地 `release/` 仅用于开发打包，不提交到 git。
- **模组目录**：`sheep-mod/`
- **支持平台**：Windows；Linux 默认使用原生 Java 启动 `game.jar` / `aoh3.exe`，传入 `-wine` 可回退到 Wine
- **许可证**：GPL-3.0-or-later 或经书面授权的闭源许可（见文末）
- **实机验证**：0.9.3 基线已由作者本人与多名受邀测试者完成长时间实机运行验证，未发现问题；1.0.0 版本变更见 [docs/CHANGELOG.md](docs/CHANGELOG.md)，验证记录见 [docs/TESTING.md](docs/TESTING.md)。

## 主要特性

- **Mixin / ASM**：任意模组可直接使用 `@Mixin/@Inject/@Redirect/...` 修改游戏字节码；核心 Hook 覆盖生命周期、外交、建造、招兵、军队、战斗、围城、事件、AI 等 22 个目标类 / 67 条 Hook。
- **Fabric 风格模组格式**：`mod.json` 采用 `schemaVersion: 3`（不再兼容旧版 `schemaVersion: 2`），支持 `depends`/`recommends`/`suggests`/`breaks`/`conflicts`/`provides`、`entrypoints`、按平台筛选的 `mixins`、`jars` 嵌套 JAR 与 `custom.sheep`；不再按游戏构建版本过滤模组。
- **数据与语言覆盖**：整文件覆盖、JSON 补丁（`set/remove/merge/append`）与 `lang/*.properties` 按 key 合并，支持多模组叠加与加载顺序。
- **sheep-api**：事件总线、文明/省份/军队/外交/经济访问、动作 API、内容查询、`Raw` 逃生口、Scene2D 界面、原版菜单桥接、中文字体、每模组配置与资源读取。
- **脚本与规则**：Nashorn JavaScript 脚本、声明式 JSON 规则、脚本沙箱与配额。
- **模组管理器**：游戏内按 `F10` 打开，可启用/停用/排序模组、筛选日志、自检、热重载数据与脚本（`SHEEP_DEV=1` 下按 `F11`/`F12`）。
- **安装与诊断**：安装/升级/回滚/卸载、`doctor`、`preflight`、`report`、安全模式、启动失败自动恢复、模组签名与更新检查。

更多技术实现见 [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)。

## 支持的游戏版本

| 构建 | 游戏文件 | 适配器 |
|---|---|---|
| 2024-10-21 | `aoh3.exe` | `aoh3-win32-20241021` |
| 2024-10-25 | `aoh3.exe` | `aoh3-win32-20241025` |
| 2026-12-19（Steam） | `game.jar` + `jre/` | `aoh3-win32-20261219` |

安装器会自动识别 `game.jar`（优先）或 `aoh3.exe`；其他版本会尝试自动生成适配器，必需 Hook 缺失则拒绝安装。精确 SHA-256 与完整说明见 [docs/USAGE.md](docs/USAGE.md)。

## 快速开始

从 [发布版本](https://github.com/sheep-loader/sheep-loader/releases/latest) 下载最新 `sheep-loader-<version>-windows-linux.zip` 与 `.sha256`，校验后再按对应平台安装。发布由 `.github/workflows/release.yml` 在 `v*` 标签或手动触发时自动构建、测试并上传。

### Windows

1. 解压发布包，把整个目录放到任意位置。
2. 安装到游戏目录：

   ```bat
   install.bat "D:\SteamLibrary\steamapps\common\Age of History 3"
   ```

   也可以把发布包放到游戏目录内（与 `aoh3.exe` 或 Steam `game.jar` 同级）后双击 `install.bat`。

3. 启动游戏：

   ```bat
   sheep-mod\.sheep\bin\sheep-play.bat
   ```

常用脚本都在 `sheep-mod\.sheep\bin\`：

| 脚本 | 用途 |
|---|---|
| `sheep-play.bat` | 正常启动（无控制台） |
| `sheep-play-debug.bat` | 调试启动（显示控制台/日志） |
| `sheep-doctor.bat` | 检查安装与模组状态 |
| `sheep-safe-mode.bat` | 安全模式：禁用全部模组排查崩溃 |
| `sheep-manager.bat` | 图形管理器（安装/更新、模组、日志、检查） |

也可以直接双击发布包里的 `sheep-installer.jar` 打开图形管理器（GTK/libadwaita 风格界面，支持浅色/深色主题；可用 `SHEEP_THEME=light|dark` 指定初始主题）。

### Linux（默认原生 Java / `-wine` 回退 Wine）

```bash
chmod +x install.sh uninstall.sh
./install.sh "/path/to/Age of History 3"
"/path/to/Age of History 3/sheep-mod/.sheep/bin/sheep-play.sh"
# 仅在需要回退到 Wine + 游戏自带 Windows JRE 时：
"/path/to/Age of History 3/sheep-mod/.sheep/bin/sheep-play.sh" -wine
```

Linux 默认使用系统 Java 8+ 直接运行 `game.jar` 或 `aoh3.exe`（两者都是带 `DesktopLauncher` 的 fat jar，内含 Linux 原生库）；可用 `SHEEP_JAVA`、`SHEEP_JAVA_HOME` 或 `JAVA_HOME` 指定 Java。需要 X11/XWayland；传入 `-wine`（或 `--wine`）才会使用 Wine、`winepath` 与游戏自带 Windows JRE。Steam 的“开始游戏”仍启动原版，带模组请使用 `sheep-play`。详细环境变量与命令见 [docs/USAGE.md](docs/USAGE.md)。

### 默认安装内容

安装器只会安装加载器本体、适配器和 `sheep-api.jar`，不会安装或启用任何示例/测试模组：

```text
sheep-mod/
├─ sheep-api.jar      # sheep.api（必需）
└─ .sheep/            # 加载器、适配器、运行库、日志、启动脚本
```

模组放入 `sheep-mod/` 即可：含 `mod.json` 的文件夹，或文件名以 `.jar` 结尾的 JAR。格式见 [docs/MOD_FORMAT.md](docs/MOD_FORMAT.md)。

## 游戏内使用

- 按 **F10**，或点击主菜单左下角 `Sheep` 工具栏 → **模组管理器**，打开模组管理器：查看模组、启用/停用/调整加载顺序（下次启动生效）、筛选日志、自检、重新加载数据/脚本。
- 启动失败时先用 `sheep-safe-mode`；确认冲突后可设置 `SHEEP_DISABLE_MODS=mod.a,mod.b` 临时禁用指定模组。
- 日志位于 `sheep-mod/.sheep/logs/latest.log`，未捕获异常/控制台输出位于 `game-output.log`。
- 生成诊断包：

  ```bash
  java -jar sheep-installer.jar report --game-dir "<游戏目录>" --output sheep-report.zip
  ```

- 更新检查默认不联网；配置更新源后可用 `check-update` 检查更新，`versionCode` 为单调递增数值代号（当前 `1000`），数值更大即视为更新版本。

完整命令行、更新源、回滚、便携启动、模组安装/签名与故障排查见 [docs/USAGE.md](docs/USAGE.md)。

## 文档

完整文档索引见 [docs/README.md](docs/README.md)。

| 文档 | 内容 |
|---|---|
| [docs/USAGE.md](docs/USAGE.md) | 安装、启动、命令行、更新检查、模组开发/分发、故障排查 |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | 实现范围、架构、平台边界、已知限制 |
| [docs/BUILDING.md](docs/BUILDING.md) | 从源码构建、模块、`runtime-libs/`、发布包校验 |
| [docs/API.md](docs/API.md) / [docs/API_COOKBOOK.md](docs/API_COOKBOOK.md) | API 参考 / 常见代码示例 |
| [docs/API_STABILITY.md](docs/API_STABILITY.md) | API 冻结声明、`schemaVersion: 3` 与 `depends` 兼容写法、迁移对照 |
| [docs/MOD_FORMAT.md](docs/MOD_FORMAT.md) | 模组目录/JAR、`schemaVersion: 3` 的 `mod.json`、依赖/别名/冲突、嵌套 JAR 与排序 |
| [docs/PATCH_FORMAT.md](docs/PATCH_FORMAT.md) | 数据覆盖与 JSON 补丁 |
| [docs/LANGUAGE_FORMAT.md](docs/LANGUAGE_FORMAT.md) | 语言覆盖格式 |
| [docs/RULES.md](docs/RULES.md) / [docs/SCRIPTING.md](docs/SCRIPTING.md) | 声明式规则 / JavaScript 脚本模组 |
| [docs/PLATFORMS.md](docs/PLATFORMS.md) | PC / Android 平台能力矩阵 |
| [docs/TESTING.md](docs/TESTING.md) | 1.0 验收清单与历史验证记录 |
| [docs/CHANGELOG.md](docs/CHANGELOG.md) | 更新日志与详细版本记录 |
| [docs/THIRD_PARTY.md](docs/THIRD_PARTY.md) | 第三方运行库与许可证 |
| [CONTRIBUTING.md](CONTRIBUTING.md) | 贡献与核心改动通知要求 |
| [CLA.md](CLA.md) | 贡献者许可协议（贡献可用于双许可/闭源授权） |
| [SECURITY.md](SECURITY.md) / [SUPPORT.md](SUPPORT.md) / [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) | 安全漏洞报告 / 支持渠道 / 行为准则 |

源码仓库还包含离线 API 函数表 `site/sheep-api/index.html`（由 `scripts/generate-api-html.py` 生成）。

## 许可证

版权所有（C）2026 sheep_mc（GitHub：@sheep-mc；版权持有人）。

本项目采用**双重许可证**，使用者可任选其一，但闭源选项必须事先取得版权持有人书面授权：

1. **GPL-3.0-or-later**：完整条款见 [LICENSE](LICENSE)。
2. **Sheep Authorized Closed-Source License**：完整条款见 [LICENSE-CLOSED-SOURCE.md](LICENSE-CLOSED-SOURCE.md)；需事前书面授权、保留版权与署名，授权不自动传给下游；未获授权必须按 GPL-3.0-or-later 开源。

贡献者提交的代码、文档、脚本、适配器、示例、测试等贡献适用 [CLA.md](CLA.md)：贡献者保留其贡献版权，同时授权版权持有人按上述双许可证（含 Sheep Authorized Closed-Source License 闭源授权及再许可）使用、修改和分发；不接受 CLA 的贡献请勿提交。

第三方运行库（SpongePowered Mixin、ASM）与编译期依赖 libGDX 遵循各自许可证，详见 [docs/THIRD_PARTY.md](docs/THIRD_PARTY.md)。
