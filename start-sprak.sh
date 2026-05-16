#!/usr/bin/env bash
set -euo pipefail

adb devices
./gradlew installDebug
adb shell monkey -p com.kenpat.sprak 1
