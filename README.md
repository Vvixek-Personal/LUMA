<div align="center">

# L U M A

### Your photos. Your moments. A little more in focus.

A calm, photo-first gallery for Android — built to make browsing, organizing and revisiting your media feel effortless.

<br/>

<img src="https://img.shields.io/badge/ANDROID-API%2024%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android API 24 and above" />
<img src="https://img.shields.io/badge/KOTLIN-NATIVE-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
<img src="https://img.shields.io/badge/JETPACK-COMPOSE-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
<img src="https://img.shields.io/badge/MATERIAL-3-6750A4?style=for-the-badge" alt="Material 3" />
<img src="https://img.shields.io/badge/STATUS-IN%20DEVELOPMENT-F59E0B?style=for-the-badge" alt="In development" />

<br/><br/>

<a href="#getting-started">
  <img src="https://img.shields.io/badge/BUILD%20IT%20YOURSELF-171717?style=for-the-badge&logo=android&logoColor=white" alt="Build it yourself" />
</a>
&nbsp;
<a href="https://github.com/Vvixek-Personal/LUMA">
  <img src="https://img.shields.io/badge/EXPLORE%20SOURCE-333333?style=for-the-badge&logo=github&logoColor=white" alt="Explore source code" />
</a>
&nbsp;
<a href="https://github.com/Vvixek-Personal/LUMA/issues/new">
  <img src="https://img.shields.io/badge/REPORT%20A%20BUG-CB3837?style=for-the-badge&logo=github&logoColor=white" alt="Report a bug" />
</a>

<br/><br/>

<sub>Designed and developed with care by <strong>Vivek Singh · Glow Labs</strong></sub>

</div>

---

## ✦ A gallery that stays out of the way

LUMA is a native Android gallery for the photos and videos already on your device. It focuses on a clean browsing experience, useful organization tools and quick access to the moments you want to find again.

The project is actively evolving. The features below describe what is present in the current source; unfinished ideas are not presented as shipped functionality.

<div align="center">

| Browse | Organize | Personalize |
|:---:|:---:|:---:|
| A date-based photo and video library | Albums, favorites and hidden items | Themes, grid and playback preferences |
| Search, filters and sorting | Useful media collections and tools | Haptics and a calmer viewing experience |

</div>

## ✦ A few interface details

These are real captures from the current repository, showing parts of LUMA's navigation and media actions.

<table>
  <tr>
    <td align="center" width="50%">
      <img src="uploads/1796788060878_pcqrrfzzo.jpg" alt="LUMA navigation dock with Photos and Albums tabs, Photos selected" width="100%" />
      <br/><strong>Photos selected</strong>
      <br/><sub>Navigation dock</sub>
    </td>
    <td align="center" width="50%">
      <img src="uploads/1796788060895_8k1drxrw7.jpg" alt="LUMA navigation dock with Albums selected" width="100%" />
      <br/><strong>Albums selected</strong>
      <br/><sub>Navigation dock state</sub>
    </td>
  </tr>
  <tr>
    <td align="center" colspan="2">
      <img src="uploads/1796791261751_wy41yx3vd.jpg" alt="LUMA dark context menu with Pin, Share, Rename, Conversation outline, Add to project, Add to home and Delete actions" width="260" />
      <br/><strong>Media actions</strong>
      <br/><sub>Context menu detail</sub>
    </td>
  </tr>
</table>

> More full-screen app screenshots will be added as the interface and first-launch setup experience mature.

## ✦ What LUMA can do

<table>
  <tr>
    <td width="50%" valign="top">

### ▦ Browse your library

- Photos and videos from Android MediaStore
- Date-based timeline and grouping
- Search by filename and date
- Media filters and sorting
- Adjustable grid size and pull-to-refresh
- Automatic refresh when the device library changes

    </td>
    <td width="50%" valign="top">

### ◫ Keep things organized

- Browse device albums
- Create and manage custom in-app albums
- Mark favorite media
- PIN-gated Hidden view
- Recent views and useful media collections
- Quick access to screenshots, downloads and recordings

    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">

### ◉ View and play

- Swipe through photos and videos
- View media details and share items
- Media3 / ExoPlayer video playback
- Vertical Reels-style browsing for short-form videos
- Playback preferences in Settings

    </td>
    <td width="50%" valign="top">

### ✧ Make it yours

