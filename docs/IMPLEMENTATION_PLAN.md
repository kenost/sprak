# Språk Implementation Plan

## Phase 1 implemented in this scaffold
- Android project skeleton (Gradle Kotlin DSL)
- Jetpack Compose single-screen conversation UI
- Conversation state models
- Manual speaker tagging model
- Push-to-talk / start-stop listening interaction model
- Azure conversation service abstraction
- Azure Translator REST integration
- Azure TTS REST integration with Android playback
- Azure Speech SDK microphone capture controller
- Audio capture event pipeline from partial/final transcripts into translation turns
- Source and target language selectors with settings persistence and legacy transcript-language restore compatibility
- Runtime permission hardening: capture is stopped when microphone permission is revoked and live capture buttons are disabled until permission is granted
- Azure config readiness surfaced on the conversation screen; live capture is blocked until Speech + Translator config is ready and stopped if config becomes incomplete
- Settings screen reports exactly which Azure fields are missing
- Speaker creation/editing/deletion UI with persisted speaker list and active-speaker restore; default speakers are protected from deletion and duplicate speaker names are rejected
- Transcript finalization now inserts an immediate processing row, then replaces it with the translated result or a persisted failed row
- Clear transcript action that removes in-memory and persisted history
- Share/export transcript action using Android text sharing
- Audio availability now reflects whether TTS actually returned playable bytes
- Unit tests for state machine, view model behavior, settings, persistence, language-pair changes, language-code normalization, config readiness, missing Azure field reporting, permission/config revocation, persisted speakers, speaker deletion, duplicate speaker names, transcript processing rows, transcript clearing, transcript export formatting, TTS audio availability, audio-capture handoff, legacy transcript language mapping, and transcript archive escaping

## Still to implement next
- Execute `docs/DEVICE_TEST_PLAN.md` on Android hardware/emulator
- First-device install/polish pass
- Any follow-up polish that falls out of device validation

## Local verification status
Local verification is passing with local Gradle 8.9. Use `scripts/verify-local.sh` to run `git diff --check`, helper script syntax checks, `:app:testDebugUnitTest`, `:app:assembleDebug`, and APK SHA-256 output. The latest debug APK is `app/build/outputs/apk/debug/app-debug.apk` (71 MB, latest SHA-256 `0c516976c070820bdc05f1c38694154961ecc69ebef9c64a08d4e091e57a90ac`). Device/emulator-backed Android tests still depend on an attached runtime target.
