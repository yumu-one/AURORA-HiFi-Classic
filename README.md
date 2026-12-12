# AURORA Hi-Fi — Classic

Local Hi-Fi music player for Android 4.4+ (API 19+).

## Current Classic build
Version 0.6.0 — expanded player and immersive lyrics.
- Tap the compact playback deck to open a full-screen player; use the down control or Back to collapse.
- Full synchronized LRC lyrics with active-line emphasis and automatic scrolling.
- Select a local image as the player background; the image URI and blur setting persist across launches.
- Adjustable background blur, processed on a downscaled bitmap for legacy Android compatibility, with a dark readability overlay.
- Existing local library scan, folder selection, embedded cover art and manual/sidecar LRC import remain available.
- UI direction: restrained reference-audio instrument styling; fewer decorative cards and gradients.

## Compatibility and audio limitations
Minimum SDK 19; compile SDK 33; target SDK 30; Java 8; Android Gradle Plugin 7.4.2; Gradle 7.5.1; JDK 11.
Playback still uses Android MediaPlayer. This build does not yet implement a foreground playback service, notification/media-session controls, DSP processing, USB-exclusive output or verified bit-perfect playback. USB DAC capabilities and device-specific behavior require physical testing. Build success is not equivalent to device validation.

## Build
GitHub Actions builds a debug APK on pushes to main/master and manual workflow dispatch.
