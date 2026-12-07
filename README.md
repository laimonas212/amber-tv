# Amber TV

A lightweight, ad-free Android TV launcher for Philips Google TV.

## Design goals

- Native Kotlin + Jetpack Compose for TV, designed for 10-foot viewing and D-pad navigation.
- Two home layouts: Dock and List, with smooth focus scrolling and cached app icons.
- Installed TV app discovery and direct app launching.
- User profiles with separate launcher settings and dock configuration.
- Amber Clear app icons (transparent, no icon-pack dependency).
- Online wallpaper gallery only. The selected background is a single static image cached on disk.
- Basic Dark / Light appearance and accent colour.
- Optional Inter from Google Fonts, fetched only when selected and cached on-device. No font files are bundled in the APK.
- Home-button accessibility service for TV remotes.

The launcher intentionally has no weather module, screensaver, bundled wallpaper pack, external icon packs, animated backgrounds, glass tint controls or boot splash.

## Target device

Diagnostics supplied by the owner:

| Property | Value |
|---|---|
| Manufacturer | TPV |
| Model | Philips Google TV TA1 |
| Device / board | PH1M_WW_9972 |
| Android | 14 |
| SDK | 34 |
| Build | UKN2.241117.001 / 3000669 |
| Google launcher | `com.google.android.apps.tv.launcherx` |
| Philips HOME resolver | `org.droidtv.homeintentresolver` |

## Build

Requirements: JDK 17 and Android SDK Platform 35. The included Gradle Wrapper downloads the configured Gradle version automatically.

The default Gradle task builds the minified release APK:

```bash
./gradlew
# or explicitly:
./gradlew :app:assembleRelease
```

Install without changing the default launcher:

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

The release variant is non-debuggable, uses R8 code shrinking and resource shrinking, and is signed with the debug key for convenient local installation. GitHub Actions also builds and uploads the release APK as the `amber-tv-release` artifact.

For development, a debuggable APK can still be built explicitly:

```bash
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Android only allows an in-place update when the signing key matches the installed app. If `adb install -r` reports a signature mismatch, uninstall the old build first.

## HOME testing and rollback

First test Amber TV as a normal app. Only then change the default HOME app.

Check Android's current HOME resolution:

```bash
adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME
adb shell cmd package query-activities --brief -a android.intent.action.MAIN -c android.intent.category.HOME
```

If Android presents the HOME app chooser, select Amber TV and choose Always. If the Philips resolver intercepts HOME, collect diagnostics before attempting any workaround:

```bash
adb shell dumpsys package org.droidtv.homeintentresolver
adb shell dumpsys package dev.amber.tv
adb shell cmd role holders android.app.role.HOME
```

To restore Google TV as the default HOME app (where supported):

```bash
adb shell cmd package set-home-activity com.google.android.apps.tv.launcherx/.home.HomeActivity
```

The exact HOME routing on Philips firmware may differ. No system package is disabled by this project or its installer.

## Status

The lightweight launcher keeps app discovery, launch actions, the Dock/List layouts, smooth focus scrolling, icon caching, profiles, online wallpaper selection and the Home-button service. Validate the release APK on the Philips TA1 device, then refine focus/layout and HOME-key routing from real-device testing.
