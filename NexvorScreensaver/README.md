# Nexvor Screensaver

A native Kotlin Android TV ambient display and DreamService, designed for landscape televisions and D-pad navigation.

## Nexvor Screensaver 1.3.0

This release focuses on a cleaner TV-first control center, a more expressive ambient display and resilient weather retrieval.

1. TV-first dashboard with grouped cards, readable Persian typography and visible D-pad focus states.
2. Two-column settings layout on wide displays, with a compact single-column layout on narrow screens.
3. Preview and Dream settings are available as primary actions.
4. Multi-image selection from internal storage and USB document providers.
5. Direct HTTP/HTTPS image URL support.
6. Configurable slideshow intervals (15 seconds to 30 minutes).
7. Adjustable cross-fade duration (1 to 7 seconds).
8. Deterministic shuffled slideshow mode.
9. Four visual themes: Aurora, Midnight, Sunset and Mono.
10. Adjustable background dimming.
11. Clock styles: light, balanced, condensed and rounded; adjustable clock size.
12. Independent visibility controls for clock, date, weather and brand.
13. 12/24-hour clock preference and Persian-calendar date formatting.
14. Burn-in mitigation using subtle periodic layout shifts.
15. Optional ambient motion, aurora ribbons and softly animated particles.
16. Downsampled image decoding and bounded remote-image downloads.
17. Weather diagnostics, ten-minute cache and stale-data display during outages.
18. Runama Weather is the primary provider; Open-Meteo geocoding and current conditions are used as a fallback if Runama cannot respond.

## Weather providers

The primary provider is Runama Weather:

https://weather.runama.com/api/

The app requests current conditions by city name in Persian or English and displays temperature, Persian condition text, humidity, apparent temperature and wind speed when available. Runama responses are cached for ten minutes. The app does not intentionally poll more frequently than the cache interval during normal screensaver operation.

If the primary service fails, the app resolves the city through Open-Meteo Geocoding and requests current conditions from Open-Meteo. The card identifies the provider currently supplying the data. A cached result for the same city is kept on screen when both providers fail, and the settings screen shows the last connection error.

Open-Meteo documentation:

https://open-meteo.com/en/docs

Weather data is informational and is not an official weather warning.

## Image handling

Up to eight locally selected images can be retained. The app uses Android's Storage Access Framework and persistable URI permissions, so USB storage is available when the TV's document picker exposes it. Images are downsampled to reduce memory use. A remote URL must point directly to an image resource; remote downloads are size-limited and happen off the UI thread.

## Build

Requirements: JDK 17, Android SDK 35 and Gradle 8.9.

Run gradle assembleDebug from this directory.

APK output: app/build/outputs/apk/debug/app-debug.apk

GitHub Actions workflow: .github/workflows/nexvor-screensaver-android.yml

## Target device notes

The application uses no native libraries and should be built as a regular Android APK. The target G Plus television reports Android 14 and 32-bit ARM (armeabi-v7a); build output still needs to be installed and verified on that physical TV before calling the release device-tested.

Package: ir.nexvor.screensaver

Minimum Android: 6.0 (API 23)

Target SDK: 28 for broad Android TV compatibility.
