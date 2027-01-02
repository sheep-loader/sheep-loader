#!/usr/bin/env bash
# Sheep loader safe-mode launcher for Linux: disables all mods/mixins for troubleshooting.
# Uses native Linux Java by default; pass -wine (or --wine) to use Wine + bundled Windows JRE instead.
set -euo pipefail

HERE="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
GAME="$(cd -- "$HERE/../../.." && pwd)"
SHEEP="$GAME/sheep-mod"
WINE_BIN="${SHEEP_WINE:-wine}"
export WINEDEBUG="${WINEDEBUG:--all}"

LAUNCH_VIA="java"
GAME_ARGS=()
for arg in "$@"; do
  case "$arg" in
    -wine|--wine) LAUNCH_VIA="wine" ;;
    --linux-java) LAUNCH_VIA="java" ;;
    *) GAME_ARGS+=("$arg") ;;
  esac
done

fail() {
  printf '[sheep] %s\n' "$1" >&2
  exit "${2:-1}"
}

resolve_java() {
  local candidate
  if [[ -n "${SHEEP_JAVA:-}" ]]; then
    candidate="$SHEEP_JAVA"
  elif [[ -n "${SHEEP_JAVA_HOME:-}" ]]; then
    candidate="$SHEEP_JAVA_HOME/bin/java"
  elif [[ -n "${JAVA_HOME:-}" ]]; then
    candidate="$JAVA_HOME/bin/java"
  elif command -v java >/dev/null 2>&1; then
    candidate="java"
  else
    return 1
  fi
  printf '%s' "$candidate"
}

TARGET="$GAME/game.jar"
if [[ ! -f "$TARGET" ]]; then
  TARGET="$GAME/aoh3.exe"
fi
[[ -f "$TARGET" ]] || fail "aoh3.exe / game.jar not found in $GAME"

if [[ "$LAUNCH_VIA" == "java" ]]; then
  JAVA_BIN="$(resolve_java || true)"
  [[ -n "$JAVA_BIN" ]] || fail "Java not found. Install a Linux Java 8+ runtime or set SHEEP_JAVA=/path/to/java (or pass -wine to use Wine)."
  if [[ "$JAVA_BIN" == */* ]]; then
    [[ -x "$JAVA_BIN" ]] || fail "Java not found or not executable ('$JAVA_BIN'). Set SHEEP_JAVA=/path/to/java or pass -wine to use Wine."
  else
    command -v "$JAVA_BIN" >/dev/null 2>&1 || fail "Java not found ('$JAVA_BIN'). Install a Linux Java 8+ runtime or set SHEEP_JAVA=/path/to/java."
  fi
  [[ -f "$SHEEP/.sheep/loader/sheep-agent.jar" ]] || fail "Loader is not installed in $SHEEP/.sheep. Run install.sh first."

  printf '[sheep] Linux Java SAFE MODE launch (all mods/mixins disabled)\n'
  printf '[sheep] Java      : %s\n' "$JAVA_BIN"
  printf '[sheep] Game root : %s\n' "$GAME"
  printf '[sheep] Log file  : %s/.sheep/logs/latest.log\n' "$SHEEP"

  JVM_ARGS=()
  if [[ -n "${SHEEP_DISABLE_MODS:-}" ]]; then JVM_ARGS+=("-Dsheep.disableMods=$SHEEP_DISABLE_MODS"); fi
  if [[ "${#JVM_ARGS[@]}" -gt 0 ]]; then printf '[sheep] JVM args: %s\n' "${JVM_ARGS[*]}"; fi

  cd -- "$GAME"
  exec "$JAVA_BIN" \
    ${JVM_ARGS[@]+"${JVM_ARGS[@]}"} \
    "-Dsheep.gameDir=$GAME" \
    "-Dsheep.home=$SHEEP" \
    -Dsheep.safeMode=true \
    -Dsheep.debug=true \
    "-javaagent:$SHEEP/.sheep/loader/sheep-agent.jar" \
    -jar "$TARGET" \
    ${GAME_ARGS[@]+"${GAME_ARGS[@]}"}
fi

command -v "$WINE_BIN" >/dev/null 2>&1 || fail "Wine not found ('$WINE_BIN'). Install wine (with 32-bit support), set SHEEP_WINE=/path/to/wine, or omit -wine to use native Linux Java."
command -v winepath >/dev/null 2>&1 || fail "winepath not found. It is normally shipped with Wine."
[[ -f "$GAME/jre/bin/java.exe" ]] || fail "Bundled Windows JRE not found: $GAME/jre/bin/java.exe (required for -wine)."
[[ -f "$SHEEP/.sheep/loader/sheep-agent.jar" ]] || fail "Loader is not installed in $SHEEP/.sheep. Run install.sh first."

GAME_WIN="$(winepath -w "$GAME" | tr -d '\r')"
SHEEP_WIN="$(winepath -w "$SHEEP" | tr -d '\r')"
TARGET_NAME="$(basename "$TARGET")"
TARGET_WIN="$GAME_WIN\\$TARGET_NAME"

printf '[sheep] Linux/Wine SAFE MODE launch (all mods/mixins disabled)\n'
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
  -Dsheep.safeMode=true \
  -Dsheep.debug=true \
  "-javaagent:$SHEEP_WIN\\.sheep\\loader\\sheep-agent.jar" \
  -cp "$TARGET_WIN" \
  aoc.kingdoms.lukasz.jakowski.desktop.DesktopLauncher \
  ${GAME_ARGS[@]+"${GAME_ARGS[@]}"}
