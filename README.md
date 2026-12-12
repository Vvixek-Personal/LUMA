<!-- GLOW-LABS-README-HERO:START -->
<p align="center">
  <img width="100%" src="https://capsule-render.vercel.app/api?type=waving&height=205&section=header&color=0%3A111827%2C100%3A7C3AED&text=L%20U%20M%20A&fontSize=52&fontColor=FFFFFF&fontAlignY=36&desc=Your%20library%2C%20in%20a%20clearer%20light.&descAlignY=58&animation=fadeIn" alt="L U M A banner" />
</p>
<p align="center">
  <a href="https://github.com/Vvixek-Personal/LUMA"><img src="https://img.shields.io/github/stars/Vvixek-Personal/LUMA?style=for-the-badge&logo=github&label=stars" alt="GitHub stars" /></a>
  <img src="https://img.shields.io/github/commit-activity/t/Vvixek-Personal/LUMA?style=for-the-badge&logo=git&label=total%20commits" alt="Total commits" />
  <img src="https://img.shields.io/github/forks/Vvixek-Personal/LUMA?style=for-the-badge&logo=github&label=forks" alt="Forks" />
  <img src="https://img.shields.io/github/issues/Vvixek-Personal/LUMA?style=for-the-badge&logo=github&label=issues" alt="Open issues" />
  <img src="https://img.shields.io/github/last-commit/Vvixek-Personal/LUMA/main?style=for-the-badge&logo=github&label=last%20commit" alt="Last commit" />
  <img src="https://img.shields.io/github/contributors/Vvixek-Personal/LUMA?style=for-the-badge&logo=github&label=contributors" alt="Contributors" />
</p>
<!-- GLOW-LABS-README-HERO:END -->

<div align="center">

# L U M A

### Your library, in a clearer light.

A native Android photo and video gallery built for thoughtful browsing, media organization and a creative editing experience.

<br/>

<img src="https://img.shields.io/badge/ANDROID-NATIVE-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android" />
<img src="https://img.shields.io/badge/KOTLIN-POWERED-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
<img src="https://img.shields.io/badge/JETPACK-COMPOSE-4285F4?style=for-the-badge" alt="Jetpack Compose" />
<img src="https://img.shields.io/github/v/release/Vvixek-Personal/LUMA?style=for-the-badge&label=LATEST%20RELEASE" alt="Latest release" />

<br/><br/>

<a href="https://github.com/Vvixek-Personal/LUMA/releases/latest"><img src="https://img.shields.io/badge/DOWNLOAD-LATEST_APK-238636?style=for-the-badge&logo=android&logoColor=white" alt="Download latest APK" /></a>
<a href="https://github.com/Vvixek-Personal/LUMA/releases"><img src="https://img.shields.io/badge/ALL-RELEASES-161B22?style=for-the-badge&logo=github&logoColor=white" alt="All releases" /></a>
<a href="https://github.com/Vvixek-Personal/LUMA/issues"><img src="https://img.shields.io/badge/REPORT-AN_ISSUE-E5322D?style=for-the-badge" alt="Report an issue" /></a>

<br/><br/>

**Created by Vivek Singh · Glow Labs**

</div>

---

## About LUMA

LUMA is a native Android gallery project made with Kotlin and Jetpack Compose. It brings photos, videos, albums, playback and creative tools together in one place, using the media already available on your device.

The project is actively developed. Some tools and integrations are still evolving, so the implementation status described below is intentionally explicit.

## Download

<details open>
<summary><strong>Get the latest build</strong></summary>

