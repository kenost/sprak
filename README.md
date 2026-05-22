# Språk

Språk is a personal-use Android conversation translator for multilingual conversations.

## Phase 1

- Azure-only backend integrations
- Push-to-talk for your own speech
- Tap to start/stop continuous listening for remote speakers
- Manual speaker tagging for multiple Thai/custom speakers
- Freely configurable source and target languages in settings
- One-screen Jetpack Compose UI
- Local conversation history persisted on-device
- Text-only or text + speech output
- Transcript clear and Android text-share export actions

## Project status

The app now includes working Azure Speech recognition, Translator, and TTS paths; Android-side playback plumbing for synthesized speech; Room-backed conversation history; persisted speaker, language-pair, and output settings; legacy transcript-language restore compatibility; and Azure config readiness UX backed by app settings and build defaults. Users can choose the source and target languages independently from the settings page, and those selections drive both live recognition/translation and transcript playback.

## Modules

- `app/` Android application
- `docs/` product, implementation, and device-test docs

## Azure configuration

You can provide defaults at build time via Gradle properties or `local.properties`:

- `azureSpeechKey`
- `azureSpeechRegion`
- `azureTranslatorKey`
- `azureTranslatorRegion`

The settings screen can also store keys/regions on-device and those saved values override blanks while still falling back to build defaults. Conversation output mode, source language, target language, speaker list, active speaker selection, and finalized transcript history are restored locally across launches.

## Local verification

Current local checks pass with the bundled Gradle 8.9 distribution:

```bash
scripts/verify-local.sh
```

That helper runs `git diff --check`, script syntax checks, unit tests, and debug APK assembly, then prints the APK SHA-256. The latest debug APK was produced at `app/build/outputs/apk/debug/app-debug.apk`.

For the first phone/emulator pass, see `docs/DEVICE_TEST_PLAN.md`. If a device is connected and authorized, `scripts/install-debug-apk.sh` installs the latest debug APK with `adb install -r`.
