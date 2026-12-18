# Nexvor Screensaver

A native Kotlin Android TV ambient display and DreamService, designed for landscape televisions and D-pad navigation.

## Nexvor Screensaver 1.2.0

This release upgrades the original prototype with a Updated feature set:

1. Multi-image selection from internal storage and USB providers.
2. Direct HTTP/HTTPS image URL support.
3. Configurable slideshow intervals (30 seconds to 10 minutes).
4. Deterministic shuffled slideshow mode.
5. Cross-fade transitions between images.
6. Four visual themes: Aurora, Midnight, Sunset and Mono.
7. Adjustable background dimming.
8. Independent visibility controls for clock, date, weather and brand.
9. 12/24-hour clock preference.
10. Persian calendar locale for the date display.
11. Right-to-left text layout for Persian labels.
12. Burn-in mitigation using subtle periodic layout shifts.
13. Downsampled image decoding and a bounded remote-image download size.
14. Automatic weather refresh, manual connection test, readable error messages and ten-minute cache.
15. Card-based TV settings, clearer Persian typography, clock font styles, expanded slideshow intervals, weather diagnostics, fullscreen preview and Android DreamService integration.

## Weather provider

The default provider is Runama Weather:

https://weather.runama.com/api/weather.php

The app requests current conditions for the configured city and displays temperature, Persian condition text and humidity when available. Weather is cached for ten minutes. When a refresh fails, the last cached value for the same city is kept on screen.

Runama describes its upstream sources as varying by region. The API is Persian-language, but its underlying observations are not necessarily produced by an Iranian government agency.

## Image handling

Up to eight locally selected images can be retained. The app uses Android's Storage Access Framework and persistable URI permissions, so USB storage is available when the TV's document picker exposes it. Images are downsampled to reduce memory use. A remote URL must point directly to an image resource; remote downloads are size-limited and happen off the UI thread.

## Build

Requirements: JDK 17, Android SDK 35 and Gradle 8.9.

Run gradle assembleDebug from this directory.

APK output: app/build/outputs/apk/debug/app-debug.apk

GitHub Actions workflow: .github/workflows/nexvor-screensaver-android.yml

## Target device notes

The application uses no native libraries and should be built as a regular Android APK. The user's G Plus television reports Android 14 and 32-bit ARM (armeabi-v7a); build output still needs to be installed and verified on that physical TV before calling the release device-tested.

Package: ir.nexvor.screensaver
Minimum Android: 6.0 (API 23)
Target SDK: 28 for broad Android TV compatibility.
