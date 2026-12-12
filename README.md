# AURORA Hi-Fi — Classic

Local Hi-Fi music player for Android 4.4+ (API 19+).

## Current Classic build
Version 0.9.0 — reliable image cropping and system theme support.
- Tap the compact playback deck to open a full-screen player; use the down control or Back to collapse.
- Full synchronized LRC lyrics with active-line emphasis and automatic scrolling.
- Select a local image as the player background; the image URI and blur setting persist across launches.
- Adjustable background blur, processed on a downscaled bitmap for legacy Android compatibility, with a dark readability overlay.
- Add and combine multiple SAF music folders; remove individual folders or clear the folder list. Duplicate tracks are filtered during combined scans.\n- Settings redesigned as compact grouped rows showing current preferences.\n- Background image crop editor supports drag-to-position and pinch-to-zoom; applies a portrait crop before blur processing.\n- Existing local library scan, embedded cover art and manual/sidecar LRC import remain available.
- UI direction: restrained reference-audio instrument styling; fewer decorative cards and gradients.

## Compatibility and audio limitations
Minimum SDK 19; compile SDK 33; target SDK 30; Java 8; Android Gradle Plugin 7.4.2; Gradle 7.5.1; JDK 11.
Playback still uses Android MediaPlayer. This build does not yet implement a foreground playback service, notification/media-session controls, DSP processing, USB-exclusive output or verified bit-perfect playback. USB DAC capabilities and device-specific behavior require physical testing. Build success is not equivalent to device validation.

## Build
GitHub Actions builds a debug APK on pushes to main/master and manual workflow dispatch.


## Version 0.8.0 motion
- Full-screen player expands and collapses with restrained fade, vertical translation and scale transitions.
- Back navigation from the expanded player uses the same animated collapse path, providing a predictive-return-style preview while retaining Android 4.4 compatibility.
- Active lyric emphasis animates scale and opacity; the lyric list fades/slides in and smoothly scrolls to the active line.
- Settings panel and setting rows use short staggered entrance and press feedback animations.
- Motion is implemented with platform ViewPropertyAnimator APIs; no AndroidX dependency or newer-only animation API is required.


## Version 0.9.0
- Fixes loading and reopening cropped background images by handling both `content://` and app-private `file://` URIs.
- Adds bounded image decoding to avoid oversized bitmap allocation and clearer image-read errors.
- Default color profile follows the device light/dark appearance; the four manual color profiles remain selectable.
- Applies a restrained product-specific design review inspired by the Unslop project, without adding runtime dependencies.
