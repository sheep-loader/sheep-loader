#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
VERSION="0.9.7"
NAME="sheep-loader-${VERSION}"
RELEASE_DIR="${ROOT}/release/${NAME}"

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

rm -rf "${RELEASE_DIR}"
mkdir -p "${RELEASE_DIR}/payload/loader" "${RELEASE_DIR}/payload/api" "${RELEASE_DIR}/payload/adapters" "${RELEASE_DIR}/payload/lib" "${RELEASE_DIR}/docs"

cp sheep-installer/target/sheep-installer.jar "${RELEASE_DIR}/sheep-installer.jar"
cp sheep-loader/target/sheep-agent.jar "${RELEASE_DIR}/payload/loader/sheep-agent.jar"
cp sheep-api/target/sheep-api.jar "${RELEASE_DIR}/payload/api/sheep-api.jar"
cp adapters/*.json "${RELEASE_DIR}/payload/adapters/"
cp runtime-libs/*.jar "${RELEASE_DIR}/payload/lib/"
cp scripts/install.bat scripts/uninstall.bat scripts/install.sh scripts/uninstall.sh "${RELEASE_DIR}/"
chmod +x "${RELEASE_DIR}/install.sh" "${RELEASE_DIR}/uninstall.sh"
cp README.md README.en.md LICENSE LICENSE-CLOSED-SOURCE.md "${RELEASE_DIR}/"
cp docs/*.md "${RELEASE_DIR}/docs/"
printf '%s\n' "${VERSION}" > "${RELEASE_DIR}/VERSION"

find "${RELEASE_DIR}" -name '*.tmp' -delete

python3 scripts/verify-release.py "${RELEASE_DIR}"
echo "[package] ${RELEASE_DIR}"

python3 scripts/make_release_archive.py \
  --release-dir release \
  --folder "${NAME}" \
  --binary "sheep-loader-${VERSION}-windows-linux.zip" \
  --source "sheep-loader-${VERSION}-src.zip"
