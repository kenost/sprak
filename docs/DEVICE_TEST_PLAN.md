# Språk Device Test Plan

Use this when an Android phone/emulator is available for the first real-device pass.

## Prerequisites

- Debug APK built at `app/build/outputs/apk/debug/app-debug.apk`
- Android device with microphone enabled
- Azure Speech + Translator keys/regions available
- Network access on the device

## Install

```bash
scripts/device-test-preflight.sh
scripts/install-debug-apk.sh
scripts/device-test-preflight.sh --launch
```

`scripts/device-test-preflight.sh` reports the `adb` path, APK SHA-256, connected device state, whether `com.kenpat.sprak` is installed, and can launch the app with `--launch`.

`scripts/install-debug-apk.sh` installs `app/build/outputs/apk/debug/app-debug.apk` with `adb install -r` and gives a clear error if `adb`, the APK, or an authorized device is missing. Both helpers use `adb` from `PATH`, `ANDROID_HOME/platform-tools`, `ANDROID_SDK_ROOT/platform-tools`, or `$HOME/Android/Sdk/platform-tools`. If no device appears, enable USB debugging and authorize the computer on the device.

## Smoke test checklist

1. Launch Språk.
2. Open Settings.
3. Confirm missing Azure fields are shown before config is complete.
4. Enter Speech key/region and Translator key/region.
5. Grant microphone permission.
6. Return to conversation screen and confirm live controls are enabled.
7. Set Remote speech = Thai and My language = English.
8. Start listening, speak a short Thai phrase, then stop listening.
9. Confirm a processing row appears and is replaced by a final translation.
10. Switch output to Text + Speech and repeat; confirm translated audio plays.
11. Add a custom speaker, select it, record another turn, then delete it.
12. Confirm transcript Share opens Android's share sheet.
13. Clear transcript and relaunch; confirm cleared history stays cleared.

## Known things to watch

- Azure Speech SDK native libs are packaged unstripped in debug builds; this is expected for now.
- Real recognition quality and silence timeout need hardware validation.
- Device/emulator tests are not covered by JVM unit tests.
