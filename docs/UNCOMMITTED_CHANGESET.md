# Uncommitted Changeset

This file summarizes the current local Språk changes so they are easy to review/commit once git identity is configured.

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
- Failures become failed transcript rows.
- Transcript history can be cleared from UI and persistence.
- Transcript history can be shared/exported through Android text sharing.

## Azure/settings UX

- Settings reports exactly which Azure fields are missing.
- Settings persistence now includes language pair and speaker list.
- TTS `audioAvailable` reflects actual non-empty synthesized audio bytes.

## Docs/scripts

- README refreshed with current scope and helper commands.
- Phase 1 spec expanded.
- Implementation plan updated with verification status.
- Device test plan added for first phone/emulator pass.
- `scripts/device-test-preflight.sh` added to report adb path, APK checksum, connected devices, install status, and optionally launch the app.
- `scripts/install-debug-apk.sh` added for adb install.
- `scripts/verify-local.sh` added for local test + debug APK verification.
- `scripts/README.md` added to document helper script usage.
- `scripts/commit-local-changes.sh` added as a guarded commit helper for this changeset once git identity is configured; it runs `scripts/verify-local.sh` before committing.

## Verification

Recently passing locally:

```bash
git diff --check
bash -n scripts/install-debug-apk.sh scripts/device-test-preflight.sh scripts/verify-local.sh scripts/commit-local-changes.sh
scripts/verify-local.sh
```

## Commit blocker

Git commit is blocked until `user.name` and `user.email` are configured for this repo or globally. After that, run:

```bash
scripts/commit-local-changes.sh
```
