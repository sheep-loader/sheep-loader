#!/usr/bin/env bash
# Sheep loader Linux installer/updater.
# Usage: ./install.sh [game-dir]
# Installs the cross-platform sheep-installer.jar into <game>/sheep-mod/.sheep.
# Uses system Java when available; otherwise runs the installer through Wine + the bundled Windows JRE.
set -euo pipefail

HERE="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
MODE="${SHEEP_INSTALLER_VIA:-auto}"
WINE_BIN="${SHEEP_WINE:-wine}"
export WINEDEBUG="${WINEDEBUG:--all}"

usage() {
  cat <<'EOF'
Usage: ./install.sh [game-dir]

game-dir may be omitted when this release folder or the current directory contains
Steam game.jar or legacy aoh3.exe.

Environment:
  SHEEP_INSTALLER_VIA=auto|java|wine   force the backend that runs sheep-installer.jar
  SHEEP_WINE=/path/to/wine             Wine binary used for launch/wine fallback (default: wine)
  WINEPREFIX=...                       Wine prefix respected when launching the game

This installer never modifies aoh3.exe, game.jar, jre/, game/, gfx/, ui/, audio/, map/ or settings/.
After installation launch the modded game with:
  <game-dir>/sheep-mod/.sheep/bin/sheep-play.sh
EOF
}

fail() {
  printf '[sheep] %s\n' "$1" >&2
  exit "${2:-1}"
}

if [[ "${1:-}" == "-h" || "${1:-}" == "--help" ]]; then
  usage
  exit 0
fi

if [[ $# -ge 1 ]]; then
  GAME="$(cd -- "$1" 2>/dev/null && pwd)" || fail "Game directory does not exist: $1" 2
elif [[ -f "$HERE/game.jar" || -f "$HERE/aoh3.exe" ]]; then
  GAME="$HERE"
elif [[ -f "$PWD/game.jar" || -f "$PWD/aoh3.exe" ]]; then
  GAME="$PWD"
else
  usage >&2
  fail "Cannot find game.jar / aoh3.exe. Pass the game directory: ./install.sh /path/to/Age of History 3" 2
fi

if [[ -f "$GAME/game.jar" ]]; then
  TARGET="game.jar"
elif [[ -f "$GAME/aoh3.exe" ]]; then
  TARGET="aoh3.exe"
else
  fail "game.jar / aoh3.exe not found in $GAME" 2
fi
[[ -f "$HERE/sheep-installer.jar" ]] || fail "sheep-installer.jar not found next to install.sh" 2
[[ -d "$HERE/payload" ]] || fail "payload/ not found next to install.sh" 2

USE_WINE=false
case "$MODE" in
  wine) USE_WINE=true ;;
  java) USE_WINE=false ;;
  auto)
    if command -v java >/dev/null 2>&1; then
      USE_WINE=false
    else
      USE_WINE=true
    fi
    ;;
  *) fail "Invalid SHEEP_INSTALLER_VIA=$MODE (expected auto, java or wine)" 2 ;;
esac

if $USE_WINE; then
  printf '[sheep] Installing via Wine bundled JRE (system java not used)...\n'
  command -v "$WINE_BIN" >/dev/null 2>&1 || fail "Wine not found ('$WINE_BIN'). Install wine with 32-bit support, or install a Linux Java 8+ runtime."
  command -v winepath >/dev/null 2>&1 || fail "winepath not found. It is normally shipped with Wine."
  [[ -f "$GAME/jre/bin/java.exe" ]] || fail "Bundled Windows JRE not found: $GAME/jre/bin/java.exe"
  HERE_WIN="$(winepath -w "$HERE" | tr -d '\r')"
  GAME_WIN="$(winepath -w "$GAME" | tr -d '\r')"
  (cd -- "$GAME" && "$WINE_BIN" "$GAME_WIN\\jre\\bin\\java.exe" -jar "$HERE_WIN\\sheep-installer.jar" install --game-dir "$GAME_WIN" --payload "$HERE_WIN\\payload")
else
  command -v java >/dev/null 2>&1 || fail "java not found. Install a Linux Java 8+ runtime, or run with SHEEP_INSTALLER_VIA=wine."
  java -jar "$HERE/sheep-installer.jar" install --game-dir "$GAME" --payload "$HERE/payload"
fi

if [[ -d "$GAME/sheep-mod/.sheep/bin" ]]; then
  chmod +x "$GAME/sheep-mod/.sheep/bin/"*.sh 2>/dev/null || true
fi

if ! command -v "$WINE_BIN" >/dev/null 2>&1; then
  printf '[sheep] Warning: Wine not found (%s). Launch scripts need Wine (with 32-bit support) to run the game.\n' "$WINE_BIN" >&2
fi
printf '[sheep] Linux launch : "%s/sheep-mod/.sheep/bin/sheep-play.sh"\n' "$GAME"
printf '[sheep] Linux debug  : "%s/sheep-mod/.sheep/bin/sheep-play-debug.sh"\n' "$GAME"
printf '[sheep] Linux doctor : "%s/sheep-mod/.sheep/bin/sheep-doctor.sh"\n' "$GAME"
