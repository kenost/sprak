#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
APK="$ROOT_DIR/app/build/outputs/apk/debug/app-debug.apk"
ADB="${ADB:-}"

if [[ "${1:-}" == "--help" || "${1:-}" == "-h" ]]; then
  cat <<'MSG'
Usage: scripts/install-debug-apk.sh

Installs app/build/outputs/apk/debug/app-debug.apk to the connected Android
device/emulator using adb install -r. Set ADB=/path/to/adb to override adb
discovery.
MSG
  exit 0
elif [[ -n "${1:-}" ]]; then
  echo "Usage: scripts/install-debug-apk.sh" >&2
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

if [[ ! -f "$APK" ]]; then
  echo "Debug APK not found at $APK" >&2
  echo "Build it first with: ./gradle-8.9/bin/gradle :app:assembleDebug --no-daemon" >&2
  exit 1
fi

if ! "$ADB" get-state >/dev/null 2>&1; then
  echo "No Android device/emulator is connected or authorized." >&2
  echo "Run: $ADB devices" >&2
  exit 1
fi

"$ADB" install -r "$APK"
