# AURORA Hi-Fi Classic — Design rules

AURORA is a local music player, not a generic dashboard. Its visual language comes from reference audio equipment: measured, tactile, quiet, and legible during long listening sessions.

## Product direction
- Character: precise, restrained, tactile.
- Material world: graphite metal, smoked glass, paper-white markings, physical controls.
- Rich moments: album artwork and the active lyric line. Keep the rest of the interface quiet.
- Signature detail: a thin playback position line and carefully typeset track metadata.

## Interface rules
- Prefer neutral surfaces and one restrained accent. Album art may carry its own colors.
- Avoid decorative gradients, glow, floating blobs, emoji labels, generic feature cards, and badges without real state.
- Use consistent spacing and aligned rows. Keep controls compact and recognizable.
- Chinese labels should be short and natural; do not add explanatory slogans beside obvious controls.
- Keep the system font unless a bundled typeface has a clear licensing and rendering reason.
- Use icons only when they improve recognition. Avoid decorative glyphs as substitutes for real controls.
- Preserve real product behavior and accessibility; visual cleanup must not hide permissions, playback state, or errors.

## Motion
- Motion should explain navigation or state changes.
- Use short opacity/translation transitions; avoid bounce, looping motion, and animating layout dimensions.
- Lyrics may smoothly scroll to the active line, but should not constantly drift.
- Respect Android's system animation scale and keep interactions usable on older devices.

## Review
- Review the rendered screen, not only source code, when a device or emulator is available.
- Remove only patterns that do not serve this product. Do not redesign a working screen just to make it different.
- Verify light and dark system appearance, large text, image selection, crop persistence, and low-memory behavior.

## Attribution
These principles are an AURORA-specific adaptation informed by **Unslop** by Damir Sokolovsky, licensed under CC BY 4.0: https://github.com/heydamir/unslop
