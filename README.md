# AURORA Hi-Fi — Classic

Local Hi-Fi music player for Android 7.0+ (API 24+).

## Current Classic build
Version 0.15.0 — Android 7.0+ compatibility baseline and Halcyon-inspired Java UI rebuild.
- Tap or long-press the compact cover to expand it into the full-screen player with a cover-led reveal animation.
- Full synchronized LRC lyrics with active-line emphasis and automatic scrolling.
- Select a local image as the player background; the image URI and blur setting persist across launches.
- Adjustable background blur, processed on a downscaled bitmap for legacy Android compatibility, with a dark readability overlay.
- Add and combine multiple SAF music folders; remove individual folders or clear the folder list. Duplicate tracks are filtered during combined scans.\n- Settings redesigned as compact grouped rows showing current preferences.\n- Background image crop editor supports drag-to-position and pinch-to-zoom; applies a portrait crop before blur processing.\n- Existing local library scan, embedded cover art and manual/sidecar LRC import remain available.
- UI direction: restrained reference-audio instrument styling; fewer decorative cards and gradients.

## Compatibility and audio limitations
Minimum SDK 24; compile SDK 33; target SDK 30; Java 8; Android Gradle Plugin 7.4.2; Gradle 7.5.1; JDK 11.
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


## Version 0.12.0
- Rebuilds the expanded player around a full-width 4:3 album-cover hero, with title and artist aligned at the lower-left.
- Places the seek bar, elapsed/total time and detected audio container, sample rate and channel count beneath the cover.
- Centers previous, play/pause and next controls in one row.
- Adds separate Lyrics and Play Queue destinations.
- Lyrics mode moves the cover to the upper-left beside track metadata; the active line is enlarged and emphasized while surrounding lines progressively soften.
- The mini-player cover can be tapped or long-pressed. Expansion animates an image overlay from the thumbnail into the large cover area.
- Audio format details are read from the Android MediaExtractor when the selected file exposes them. Bit depth is shown as unavailable when the platform does not report it; it is not guessed.


## Version 0.14.0
- Raises the minimum supported Android version from Android 4.4 (API 19) to Android 7.0 Nougat (API 24).
- Keeps the Classic application implemented in Java and platform Views; no Compose migration is introduced.
- This allows the UI implementation to rely on newer platform behavior while preserving a lightweight legacy-compatible architecture.


### 0.14.0 — Halcyon-inspired player refinement
- Refined the album-cover opening morph: the artwork expands from the mini-player cover into the 4:3 player hero with a rounded-to-square outline transition.
- Mini-player metadata now shows artist and album details instead of a static placeholder.
- Kept the implementation in Java native Views with Android 7.0 (API 24) as the minimum supported version.


### 0.15.0 — Halcyon visual rebuild
- Rebuilt the library landing page with a compact top bar, pill search field, album-art-first song list, mini-player dock and floating capsule navigation.
- Reworked the expanded player around a square album-art canvas, centered transport controls, playback progress and separate lyrics / queue destinations.
- Kept playback, folder import, metadata extraction and LRC parsing in the existing Java implementation; minimum Android version remains API 24.
