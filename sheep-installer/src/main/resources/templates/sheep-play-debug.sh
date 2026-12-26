#!/usr/bin/env bash
# Sheep loader debug launcher for Linux: same as sheep-play.sh with console debug logging enabled.
set -euo pipefail

HERE="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
GAME="$(cd -- "$HERE/../../.." && pwd)"
SHEEP="$GAME/sheep-mod"
if [[ -f "$SHEEP/.sheep/recovery-needed" && -z "${SHEEP_SAFE_MODE:-}" ]]; then
  printf '[sheep] Recovery marker found: enabling safe mode for this launch\n' >&2
  SHEEP_SAFE_MODE=1
fi
WINE_BIN="${SHEEP_WINE:-wine}"
export WINEDEBUG="${WINEDEBUG:--all}"

fail() {
  printf '[sheep] %s\n' "$1" >&2
  exit 1
}

command -v "$WINE_BIN" >/dev/null 2>&1 || fail "Wine not found ('$WINE_BIN'). Install wine (with 32-bit support) or set SHEEP_WINE=/path/to/wine."
command -v winepath >/dev/null 2>&1 || fail "winepath not found. It is normally shipped with Wine."
TARGET="$GAME/aoh3.exe"
if [[ -f "$GAME/game.jar" ]]; then
  TARGET="$GAME/game.jar"
fi
[[ -f "$TARGET" ]] || fail "aoh3.exe / game.jar not found in $GAME"
[[ -f "$GAME/jre/bin/java.exe" ]] || fail "Bundled Windows JRE not found: $GAME/jre/bin/java.exe"
[[ -f "$SHEEP/.sheep/loader/sheep-agent.jar" ]] || fail "Loader is not installed in $SHEEP/.sheep. Run install.sh first."

GAME_WIN="$(winepath -w "$GAME" | tr -d '\r')"
SHEEP_WIN="$(winepath -w "$SHEEP" | tr -d '\r')"
TARGET_NAME="$(basename "$TARGET")"
TARGET_WIN="$GAME_WIN\\$TARGET_NAME"

printf '[sheep] Linux/Wine debug launch\n'
printf '[sheep] Game root : %s\n' "$GAME"
printf '[sheep] Log file  : %s/.sheep/logs/latest.log\n' "$SHEEP"

JVM_ARGS=()
case "${SHEEP_SAFE_MODE:-}" in 1|true|TRUE|yes|YES) JVM_ARGS+=("-Dsheep.safeMode=true") ;; esac
if [[ -n "${SHEEP_DISABLE_MODS:-}" ]]; then JVM_ARGS+=("-Dsheep.disableMods=$SHEEP_DISABLE_MODS"); fi
if [[ "${#JVM_ARGS[@]}" -gt 0 ]]; then printf '[sheep] JVM args: %s\n' "${JVM_ARGS[*]}"; fi

cd -- "$GAME"
exec "$WINE_BIN" "$GAME_WIN\\jre\\bin\\java.exe" \
  ${JVM_ARGS[@]+"${JVM_ARGS[@]}"} \
  "-Dsheep.gameDir=$GAME_WIN" \
  "-Dsheep.home=$SHEEP_WIN" \
  -Dsheep.debug=true \
  "-javaagent:$SHEEP_WIN\\.sheep\\loader\\sheep-agent.jar" \
  -cp "$TARGET_WIN" \
  aoc.kingdoms.lukasz.jakowski.desktop.DesktopLauncher "$@"
