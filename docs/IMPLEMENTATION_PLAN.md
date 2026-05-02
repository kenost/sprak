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
- Language-pair selectors for Thai/English/Finnish/Swedish with settings persistence
- Runtime permission hardening: capture is stopped when microphone permission is revoked and live capture buttons are disabled until permission is granted
- Azure config readiness surfaced on the conversation screen; live capture is blocked until Speech + Translator config is ready
- Speaker creation/editing/deletion UI with persisted speaker list and active-speaker restore; default speakers are protected from deletion
- Unit tests for state machine, view model behavior, settings, persistence, language-pair changes, config readiness, permission revocation, persisted speakers, speaker deletion, and audio-capture handoff

## Still to implement next
- Device validation of Azure Speech recognition on real Android hardware
- Transcript partial/final streaming updates

## Local verification status
JVM-side Gradle verification has previously produced unit-test reports and a debug APK in `app/build/`. Current heartbeat verification is blocked because this runtime does not expose `java`/`JAVA_HOME`; device/emulator-backed Android tests still depend on an attached runtime target.
