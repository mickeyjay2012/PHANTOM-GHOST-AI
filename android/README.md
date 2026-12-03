# Android app

This is the first Android client for Phantom Ghost, built with Kotlin and Jetpack Compose.

## Requirements

- Android Studio with support for Android Gradle Plugin 8.13.x.
- JDK 17.
- Android SDK Platform 36.
- An emulator or Android device running API 26 or newer.

## Open and run

1. Open this `android/` directory in Android Studio.
2. Allow Gradle to sync and install any missing SDK components.
3. Select the `app` run configuration.
4. Run on an emulator or connected device.

If you use the command line, generate the Gradle wrapper from this directory with a compatible Gradle 8.13 installation using `gradle wrapper --gradle-version 8.13`, then use `./gradlew :app:assembleDebug`.

## Current scope

The current app is a visual foundation screen only. It does not yet connect to an AI model, microphone, camera, account system, memory service, or phone automation.