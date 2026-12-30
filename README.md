# Sheep Mod Loader

[![CI](https://github.com/sheep-loader/sheep-loader/actions/workflows/ci.yml/badge.svg)](https://github.com/sheep-loader/sheep-loader/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/sheep-loader/sheep-loader)](https://github.com/sheep-loader/sheep-loader/releases/latest)
[![License](https://img.shields.io/badge/license-GPL--3.0--or--later%20%7C%20Sheep%20Authorized-blue)](LICENSE)

《文明时代 3 / Age of History 3》PC 端 Mod 加载器（当前版本 **0.9.6**）。

支持 Mixin/ASM 字节码、数据/资源/语言覆盖、声明式规则、JavaScript 脚本、代码 Mod 与 Scene2D 自定义 UI；安装后只新增 `sheep-mod/`，不改原版游戏文件。加载器通过 `sheep-mod/.sheep/bin/` 下的脚本启动，原版 Steam 启动入口保持原样。

- **下载**：[GitHub Releases](https://github.com/sheep-loader/sheep-loader/releases/latest) 提供安装包、源码包及对应 `.sha256` 校验文件；本地 `release/` 仅用于开发打包，不提交到 git。
- **Mod 目录**：`sheep-mod/`
- **支持平台**：Windows；Linux 通过 Wine 运行
- **许可证**：GPL-3.0-or-later 或经书面授权的闭源许可（见文末）
- **实机验证**：0.9.3 基线已由作者本人与多名受邀测试者完成长时间实机运行验证，未发现问题；0.9.6 版本变更见 [docs/CHANGELOG.md](docs/CHANGELOG.md)，验证记录见 [docs/TESTING.md](docs/TESTING.md)。

## 主要特性

- **Mixin / ASM**：任意 Mod 可直接使用 `@Mixin/@Inject/@Redirect/...` 修改游戏字节码；核心 Hook 覆盖生命周期、外交、建造、招兵、军队、战斗、围城、事件、AI 等 22 个目标类 / 67 条 Hook。
- **Fabric 风格 Mod 格式**：`mod.json` 采用 `schemaVersion: 3`（硬切旧 schema 2），支持 `depends`/`recommends`/`suggests`/`breaks`/`conflicts`/`provides`、`entrypoints`、按平台筛选的 `mixins`、`jars` 嵌套 JAR 与 `custom.sheep`；不再按游戏构建版本过滤 Mod。
- **数据与语言覆盖**：整文件覆盖、JSON 补丁（`set/remove/merge/append`）与 `lang/*.properties` 按 key 合并，支持多 Mod 叠加与加载顺序。
- **sheep-api**：事件总线、文明/省份/军队/外交/经济访问、动作 API、内容查询、`Raw` 逃生口、Scene2D UI、原版菜单桥接、中文字体、每 Mod 配置与资源读取。
- **脚本与规则**：Nashorn JavaScript 脚本、声明式 JSON 规则、脚本沙箱与配额。
- **Mod Manager**：游戏内 `F10` 打开，可启停/排序 Mod、筛选日志、Self-Test、热重载 Data/Scripts（`SHEEP_DEV=1` 下 `F11`/`F12`）。
- **安装与诊断**：安装/升级/回滚/卸载、`doctor`、`preflight`、`report`、安全模式、启动失败自动恢复、Mod 签名与更新检查。

更多技术实现见 [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)。

## 支持的游戏版本

| 构建 | 游戏文件 | 适配器 |
|---|---|---|
| 2024-10-21 | `aoh3.exe` | `aoh3-win32-20241021` |
| 2024-10-25 | `aoh3.exe` | `aoh3-win32-20241025` |
| 2026-12-19（Steam） | `game.jar` + `jre/` | `aoh3-win32-20261219` |

安装器会自动识别 `game.jar`（优先）或 `aoh3.exe`；其他版本会尝试自动生成适配器，必需 Hook 缺失则拒绝安装。精确 SHA-256 与完整说明见 [docs/USAGE.md](docs/USAGE.md)。

## 快速开始

从 [Releases](https://github.com/sheep-loader/sheep-loader/releases/latest) 下载最新 `sheep-loader-<version>-windows-linux.zip` 与 `.sha256`，校验后再按对应平台安装。发布由 `.github/workflows/release.yml` 在 `v*` tag 或手动触发时自动构建、测试并上传。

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
| `sheep-doctor.bat` | 体检安装与 Mod 状态 |
| `sheep-safe-mode.bat` | 安全模式：禁用全部 Mod 排查崩溃 |
| `sheep-manager.bat` | 图形管理器（安装/更新、Mod、日志、体检） |

也可以直接双击发布包里的 `sheep-installer.jar` 打开图形管理器。

### Linux（Wine）

```bash
chmod +x install.sh uninstall.sh
./install.sh "/path/to/Age of History 3"
"/path/to/Age of History 3/sheep-mod/.sheep/bin/sheep-play.sh"
```

需要 Wine、`winepath` 与 X11/XWayland；Steam 的“开始游戏”仍启动原版，带 Mod 请使用 `sheep-play`。详细环境变量与命令见 [docs/USAGE.md](docs/USAGE.md)。

### 默认安装内容

安装器只会安装加载器本体、适配器和 `sheep-api.jar`，不会安装或启用任何示例/测试 Mod：

```text
sheep-mod/
├─ sheep-api.jar      # sheep.api（必需）
└─ .sheep/            # 加载器、适配器、运行库、日志、启动脚本
```

Mod 放入 `sheep-mod/` 即可：含 `mod.json` 的文件夹，或文件名以 `.jar` 结尾的 JAR。格式见 [docs/MOD_FORMAT.md](docs/MOD_FORMAT.md)。

## 游戏内使用

- 按 **F10**，或点击主菜单左下角 `Sheep` 工具栏 → **Mod Manager**，打开 Mod 管理器：查看 Mod、启停/调整加载顺序（下次启动生效）、筛选日志、Self-Test、Reload Data/Scripts。
- 启动失败时先用 `sheep-safe-mode`；确认冲突后可设置 `SHEEP_DISABLE_MODS=mod.a,mod.b` 临时禁用指定 Mod。
- 日志位于 `sheep-mod/.sheep/logs/latest.log`，未捕获异常/控制台输出位于 `game-output.log`。
- 生成诊断包：

  ```bash
  java -jar sheep-installer.jar report --game-dir "<游戏目录>" --output sheep-report.zip
  ```

- 更新检查默认不联网；配置更新源后可用 `check-update` 检查更新，`versionCode` 为单调递增数值代号（当前 `906`），数值更大即视为更新版本。

完整命令行、更新源、回滚、便携启动、Mod 安装/签名与故障排查见 [docs/USAGE.md](docs/USAGE.md)。

## 文档

完整文档索引见 [docs/README.md](docs/README.md)。

| 文档 | 内容 |
|---|---|
| [docs/USAGE.md](docs/USAGE.md) | 安装、启动、命令行、更新检查、Mod 开发/分发、故障排查 |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | 实现范围、架构、平台边界、已知限制 |
| [docs/BUILDING.md](docs/BUILDING.md) | 从源码构建、模块、`runtime-libs/`、发布包校验 |
| [docs/API.md](docs/API.md) / [docs/API_COOKBOOK.md](docs/API_COOKBOOK.md) | API 参考 / 常见代码示例 |
| [docs/API_STABILITY.md](docs/API_STABILITY.md) | API 冻结声明、`schemaVersion: 3` 与 `depends` 兼容写法、迁移对照 |
| [docs/MOD_FORMAT.md](docs/MOD_FORMAT.md) | Mod 目录/JAR、`schemaVersion: 3` 的 `mod.json`、依赖/别名/冲突、嵌套 JAR 与排序 |
| [docs/PATCH_FORMAT.md](docs/PATCH_FORMAT.md) | 数据覆盖与 JSON 补丁 |
| [docs/LANGUAGE_FORMAT.md](docs/LANGUAGE_FORMAT.md) | 语言覆盖格式 |
| [docs/RULES.md](docs/RULES.md) / [docs/SCRIPTING.md](docs/SCRIPTING.md) | 声明式规则 / JavaScript 脚本 Mod |
| [docs/PLATFORMS.md](docs/PLATFORMS.md) | PC / Android 平台能力矩阵 |
| [docs/TESTING.md](docs/TESTING.md) | 1.0 验收清单与历史验证记录 |
| [docs/CHANGELOG.md](docs/CHANGELOG.md) | 更新日志与详细版本记录 |
| [docs/THIRD_PARTY.md](docs/THIRD_PARTY.md) | 第三方运行库与许可证 |
| [CONTRIBUTING.md](https://github.com/sheep-loader/sheep-loader/blob/main/CONTRIBUTING.md) | 贡献与核心改动通知要求 |
| [CLA.md](https://github.com/sheep-loader/sheep-loader/blob/main/CLA.md) | 贡献者许可协议（贡献可用于双许可/闭源授权） |
| [SECURITY.md](https://github.com/sheep-loader/sheep-loader/blob/main/SECURITY.md) / [SUPPORT.md](https://github.com/sheep-loader/sheep-loader/blob/main/SUPPORT.md) / [CODE_OF_CONDUCT.md](https://github.com/sheep-loader/sheep-loader/blob/main/CODE_OF_CONDUCT.md) | 安全漏洞报告 / 支持渠道 / 行为准则 |

源码仓库还包含离线 API 函数表 `site/sheep-api/index.html`（由 `scripts/generate-api-html.py` 生成）。

## 许可证

Copyright (C) 2026 sheep_mc（GitHub: @sheep-mc；版权持有人）。

本项目采用**双重许可证**，使用者可任选其一，但闭源选项必须事先取得版权持有人书面授权：

1. **GPL-3.0-or-later**：完整条款见 [LICENSE](LICENSE)。
2. **Sheep Authorized Closed-Source License**：完整条款见 [LICENSE-CLOSED-SOURCE.md](LICENSE-CLOSED-SOURCE.md)；需事前书面授权、保留版权与署名，授权不自动传给下游；未获授权必须按 GPL-3.0-or-later 开源。

贡献者提交的代码、文档、脚本、适配器、示例、测试等贡献适用 [CLA.md](https://github.com/sheep-loader/sheep-loader/blob/main/CLA.md)：贡献者保留其贡献版权，同时授权版权持有人按上述双许可证（含 Sheep Authorized Closed-Source License 闭源授权及再许可）使用、修改和分发；不接受 CLA 的贡献请勿提交。

第三方运行库（SpongePowered Mixin、ASM）与编译期依赖 libGDX 遵循各自许可证，详见 [docs/THIRD_PARTY.md](docs/THIRD_PARTY.md)。
