[中文](README.md) | [English](README.en.md)

# Sheep Mod Loader

[![CI](https://github.com/sheep-loader/sheep-loader/actions/workflows/ci.yml/badge.svg)](https://github.com/sheep-loader/sheep-loader/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/sheep-loader/sheep-loader)](https://github.com/sheep-loader/sheep-loader/releases/latest)
[![License](https://img.shields.io/badge/license-GPL--3.0--or--later%20%7C%20Sheep%20Authorized-blue)](LICENSE)

A PC mod loader for *Age of History 3* (current version **1.0.0**, the first stable 1.0 release).

Supports Mixin/ASM bytecode, data/resource/language overrides, declarative rules, JavaScript scripts, code mods, and custom Scene2D UI. After installation it only adds `sheep-mod/` and does not modify original game files. The loader starts through scripts under `sheep-mod/.sheep/bin/`, while the original Steam launch entry remains unchanged.

- **Download**: [GitHub Releases](https://github.com/sheep-loader/sheep-loader/releases/latest) provides installer packages, source archives, and matching `.sha256` checksum files; the local `release/` directory is only for development packaging and is not committed to git.
- **Mod directory**: `sheep-mod/`
- **Supported platforms**: Windows; Linux uses native Java by default for `game.jar` / `aoh3.exe`, with `-wine` to fall back to Wine
- **License**: GPL-3.0-or-later or a closed-source license with written authorization (see the end of this document)
- **Live-game verification**: The 0.9.3 baseline has been verified by the author and multiple invited testers through long live-game sessions without issues; for 1.0.0 changes see [docs/CHANGELOG.en.md](docs/CHANGELOG.en.md), and for verification records see [docs/TESTING.en.md](docs/TESTING.en.md).

## Key Features

- **Mixin / ASM**: Any mod can directly use `@Mixin/@Inject/@Redirect/...` to modify game bytecode; core hooks cover 22 target classes / 67 hooks across lifecycle, diplomacy, construction, recruitment, armies, combat, sieges, events, AI, and more.
- **Fabric-style mod format**: `mod.json` uses `schemaVersion: 3` (a clean break from old schema 2) and supports `depends`/`recommends`/`suggests`/`breaks`/`conflicts`/`provides`, `entrypoints`, platform-filtered `mixins`, `jars` nested JARs, and `custom.sheep`; mods are no longer filtered by game build version.
- **Data and language overrides**: Whole-file overrides, JSON patches (`set/remove/merge/append`), and key-based merging of `lang/*.properties`, with multi-mod stacking and load ordering.
- **sheep-api**: Event bus, civilization/province/army/diplomacy/economy access, action API, content queries, a `Raw` escape hatch, Scene2D UI, vanilla menu bridges, Chinese font support, per-mod configuration, and resource reading.
- **Scripts and rules**: Nashorn JavaScript scripts, declarative JSON rules, script sandbox, and quotas.
- **Mod Manager**: Open in game with `F10`; enable/disable/order mods, filter logs, run Self-Test, and hot-reload Data/Scripts (`F11`/`F12` when `SHEEP_DEV=1`).
- **Installation and diagnostics**: Install/upgrade/rollback/uninstall, `doctor`, `preflight`, `report`, safe mode, automatic recovery after failed launches, mod signing, and update checks.

For more implementation details, see [docs/ARCHITECTURE.en.md](docs/ARCHITECTURE.en.md).

## Supported Game Versions

| Build | Game files | Adapter |
|---|---|---|
| 2024-10-21 | `aoh3.exe` | `aoh3-win32-20241021` |
| 2024-10-25 | `aoh3.exe` | `aoh3-win32-20241025` |
| 2026-12-19 (Steam) | `game.jar` + `jre/` | `aoh3-win32-20261219` |

The installer automatically detects `game.jar` (preferred) or `aoh3.exe`; for other versions it attempts to generate an adapter automatically and refuses installation if required hooks are missing. For exact SHA-256 values and full instructions, see [docs/USAGE.en.md](docs/USAGE.en.md).

## Quick Start

Download the latest `sheep-loader-<version>-windows-linux.zip` and its `.sha256` from [Releases](https://github.com/sheep-loader/sheep-loader/releases/latest), verify the checksum, and then install for your platform. Releases are built, tested, and uploaded automatically by `.github/workflows/release.yml` on `v*` tags or manual triggers.

### Windows

1. Extract the release package and place the whole directory anywhere.
2. Install into the game directory:

   ```bat
   install.bat "D:\SteamLibrary\steamapps\common\Age of History 3"
   ```

   Alternatively, place the release package inside the game directory (next to `aoh3.exe` or the Steam `game.jar`) and double-click `install.bat`.

3. Launch the game:

   ```bat
   sheep-mod\.sheep\bin\sheep-play.bat
   ```

Common scripts are located in `sheep-mod\.sheep\bin\`:

| Script | Purpose |
|---|---|
| `sheep-play.bat` | Normal launch (no console) |
| `sheep-play-debug.bat` | Debug launch (shows console/logs) |
| `sheep-doctor.bat` | Check installation and mod status |
| `sheep-safe-mode.bat` | Safe mode: disable all mods to troubleshoot crashes |
| `sheep-manager.bat` | Graphical manager (install/update, mods, logs, checkup) |

You can also double-click `sheep-installer.jar` in the release package to open the graphical manager (GTK/libadwaita-inspired UI with light/dark themes; set `SHEEP_THEME=light|dark` for the initial theme).

### Linux (native Java by default / `-wine` fallback)

```bash
chmod +x install.sh uninstall.sh
./install.sh "/path/to/Age of History 3"
"/path/to/Age of History 3/sheep-mod/.sheep/bin/sheep-play.sh"
# Only when falling back to Wine + the game's bundled Windows JRE:
"/path/to/Age of History 3/sheep-mod/.sheep/bin/sheep-play.sh" -wine
```

Linux uses system Java 8+ by default to run `game.jar` or `aoh3.exe` (both are fat jars with `DesktopLauncher` and Linux native libraries); select the runtime with `SHEEP_JAVA`, `SHEEP_JAVA_HOME`, or `JAVA_HOME`. X11/XWayland is required. Passing `-wine` (or `--wine`) opts into Wine, `winepath`, and the game's bundled Windows JRE. Steam's "Play" still starts the vanilla game, so use `sheep-play` for modded play. For detailed environment variables and commands, see [docs/USAGE.en.md](docs/USAGE.en.md).

### Default Installation Contents

The installer only installs the loader itself, adapters, and `sheep-api.jar`; it does not install or enable any example/test mods:

```text
sheep-mod/
├─ sheep-api.jar      # sheep.api (required)
└─ .sheep/            # loader, adapters, runtime libraries, logs, launch scripts
```

To install a mod, place it in `sheep-mod/`: a folder containing `mod.json`, or a JAR whose filename ends with `.jar`. For the format, see [docs/MOD_FORMAT.en.md](docs/MOD_FORMAT.en.md).

## In-Game Usage

- Press **F10**, or click the `Sheep` toolbar at the lower left of the main menu → **Mod Manager**, to open Mod Manager: view mods, enable/disable/adjust load order (takes effect on next launch), filter logs, run Self-Test, and reload Data/Scripts.
- If launch fails, first try `sheep-safe-mode`; after identifying conflicts, set `SHEEP_DISABLE_MODS=mod.a,mod.b` to temporarily disable specific mods.
- Logs are at `sheep-mod/.sheep/logs/latest.log`, and uncaught exceptions/console output are in `game-output.log`.
- Generate a diagnostic bundle:

  ```bash
  java -jar sheep-installer.jar report --game-dir "<game directory>" --output sheep-report.zip
  ```

- Update checks are offline by default; after configuring an update source, use `check-update` to check for updates. `versionCode` is a monotonically increasing numeric code (currently `1000`), and a larger value is treated as a newer version.

For the full CLI, update sources, rollback, portable launch, mod installation/signing, and troubleshooting, see [docs/USAGE.en.md](docs/USAGE.en.md).

## Documentation

For the full documentation index, see [docs/README.en.md](docs/README.en.md).

| Document | Contents |
|---|---|
| [docs/USAGE.en.md](docs/USAGE.en.md) | Installation, launching, CLI, update checks, mod development/distribution, troubleshooting |
| [docs/ARCHITECTURE.en.md](docs/ARCHITECTURE.en.md) | Implementation scope, architecture, platform boundaries, known limitations |
| [docs/BUILDING.en.md](docs/BUILDING.en.md) | Building from source, modules, `runtime-libs/`, release package verification |
| [docs/API.en.md](docs/API.en.md) / [docs/API_COOKBOOK.en.md](docs/API_COOKBOOK.en.md) | API reference / common code examples |
| [docs/API_STABILITY.en.md](docs/API_STABILITY.en.md) | API freeze statement, `schemaVersion: 3` and compatible `depends` syntax, migration mapping |
| [docs/MOD_FORMAT.en.md](docs/MOD_FORMAT.en.md) | Mod directories/JARs, `schemaVersion: 3` `mod.json`, dependencies/aliases/conflicts, nested JARs, and ordering |
| [docs/PATCH_FORMAT.en.md](docs/PATCH_FORMAT.en.md) | Data overrides and JSON patches |
| [docs/LANGUAGE_FORMAT.en.md](docs/LANGUAGE_FORMAT.en.md) | Language override format |
| [docs/RULES.en.md](docs/RULES.en.md) / [docs/SCRIPTING.en.md](docs/SCRIPTING.en.md) | Declarative rules / JavaScript script mods |
| [docs/PLATFORMS.en.md](docs/PLATFORMS.en.md) | PC / Android platform capability matrix |
| [docs/TESTING.en.md](docs/TESTING.en.md) | 1.0 acceptance checklist and historical verification records |
| [docs/CHANGELOG.en.md](docs/CHANGELOG.en.md) | Changelog and detailed version history |
| [docs/THIRD_PARTY.en.md](docs/THIRD_PARTY.en.md) | Third-party runtime libraries and licenses |
| [CONTRIBUTING.en.md](CONTRIBUTING.en.md) | Contribution rules and core-change notification requirements |
| [CLA.en.md](CLA.en.md) | Contributor License Agreement (contributions may be used for dual/closed-source licensing) |
| [SECURITY.en.md](SECURITY.en.md) / [SUPPORT.en.md](SUPPORT.en.md) / [CODE_OF_CONDUCT.en.md](CODE_OF_CONDUCT.en.md) | Security vulnerability reporting / support channels / code of conduct |

The source repository also includes an offline API function table at `site/sheep-api/index.html` (generated by `scripts/generate-api-html.py`).

## License

Copyright (C) 2026 sheep_mc (GitHub: @sheep-mc; copyright holder).

This project is **dual-licensed**; users may choose either license, but the closed-source option requires prior written authorization from the copyright holder:

1. **GPL-3.0-or-later**: See [LICENSE](LICENSE) for the full terms.
2. **Sheep Authorized Closed-Source License**: See [LICENSE-CLOSED-SOURCE.md](LICENSE-CLOSED-SOURCE.md) for the full terms; prior written authorization is required, copyright and attribution must be retained, authorization does not automatically pass to downstream recipients, and without authorization the work must be open-sourced under GPL-3.0-or-later.

Contributions submitted by contributors—including code, documentation, scripts, adapters, examples, and tests—are subject to [CLA.en.md](CLA.en.md): contributors retain copyright in their contributions while granting the copyright holder the right to use, modify, and distribute them under the dual licenses above (including the Sheep Authorized Closed-Source License and sublicensing); do not submit contributions if you do not accept the CLA.

Third-party runtime libraries (SpongePowered Mixin, ASM) and the compile-time dependency libGDX follow their respective licenses; see [docs/THIRD_PARTY.en.md](docs/THIRD_PARTY.en.md) for details.
