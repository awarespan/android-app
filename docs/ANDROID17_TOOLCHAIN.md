# Android 17 toolchain baseline

This branch moves the Android app build to the Android 17.0 SDK baseline.

| Component | Version |
|---|---|
| Android Gradle Plugin | 9.1.1 |
| Gradle wrapper | 9.3.1 |
| Kotlin / KMP | 2.4.21 |
| Compose compiler Gradle plugin | 2.4.21 |
| KSP | 2.3.16 |
| Dagger / Hilt | 2.61 |
| Room | 2.8.5 |
| compileSdk | 37.0 (release 37, minorApiLevel = 0) |
| targetSdk | 37 |

AGP 9.1.1 is the minimum documented AGP release for Android API 37.0 and requires Gradle 9.3.1 and JDK 17. The migration uses AGP's built-in Kotlin support, the Kotlin-matched Compose compiler plugin, and KSP2. Dagger/Hilt 2.60+ with KSP 2.3.9+ is the supported KSP path. Room 2.7.0+ is required for KSP2/Kotlin 2.x support, so Room is upgraded to 2.8.5.

## Android 18

Android 18 is currently Beta (API 38). The current stable AGP line supports Android API 37, not API 38, so this branch does not set targetSdk to 38 or claim Android 18 SDK compilation. The app can and should be runtime-tested on Android 18 Beta while built against API 37.0. Once AGP supports API 38 and the Android 18 SDK reaches the appropriate release milestone, a separate change can raise compileSdk/targetSdk to 38 after behavior-change testing.

## CI

CI explicitly installs platforms;android-37.0 and build-tools;37.0.0 before running unit tests and assembling the debug APK. Emulator validation is handled by the adaptive UI smoke workflow and uses the versioned 37.0 system image identifier.

## Android 18 Beta preview target

The default build remains compileSdk 37.0 / targetSdk 37 for the stable Android 17 baseline. An opt-in preview build is available with:

    ./gradlew -Pandroid18Preview=true assembleDebug

This switches the app to compileSdkPreview = Dev and targetSdkPreview = Dev. Android 18 Beta 1 publishes platform package android-38.0-beta1 and documents a build-tools 38.0.0-rc1 issue. The public SDK repository exposes 38.0.0-rc2 (but not 37.0.2), so the preview job tests against rc2. CI installs the beta platform and aliases its Dev preview codename directory for the Gradle preview DSL. Android CI attempts this preview build in a non-blocking job because the SDK is still Beta. It must not be used as the production release configuration.
