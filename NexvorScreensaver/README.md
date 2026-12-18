# Nexvor Screensaver

Native Android screensaver for Android TV, implemented with Kotlin and Android DreamService.

## Current prototype

- Android DreamService registration
- TV-friendly settings activity
- Persistent background image selection through Android Storage Access Framework (USB drives and internal storage when exposed by the system picker)
- City preference
- Full-screen preview
- Persian-localized date and live system clock
- GitHub Actions debug APK workflow

## Build

From this directory, with JDK 17, Android SDK 35 and Gradle 8.9 installed:

```bash
gradle assembleDebug
```

APK output:

`app/build/outputs/apk/debug/app-debug.apk`

## Notes

Weather API integration, remote image URL downloads, slideshow controls, and visual customization are planned follow-up features. The current weather area is a placeholder, not a live forecast yet.

Package: `ir.nexvor.screensaver`
Minimum Android: 6.0 (API 23)
Target SDK: 28 for broad Android TV compatibility.