- System, Light and Dark themes
- Haptic feedback preference
- Grid and date-grouping preferences
- Original, Mono, Warm and Cool photo looks
- Rotate photos and save edited copies
- Large-file and duplicate-finding utilities

    </td>
  </tr>
</table>

<sub><strong>Note about Hidden:</strong> the current Hidden view is PIN-gated at the app level. It is not encrypted storage and should not be treated as a secure vault.</sub>

## ✦ Privacy and media access

LUMA reads the media that Android makes available through **MediaStore**. It supports the platform's different permission models, including selected-photo access on supported Android versions.

LUMA does not need broad all-files access just to display the gallery. Android permission prompts remain in control of which photos and videos the app can read.

| Permission | Why it is declared |
|---|---|
| `READ_MEDIA_IMAGES` | Read photos on Android 13 and newer. |
| `READ_MEDIA_VIDEO` | Read videos on Android 13 and newer. |
| `READ_MEDIA_VISUAL_USER_SELECTED` | Support selected-photo and selected-video access on Android 14 and newer. |
| `READ_EXTERNAL_STORAGE` | Read media on older Android versions (limited to API 32 and below in the manifest). |
| `INTERNET` | Network access for features or libraries that require it. |
| `SET_WALLPAPER` | Support the wallpaper-setting capability. |

LUMA's current Hidden view is not encryption. Review the app's permission prompts and Android settings to manage media access at any time.

## ✦ Built with

| Layer | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose |
| Design system | Material 3 |
| Image loading | Coil 3 |
| Video playback | AndroidX Media3 / ExoPlayer |
| Navigation | Navigation Compose |
| State | Lifecycle ViewModel and Kotlin Flow |
| Preferences | Jetpack DataStore Preferences |
| Serialization | kotlinx.serialization |
| Build system | Gradle Kotlin DSL |

## ✦ Getting started

Want to build LUMA locally? You will need:

- Android Studio with Android SDK support for API 36
- JDK 17
- Android SDK Platform 36 and Build Tools 36.0.0
- Git

### 1. Clone the repository

```bash
git clone https://github.com/Vvixek-Personal/LUMA.git
cd LUMA
```

### 2. Build a debug APK

**Windows**

```bat
gradlew.bat assembleDebug
```

**macOS / Linux**

```bash
./gradlew assembleDebug
```

### 3. Install on a connected Android device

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

Open the project in Android Studio and allow Gradle to sync, or use the Gradle wrapper commands above. On first launch, grant the requested photo and video access to populate the library.

## ✦ Project structure

```text
LUMA/
├── app/
│   └── src/main/
│       ├── java/com/agon/app/
│       │   ├── data/           # Media access, models, permissions, preferences
│       │   ├── ui/
│       │   │   ├── components/ # Reusable gallery and player components
│       │   │   ├── motion/     # Motion helpers
│       │   │   ├── screens/    # Gallery, albums, viewer, editor, settings
│       │   │   └── theme/      # Colors, typography and app theme
│       │   ├── viewmodel/      # Gallery state and actions
│       │   └── MainActivity.kt
│       └── res/                # Android resources and launcher assets
├── gradle/                     # Gradle wrapper configuration
├── build.gradle.kts
├── settings.gradle.kts
├── gradlew
└── gradlew.bat
```

## ✦ Development status

LUMA is an active work in progress. APIs, visuals and behavior may change as the project develops. There is currently no published stable release or downloadable release APK.

Useful places to follow the work:

- [Browse the source code](https://github.com/Vvixek-Personal/LUMA)
- [View open issues](https://github.com/Vvixek-Personal/LUMA/issues)
- [Report a bug or request an improvement](https://github.com/Vvixek-Personal/LUMA/issues/new)

When reporting a problem, include your Android version, device model, steps to reproduce and relevant logs. Please do not upload personal photos or videos.

## ✦ License

This repository currently does **not** contain a `LICENSE` file. Until a license is added, the code remains under the default copyright rules; public visibility does not grant permission to reuse, modify or redistribute it.

## ✦ Creator

<div align="center">

**Vivek Singh**  
**Glow Labs**

Building thoughtful Android experiences, one detail at a time.

[GitHub Profile](https://github.com/Vvixek-Personal) · [LUMA Repository](https://github.com/Vvixek-Personal/LUMA)

<br/>

<sub>© 2026 Vivek Singh · Glow Labs</sub>

</div>
