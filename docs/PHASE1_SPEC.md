# Språk Phase 1 Spec

Språk is a personal-use Android conversation translator for multilingual conversations.

## Approved scope

- Azure-only backend for phase 1
- Push-to-talk for Ken's own speech
- Tap start/stop continuous listening for remote speakers
- Manual speaker tagging for speaker presets and custom speakers
- Freely configurable source and target languages in settings
- One-screen modern Compose UI for trip use
- On-device persistence for settings, speakers, and conversation history
- Text-only or text + speech output
- Transcript clear and Android text-share export actions

## Runtime expectations

- Live speech recognition requires microphone permission and complete Azure Speech + Translator config.
- Saved Azure settings override blank build defaults while still falling back to build-time config.
- Source and target languages are chosen independently from the settings page and then used for speech recognition, translation, and transcript playback.
- Legacy transcript language metadata should still restore cleanly after app updates.
- Device validation is still required for real microphone recognition and Azure Speech SDK behavior on Android hardware.
