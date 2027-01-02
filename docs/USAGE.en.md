[中文](USAGE.md) | [English](USAGE.en.md)

# Usage and Installation Guide (1.0.0)

This document covers the release package layout, installation and launch, CLI tools, safe mode, update checks, and Mod development/distribution commands. For a quick daily overview, see the repository root [repository README](../README.md); for development and building, see [Building guide](BUILDING.en.md).

## 0. Supported Game Builds (Exact Hashes)

Two directory layouts are supported: the legacy fat jar `aoh3.exe`, and the new Steam `game.jar` + `jre/`. The installer/loader automatically detects `game.jar` (preferred) or `aoh3.exe`; **22 Hook target classes / 67 hooks** match on all three builds. Other versions automatically attempt `AdapterGenerator`; installation is rejected if required hooks are missing.

| Build | File | Size | SHA-256 | Adapter |
|---|---|---|---|---|
| 2024-10-21 | `aoh3.exe` | 31,075,239 | `df18d075d69daa917696dbc1c39152310cd87a961786251dd64d656149af6153` | `aoh3-win32-20241021` |
| 2024-10-25 | `aoh3.exe` | 28,748,676 | `7621b2a7874c507d5e1bd86ef0ff3edf017222e94e33fcd0eb37b94bbec5fecc` | `aoh3-win32-20241025` |
| 2026-12-19 (Steam) | `game.jar` | 22,480,739 | `d27fbd4db0c335be1e3ae532d06f1483984f22a9538c735b2d84f4773b5c496d` | `aoh3-win32-20261219` |

---

## 1. Release Package Layout

```text
sheep-loader-1.0.0/
├─ install.bat / uninstall.bat      # Windows install/uninstall
├─ install.sh  / uninstall.sh       # Linux (native Java by default for game.jar/aoh3.exe; -wine falls back to Wine)
├─ sheep-installer.jar              # GUI manager (double-click) + install/status/doctor/launch/check-update/gui commands
├─ payload/
│  ├─ loader/sheep-agent.jar        # loader core (no game files)
│  ├─ api/sheep-api.jar             # sheep-api mod, installed to sheep-mod/sheep-api.jar
│  ├─ lib/                          # Mixin/ASM third-party runtime libraries, installed to sheep-mod/.sheep/lib/
│  └─ adapters/<exe-sha256>.json    # version adaptation rules
├─ docs/                            # all docs: usage, API, formats, building, testing, changelog, etc.
├─ README.md
└─ VERSION
```

> The release package **does not include example/test mods**, and installation **does not install** example mods either; by default only the API-required `sheep-api.jar` is installed in `sheep-mod/`. Example mod source remains in the `examples/` modules of the source repository for development and testing.

The release guard `scripts/verify-release.py` inspects all files/apk/jar: it rejects game directories, `aoc/**`/`com/badlogic/**` game classes, and game assets such as images/audio/fonts; only allow-listed third-party runtime libraries (`org/spongepowered/**`, `org/objectweb/asm/**`) are permitted.

---

## 2. Quick Start

### Windows

```bat
install.bat "D:\SteamLibrary\steamapps\common\Age of History 3"
```

Or place the release package into the game directory (the level containing `aoh3.exe` or Steam `game.jar`) and double-click `install.bat`. The installer will:

- Install the loader to `sheep-mod/.sheep/` (`loader/`, `lib/`, `adapters/`, `bin/`, `state.json`, `manifest.sha256`);
- Install `sheep-api.jar` as a normal mod at `sheep-mod/sheep-api.jar`;
- Generate `sheep-play`, `sheep-play-debug`, `sheep-doctor`, `sheep-safe-mode`, `sheep-manager` scripts (`.bat` / `.sh`) under `sheep-mod/.sheep/bin/`.

> New Steam layout (`game.jar` + `jre/`, no `aoh3.exe`): the installer automatically selects the adapter by `game.jar`'s SHA-256 and records `launchFile` in `state.json`; launch scripts auto-detect `game.jar` and launch with `-cp game.jar aoc.kingdoms.lukasz.jakowski.desktop.DesktopLauncher`.
> On Linux, launch scripts use native Java by default for `game.jar` / `aoh3.exe` (pass `-wine` to fall back to Wine); when running the official Steam client, keep launching through Steam, or use the scripts with a logged-in Steam as needed.
- On Windows you can also double-click `sheep-installer.jar` directly to open the graphical manager; once installed, run `sheep-mod/.sheep/bin/sheep-manager.bat` (`.sh` on Linux). The graphical manager uses a GTK/libadwaita-inspired theme; switch light/dark from the Theme menu, or set `SHEEP_THEME=light|dark` / `-Dsheep.theme=light|dark` for the initial theme.

