# AURORA Hi-Fi Modern 0.1.0

Modern Android product line (Android 8.0+, API 26+), Kotlin + Jetpack Compose.

This initial foundation establishes the shared graphite/silver design language and a searchable MediaStore library scanner. Media3 dependencies are included for the upcoming playback engine; playback, foreground media session, USB DAC routing, DSP and bit-perfect verification are not yet implemented.

Build with JDK 17 and Gradle 8.9:
`gradle -p modern --no-daemon assembleDebug`

Classic remains a separate Java/Views application with minSdk 19.