- **Current published release:** [LUMA v1.0.17](https://github.com/Vvixek-Personal/LUMA/releases/tag/v1.0.17)
- **Download APK:** [LUMA-v1.0.17.apk](https://github.com/Vvixek-Personal/LUMA/releases/download/v1.0.17/LUMA-v1.0.17.apk)
- **Release history:** [github.com/Vvixek-Personal/LUMA/releases](https://github.com/Vvixek-Personal/LUMA/releases)

Download the APK, open it on your Android device and allow installation when Android asks. This is an automatically generated **debug build**, not a production-signed Play Store release. Android may show the standard warning for installing apps from outside the Play Store.

</details>

## Explore the app

### Photos and library
- **Device library:** reads local images and videos through Android MediaStore and observes library changes.
- **Photos and albums:** browse the media grid, open device albums and manage supported in-app albums.
- **Date navigation:** group media by days, months or years, with grid and sorting preferences.
- **Search and filters:** search the library and filter photos and videos.
- **Favorites and Hidden:** favorite media and place selected items in a PIN-gated Hidden view.
- **Batch selection:** select multiple items and use supported organization and sharing actions.

### Viewer and playback
- **Photo viewer:** swipe through images, zoom, inspect details and use viewer actions.
- **Video player:** play local video with AndroidX Media3.
- **Reels-style browsing:** view supported short-form videos in a vertical player.

### Editing workspace
The editor source includes tools and interfaces for:
- Filters and image adjustments.
- Crop ratios, rotation, straightening and flipping.
- Text overlays with font, styling, alignment, effects and layer ordering.
- Drawing tools and editable strokes.
- Blur tools with global and brush-based controls.
- Retouch interfaces such as blemish, spot-heal, object, red-eye and skin smoothing.
- Frames and other creative panels.

**Stickers are marked as coming soon in the current editor model.** A visible tool or panel does not guarantee that every editing path is complete. Please verify editing and saved output on your device.

### LumiAI status
The code includes a pluggable LumiAI provider architecture for enhancement, background work and generative edits. The default provider is unconfigured. Remote AI editing is not ready to use out of the box; it needs a provider implementation, endpoint, model and secure runtime credential source.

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

## Build from source

### Requirements
- Android Studio with Android SDK Platform 36.
- JDK 17.
- Android 7.0 (API 24) or newer.
- A device or emulator with local image/video content for gallery testing.

The app module currently declares minimum SDK 24, target SDK 36 and Java 17 compatibility.

### Clone and build

```bash
git clone https://github.com/Vvixek-Personal/LUMA.git
cd LUMA
./gradlew :app:assembleDebug
```

On Windows:

```bat
gradlew.bat :app:assembleDebug
```

To install on a connected device:

```bash
./gradlew :app:installDebug
```

The debug APK is normally generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Scheduled Android releases

LUMA's Android release workflow checks the repository on a daily schedule, but it **builds and publishes only when both conditions are met**:

1. At least **15 full days** have passed since the last published release.
2. Android app source or Android build configuration has changed since that release.

README edits, documentation-only changes and workflow-only changes do not create a new APK release. When either condition is not met, the workflow exits before setting up the Android build.

Each release automatically:
- Increments the patch version and Android version code.
- Builds a versioned debug APK from the selected source commit.
- Adds a source-change summary, changed-file list, commit references and APK SHA-256 checksum.
- Uses GitHub's generated release notes for merged pull requests, with categories configured in [`.github/release.yml`](.github/release.yml).
- Publishes the APK as a GitHub Release asset.

Release tags use `vMAJOR.MINOR.PATCH`. Download the [latest release](https://github.com/Vvixek-Personal/LUMA/releases/latest) or browse the [release history](https://github.com/Vvixek-Personal/LUMA/releases).

### Getting better changelogs

For detailed, readable release descriptions, use pull requests for app changes and apply labels such as `feature`, `bug`, `ui`, `performance` or `documentation`. GitHub groups merged PR titles using those labels. For direct commits, use descriptive subjects such as `feat: add monthly spending chart`, `fix: correct transaction totals` or `ui: improve scanner result screen`.

The workflow also lists actual changed app files and links to the full code comparison. It does not invent feature descriptions from vague commit messages.

**Build type:** CI-generated debug APK for testing and direct installation; not a production-signed Play Store build.
## Permissions and privacy

LUMA requests access to images and videos using Android's version-appropriate media permissions, including selected-media access on supported Android releases. Grant media access on the device to populate the gallery.

Media visibility follows Android's permission model. Items that the user has not granted access to may not appear in the app.

The PIN-gated Hidden view is an app-level access feature, **not encrypted storage or a secure vault**. Do not rely on it as the only protection for sensitive files.

## Project structure

```text
app/src/main/java/com/agon/app/
├── data/          # Media repository, models, permissions and preferences
├── ui/
│   ├── components/ # Gallery, viewer, playback and shared UI
│   ├── editor/     # Editor models, panels and image processing
│   ├── motion/     # Motion helpers
│   ├── screens/    # Photos, albums, viewer, reels and settings
│   └── theme/      # Colors, shapes, palettes and typography
├── viewmodel/     # Gallery state and actions
└── MainActivity.kt
```

## Development status and security

LUMA is under active development. Some editor tools and integrations are still in progress; consult the source and [open issues](https://github.com/Vvixek-Personal/LUMA/issues) for current work.

The repository includes a debug keystore configuration for local debug builds. Never use a debug keystore as a production signing key. Configure a private release keystore and keep its passwords outside source control before distributing a production build.

## License

No LICENSE file is currently present. All rights remain with the respective copyright holder unless a license is added.

## Connect

**Vivek Singh** · **Glow Labs**

- GitHub: [@Vvixek-Personal](https://github.com/Vvixek-Personal)
- Project: [LUMA](https://github.com/Vvixek-Personal/LUMA)
- Issues and feedback: [Open an issue](https://github.com/Vvixek-Personal/LUMA/issues)

---

<div align="center">

Made with care by **Vivek Singh · Glow Labs**

</div>
