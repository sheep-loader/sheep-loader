#!/usr/bin/env bash
# Sheep manager GUI for Linux: uses system Java 8+ when available; falls back to Wine + bundled Windows JRE.
set -euo pipefail

HERE="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
GAME="$(cd -- "$HERE/../../.." && pwd)"
SHEEP="$GAME/sheep-mod"
WINE_BIN="${SHEEP_WINE:-wine}"
MODE="${SHEEP_INSTALLER_VIA:-auto}"
export WINEDEBUG="${WINEDEBUG:--all}"
# Avoid blank Swing windows on reparenting / tiling X11/XWayland compositors.
export _JAVA_AWT_WM_NONREPARENTING="${_JAVA_AWT_WM_NONREPARENTING:-1}"

fail() {
  printf '[sheep] %s\n' "$1" >&2
  exit 1
}

CLI="$SHEEP/.sheep/bin/sheep-cli.jar"
[[ -f "$CLI" ]] || fail "sheep-cli.jar not found. Reinstall the loader with install.sh."

if [[ "$MODE" != "wine" ]] && command -v java >/dev/null 2>&1; then
  exec java -jar "$CLI" gui --game-dir "$GAME"
fi
if [[ "$MODE" == "java" ]]; then
  fail "java not found, but SHEEP_INSTALLER_VIA=java was requested."
fi

command -v "$WINE_BIN" >/dev/null 2>&1 || fail "Wine not found ('$WINE_BIN'). Install wine or install a Linux Java 8+ runtime."
command -v winepath >/dev/null 2>&1 || fail "winepath not found. It is normally shipped with Wine."
[[ -f "$GAME/jre/bin/java.exe" ]] || fail "Bundled Windows JRE not found: $GAME/jre/bin/java.exe"

GAME_WIN="$(winepath -w "$GAME" | tr -d '\r')"
CLI_WIN="$(winepath -w "$CLI" | tr -d '\r')"
cd -- "$GAME"
exec "$WINE_BIN" "$GAME_WIN\\jre\\bin\\java.exe" -jar "$CLI_WIN" gui --game-dir "$GAME_WIN"
