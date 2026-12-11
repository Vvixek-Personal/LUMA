<!--
  LUMA — Android Gallery
  Maintainer: Vivek Singh · Glow Labs
-->

<div align="center">

# L U M A

### Your library, in a clearer light.

A native Android photo and video gallery focused on thoughtful browsing, useful organization and a calm, expressive interface.

<br/>

<a href="https://github.com/Vvixek-Personal/LUMA">
  <img src="https://img.shields.io/badge/PLATFORM-ANDROID-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android" />
</a>
<a href="https://kotlinlang.org/">
  <img src="https://img.shields.io/badge/BUILT%20WITH-KOTLIN-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
</a>
<a href="https://developer.android.com/compose">
  <img src="https://img.shields.io/badge/UI-JETPACK%20COMPOSE-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
</a>
<a href="https://developer.android.com/develop/ui/compose/designsystems/material3">
  <img src="https://img.shields.io/badge/DESIGN-MATERIAL%203-6750A4?style=for-the-badge" alt="Material 3" />
</a>
<img src="https://img.shields.io/badge/STATUS-ACTIVE%20DEVELOPMENT-F59E0B?style=for-the-badge" alt="Active development" />

<br/><br/>

<a href="#features">
  <img src="https://img.shields.io/badge/EXPLORE%20FEATURES-20242C?style=for-the-badge" alt="Explore features" />
</a>
&nbsp;
<a href="#build-from-source">
  <img src="https://img.shields.io/badge/BUILD%20FROM%20SOURCE-20242C?style=for-the-badge&logo=android&logoColor=white" alt="Build from source" />
</a>
&nbsp;
<a href="https://github.com/Vvixek-Personal/LUMA/issues">
  <img src="https://img.shields.io/badge/ISSUES%20%26%20FEEDBACK-20242C?style=for-the-badge&logo=github&logoColor=white" alt="Issues and feedback" />
</a>

<br/><br/>

<sub>Designed and developed by <strong>Vivek Singh · Glow Labs</strong></sub>

</div>

---

## About LUMA

LUMA is a local-first Android gallery for the photos and videos available to the app through Android's media library. It brings a date-based library, albums, a full-screen viewer, video playback, editing tools and personalisation into one Compose application.

The interface is built around reusable components, expressive motion and a liquid-glass visual language. LUMA is actively being developed; this README distinguishes current source-code functionality from ideas that may be explored later.

## Features

<table>
<tr>
<td width="50%" valign="top">

### ▦ Browse

- Photo and video timeline backed by Android MediaStore
- Date-based grouping and date zoom controls
- Search by filename and date
- Media-type filters and sorting
- Adjustable grid size and aspect-ratio preference
- Pull-to-refresh
- Library updates observed through MediaStore content observers
- Limited photo/video access support where Android provides it

</td>
<td width="50%" valign="top">

### ◫ Organize

- Device album browsing
- Custom in-app albums
- Favorites
- PIN-gated Hidden collection
- Recent media and recently viewed items
- Screenshots, downloads and recordings collections
- Large-file and duplicate-finding utilities
- Media details and captions

</td>
</tr>
<tr>
<td width="50%" valign="top">

### ◉ View and play

- Full-screen image and video viewer
- Swipe navigation between media
- Zoomable image viewing
- Media details and sharing
- Video playback powered by AndroidX Media3 / ExoPlayer
- Playback preferences for autoplay, mute and looping
- Vertical Reels-style video browsing
- Slideshow support in the viewer

</td>
<td width="50%" valign="top">

### ✧ Edit and personalize

- Photo rotation
- Original, Mono, Warm and Cool looks
- Save edited copies to the device media library
- System, Light and Dark appearance modes
- Color palette selection
- AMOLED black option
- Haptic feedback preference
- Standard-motion preference
- Grid, sorting and date-view preferences

</td>
</tr>
</table>

> **Privacy note:** Hidden is currently PIN-gated inside the app. It is not encrypted storage and should not be considered a secure vault. The duplicate-finding utility is a gallery convenience feature, not a guarantee of byte-for-byte duplicate detection.

## Interface and experience

LUMA uses Jetpack Compose and Material 3 with a custom theme and reusable UI components.

- **Liquid-glass surfaces** for selected controls and panels.
- **Theme-aware colors** with System, Light and Dark modes.
- **Motion tokens** for consistent springs, easing and transitions.
- **Expressive interactions** including press feedback and animated state changes.
- **Floating gallery background** behind the main application surfaces.
- **Dedicated studio theme** for photo editing surfaces.

The app's current navigation includes Photos, Albums, Favorites and Settings, with separate viewer, album-detail, editor and Reels experiences.

## Technology

