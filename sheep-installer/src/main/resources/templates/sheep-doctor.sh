#!/usr/bin/env bash
# Sheep loader doctor for Linux.
# Uses system Java 8+ when available; otherwise falls back to Wine + the bundled Windows JRE.
# Set SHEEP_INSTALLER_VIA=wine to force the Wine path or SHEEP_INSTALLER_VIA=java to require Java.
set -euo pipefail

HERE="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
GAME="$(cd -- "$HERE/../../.." && pwd)"
SHEEP="$GAME/sheep-mod"
WINE_BIN="${SHEEP_WINE:-wine}"
MODE="${SHEEP_INSTALLER_VIA:-auto}"
export WINEDEBUG="${WINEDEBUG:--all}"

fail() {
  printf '[sheep] %s\n' "$1" >&2
  exit 1
}

CLI="$SHEEP/.sheep/bin/sheep-cli.jar"
[[ -f "$CLI" ]] || fail "sheep-cli.jar not found. Reinstall the loader with install.sh."

if [[ "$MODE" != "wine" ]] && command -v java >/dev/null 2>&1; then
  exec java -jar "$CLI" doctor --game-dir "$GAME"
fi
if [[ "$MODE" == "java" ]]; then
  fail "java not found, but SHEEP_INSTALLER_VIA=java was requested."
fi

command -v "$WINE_BIN" >/dev/null 2>&1 || fail "Wine not found ('$WINE_BIN'). Install wine (with 32-bit support) or install a Linux Java 8+ runtime."
command -v winepath >/dev/null 2>&1 || fail "winepath not found. It is normally shipped with Wine."
[[ -f "$GAME/jre/bin/java.exe" ]] || fail "Bundled Windows JRE not found: $GAME/jre/bin/java.exe"

GAME_WIN="$(winepath -w "$GAME" | tr -d '\r')"
CLI_WIN="$(winepath -w "$CLI" | tr -d '\r')"

cd -- "$GAME"
exec "$WINE_BIN" "$GAME_WIN\\jre\\bin\\java.exe" -jar "$CLI_WIN" doctor --game-dir "$GAME_WIN"
