# Språk helper scripts

Run these from the repository root unless noted otherwise.

## `verify-local.sh`

Runs local validation:

- `git diff --check`
- helper script syntax checks
- JVM unit tests
- debug APK assembly
- APK SHA-256 output

```bash
scripts/verify-local.sh
```

## `device-test-preflight.sh`

Checks whether a built debug APK and authorized Android device/emulator are ready for device testing. It reports adb path, APK checksum, connected devices, and install status. Use `--launch` after install to launch Språk.

```bash
scripts/device-test-preflight.sh
scripts/device-test-preflight.sh --launch
```

## `install-debug-apk.sh`

Installs the latest debug APK with `adb install -r`.

```bash
scripts/install-debug-apk.sh
```

## `commit-local-changes.sh`

After repo/global git identity is configured, verifies and commits the current prepared changeset.

```bash
scripts/commit-local-changes.sh
```
