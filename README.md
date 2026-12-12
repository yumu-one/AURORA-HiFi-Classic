# AURORA Hi-Fi — Classic

Professional local Hi-Fi player for Android 4.4+ (API 19+).

## Product direction
- Instrument-inspired dark graphite interface with restrained silver accents.
- Local library, searchable track list, compact transport deck and synchronized LRC lyrics.
- Classic uses Java and Android Views to preserve API 19 compatibility.
- Modern is a separate Kotlin/Compose product line; it shares the AURORA design language, not the Classic runtime.

## Current Classic build
Version 0.5.0 — folder library, artwork and lyrics update.
- Choose a music folder through Android's system folder picker; persisted folder permission and recursive scan
- Android 11+ all-files access settings shortcut, with legacy audio permission fallback
- Embedded album artwork display in the playback dock
- Automatic same-folder `.lrc` sidecar matching plus manual LRC import
- Search by title, artist and album; playback and seek bar
- Dark reference-audio visual system

## Compatibility and audio limitations
Minimum SDK 19; compile SDK 33; target SDK 30; Java 8; Android Gradle Plugin 7.4.2; Gradle 7.5.1; JDK 11.
This build still uses Android MediaPlayer. It does not yet implement a foreground playback service, notification/media-session controls, DSP processing, USB-exclusive output or verified bit-perfect playback. USB DAC capabilities must be queried on a physical device; no maximum sample rate or bit depth is assumed.

## Build
GitHub Actions builds a debug APK on pushes to main/master and manual workflow dispatch. Device compatibility and USB DAC output require physical testing.
