# Språk Phase 1 Spec

Språk is a personal-use Android conversation translator for Thai ↔ English/Finnish/Swedish conversations.

## Approved scope

- Azure-only backend for phase 1
- Push-to-talk for Ken's own speech
- Tap start/stop continuous listening for remote speakers
- Manual speaker tagging for Thai/custom speakers
- Configurable language pair across Thai, English, Finnish, and Swedish
- One-screen modern Compose UI for trip use
- On-device persistence for settings, speakers, and conversation history
- Text-only or text + speech output
- Transcript clear and Android text-share export actions

## Runtime expectations

- Live speech recognition requires microphone permission and complete Azure Speech + Translator config.
- Saved Azure settings override blank build defaults while still falling back to build-time config.
- Device validation is still required for real microphone recognition and Azure Speech SDK behavior on Android hardware.
