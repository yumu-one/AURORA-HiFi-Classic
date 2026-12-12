# AURORA Hi-Fi Classic 0.3.0

Android 4.4+ local music player prototype.

## Features
- Local music library scan through MediaStore
- Playback controls and seek bar
- Manual LRC import and synchronized lyric display

## Build
Minimum SDK 19; compile SDK 33; target SDK 28; Java 8; Android Gradle Plugin 7.4.2; Gradle 7.5.1; JDK 11.

GitHub Actions builds a debug APK on pushes to main/master and manual workflow dispatch. Artifact: `AURORA-HiFi-Classic-0.3.0-debug`.

This is source code, not a prebuilt APK. Device compatibility and USB DAC output require physical testing. USB exclusive output, Bit-Perfect verification, background playback, EQ/DSP, and album artwork are not implemented in 0.3.0.