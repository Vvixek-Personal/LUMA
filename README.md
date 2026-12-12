<div align="center">

# L U M A

### Your library, in a clearer light.

A native Android photo and video gallery focused on thoughtful browsing, media organization and an expressive editing workspace.

<br/>

<img src="https://img.shields.io/badge/ANDROID-NATIVE-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android" />
<img src="https://img.shields.io/badge/KOTLIN-ANDROID-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
<img src="https://img.shields.io/badge/JETPACK-COMPOSE-4285F4?style=for-the-badge" alt="Jetpack Compose" />
<img src="https://img.shields.io/badge/MEDIA3-VIDEO-59666C?style=for-the-badge" alt="Media3" />

<br/><br/>

<a href="https://github.com/Vvixek-Personal/LUMA"><img src="https://img.shields.io/badge/VIEW-REPOSITORY-161B22?style=for-the-badge&logo=github&logoColor=white" alt="View repository" /></a>
<a href="https://github.com/Vvixek-Personal/LUMA/issues"><img src="https://img.shields.io/badge/REPORT-AN_ISSUE-E5322D?style=for-the-badge" alt="Report an issue" /></a>

<br/><br/>

**Created by Vivek Singh · Glow Labs**

</div>

---

## Overview

LUMA is a native Android gallery project built with Kotlin and Jetpack Compose. It reads photos and videos from the device's MediaStore and provides screens for browsing, albums, viewing, video playback and editing.

The app is actively being developed. Feature behavior and the editor workspace may change as the project evolves.

## Gallery and media features

- **Device library:** load local images and videos through Android MediaStore and observe library changes.
- **Photos and albums:** browse the media grid, open device albums and create/manage custom in-app albums.
- **Date navigation:** group media by days, months or years, with adjustable grid and sorting preferences.
- **Search and filters:** search the library and filter photos and videos.
- **Favorites and Hidden:** favorite media and place selected items in a PIN-gated Hidden view.
- **Selection actions:** select multiple items and use the supported organization and sharing actions.
- **Photo viewer:** swipe through images, zoom, inspect details and use viewer actions.
- **Video playback:** play local video with AndroidX Media3.
- **Reels-style view:** browse supported short-form videos in a vertical player.
- **Preferences:** configure theme, haptics, media presentation and playback behavior.

The Hidden view is an app-level access feature; it should not be treated as encrypted storage or a secure vault.

## Editing workspace

The editor source includes modules for:

- Filters and image adjustments.
- Crop ratios, rotation, straightening and flipping.
- Text overlays with font, styling, alignment, effects and layer ordering.
- Drawing tools and editable strokes.
- Blur tools with global and brush-based controls.
- Retouch tools such as blemish, spot-heal, object, red-eye and skin-smoothing interfaces.
- Frames and other creative panels.

**Stickers are marked as coming soon in the current editor model.** The presence of a tool model or panel does not mean every editing path is fully finished; verify edits and saved output on the target device.

### LumiAI status

The code includes a pluggable LumiAI provider architecture for features such as enhancement, background work and generative edits. The default provider in the current source is unconfigured. Remote AI editing is not ready to use out of the box: an actual provider implementation, endpoint, model and secure runtime credential source must be supplied first.

## Technology

| Area | Technology |
| --- | --- |
| Language | Kotlin |
| UI | Jetpack Compose and Material 3 |
| Media access | Android MediaStore |
| Image loading | Coil 3 |
| Video playback | AndroidX Media3 / ExoPlayer |
| Navigation | Navigation Compose |
| State | AndroidX ViewModel and Kotlin Flow |
| Preferences | DataStore Preferences |
| Serialization | kotlinx.serialization |

## Requirements

- Android Studio with Android SDK Platform 36.
- JDK 17.
- Android 7.0 (API 24) or newer.
- A device or emulator with local image/video content for gallery testing.

The app module currently declares minimum SDK 24, target SDK 36 and Java 17 compatibility.

## Build and install

~~~bash
git clone https://github.com/Vvixek-Personal/LUMA.git
cd LUMA
./gradlew assembleDebug
~~~

On Windows, use:

~~~bat
gradlew.bat assembleDebug
~~~

To install on a connected device:

~~~bash
./gradlew installDebug
~~~

The debug APK is normally generated under <code>app/build/outputs/apk/debug/</code>.

## Permissions and media access

LUMA requests access to images and videos using Android's version-appropriate media permissions, including selected-media access on supported Android releases. Grant media access on the device to populate the gallery.

Media visibility follows Android's permission model. Items the user has not granted access to may not appear in the app.

## Project structure

~~~text
app/src/main/java/com/agon/app/
├── data/       # Media repository, models, permissions and preferences
├── ui/
│   ├── components/ # Gallery, viewer, playback and shared UI
│   ├── editor/     # Editor models, panels and image processing
│   ├── motion/     # Motion helpers
│   ├── screens/    # Photos, albums, viewer, reels and settings
│   └── theme/      # Colors, shapes, palettes and typography
├── viewmodel/  # Gallery state and actions
└── MainActivity.kt
~~~

## Security and release notes

The repository includes a debug keystore configured for local debug builds. Do not use that debug keystore as a production signing key. Configure a private release keystore and keep its passwords outside source control before distributing a release build.

The PIN-gated Hidden view is not equivalent to file encryption. Keep separate secure backups of private or important media.

## Development status

LUMA is under active development. Some editor tools and integrations are still in progress; see the source and open issues for the current implementation state.

## License

No LICENSE file is currently present. All rights remain with the respective copyright holder unless a license is added.

## Creator

**Vivek Singh** · **Glow Labs**

GitHub: [@Vvixek-Personal](https://github.com/Vvixek-Personal)

© 2026 Vivek Singh · Glow Labs.
