# Local Changeset / Push Handoff

This file summarizes Språk's local push state and the small helper/docs/test work that has landed on `main`.

## Current branch state

- `main` is currently ahead of `origin/main` by 1 local commit as of the latest local check (`git rev-list --left-right --count origin/main...HEAD` returned `0 1`).
- Local push is pending for the latest `Harden transcript archive escaping` commit; get Ken's confirmation before pushing.
- The working tree also has uncommitted language/playback/settings polish: flexible `AppLanguage` codes, language persistence/dropdowns, playback pauses live listening, language-code normalization coverage, and tests aligned with ISO language-code stub output.

## Recent commit stack

- `b6fd9d3` Add initial Android translator app
- `0116e51` Add speaker deletion controls
- `a19d836` Update local changes before pushing
- `e385394` Persist failed transcript rows
- `b01bc17` Fix main screen layout
- `9019da7` Cover failed transcript room mapping
- `ef283a1` Working version 1
- `f731769` Add code comments to significant Språk classes
- `915c56f` Add transcript archive functionality
- latest local commit: Harden transcript archive escaping

## Conversation UX

- Azure config readiness is tracked in conversation state.
- Listen and push-to-talk are disabled until microphone permission and Azure config are ready.
- Language pair selection supports Thai, English, Finnish, and Swedish.
- Custom speakers can be created, edited, deleted, and persisted.
- Default speakers are protected from deletion.
- Duplicate speaker names are rejected case-insensitively.

## Transcript UX

- Final transcripts immediately appear as processing rows.
- Successful translations replace processing rows with final rows.
- Failures become persisted failed transcript rows.
- Transcript history can be cleared from UI and persistence.
- Transcript history can be shared/exported through Android text sharing.
- Transcript archives preserve escaped separators/backslashes in stored segment fields.

## Azure/settings UX

- Settings reports exactly which Azure fields are missing.
- Settings persistence now includes language pair and speaker list.
- Language storage accepts both current ISO codes (`th`, `en`, `fi`, `sv`) and legacy enum names (`THAI`, `ENGLISH`, `FINNISH`, `SWEDISH`) case-insensitively, so existing transcript rows continue to restore correctly.
- TTS `audioAvailable` reflects actual non-empty synthesized audio bytes.

## Docs/scripts

- README refreshed with current scope and helper commands.
- Phase 1 spec expanded.
- Implementation plan updated with verification status.
- Device test plan added for first phone/emulator pass.
- `scripts/device-test-preflight.sh` reports adb path, APK checksum, connected devices, install status, and can optionally launch the app.
- `scripts/install-debug-apk.sh` installs the debug APK with clearer adb/device errors.
- `scripts/verify-local.sh` runs local verification and reports the debug APK SHA-256.
- `scripts/README.md` documents helper script usage.
- `scripts/commit-local-changes.sh` runs `scripts/verify-local.sh` before creating a local commit.

## Verification

Recently passing locally:

```bash
git diff --check
bash -n scripts/install-debug-apk.sh scripts/device-test-preflight.sh scripts/verify-local.sh scripts/commit-local-changes.sh
scripts/verify-local.sh
./gradle-8.9/bin/gradle :app:testDebugUnitTest --no-daemon
# Latest 2026-05-20 spike also passed: git diff --check; :app:testDebugUnitTest
```

Device/emulator validation remains blocked unless an authorized Android target is connected.

## Remaining external validation

When a target is connected and authorized, run:

```bash
scripts/device-test-preflight.sh
scripts/install-debug-apk.sh
scripts/device-test-preflight.sh --launch
```
