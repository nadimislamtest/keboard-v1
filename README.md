# Shimul Keyboard

A clean-room Android keyboard implementation built with Kotlin and Android's InputMethodService. This project does not embed or depend on HeliBoard/HeliBorg source code.

## Features in this first independent build
- Native Android IME service with English QWERTY layout.
- Bangla phonetic conversion for common Latin-to-Bengali sequences.
- Direct speech recognition through the phone's configured speech provider (Google Speech Services can be selected on devices where installed).
- Clipboard paste shortcut, emoji/toolbar entry point, shift, symbols and enter.
- AMOLED dark settings, language toggles, haptic and sound preferences.
- Android 8.0+ (API 26) minimum.

## Build
Run `./gradlew assembleDebug assembleRelease`.

## Notes
Google Speech Services is an external Android speech provider and requires its own language models and microphone permission. Bengali phonetic conversion in this initial version is a compact rule-based transliterator, not a complete Avro/Borno dictionary engine. The codebase is independently implemented.
