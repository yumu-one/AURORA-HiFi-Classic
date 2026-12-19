# Third-party notices

## Halcyon

- Project: Halcyon Android music player
- Upstream: https://github.com/Kifranei/Halcyon
- Copyright: Kifranei and Halcyon contributors
- License: Apache License 2.0
- License text: [LICENSE-HALCYON.txt](LICENSE-HALCYON.txt)

The Classic player UI now ports and adapts selected interaction and rendering concepts from these Halcyon source files:

- `ui/player/PlayerMorph.kt`: one shared 0..1 morph progress, mini-player/artwork bounds, clipped expanding surface, and artwork handoff.
- `ui/player/MiniPlayerOpeningGesture.kt` and `ui/player/PlayerDismissMotionHost.kt`: reversible finger tracking, velocity-aware settling, and shared open/close endpoints.
- `ui/components/GlassPill.kt` and `ui/components/GlassEffect.kt`: backdrop sampling, blur, tint, and edge treatment.

These behaviors have been reimplemented and modified for the existing Android Java View hierarchy in `app/src/main/java/com/aurora/hifi/classic/MainActivity.java`. The Classic app retains its existing native audio engines and does not include Halcyon's Compose/Miuix runtime. The backdrop renderer uses a frame-sampled root bitmap with Android GPU `RenderEffect` blur on API 31 and later; it is not the upstream Compose `drawBackdrop` implementation.

This port is a visual/interaction adaptation, not a claim of pixel-perfect source equivalence. Build success does not establish device-level animation smoothness or blur performance; those still require on-device verification.
