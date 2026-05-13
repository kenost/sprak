#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

if [[ "${1:-}" == "--help" || "${1:-}" == "-h" ]]; then
  cat <<'MSG'
Usage: scripts/verify-local.sh

Runs local validation for Språk: git diff whitespace checks, helper script
syntax checks, JVM unit tests, debug APK assembly, and APK SHA-256 output.
MSG
  exit 0
elif [[ -n "${1:-}" ]]; then
  echo "Usage: scripts/verify-local.sh" >&2
  exit 2
fi

git diff --check
bash -n scripts/install-debug-apk.sh scripts/device-test-preflight.sh scripts/verify-local.sh scripts/commit-local-changes.sh
./gradle-8.9/bin/gradle :app:testDebugUnitTest :app:assembleDebug --no-daemon

echo
echo "Debug APK: app/build/outputs/apk/debug/app-debug.apk"
if command -v sha256sum >/dev/null 2>&1; then
  sha256sum app/build/outputs/apk/debug/app-debug.apk
fi
