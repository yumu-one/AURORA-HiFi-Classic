# Third-party notices

## Halcyon

- Project: Halcyon Android music player
- Upstream: https://github.com/Kifranei/Halcyon
- Copyright: Kifranei and Halcyon contributors
- License: Apache License 2.0
- License text: [LICENSE-HALCYON.txt](LICENSE-HALCYON.txt)

AURORA Hi-Fi Classic uses Halcyon's default, non-immersive player page as the reference for its player UI port. The first porting change adapts the expanded player's artwork geometry and typography in `MainActivity.java` (square artwork, 28dp horizontal inset, 14dp corner radius, and matching title/artist text sizes). The adaptation is not a pixel-perfect copy and has not yet been validated against same-device screenshots.

Halcyon's optional player styles are not the default reference. AURORA retains its existing Java Views implementation and Android compatibility target.
