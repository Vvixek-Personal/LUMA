# LUMA

**A calm, photo-first gallery for Android.**

LUMA is a native Android gallery project built with Kotlin and Jetpack Compose. It brings photos and videos from the device library into a focused interface, with tools for browsing, organizing, viewing, and making lightweight edits.

> **Development status:** LUMA is actively being worked on. Features and behavior may change, and this repository should be treated as a work in progress rather than a stable production release.

## What’s included

The current source includes:

- **Photo and video library** — reads local media through Android's MediaStore and watches for library changes.
- **Gallery browsing** — date-based grouping, search, media filters, sorting, adjustable grid sizes, and pull-to-refresh.
- **Albums** — browse device albums and create/manage custom in-app albums.
- **Favorites and Hidden** — mark favorite items and place selected media in a PIN-gated Hidden view. The Hidden view is an app-level access feature, not encrypted or a substitute for a secure vault.
- **Photo and video viewing** — swipe through media, view item details, share items, and use supported viewer actions.
- **Video playback and Reels-style browsing** — Media3-based playback and vertical browsing for videos identified as reels/short-form clips.
- **Basic photo editing** — rotate an image and apply Original, Mono, Warm, or Cool looks before saving an edited copy to the gallery.
- **Personalization** — system/light/dark theme options, haptics, and settings for grid, date grouping, and video playback behavior.

This list describes functionality present in the repository; it is not a promise that every feature is fully polished on every device.

## Tech stack

| Area | Technology |
| --- | --- |
| Language | Kotlin |
| UI | Jetpack Compose |
| Design components | Material 3 |
| Image loading | Coil 3 |
| Video playback | AndroidX Media3 / ExoPlayer |
| Navigation | Navigation Compose |
| App state | AndroidX Lifecycle ViewModel and Kotlin Flow |
| Preferences | Jetpack DataStore Preferences |
| Serialization | kotlinx.serialization |
| Build system | Gradle Kotlin DSL |

## Requirements

- Android Studio with Android SDK support for API 36
- JDK 17
- Android SDK Platform 36 and Build Tools 36.0.0
- Gradle wrapper (included in this repository)

**Device compatibility:** minimum SDK 24 (Android 7.0). The project compiles against SDK 36 and targets SDK 36.

## Build and run

1. Clone the repository:

   ```bash
   git clone https://github.com/Vvixek-Personal/LUMA.git
   cd LUMA
   ```

2. Open the project in Android Studio and allow Gradle to sync, or build from a terminal:

   **macOS / Linux**
   ```bash
   ./gradlew assembleDebug
   ```

   **Windows**
   ```bat
   gradlew.bat assembleDebug
   ```

3. To install the debug build on a connected device:

   **macOS / Linux**
   ```bash
   ./gradlew installDebug
   ```

   **Windows**
   ```bat
   gradlew.bat installDebug
   ```

The debug APK is normally generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

The app needs access to photos and videos to populate the gallery. Android's permission flow is handled in the app, including the selected-media access flow on supported Android versions. Grant the requested access on the device to see your media.

## Project layout

```text
.
├── app/
│   ├── src/main/
│   │   ├── java/com/agon/app/
│   │   │   ├── data/          # Media access, models, permissions, preferences
│   │   │   ├── ui/
│   │   │   │   ├── components/# Reusable gallery and player UI
│   │   │   │   ├── motion/    # Motion helpers
│   │   │   │   ├── screens/   # Gallery, albums, viewer, editor, settings
│   │   │   │   └── theme/     # Colors, typography, app theme
│   │   │   ├── viewmodel/     # Gallery state and actions
│   │   │   └── MainActivity.kt
│   │   └── res/               # App resources and launcher assets
│   └── build.gradle.kts
├── gradle/
│   └── wrapper/
├── build.gradle.kts
├── settings.gradle.kts
└── gradlew
```

## Permissions and media access

LUMA requests the Android permissions needed to read images and videos from the device. The manifest also declares Internet access and wallpaper-setting permission for app functionality. Media permissions are handled according to Android version, including partial/selected photo and video access on supported releases.

LUMA's gallery index is built from media available through the device's MediaStore. It does not imply that the app can access files that Android has not made available to it.

## Development notes

- The Android application ID is `com.agon.app`.
- The app module uses Java 17 bytecode compatibility.
- The project includes a Gradle wrapper; use it to build with the repository's configured Gradle version.
- The current Gradle configuration points to a repository-level **debug** keystore. It must not be used as a production release key. Configure release signing with a private keystore and secrets kept outside source control before distributing a release build.
- No automated test suite or release workflow is documented here yet; check the repository for the latest development state.

## Contributing and feedback

LUMA is open to bug reports, ideas, and practical improvements. Before opening an issue, check the existing issues and include useful details such as:

- Android version and device model
- Steps to reproduce the problem
- Expected behavior and what happened instead
- Relevant screenshots or logs, with personal media and private information removed

Please avoid attaching personal photos or videos from your device.

## License

No `LICENSE` file is currently included in this repository. Until a license is added, the project remains subject to the default copyright rules; public visibility does not by itself grant permission to redistribute or reuse the code.

## Creator & Brand

**Created and maintained by Vivek Singh**  
**Glow Labs** — independent software projects and product experiments.

- GitHub: [@Vvixek-Personal](https://github.com/Vvixek-Personal)

© 2026 Vivek Singh · Glow Labs. All rights reserved unless a separate license in this repository states otherwise.