Launch:

```bat
sheep-mod\.sheep\bin\sheep-play.bat          :: javaw, no console
sheep-mod\.sheep\bin\sheep-play-debug.bat    :: java, shows console/debug logs
sheep-mod\.sheep\bin\sheep-doctor.bat        :: diagnostics
sheep-mod\.sheep\bin\sheep-safe-mode.bat     :: safe mode: disables all mods/Mixins for startup crash diagnosis
sheep-mod\.sheep\bin\sheep-manager.bat        :: graphical manager (install/update, mod enable/order, logs, diagnostics, launch)
```

Diagnostic commands (system Java or the `sheep-cli.jar` used by `sheep-doctor`):

```bash
java -jar sheep-mod/.sheep/bin/sheep-cli.jar check-mod my-mod.jar --game-dir <game-dir>
java -jar sheep-mod/.sheep/bin/sheep-cli.jar dump-overlay --game-dir <game-dir> [--json]
java -jar sheep-mod/.sheep/bin/sheep-cli.jar explain-path game/Governments.json --game-dir <game-dir>
```

Safe mode / temporarily disabling individual mods:

```bash
SHEEP_SAFE_MODE=1 "<game-dir>/sheep-mod/.sheep/bin/sheep-play.sh"       # disable all mods
SHEEP_DISABLE_MODS=mod.a,mod.b "<game-dir>/sheep-mod/.sheep/bin/sheep-play.sh"
```

On Windows, set the same environment variables `SHEEP_SAFE_MODE=1` and `SHEEP_DISABLE_MODS=mod.a,mod.b` before running `sheep-play.bat`, or run `sheep-safe-mode.bat` directly.

`sheep-cli.jar` also supports unified CLI arguments (system Java can be used on Linux; on Windows use the bundled `jre\bin\java.exe`):

```bash
java -jar sheep-cli.jar launch --debug --game-dir <game-dir>            # launch via scripts (optional: --safe-mode / --disable-mod id / --disable-steam-api / -wine)
java -jar sheep-cli.jar gui --lang zh_CN --game-dir <game-dir>           # open the graphical manager
java -jar sheep-cli.jar check-update --game-dir <game-dir> [--force]    # check the update source
java -jar sheep-cli.jar gen-adapter <aoh3.exe|game.jar> [--output <adapter.json>] # auto-generate an adapter for unknown/new game builds
```

Update checks do not use the network by default; they are enabled once an update source is configured (`-Dsheep.updateUrl=...`, environment variable `SHEEP_UPDATE_URL`, or `sheep-mod/.sheep/update-source.txt`). The source returns `{"version":"1.0.0","versionCode":1000,"url":"...","notes":"..."}`, and results are cached for 3 days. `versionCode` is an independent monotonically increasing numeric code (currently `Adapter.VERSION_CODE = 1000`, written to `state.json`, visible in `status`/`version`); when present, updates are compared directly by numeric value; otherwise it falls back to component-wise numeric SemVer comparison (`0.9.114514 < 0.10.1`).

### Linux (native Java by default, `-wine` fallback)

```bash
chmod +x install.sh uninstall.sh
./install.sh "/path/to/Age of History 3"
"/path/to/Age of History 3/sheep-mod/.sheep/bin/sheep-play.sh"
"/path/to/Age of History 3/sheep-mod/.sheep/bin/sheep-play-debug.sh"
"/path/to/Age of History 3/sheep-mod/.sheep/bin/sheep-doctor.sh"
# Only when falling back to Wine + the game's bundled Windows JRE:
"/path/to/Age of History 3/sheep-mod/.sheep/bin/sheep-play.sh" -wine
./uninstall.sh "/path/to/Age of History 3" [--purge]
```

- Uses system Java 8+ by default to run `game.jar` or `aoh3.exe` directly (both are fat jars with `DesktopLauncher` and Linux native libraries); X11/XWayland is required.
- Select the runtime with `SHEEP_JAVA=/path/to/java`, `SHEEP_JAVA_HOME=...`, or `JAVA_HOME=...`; resolution order is `SHEEP_JAVA` → `SHEEP_JAVA_HOME` → `JAVA_HOME` → `java` from `PATH`.
- Only when passing `-wine` (or `--wine`) does it use Wine with 32/64-bit support, `winepath`, and the game's bundled `jre/bin/java.exe`; if Wine is unavailable the error suggests omitting `-wine` to use native Java. `--linux-java` remains accepted as a native Java compatibility alias.
- Install/doctor scripts prefer system Java 8+; when no system Java exists, they fall back to the Windows JRE bundled with Wine (`SHEEP_INSTALLER_VIA=wine` forces this).
- `SHEEP_WINE`, `WINEPREFIX`, `WINEDEBUG`, `SHEEP_DISABLE_STEAM`, `SHEEP_SAFE_MODE`, and `SHEEP_DISABLE_MODS` override the corresponding behavior; `launch` / `portable` still accept `--linux-java` as a native Java alias.
- Steam's "Play" still launches the vanilla game; use the `sheep-play` entry point for modded play.

