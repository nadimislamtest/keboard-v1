# Shimul Keyboard

A customized GPL-3.0 Android keyboard based on the Kiebord (Borno Community Edition) project. The app keeps its own Shimul Keyboard package identity and icon while retaining the upstream keyboard engine and features.

## Included
- Bangla phonetic and fixed-layout input plus English QWERTY
- Rust-native transliteration, dictionary and gesture processing
- Swipe typing, suggestions and next-word prediction
- Clipboard history, pinning and text-editing tools
- Emoji search, system voice typing, one-handed mode and keyboard resizing
- Themes, haptics, custom layouts and language-pack support

## Build
Pushes to `shimul-kiebord-rebuild` import the pinned upstream source and run the Android release build. The release is optimized for ARM64 devices to avoid bundling unused x86 and 32-bit native libraries.

## License and attribution
This is a modified derivative of [Kiebord (Borno Community Edition)](https://github.com/JayedAhsan/Kiebord), licensed under GNU GPL-3.0. The upstream LICENSE and original attribution are retained. See `UPSTREAM_ATTRIBUTION.md` and `UPSTREAM_README.md`. This project is independently branded as Shimul Keyboard and is not affiliated with Codepotro.
