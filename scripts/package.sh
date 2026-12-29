#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
VERSION="0.9.3"
NAME="sheep-loader-${VERSION}"
DIST="${ROOT}/dist/${NAME}"

cd "${ROOT}"
MVN="./mvnw"
if [ ! -x "${MVN}" ]; then
  MVN="mvn"
fi

REQUIRED_LIBS=(
  sponge-mixin-0.15.5.jar
  asm-9.6.jar
  asm-tree-9.6.jar
  asm-commons-9.6.jar
  asm-util-9.6.jar
  asm-analysis-9.6.jar
)
missing=0
for lib in "${REQUIRED_LIBS[@]}"; do
  if [ ! -f "runtime-libs/${lib}" ]; then
    missing=1
  fi
done
if [ "$missing" = "1" ]; then
  echo "[package] runtime-libs/ is incomplete. runtime-libs jars are not committed to this source repository." >&2
  echo "[package] See docs/BUILDING.md section '获取 runtime-libs/' for the Maven commands to populate:" >&2
  for lib in "${REQUIRED_LIBS[@]}"; do
    [ -f "runtime-libs/${lib}" ] || echo "[package]   missing runtime-libs/${lib}" >&2
  done
  exit 2
fi

"${MVN}" -q -B package

rm -rf "${DIST}"
mkdir -p "${DIST}/payload/loader" "${DIST}/payload/api" "${DIST}/payload/adapters" "${DIST}/payload/lib" "${DIST}/docs"

cp sheep-installer/target/sheep-installer.jar "${DIST}/sheep-installer.jar"
cp sheep-loader/target/sheep-agent.jar "${DIST}/payload/loader/sheep-agent.jar"
cp sheep-api/target/sheep-api.jar "${DIST}/payload/api/sheep-api.jar"
cp adapters/*.json "${DIST}/payload/adapters/"
cp runtime-libs/*.jar "${DIST}/payload/lib/"
cp scripts/install.bat scripts/uninstall.bat scripts/install.sh scripts/uninstall.sh "${DIST}/"
chmod +x "${DIST}/install.sh" "${DIST}/uninstall.sh"
cp README.md LICENSE LICENSE-CLOSED-SOURCE.md "${DIST}/"
cp docs/*.md "${DIST}/docs/"
printf '%s\n' "${VERSION}" > "${DIST}/VERSION"

find "${DIST}" -name '*.tmp' -delete

python3 scripts/verify-release.py "${DIST}"
echo "[package] ${DIST}"

python3 scripts/make_release_archive.py \
  --dist dist \
  --folder "${NAME}" \
  --binary "sheep-loader-${VERSION}-windows-linux.zip" \
  --source "sheep-loader-${VERSION}-src.zip"
