# AURORA Hi-Fi Classic — Player UI reference

## Source of truth

The default player interface follows the default, non-immersive Halcyon player page:
https://github.com/Kifranei/Halcyon

Do not use earlier AURORA-specific visual proposals as design requirements. Do not substitute the optional Apple Music, immersive lyrics, vinyl, fan-card, cinemascope, signal, or editorial player variants for Halcyon's default page.

## Porting rules

- Match the default Halcyon page hierarchy, proportions, typography, spacing, controls, lyrics presentation, and queue presentation.
- Keep AURORA's existing playback engine, media access, queue state, and Android Views implementation unless a change is required for parity.
- Preserve the current minimum Android API level unless a compatibility change is explicitly approved.
- Do not claim pixel-perfect parity without a same-device visual comparison.
- Treat upstream source as the implementation reference. Any adapted source must retain its upstream copyright and license notices and identify the local modifications.

## Verification

- Build and run unit tests after each meaningful porting step.
- Distinguish successful CI builds from real-device verification.
- Compare screenshots from the same screen size and playback state before declaring the port complete.

## Upstream attribution

Halcyon is developed by Kifranei and is licensed under Apache License 2.0. See `LICENSE-HALCYON.txt` and `THIRD_PARTY_NOTICES.md`.
