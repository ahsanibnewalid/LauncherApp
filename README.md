# LauncherApp

A lightweight Android HOME launcher built with Kotlin, Jetpack Compose and Material 3.

## Features
- Android HOME / DEFAULT activity.
- Queries installed launchable activities.
- Alphabetically sorted app drawer with live search.
- Swipe-up gesture from the home surface.
- Up to five locally stored favourite apps.
- Long-press to pin or unpin.
- Removes stale favourites after package changes.
- Transparent wallpaper-backed home screen.
- Safe-drawing insets and keyboard-aware drawer.
- Back closes the drawer; Back on home is consumed.

## Requirements
- Android Studio with Android SDK 35.
- JDK 17.
- Gradle 8.9 (the GitHub Actions workflow installs Gradle).
- Android 8.0 (API 26) or newer.

## Build
Open this repository in Android Studio, allow Gradle sync, then select **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

Debug APK output:
`app/build/outputs/apk/debug/app-debug.apk`

## Install and choose as Home app
Install the APK on the device. On Samsung One UI, open **Settings > Apps > Choose default apps > Home app**, then select **LauncherApp**.

## Notes
- Test on the target Samsung device before using as the everyday launcher.
- System bar appearance and wallpaper transparency may vary by One UI version.
- A signed release APK requires a keystore. Keep the keystore and passwords private and outside this repository.
