#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
APK="$ROOT_DIR/app/build/outputs/apk/debug/app-debug.apk"
PACKAGE_NAME="com.kenpat.sprak"
ADB="${ADB:-}"
LAUNCH=false

if [[ "${1:-}" == "--help" || "${1:-}" == "-h" ]]; then
  cat <<'MSG'
Usage: scripts/device-test-preflight.sh [--launch]

Reports adb path, debug APK SHA-256, connected device state, and whether
com.kenpat.sprak is installed. With --launch, launches the app after checks.
MSG
  exit 0
elif [[ "${1:-}" == "--launch" ]]; then
  LAUNCH=true
elif [[ -n "${1:-}" ]]; then
  echo "Usage: scripts/device-test-preflight.sh [--launch]" >&2
  exit 2
fi

if [[ -z "$ADB" ]]; then
  if command -v adb >/dev/null 2>&1; then
    ADB="$(command -v adb)"
  elif [[ -n "${ANDROID_HOME:-}" && -x "$ANDROID_HOME/platform-tools/adb" ]]; then
    ADB="$ANDROID_HOME/platform-tools/adb"
  elif [[ -n "${ANDROID_SDK_ROOT:-}" && -x "$ANDROID_SDK_ROOT/platform-tools/adb" ]]; then
    ADB="$ANDROID_SDK_ROOT/platform-tools/adb"
  elif [[ -x "$HOME/Android/Sdk/platform-tools/adb" ]]; then
    ADB="$HOME/Android/Sdk/platform-tools/adb"
  else
    echo "adb is not installed or not on PATH. Install Android platform-tools first." >&2
    exit 1
  fi
fi

echo "adb: $ADB"

if [[ -f "$APK" ]]; then
  echo "debug APK: $APK"
  if command -v sha256sum >/dev/null 2>&1; then
    sha256sum "$APK"
  fi
else
  echo "debug APK: missing at $APK" >&2
  echo "Build it first with: scripts/verify-local.sh" >&2
  exit 1
fi

echo
"$ADB" devices -l

mapfile -t DEVICE_LINES < <("$ADB" devices | awk 'NR > 1 && $1 != "" { print $0 }')
READY_COUNT=0
for line in "${DEVICE_LINES[@]}"; do
  state="$(awk '{ print $2 }' <<<"$line")"
  if [[ "$state" == "device" ]]; then
    READY_COUNT=$((READY_COUNT + 1))
  fi
done

if (( READY_COUNT == 0 )); then
  echo
  echo "No authorized Android device/emulator is ready." >&2
  echo "Connect a device, enable USB debugging, and accept the authorization prompt." >&2
  exit 1
fi

echo
echo "authorized devices ready: $READY_COUNT"

if "$ADB" shell pm path "$PACKAGE_NAME" >/dev/null 2>&1; then
  echo "$PACKAGE_NAME is installed."
else
  echo "$PACKAGE_NAME is not installed yet. Install with: scripts/install-debug-apk.sh"
fi

if [[ "$LAUNCH" == true ]]; then
  echo "Launching $PACKAGE_NAME..."
  "$ADB" shell monkey -p "$PACKAGE_NAME" -c android.intent.category.LAUNCHER 1 >/dev/null
fi
