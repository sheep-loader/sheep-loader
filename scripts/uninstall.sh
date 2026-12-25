#!/usr/bin/env bash
# Sheep loader Linux uninstaller.
# Usage: ./uninstall.sh [game-dir] [--purge]
# Without --purge only sheep-mod/.sheep is removed; mods and config.json are kept.
set -euo pipefail

HERE="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
MODE="${SHEEP_INSTALLER_VIA:-auto}"
WINE_BIN="${SHEEP_WINE:-wine}"
export WINEDEBUG="${WINEDEBUG:--all}"

usage() {
  cat <<'EOF'
Usage: ./uninstall.sh [game-dir] [--purge]

Without --purge only <game>/sheep-mod/.sheep is removed; your mods and config.json stay.
With --purge the whole sheep-mod directory is removed.

Environment:
  SHEEP_INSTALLER_VIA=auto|java|wine   force the backend that runs sheep-installer.jar
  SHEEP_WINE=/path/to/wine             Wine binary used for wine fallback (default: wine)
EOF
}

fail() {
  printf '[sheep] %s\n' "$1" >&2
  exit "${2:-1}"
}

GAME_ARG=""
PURGE=0
for arg in "$@"; do
  case "$arg" in
    -h|--help) usage; exit 0 ;;
    --purge) PURGE=1 ;;
    -*) usage >&2; fail "Unknown option: $arg" 2 ;;
    *)
      if [[ -z "$GAME_ARG" ]]; then GAME_ARG="$arg"; else usage >&2; fail "Unexpected argument: $arg" 2; fi
      ;;
  esac
done

if [[ -n "$GAME_ARG" ]]; then
  GAME="$(cd -- "$GAME_ARG" 2>/dev/null && pwd)" || fail "Game directory does not exist: $GAME_ARG" 2
elif [[ -f "$HERE/game.jar" || -f "$HERE/aoh3.exe" ]]; then
  GAME="$HERE"
elif [[ -f "$PWD/game.jar" || -f "$PWD/aoh3.exe" ]]; then
  GAME="$PWD"
else
  usage >&2
  fail "Cannot find game.jar / aoh3.exe. Pass the game directory: ./uninstall.sh /path/to/Age of History 3" 2
fi
[[ -f "$HERE/sheep-installer.jar" ]] || fail "sheep-installer.jar not found next to uninstall.sh" 2

USE_WINE=false
case "$MODE" in
  wine) USE_WINE=true ;;
  java) USE_WINE=false ;;
  auto)
    if command -v java >/dev/null 2>&1; then USE_WINE=false; else USE_WINE=true; fi
    ;;
  *) fail "Invalid SHEEP_INSTALLER_VIA=$MODE (expected auto, java or wine)" 2 ;;
esac

if $USE_WINE; then
  command -v "$WINE_BIN" >/dev/null 2>&1 || fail "Wine not found ('$WINE_BIN') and system java is unavailable."
  command -v winepath >/dev/null 2>&1 || fail "winepath not found. It is normally shipped with Wine."
  [[ -f "$GAME/jre/bin/java.exe" ]] || fail "Bundled Windows JRE not found: $GAME/jre/bin/java.exe"
  HERE_WIN="$(winepath -w "$HERE" | tr -d '\r')"
  GAME_WIN="$(winepath -w "$GAME" | tr -d '\r')"
  if [[ "$PURGE" -eq 1 ]]; then
    (cd -- "$GAME" && "$WINE_BIN" "$GAME_WIN\\jre\\bin\\java.exe" -jar "$HERE_WIN\\sheep-installer.jar" uninstall --game-dir "$GAME_WIN" --purge)
  else
    (cd -- "$GAME" && "$WINE_BIN" "$GAME_WIN\\jre\\bin\\java.exe" -jar "$HERE_WIN\\sheep-installer.jar" uninstall --game-dir "$GAME_WIN")
  fi
else
  command -v java >/dev/null 2>&1 || fail "java not found and SHEEP_INSTALLER_VIA=java was requested."
  if [[ "$PURGE" -eq 1 ]]; then
    java -jar "$HERE/sheep-installer.jar" uninstall --game-dir "$GAME" --purge
  else
    java -jar "$HERE/sheep-installer.jar" uninstall --game-dir "$GAME"
  fi
fi
