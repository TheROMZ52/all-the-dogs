# Nexvor Screensaver

Native Android screensaver for Android TV, implemented with Kotlin and Android DreamService.

## Current prototype

- Android DreamService registration
- TV-friendly settings activity
- Persistent background image selection through Android Storage Access Framework (USB drives and internal storage when exposed by the system picker)
- City preference
- Full-screen preview
- Persian-localized date and live system clock
- Current weather integration through Runama's Persian-language public API
- Ten-minute weather cache to avoid unnecessary requests
- GitHub Actions debug APK workflow

## Weather provider

The first provider is Runama Weather:

`https://weather.runama.com/api/weather.php`

It currently requires no API token. The app requests only the current-conditions payload for the city configured in settings and displays temperature, Persian condition text, and humidity when available. Attribution is shown in the screensaver UI.

Runama describes its upstream weather sources as a mix of national meteorological providers depending on the region; the API endpoint is Persian-language, but its underlying observations/forecasts are not necessarily produced by an Iranian government agency. Provider availability and response format should be monitored before relying on it in production.

## Build

From this directory, with JDK 17, Android SDK 35 and Gradle 8.9 installed:

```bash
gradle assembleDebug
```

APK output:

`app/build/outputs/apk/debug/app-debug.apk`

## Planned

- Weather provider selection and fallback
- Daily forecast
- Remote image download
- Slideshow and display interval controls
- Theme and typography customization
- Proper Jalali calendar conversion and TV remote navigation polish

## Notes

The weather integration is an initial implementation and has not yet been verified on the target G Plus television. The current build is a prototype, not a production release.

Package: `ir.nexvor.screensaver`
Minimum Android: 6.0 (API 23)
Target SDK: 28 for broad Android TV compatibility.
