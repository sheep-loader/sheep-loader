#!/usr/bin/env bash
# Convert the Android probe JVM jar into a DEX jar using sheep-loader-android's pack-mod.
# Usage:
#   ./mvnw -pl examples/gauntlet-android-mod -am package -DskipTests
#   SHEEP_MOBILE_PATCHER=/path/to/sheep-mobile-patcher.jar examples/gauntlet-android-mod/pack-mod.sh [out.jar]
set -euo pipefail

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
IN_JAR="${HERE}/target/sheep-gauntlet-android.jar"
OUT_JAR="${1:-${HERE}/target/sheep-gauntlet-android-dex.jar}"

if [[ -z "${SHEEP_MOBILE_PATCHER:-}" ]]; then
  echo "SHEEP_MOBILE_PATCHER is required (path to sheep-mobile-patcher.jar from sheep-loader-android)" >&2
  exit 2
fi
if [[ ! -f "${IN_JAR}" ]]; then
  echo "missing ${IN_JAR}; run: ./mvnw -pl examples/gauntlet-android-mod -am package -DskipTests" >&2
  exit 2
fi
if [[ ! -f "${SHEEP_MOBILE_PATCHER}" ]]; then
  echo "patcher jar not found: ${SHEEP_MOBILE_PATCHER}" >&2
  exit 2
fi

java -Djava.awt.headless=true -Xmx1g -jar "${SHEEP_MOBILE_PATCHER}" pack-mod "${IN_JAR}" -o "${OUT_JAR}"
jar tf "${OUT_JAR}" | grep -E '(^mod\.json$|^classes[0-9]*\.dex$|^rules/android_gauntlet\.json$|^scripts/unsupported_probe\.js$)' | sort
