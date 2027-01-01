<p align="center">
  <img width="100%" src="https://capsule-render.vercel.app/api?type=waving&height=190&section=header&color=0%3A111827%2C100%3A7C3AED&text=L%20U%20M%20A&fontSize=52&fontColor=FFFFFF&fontAlignY=38&desc=Your%20photos%20and%20videos%2C%20in%20a%20clearer%20light.&descAlignY=60&animation=fadeIn" alt="L U M A banner">
</p>
<p align="center"><a href="https://github.com/Vvixek-Personal/LUMA"><img src="https://img.shields.io/github/stars/Vvixek-Personal/LUMA?style=flat-square&logo=github&label=stars" alt="GitHub stars"></a>
  <img src="https://img.shields.io/github/commit-activity/m/Vvixek-Personal/LUMA?style=flat-square&logo=git&label=commit%20activity" alt="Monthly commit activity">
  <img src="https://img.shields.io/github/last-commit/Vvixek-Personal/LUMA?style=flat-square&logo=github&label=last%20updated" alt="Last commit">
  <a href="https://github.com/Vvixek-Personal/LUMA">Repository</a> · <a href="https://github.com/Vvixek-Personal/LUMA/issues">Issues and feedback</a>
</p>

<div align="center">

# L U M A

### Your photos and videos, in a clearer light.

**Vivek Singh · Glow Labs**

</div>

---

## Overview

LUMA is a native Android photo and video gallery built with Kotlin and Jetpack Compose. It brings local media browsing, albums, image viewing, video playback and creative editing tools together in one place.

The app reads device media through Android's MediaStore APIs. Media visibility follows the permissions granted by the user and the Android version.

## Explore LUMA

### Library and organisation

- Browse local photos and videos in a media grid.
- Open device albums and manage supported in-app albums.
- Navigate media by day, month or year.
- Search and filter photos and videos.
- Mark favorites and use a PIN-gated Hidden view.
- Select multiple items for supported sharing and organisation actions.

### Viewing and playback

- Open photos in a dedicated viewer with swipe navigation, zoom and media details.
- Play local videos with AndroidX Media3 / ExoPlayer.
- Browse supported short-form videos in a vertical player.

### Editing workspace

The editor source includes interfaces and tools for filters, image adjustments, crop and rotation, text overlays, drawing, blur and retouch workflows.

**Stickers are marked as coming soon in the current editor model.** A visible tool or panel does not guarantee that every editing path is complete; verify the result on a device before relying on it.

### LumiAI

The source includes a pluggable LumiAI provider architecture for enhancement, background work and generative edits. The default provider is not configured, so remote AI editing is not ready to use out of the box. It requires a provider implementation, endpoint, model and secure runtime credentials.

## Technology

| Area | Stack |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose · Material 3 |
| Media access | Android MediaStore |
| Image loading | Coil 3 |
| Video playback | AndroidX Media3 · ExoPlayer |
| Navigation | Navigation Compose |
| State | ViewModel · Kotlin Flow |
| Preferences | DataStore |
| Serialization | Kotlinx Serialization |

## Download and releases

Use the [latest GitHub release](https://github.com/Vvixek-Personal/LUMA/releases/latest) for the current published APK and release notes. Existing releases remain available in the [release history](https://github.com/Vvixek-Personal/LUMA/releases).

Published debug APKs are intended for testing and are not production-signed Play Store builds. Verify the publisher and signing certificate before installing an APK over an existing app.

## Build from source

### Requirements

- Android Studio with Android SDK Platform 36.
- JDK 17.
- Android 7.0 (API 24) or newer for installation.
- A device or emulator with local photos and videos for gallery testing.

~~~bash
git clone https://github.com/Vvixek-Personal/LUMA.git
cd LUMA
./gradlew :app:assembleDebug
~~~

On Windows:

~~~bat
gradlew.bat :app:assembleDebug
~~~

Install on a connected device with:

~~~bash
./gradlew :app:installDebug
~~~

## Permissions and privacy

LUMA requests access to images and videos using Android's version-appropriate media permissions. Items outside the granted media scope may not appear.

The PIN-gated Hidden view is an app-level access feature, **not encrypted storage or a secure vault**. Do not rely on it as the only protection for sensitive files.

## Builds and releases

Scheduled APK publishing has been removed. Normal pushes and README edits do not automatically create APK builds or GitHub Releases. Previously published releases remain available from the release history. New distributable versions should be built and published deliberately with a persistent release-signing key.

## Project status

LUMA is under active development. Some editor tools and integrations are still evolving. Check the current source and [open issues](https://github.com/Vvixek-Personal/LUMA/issues) for implementation status.

---

## Connect with me

- **Developer:** Vivek Singh
- **Studio:** Glow Labs
- **GitHub:** [@Vvixek-Personal](https://github.com/Vvixek-Personal)
- **Project:** [LUMA](https://github.com/Vvixek-Personal/LUMA)

_No LICENSE file is currently included in this repository._

