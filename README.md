# Språk

Språk is a personal-use Android conversation translator focused on Thai ↔ English/Finnish/Swedish.

## Phase 1

- Azure-only backend integrations
- Push-to-talk for your own speech
- Tap to start/stop continuous listening for Thai
- Manual speaker tagging for multiple Thai speakers
- One-screen Jetpack Compose UI
- Local conversation history persisted on-device

## Project status

This repository now includes a working Azure backend path for Translator + TTS, Android-side playback plumbing for synthesized speech, Room-backed conversation history, and persistent Azure/configuration state backed by app settings/build defaults.

## Modules

- `app/` Android application
- `docs/` product and implementation docs

## Azure configuration

You can provide defaults at build time via Gradle properties or `local.properties`:

- `azureSpeechKey`
- `azureSpeechRegion`
- `azureTranslatorKey`
- `azureTranslatorRegion`

The settings screen can also store keys/regions on-device and those saved values override blanks while still falling back to build defaults. Conversation output mode, active speaker selection, and finalized transcript history are also restored locally across launches.