Diagnostic command examples:

```bash
java -jar sheep-installer.jar doctor --game-dir "<game>"
java -jar sheep-installer.jar preflight --game-dir "<game>"
java -jar sheep-installer.jar report --game-dir "<game>" --output sheep-report.zip
java -jar sheep-installer.jar rollback --game-dir "<game>"      # restore the previous install backup
java -jar sheep-installer.jar portable --game-dir "<game>" --payload "<release>/payload" [--dry-run] [-wine]
```

Mod development/distribution command examples (see `--help` for details):

```bash
java -jar sheep-installer.jar new-mod ./my-mod --id example.my_mod --type script
java -jar sheep-installer.jar install-mod ./my-mod.jar --sha256 <hex> [--force]
java -jar sheep-installer.jar registry-install my.mod --index registry-index.json
java -jar sheep-installer.jar import-workshop --game-dir "<game>"
java -jar sheep-installer.jar keygen --output-dir ./keys
java -jar sheep-installer.jar sign-mod ./my-mod.jar --key ./keys/sheep-private.key
java -jar sheep-installer.jar verify-mod ./my-mod.jar
```

Press **F10** in-game (or use the main menu `Sheep` toolbar → **Mod Manager**) to open the Mod Manager, where you can view mods, enable/disable or move load order up/down (effective next launch), filter logs, run Self-Test, and hot-reload Data/Scripts. With `SHEEP_DEV=1` (or `-Dsheep.dev=true`), F11/F12 also trigger hot reload.

### Default Installation and Optional Example Mods

The installer only installs the loader itself, adapters, and the API mod `sheep-api.jar`, and **installs no example/test mods**, which are also not included in the release package:

```text
sheep-mod/
├─ sheep-api.jar                  # sheep.api (API mod, required)
└─ .sheep/                        # loader itself
```

The first launch log should contain (when no other mods are installed):

```text
Registered Mixin config sheep-api.mixins.json from sheep.api
Mixin subsystem ready
Mod initializer finished: sheep.api 1.0.0 (sheep.api.SheepApiMod)
Game ready (mods active=1, mixin configs=1)
FrameEvent: frames=1
```

If you really need example mods for development/debugging, build modules under `examples/` in the source repository and copy them manually into `sheep-mod/`; release packages and the installer neither provide nor auto-enable them.

---

## 3. Troubleshooting

- **Startup crash / Mod causes startup failure**: run `sheep-mod/.sheep/bin/sheep-safe-mode` (or set `SHEEP_SAFE_MODE=1`) to disable all Mods before launching; after identifying the problematic Mod, set `SHEEP_DISABLE_MODS=mod.id` to isolate mods one by one.
- **In-game buttons unresponsive / font shows tofu boxes / resolution prompt**: 0.9.3 fixed full-screen layers intercepting clicks, default CJK font loading, and resolution prompts; search the log for `[sheep-ui]` to see font, click hit-testing, and resolution decision records.
- **Viewing logs**: loader logs are at `sheep-mod/.sheep/logs/latest.log`, game console and uncaught Java exceptions are at `sheep-mod/.sheep/logs/game-output.log`, and the previous run's log is in `previous.log`.
- **Generating a diagnostic report**: `java -jar sheep-installer.jar report --game-dir "<game>" --output sheep-report.zip`, or click "Export report" in the graphical manager; the report contains no game files or signing private keys.
- **Automatic recovery from startup failure**: the loader tracks consecutive startup failures; after 2 consecutive failures it marks `recovery-needed`, and the next launch through `sheep-play` automatically enters safe mode; pre-upgrade `.sheep` backups can be restored with `rollback`.
- **Mod not recognized**: direct children of `sheep-mod/` only recognize folders containing `mod.json` and JARs whose names strictly end with `.jar`; `xxx.jar.bak`, `xxx.jar.1`, etc. are not recognized.
- **Checking Mods / overlay conflicts**: use `check-mod`, `preflight`, `dump-overlay`, `explain-path`, or Self-Test/Reload in the in-game Mod Manager.
- **Blank Linux graphical manager**: `sheep-manager.sh` already sets `_JAVA_AWT_WM_NONREPARENTING=1`; when running `java -jar sheep-installer.jar gui` manually, you can set that environment variable yourself.
- **More acceptance items**: see [Acceptance checklist](TESTING.en.md).