| Area | Implementation |
|---|---|
| Language | Kotlin |
| UI toolkit | Jetpack Compose |
| Design system | Material 3 |
| Image loading | Coil 3 |
| Video engine | AndroidX Media3 / ExoPlayer |
| Navigation | Navigation Compose |
| UI state | Lifecycle ViewModel, Kotlin Flow |
| Preferences | Jetpack DataStore Preferences |
| Serialization | kotlinx.serialization |
| Media access | Android MediaStore and ContentObserver |
| Build | Gradle Kotlin DSL |
| Java / Kotlin target | JVM 17 |

## Project structure

The main application code lives under `app/src/main/java/com/agon/app/`.

```text
LUMA/
├── app/
│   └── src/main/
│       ├── java/com/agon/app/
│       │   ├── data/             # Media models, repository, permissions, preferences
│       │   ├── ui/
│       │   │   ├── components/   # Gallery, glass, viewer and player components
│       │   │   ├── motion/       # Motion tokens and interaction modifiers
│       │   │   ├── screens/      # Photos, albums, viewer, editor, Reels, settings
│       │   │   └── theme/        # Color schemes, palettes, shapes and typography
│       │   ├── viewmodel/        # Gallery state and application actions
│       │   └── MainActivity.kt   # Theme, permission flow and navigation
│       └── res/                  # Android resources and launcher assets
├── gradle/                       # Gradle wrapper configuration
├── build.gradle.kts
├── settings.gradle.kts
├── gradlew
└── gradlew.bat
```

## Build from source

### Requirements

- Android Studio with Android SDK support
- JDK 17
- Android SDK Platform 36
- Android Build Tools 36.0.0
- Git

### 1. Clone the repository

```bash
git clone https://github.com/Vvixek-Personal/LUMA.git
cd LUMA
```

### 2. Build the debug APK

**Windows**

```bat
gradlew.bat assembleDebug
```

**macOS / Linux**

```bash
./gradlew assembleDebug
```

### 3. Install on a connected device

**Windows**

```bat
gradlew.bat installDebug
```

**macOS / Linux**

```bash
./gradlew installDebug
```

The debug APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

You can also open the cloned project in Android Studio and let Gradle sync before running the app.

## Media access and privacy

LUMA reads photos and videos through Android's MediaStore APIs. The app uses Android's media permissions rather than requiring broad all-files access for ordinary gallery browsing.

Permission behaviour varies by Android version. On supported versions, users can grant access to selected photos and videos instead of the entire library. The app includes a permission flow for requesting access and directing users to system settings when access has been denied.

Relevant declared permissions include:

| Permission | Purpose |
|---|---|
| `READ_MEDIA_IMAGES` | Read images on Android 13 and newer. |
| `READ_MEDIA_VIDEO` | Read videos on Android 13 and newer. |
| `READ_MEDIA_VISUAL_USER_SELECTED` | Support selected visual-media access on Android 14 and newer. |
| `READ_EXTERNAL_STORAGE` | Legacy media access on older Android versions. |
| `INTERNET` | Network access declared by the app. |
| `SET_WALLPAPER` | Allow the viewer to set an image as wallpaper. |

Grant only the media access you are comfortable with. You can review or change the app's permissions from Android Settings.

## Development status

LUMA is an active project and is not presented as a stable production release. Features, visuals and internal APIs may change as development continues. No published stable release or downloadable release APK is currently documented in this repository.

For bugs and suggestions, use [GitHub Issues](https://github.com/Vvixek-Personal/LUMA/issues). Include your Android version, device model and reproducible steps. Please do not attach private photos or videos.

## License

There is currently no `LICENSE` file in this repository. Until a license is added, the source remains subject to default copyright rules. Public availability on GitHub does not by itself grant permission to reuse, modify or redistribute the code.

---

## Connect

<div align="center">

<a href="https://github.com/Vvixek-Personal">
  <img src="https://avatars.githubusercontent.com/u/291766505?v=4" width="104" alt="Vivek Singh GitHub profile" />
</a>

### Vivek Singh

**Glow Labs**

Independent software projects, Android development and product experiments.

<br/>

<a href="https://github.com/Vvixek-Personal">
  <img src="https://img.shields.io/badge/GITHUB-FOLLOW-181717?style=for-the-badge&logo=github&logoColor=white" alt="Follow on GitHub" />
</a>
&nbsp;
<a href="https://github.com/Vvixek-Personal?tab=repositories">
  <img src="https://img.shields.io/badge/PROJECTS-EXPLORE-4C6EF5?style=for-the-badge&logo=github&logoColor=white" alt="Explore projects" />
</a>
&nbsp;
<a href="https://github.com/Vvixek-Personal/LUMA">
  <img src="https://img.shields.io/badge/LUMA-SOURCE-6750A4?style=for-the-badge&logo=github&logoColor=white" alt="LUMA source code" />
</a>

<br/><br/>

<sub>Made with care by <strong>Vivek Singh · Glow Labs</strong></sub>

</div>

© 2026 Vivek Singh · Glow Labs.
