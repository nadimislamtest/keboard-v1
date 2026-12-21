# Shimul Keyboard

A clean-room Android keyboard written in Kotlin with Android InputMethodService and a native Compose settings app. It is independently implemented and does not embed HeliBoard or HeliBorg code.

## Included features
- English QWERTY and Bangla phonetic typing.
- Predictive word suggestions while entering English words.
- Basic autocorrection, common typo fixes, and a personal dictionary.
- Local clipboard history for up to 20 recent copied text entries.
- Google Android speech recognition first, with system-provider fallback.
- Bengali and English speech recognition requests (availability depends on installed provider and downloaded models).
- Emoji shortcut, symbols, shift, backspace, space, and editor action key.
- AMOLED dark settings, haptic feedback, language and smart-typing controls.
- Android 8.0+ (API 26) minimum.

## Important limitations
This is a new independent implementation, not a clone of Gboard. Its initial English dictionary and autocorrect are compact and rule-based; suggestions are not yet a large on-device language model. Bangla phonetic conversion is a compact transliteration map, not the complete Borno/Avro engine. Clipboard history stores copied text locally in app preferences. Speech recognition requires an installed Android speech provider; Google service availability and Bangla model support vary by device.

## Build
Run `gradle assembleDebug assembleRelease` or use the included GitHub Actions workflow.
