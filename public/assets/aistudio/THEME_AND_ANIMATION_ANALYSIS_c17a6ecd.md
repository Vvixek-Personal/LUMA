# Photon Gallery — Theme & Animation System Analysis

> **Source repository:** [Bn5prS/Photon_Gallery](https://github.com/Bn5prS/Photon_Gallery)  
> **Branch inspected:** `main`  
> **Tree revision inspected:** `aacb60735ebec75ada2d2040f391dcb3ee160048`  
> **Primary platform:** Android / Kotlin / Jetpack Compose  
> **Report scope:** theme architecture, visual tokens, onboarding/setup flow, navigation motion, gallery/grid transitions, viewer/editor motion, and UI dependencies.  
> **Method:** source files were read from the public GitHub repository. Values below are taken from source; generated runtime values are identified as such rather than guessed.

---

## 1. Project and repository overview

Photon Gallery is a native Android application implemented in Kotlin and Jetpack Compose. The visual system is built around **Material 3 Expressive**, with a custom theme engine, Material You dynamic colors, curated seed palettes, variable Google Sans Flex typography, an expressive shape library, and a centralized motion-token facade.

The repository tree at the inspected revision contains **652 entries**. The UI source package contains **126 Kotlin files**. Important source areas:

| Area | Source path |
|---|---|
| App entry / host | `app/src/main/java/com/inferno/gallery/MainActivity.kt` |
| First-run setup wizard | `app/src/main/java/com/inferno/gallery/ui/PermissionsFlow.kt` |
| Main app composition | `app/src/main/java/com/inferno/gallery/ui/MainAppLayout.kt` |
| Navigation graph | `app/src/main/java/com/inferno/gallery/ui/NavigationGraph.kt` |
| Navigation dock | `app/src/main/java/com/inferno/gallery/ui/NavigationDock.kt` |
| Theme engine | `app/src/main/java/com/inferno/gallery/ui/theme/Theme.kt` |
| Theme presets | `app/src/main/java/com/inferno/gallery/ui/theme/ThemePalettes.kt` |
| Semantic app colors | `app/src/main/java/com/inferno/gallery/ui/theme/ExtendedColors.kt` |
| Typography | `app/src/main/java/com/inferno/gallery/ui/theme/Type.kt` |
| Shape tokens | `app/src/main/java/com/inferno/gallery/ui/theme/Shape.kt` |
| Expressive polygon shapes | `app/src/main/java/com/inferno/gallery/ui/theme/ExpressiveShapes.kt` |
| Motion tokens | `app/src/main/java/com/inferno/gallery/ui/theme/MotionTokens.kt` |
| Liquid animated background | `app/src/main/java/com/inferno/gallery/ui/components/FloatingGalleryBackground.kt` |
| Press feedback | `app/src/main/java/com/inferno/gallery/ui/utils/PressScaleModifier.kt` |
| Expressive buttons | `app/src/main/java/com/inferno/gallery/ui/components/ExpressiveButtons.kt` |
| Shared-media transition registry | `app/src/main/java/com/inferno/gallery/ui/components/MediaTransitionRegistry.kt` |
| Gallery grid | `app/src/main/java/com/inferno/gallery/ui/GalleryScreen.kt`, `app/src/main/java/com/inferno/gallery/ui/components/PhotonGrid.kt`, `NativePhotonGrid.kt` |
| Media viewer | `app/src/main/java/com/inferno/gallery/ui/DetailScreen.kt` |
| Search | `app/src/main/java/com/inferno/gallery/ui/SearchScreen.kt` |
| Settings | `app/src/main/java/com/inferno/gallery/ui/SettingsScreen.kt` |
| Editor | `app/src/main/java/com/inferno/gallery/ui/editor/PhotonEditorScreen.kt` |
| Memory reel | `app/src/main/java/com/inferno/gallery/ui/components/MemoryReelViewer.kt` |

The source comments describe the intended system as a Material 3 Expressive implementation with spring-based spatial motion, tonal palette generation, shape morphing, and shared-element/container transforms.

## 2. Theme architecture

### 2.1 Theme entry point and defaults

`PhotonGalleryTheme(...)` is defined in `ui/theme/Theme.kt` (approximately lines 51–198).

Its declared defaults are:

| Parameter | Default | Meaning |
|---|---|---|
| `darkTheme` | `isSystemInDarkTheme()` | Follows system dark mode unless overridden. |
| `dynamicColor` | `Build.VERSION.SDK_INT >= S` | Enables Android system dynamic color on Android 12+. |
| `colorPresetName` | `"dynamic"` on Android 12+, otherwise `"default_blue"` | Selects system dynamic color or a curated preset. |
| `paletteStyleName` | `"TonalSpot"` | MaterialKolor palette style. |
| `appSeedColor` | `-1` | Sentinel meaning no custom seed is supplied. |
| `useAmoledBlack` | `true` | Pure-black canvas in dark AMOLED mode. |
| `useSystemFont` | `false` | Uses the bundled Google Sans Flex typography by default. |
| `fontScale` | `1.0f` | Multiplier applied to system density font scale. |
| `animateTransitions` | `true` | Enables animated color-scheme changes. |
| `motionStyle` | `"expressive"` | Selects expressive or standard Material motion. |

The theme resolves a `ColorScheme` inside `remember(...)`, keyed by dark mode, dynamic-color selection, preset, palette style, custom seed, AMOLED mode, and context. This memoization avoids recalculating the scheme on unrelated recompositions.

### 2.2 Dynamic and curated color resolution

There are two principal paths:

1. **System dynamic color:** on Android 12 / API 31 and above, the app uses `dynamicLightColorScheme(context)` or `dynamicDarkColorScheme(context)`.
2. **Curated/custom seed:** otherwise the seed is taken from the selected `ThemePalettes` entry, or from `appSeedColor` when the preset is `"custom"` and a non-sentinel value is provided. MaterialKolor's `dynamicColorScheme(...)` generates the tonal scheme.

The palette style is parsed from `paletteStyleName`. If the requested style is `PaletteStyle.Expressive`, the source explicitly resolves it to `PaletteStyle.TonalSpot`. An invalid style also falls back to `TonalSpot`. For monochrome, the effective seed is `Color.Gray`.

The theme wraps content in `MaterialExpressiveTheme`, passing the resolved color scheme, `AppShapes`, app typography, and a Material `MotionScheme`. It also provides two custom composition locals:
- `LocalPhotonColors` for semantic success/star/media-scrim colors.
- `LocalHarmonizedColors` for harmonized semantic colors.

### 2.3 AMOLED surface behavior

When `darkTheme && useAmoledBlack` is true, the theme copies the generated scheme and sets the following to pure `Color.Black`:

- `background`
- `surface`
- `surfaceDim`
- `surfaceContainerLowest`

Other container levels remain generated tonal colors (`surfaceContainerLow`, `surfaceContainer`, `surfaceContainerHigh`, `surfaceContainerHighest`) so cards and elevated content remain distinguishable against the black canvas.

When AMOLED mode is not active, `background` is set to `surface`.

### 2.4 Theme color transition

`animateColorScheme(...)` in `Theme.kt` animates these scheme fields with `animateColorAsState`:

- background, surface, surfaceDim
- surfaceContainerLow, surfaceContainerLowest, surfaceContainer, surfaceContainerHigh, surfaceContainerHighest
- primary, onPrimary, primaryContainer, onPrimaryContainer

The default animation spec is `tween(durationMillis = 150, easing = FastOutSlowInEasing)`. A `LaunchedEffect` observes dark-mode, preset, and dynamic-color changes. When transitions are enabled, it marks the theme as animating for a `delay(180)` interval, then returns to the target scheme.

### 2.5 Studio theme

`PhotonStudioTheme(...)` is a separate immersive dark theme used by the photo editor, collage, and stitch experiences. It uses a dark canvas regardless of the main gallery light/dark selection.

Explicit studio colors in `Theme.kt`:

| Role | Value |
|---|---|
| `primaryContainer` in the light-main-theme adaptation | `#3B2D4A` |
| `onPrimaryContainer` in the light-main-theme adaptation | `#F2DAFF` |
| `onPrimary` | `#062E6F` |
| `secondaryContainer` | `#1F3352` |
| `onSecondaryContainer` | `#D3E3FD` |
| `background` | `#0B0C0E` |
| `onBackground` | `#EEF1F7` |
| `surface` | `#0B0C0E` |
| `onSurface` | `#EEF1F7` |
| `surfaceVariant` | `#1E2128` |
| `onSurfaceVariant` | `#9AA0AE` |
| `surfaceDim` | `#0B0C0E` |
| `surfaceBright` | `#2D313B` |
| `surfaceContainerLowest` | `#0B0C0E` |
| `surfaceContainerLow` | `#14161B` |
| `surfaceContainer` | `#191C22` |
| `surfaceContainerHigh` | `#1E2128` |
| `surfaceContainerHighest` | `#272B34` |
| `outline` | `#838996` |
| `outlineVariant` | `#343844` |

The studio theme also adjusts primary/container colors according to whether the current main theme is light or dark, and temporarily sets status/navigation bar icon appearance to light while active.

**Source:** [`Theme.kt`](https://github.com/Bn5prS/Photon_Gallery/blob/main/app/src/main/java/com/inferno/gallery/ui/theme/Theme.kt), lines 51–198 and 241–329.

## 3. Color palette

### 3.1 Curated preset palette seeds and swatches

`ThemePalettes.kt` defines 16 curated palettes. Each palette stores:
- an ID and display name,
- one seed color,
- four fixed quadrant colors for its swatch,
- generated light and dark Material 3 color schemes.

The four swatch positions are documented in source as:
1. top-left: primary/main accent,
2. top-right: secondary/complementary mist,
3. bottom-left: tertiary/harmonious accent,
4. bottom-right: primary-container/deep anchor.

| Palette | ID | Seed | Swatch TL | Swatch TR | Swatch BL | Swatch BR |
|---|---|---:|---:|---:|---:|---:|
| Photon Blue | `default_blue` | `#0066FF` | `#82B1FF` | `#ADC6FF` | `#2979FF` | `#003D99` |
| Sky Blue | `sky_blue` | `#0288D1` | `#81D4FA` | `#B3E5FC` | `#00B0FF` | `#01579B` |
| Sunny Yellow | `sunny_yellow` | `#FFB300` | `#FFEE58` | `#FFF9C4` | `#FFCA28` | `#E65100` |
| Purple Pink | `purple_pink` | `#E91E63` | `#FF80AB` | `#F8BBD0` | `#EA80FC` | `#880E4F` |
| Rich Gold | `rich_gold` | `#D4AF37` | `#FFE082` | `#FFF8E1` | `#FFD54F` | `#7F6000` |
| Emerald Mint | `emerald_mint` | `#00C853` | `#69F0AE` | `#B9F6CA` | `#00E676` | `#00600F` |
| Crimson Ruby | `crimson_ruby` | `#D32F2F` | `#FF5252` | `#FFCDD2` | `#FF1744` | `#7F0000` |
| Sunset Orange | `sunset_orange` | `#FF6D00` | `#FFAB40` | `#FFE0B2` | `#FF6D00` | `#BF360C` |
| Royal Amethyst | `royal_amethyst` | `#7C4DFF` | `#B388FF` | `#EDE7F6` | `#7C4DFF` | `#311B92` |
| Aqua Turquoise | `aqua_turquoise` | `#00B4D8` | `#84FFFF` | `#E0F7FA` | `#00E5FF` | `#006064` |
| Electric Lime | `electric_lime` | `#AEEA00` | `#EEFF41` | `#F4FF81` | `#76FF03` | `#436000` |
| Bubblegum Pink | `bubblegum_pink` | `#F06292` | `#FF80AB` | `#FCE4EC` | `#F06292` | `#880E4F` |
| Desert Peach | `desert_peach` | `#E07A5F` | `#FFB4A8` | `#FBE9E7` | `#E07A5F` | `#642823` |
| Sage Forest | `sage_forest` | `#3B693E` | `#A2D59E` | `#E8F5E9` | `#4CAF50` | `#1B5E20` |
| Midnight Indigo | `midnight_indigo` | `#3949AB` | `#9FA8DA` | `#E8EAF6` | `#5C6BC0` | `#1A237E` |
| Silver Slate | `silver_slate` | `#78909C` | `#ECEFF1` | `#CFD8DC` | `#78909C` | `#263238` |

These seed and swatch values are fixed source constants. The full Material 3 semantic roles (primary, secondary, tertiary, containers, surfaces, on-colors, etc.) are **generated** from each seed by MaterialKolor; they are not separately hard-coded as a static light/dark table in this file.

Legacy IDs are mapped to current presets in `getById(...)`, e.g. `ocean_periwinkle` and `electric_cyan` map to Sky Blue; `warm_amber` maps to Sunny Yellow; `lavender_plum` maps to Purple Pink; `flamingo_terracotta` maps to Desert Peach; `dusty_rose` maps to Bubblegum Pink; `twilight_iris` maps to Royal Amethyst; `citrus_olive` maps to Electric Lime; `aqua_marine` maps to Aqua Turquoise. Unknown IDs fall back to Photon Blue.

**Source:** [`ThemePalettes.kt`](https://github.com/Bn5prS/Photon_Gallery/blob/main/app/src/main/java/com/inferno/gallery/ui/theme/ThemePalettes.kt), lines 15–341.

### 3.2 Semantic Photon colors

`ExtendedColors.kt` adds semantic colors not present in the standard `ColorScheme`.

| Token | Light | Dark | AMOLED dark |
|---|---:|---:|---:|
| `success` | `#10B981` | `#34D399` | `#3DDC97` |
| `onSuccess` | `#FFFFFF` | `#00382A` | `#00291E` |
| `successContainer` | `#D1FAE5` | `#0B3D2E` | `#08251B` |
| `star` | `#E0A400` | `#FFD700` | `#FFD54A` |
| `onMediaScrim` | `#FFFFFF` | `#FFFFFF` | `#FFFFFF` |

These are exposed through `MaterialTheme.photonColors` backed by `LocalPhotonColors`.

**Source:** [`ExtendedColors.kt`](https://github.com/Bn5prS/Photon_Gallery/blob/main/app/src/main/java/com/inferno/gallery/ui/theme/ExtendedColors.kt), lines 10–60.

### 3.3 Android resource colors

`app/src/main/res/values/colors.xml` declares:

| Resource | Value |
|---|---|
| `white` | `#FFFFFFFF` |
| `launcher_icon_bg` | `#567AEC` |
| `launcher_icon_bg_glow` | `#9FA0F2` |
| `launcher_icon_bg_deep` | `#3B5CCC` |

These are resource-level colors, separate from the runtime Material theme.

## 4. Typography system

### 4.1 Bundled font

The app bundles `app/src/main/res/font/google_sans_flex.ttf`. `LICENSES.md` identifies it as **Google Sans Flex**, distributed under the SIL Open Font License 1.1.

The app uses `Google Sans Flex` as its custom variable font family unless `useSystemFont = true`.

### 4.2 Variable-font axes

`ui/theme/Type.kt` creates `Font` instances with `FontVariation.Settings`. The configured axes include:

- `wght` — weight,
- `wdth` — width,
- `opsz` — optical size,
- `ROND` — roundness,
- `GRAD` — grade,
- `slnt` — slant.

The font-family builder supports an optical-size parameter. The multi-weight family defines five Compose weights:
- Light: 300
- Normal: 400
- Medium: 500
- SemiBold: 600
- Bold: 680

In dark mode, the implementation subtracts 25 from the requested weight (`darkOffset = -25`) to reduce the apparent optical weight of light text on dark/OLED surfaces. This is an explicit source comment and code behavior.

The app creates separate variable-font families for display, headline, title, body, and small text using optical-size values 40, 28, 18, 14, and 12 respectively.

### 4.3 Typography roles

The custom typography branch uses the following sizes and metrics (sp):

| Material role | Weight | Size | Line height | Letter spacing |
|---|---|---:|---:|---:|
| `displayLarge` | SemiBold | 44 | 52 | -0.3 |
| `displayMedium` | SemiBold | 36 | 44 | -0.25 |
| `displaySmall` | SemiBold | 28 | 36 | -0.2 |
| `headlineLarge` | SemiBold | 30 | 38 | -0.2 |
| `headlineMedium` | SemiBold | 26 | 34 | -0.15 |
| `headlineSmall` | Medium | 22 | 30 | -0.05 |
| `titleLarge` | Medium | 20 | 26 | 0 |
| `titleMedium` | Medium | 16 | 22 | 0.1 |
| `titleSmall` | Medium | 14 | 20 | 0.1 |
| `bodyLarge` | Normal | 16 | 24 | 0.15 |
| `bodyMedium` | Normal | 14 | 20 | 0.2 |
| `bodySmall` | Normal | 12 | 16 | 0.25 |
| `labelLarge` | Medium | 14 | 20 | 0.1 |
| `labelMedium` | Medium | 12 | 16 | 0.2 |
| `labelSmall` | Normal | 11 | 15 | 0.25 |

The system-font branch is also defined in `appTypography(...)`; it uses the same general Material typography role structure with `FontFamily.Default`.

Additional helper text styles include:
- main-screen title: base font size and line height multiplied by `1.18`, SemiBold, `-0.25sp` tracking;
- section title: `28sp / 34sp`, SemiBold;
- custom body/label styles at `15sp`, `14sp`, `11sp`, `16.5sp`, and `12sp` with their own tracking values.

`fontScale` is applied by creating a new Compose `Density` with `currentDensity.fontScale * fontScale`.

**Source:** [`Type.kt`](https://github.com/Bn5prS/Photon_Gallery/blob/main/app/src/main/java/com/inferno/gallery/ui/theme/Type.kt), lines 19–165 and 168–393.  
**Font license:** [`LICENSES.md`](https://github.com/Bn5prS/Photon_Gallery/blob/main/LICENSES.md), lines 1–10.

## 5. Spacing and layout system

`ui/theme/Shape.kt` defines a 4dp-based spacing scale:

| Token | Value |
|---|---:|
| `SpacingTokens.XS` | 4dp |
| `SpacingTokens.S` | 8dp |
| `SpacingTokens.M` | 12dp |
| `SpacingTokens.L` | 16dp |
| `SpacingTokens.XL` | 24dp |
| `SpacingTokens.XXL` | 32dp |

Icon sizes are centralized separately:

| Token | Value |
|---|---:|
| `IconSizeTokens.S` | 16dp |
| `IconSizeTokens.M` | 20dp |
| `IconSizeTokens.L` | 24dp |
| `IconSizeTokens.XL` | 32dp |
| `IconSizeTokens.XXL` | 48dp |

The app uses these tokens in onboarding, navigation, cards, toolbars, and other UI areas. Individual screens also contain explicit padding/spacing values; there is not a single global rule forcing every layout to use only the spacing tokens.

**Source:** [`Shape.kt`](https://github.com/Bn5prS/Photon_Gallery/blob/main/app/src/main/java/com/inferno/gallery/ui/theme/Shape.kt), lines 104–119.

## 6. Shapes, surfaces and visual effects

### 6.1 Corner-radius scale

`Shape.kt` documents an official Material 3 Expressive scale and maps it into `AppShapes`.

| Token | Value | Commented use |
|---|---:|---|
| `ShapeNone` | 0dp / rectangle | Edge-to-edge media |
| `ShapeExtraSmall` | 4dp | Badges, compact tags |
| `ShapeSmall` | 8dp | Menus, small controls |
| `ShapeMedium` | 12dp | Cards, inputs |
| `ShapeLarge` | 16dp | Cards, media containers |
| `ShapeLargeIncreased` | 20dp | Featured cards |
| `ShapeExtraLarge` | 28dp | Dialogs, sheet tops |
| `ShapeExtraLargeIncreased` | 32dp | Expressive containers |
| `ShapeExtraExtraLarge` | 48dp | Edge-hugging expressive shapes |
| `ShapeFull` | 100% / circle | Buttons, chips, FABs, pills |

`ShapeEdgeTop` rounds only the top corners to 28dp; the bottom corners remain 0dp. `getSegmentShape(...)` creates connected segmented-control shapes with a default outer radius of 26dp and inner radius of 6dp.

### 6.2 Expressive polygon shapes

`ExpressiveShapes.kt` wraps AndroidX `RoundedPolygon` as a Compose `Shape`. It exposes Material shape presets including:

- Sunny, VerySunny
- Cookie12Sided, Cookie9Sided, Cookie6Sided, Cookie4Sided, Cookie7Sided
- Clover4Leaf, Clover8Leaf
- Flower, Burst, SoftBurst, Boom, SoftBoom
- PuffyDiamond, Gem, Heart, Arch
- PixelCircle, PixelTriangle
- ClamShell, Pill, SemiCircle, Diamond, Pentagon, Bun, Fan, Triangle, Ghostish

The same file defines additional polygon shapes using `CornerRounding` values including `0.35f`, `0.45f`, `0.3f`, `0.25f`, and `0.4f`. These are polygon-corner rounding parameters, not dp radii.

### 6.3 Surface hierarchy

The theme uses the Material 3 surface-container family as a deliberate elevation hierarchy:

- `surface` / `background`: canvas and scaffold base;
- `surfaceContainerLow`: recessed/grouping surfaces;
- `surfaceContainer`: standard cards/items;
- `surfaceContainerHigh`: elevated dialogs/sheets;
- `surfaceContainerHighest`: floating badges/chips.

In AMOLED mode, only the base/lowest surfaces are forced to black; higher container tones remain distinct.

### 6.4 Animated fluid background

`FloatingGalleryBackground.kt` defines `FloatingGalleryBackground(...)`, used behind onboarding and hero screens.

Implementation details:
- On Android 13 / API 33+, it attempts to create an Android `RuntimeShader` using AGSL.
- The shader uses four color uniforms: `color1` through `color4`.
- The colors are derived from the current theme:
  - `c1 = baseColor`
  - `c2 = lerp(baseColor, primaryContainer, 0.78)` in light mode or `0.82` in dark mode
  - `c3 = lerp(baseColor, tertiaryContainer, 0.68)` in light mode or `0.72` in dark mode
  - `c4 = lerp(baseColor, secondaryContainer, 0.60)` in light mode or `0.64` in dark mode
- Time is advanced per frame using `withFrameNanos`; delta time is clamped to `0..0.05` seconds.
- Shader time is scaled by `0.65`.
- The shader combines multi-frequency sine/cosine domain warping, three smoothstep fields, ridge blending, a subtle sheen, edge falloff/vignette, and interleaved gradient noise.
- The shader comment describes the noise contribution as a 2.5% film-grain effect.
- On API below 33, a Compose `Brush.linearGradient` fallback drifts with `sin(elapsed * 0.35)` and `cos(elapsed * 0.28)`, each scaled to 20% of the canvas width/height.
- The fallback uses a three-color gradient (`c1`, `c2`, `c3`).

This is a continuously animated backdrop, not a one-shot entrance animation.

**Source:** [`FloatingGalleryBackground.kt`](https://github.com/Bn5prS/Photon_Gallery/blob/main/app/src/main/java/com/inferno/gallery/ui/components/FloatingGalleryBackground.kt).

### 6.5 Other visual effects

Source evidence also includes:
- `PhotonStudioTheme` dark status/navigation bar treatment;
- gallery/detail use of `graphicsLayer` for transform/alpha operations;
- blur/scrim and media-overlay rendering in the viewer;
- shadows and elevated Material surfaces in cards and dock components;
- a custom `LayeredToolPill` component;
- a `FourQuadrantColorSwatch` component for palette previews.

The exact per-screen shadow, blur, and padding values are local to their components rather than represented by one global token. They should be read from the corresponding screen/component source before attempting to reproduce an individual surface.

## 7. Component styling

### 7.1 Expressive buttons

`ExpressiveButtons.kt` defines two wrappers:

- `ExpressiveButton`: observes pressed interaction state and animates scale to `0.95f` while pressed, returning to `1f` on release. It uses `MotionTokens.bouncySpring()`.
- `ExpressiveFilledIconButton`: same pattern, with pressed scale `0.90f`.

The wrappers preserve caller-supplied shape, colors, elevation, border, content padding, and interaction source. The animation is applied through `graphicsLayer`.

### 7.2 Shared press-scale modifier

`Modifier.pressScale(...)` in `PressScaleModifier.kt` defaults to:
- selected scale: `0.88f`,
- pressed scale: `0.95f`,
- selected state takes precedence,
- press scaling is disabled when `MotionTokens.isStandardMotion` is true,
- scale changes use `animateFloatAsState` with `MotionTokens.bouncySpring()`.

### 7.3 Navigation dock

`NavigationDock.kt` uses animated dp dimensions, offsets, alpha, color, and scale for the dock and its selection indicator. It uses circular shapes and Material color roles. The file defines directional main-tab transitions and separate sub-screen/collection transitions (detailed below).

### 7.4 Onboarding component styling

The setup wizard uses:
- full-pill primary action buttons (`ShapeFull`);
- a 76dp-high Get Started button;
- 32dp icon tiles with 10dp corner radius;
- a four-step stadium indicator with 6dp height, selected width 28dp, unselected width 8dp;
- segmented cards/trays with connected shapes;
- theme-aware Material surfaces and primary containers;
- a language pill/dialog;
- a live theme preview and palette swatches.

The onboarding file includes many local explicit spacing values; the shared token scale is also used extensively.

## 8. Light and dark themes

Photon has three related color modes:

1. **Light Material theme:** dynamic or curated generated light `ColorScheme`; background is copied from surface.
2. **Dark Material theme:** dynamic or curated generated dark `ColorScheme`; optional AMOLED mode replaces base/lowest surfaces with pure black.
3. **Studio theme:** always-dark editor/collage/stitch theme using explicit charcoal surfaces, regardless of the main gallery mode.

The onboarding Look & Feel page exposes System, Light, and Dark appearance choices and provides a live preview. Theme palettes are separately selectable. The theme implementation has an option for system font versus bundled Google Sans Flex and a font-scale multiplier.

The default theme is dynamic on API 31+ and default Photon Blue on older Android versions. Runtime semantic Material role values for the dynamic branch depend on the Android wallpaper/system palette; the source does not provide one universal fixed hex table for those values.

## 9. Animation architecture

### 9.1 Central motion facade

`MotionTokens.kt` centralizes the app's motion policy. It delegates spatial/effect spring specs to the Material 3 `MotionScheme` selected by `PhotonGalleryTheme`.

`MotionTokens.isStandardMotion` is a volatile mutable flag set by `Theme.kt` according to `motionStyle == "standard"`.

Two schemes are cached:
- `MotionScheme.expressive()`
- `MotionScheme.standard()`

The facade exposes:
- `bouncySpring()` → `fastSpatialSpec()`
- `snappySpring()` → `defaultSpatialSpec()`
- `gentleSpring()` → `slowSpatialSpec()`
- `fastEffectsSpec()` → `fastEffectsSpec()`
- `defaultEffectsSpec()` → `defaultEffectsSpec()`
- `slowEffectsSpec()` → `slowEffectsSpec()`

Shared-element bounds use an explicit Compose spring:
`spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)`.

### 9.2 Easing curves

| Token | Cubic Bézier | Intended use in source comments |
|---|---|---|
| `EmphasizedEasing` | `(0.2, 0, 0, 1)` | Begin/end on screen |
| `EmphasizedDecelerateEasing` | `(0.05, 0.7, 0.1, 1)` | Enter screen |
| `EmphasizedAccelerateEasing` | `(0.3, 0, 0.8, 0.15)` | Exit screen |
| `StandardEasing` | `(0.2, 0, 0, 1)` | Standard utility motion |

### 9.3 Duration constants

| Token | Duration | Source comment |
|---|---:|---|
| `Durations.Short` | 150ms | Material short3; icon reactions, quick toggles, crossfades |
| `Durations.Medium` | 250ms | Material medium1; chips, button state changes, enter fades |
| `Durations.Long` | 350ms | Material medium3; sheets, navigation panes, modal entries |
| `Durations.XLong` | 500ms | Material long2; complex container morphs, hero transforms |
| `CrossfadeDuration` | 150ms | Same as `Durations.Short` |

The file comments also document the underlying Material duration family: short1–short4 = 50/100/150/200ms; medium1–medium4 = 250/300/350/400ms; long1–long4 = 450/500/550/600ms. Only the constants above are exposed by this facade.

### 9.4 Wavy progress tokens

`WavyProgressTokens` defines:
- linear wavelength: 24dp,
- circular wavelength: 16dp,
- active glide speed: 4dp,
- idle/queued glide speed: 2dp.

These are dimensions/speed tokens passed to Material 3 wavy progress indicators; they are not time durations.

**Source:** [`MotionTokens.kt`](https://github.com/Bn5prS/Photon_Gallery/blob/main/app/src/main/java/com/inferno/gallery/ui/theme/MotionTokens.kt), lines 15–135.

## 10. Animation inventory

### 10.1 First-launch onboarding / setup wizard

`PermissionsFlow.kt` implements `PermissionOnboardingScreen` and four setup pages:

| Step | Page | Observed purpose |
|---|---|---|
| 0 | `SetupIntroPage` | Welcome/intro, feature highlights, language selection, Get Started |
| 1 | `SetupPermissionsPage` | Media/storage permission explanation and permission actions |
| 2 | `SetupLooksFeelPage` | Appearance/theme personalization and live preview |
| 3 | `SetupAiPage` | Smart Search/OCR/AI model setup and download state |

The step indicator animates each capsule:
- selected width: 28dp;
- unselected width: 8dp;
- height: 6dp;
- width uses `MotionTokens.gentleSpring()`;
- color uses `MotionTokens.fastEffectsSpec()`;
- selected color is `primary`; previous steps use primary at alpha `0.55`; future steps use primary at alpha `0.22`.

The main page content uses `AnimatedContent` with direction-aware horizontal slide and fade transitions. The source uses 350ms long/250ms medium/150ms short Material duration constants in the transition setup and horizontal offsets of 28% of full width for the primary step transition. The corner watermark has an independent infinite float/sway animation:
- vertical drift: 6500ms `tween`, `FastOutSlowInEasing`, `RepeatMode.Reverse`;
- angular sway: 8200ms `tween`, same easing and repeat mode.

The intro page's primary action is 76dp tall, full width, pill-shaped, and uses `pressScale()`. The language pill triggers a language dialog. The onboarding live preview animates its canvas color using `animateColorAsState`.

The AI preview card changes content with `AnimatedContent`; the source uses medium-duration fades/scales and a small horizontal offset. The source also contains `SmartSearchLoopPreviewCard`, `OnboardingAiModelCard`, and `AiModelDownloadArea`.

Source links:
- [`PermissionsFlow.kt`](https://github.com/Bn5prS/Photon_Gallery/blob/main/app/src/main/java/com/inferno/gallery/ui/PermissionsFlow.kt), lines 199–242 (step indicator), 245–445 (wizard shell/transitions), 446–486 (watermark), 715 onward (intro), 869 onward (permissions), 1174 onward (looks/feel), 1511 onward (AI), 2033 onward (live preview).

### 10.2 App theme changes

`Theme.kt` animates color roles through `animateColorAsState` using a 150ms `FastOutSlowInEasing` tween. A 180ms delayed state window is used to activate the animated scheme when the theme selection changes.

### 10.3 Main navigation

`NavigationGraph.kt` defines forward and backward navigation behavior:

**Expressive forward enter**
- horizontal slide from 25% of screen width;
- scale starts at `0.94f`;
- fade-in uses medium duration with short delay and emphasized decelerate easing;
- slide uses long duration with emphasized easing;
- scale uses long duration with emphasized accelerate easing.

**Expressive forward exit**
- slide left by 12% of width;
- fade out with short duration;
- scale to `0.94f`;
- long-duration emphasized easing for spatial motion.

**Back navigation**
- previous destination enters from the left by 12% (expressive branch);
- outgoing destination slides right by 25% and scales to `0.90f`;
- standard-motion branch uses larger offsets and no expressive scale on the forward-enter branch.

The `gallery` destination also has a fade-in using `MotionTokens.snappySpring()`.

Source: [`NavigationGraph.kt`](https://github.com/Bn5prS/Photon_Gallery/blob/main/app/src/main/java/com/inferno/gallery/ui/NavigationGraph.kt), lines 110–210 and later destination declarations.

### 10.4 Main-tab and sub-screen transitions

`NavigationDock.kt` defines:

| Transition | Motion |
|---|---|
| Main-tab forward enter | Slide from right by 12% + scale from 0.98 + fade; `snappySpring()` |
| Main-tab backward enter | Slide from left by 12% + scale from 0.98 + fade; `snappySpring()` |
| Main-tab forward exit | Slide left by 12% + scale to 0.98 + fade |
| Main-tab backward exit | Slide right by 12% + scale to 0.98 + fade |
| Generic/same-tab enter/exit | Fade + scale around 0.98 |
| Sub-screen enter | Slide from right by 25% + scale from 0.94 + fade |
| Sub-screen exit | Slide left by 12% + scale to 0.96 + fade |
| Pop enter | Slide from left by 12% + scale from 0.96 + fade |
| Pop exit | Slide right by 25% + scale to 0.94 + fade |
| Album open enter | 150ms fade-in, emphasized decelerate |
| Album open exit | Scale to 0.94 with no-bounce shared spring + 180ms fade-out |
| Album close/pop enter | Scale from 0.94 with no-bounce shared spring + 180ms fade-in |
| Album close/pop exit | 150ms fade-out |
| Collections child enter | 280ms slide/scale with emphasized decelerate; fade uses default effects |
| Collections child exit | 230ms slide/scale with emphasized accelerate; fade uses fast effects |
| Collections pop enter/exit | Reverse-direction counterpart, 280ms enter / 230ms exit |

### 10.5 Grid-to-detail shared-element transforms

`NavigationGraph.kt`, `PhotonGrid.kt`, `AlbumsScreen.kt`, and `DetailScreen.kt` use Compose shared-transition APIs.

`MediaTransitionRegistry.kt` stores the launch rectangle and corner radius for media/album items and allows active screen resolvers to provide source bounds. It uses a LIFO resolver list so nested screens can temporarily register their own resolver.

The grid uses `Modifier.sharedBounds(...)` with:
- fade-in/fade-out using `MotionTokens.fastEffectsSpec()`;
- `MotionTokens.sharedElementSpring()` for the bounds transform.

The detail screen animates `containerProgress` using the shared-element spring. It also animates pan/zoom/dismiss state and uses `graphicsLayer` for scale/translation/alpha rendering.

Relevant files:
- [`MediaTransitionRegistry.kt`](https://github.com/Bn5prS/Photon_Gallery/blob/main/app/src/main/java/com/inferno/gallery/ui/components/MediaTransitionRegistry.kt)
- [`PhotonGrid.kt`](https://github.com/Bn5prS/Photon_Gallery/blob/main/app/src/main/java/com/inferno/gallery/ui/components/PhotonGrid.kt), especially shared-bounds setup around lines 694–801 and transition specs around 1137–1140
- [`AlbumsScreen.kt`](https://github.com/Bn5prS/Photon_Gallery/blob/main/app/src/main/java/com/inferno/gallery/ui/AlbumsScreen.kt), shared bounds around lines 729–739
- [`DetailScreen.kt`](https://github.com/Bn5prS/Photon_Gallery/blob/main/app/src/main/java/com/inferno/gallery/ui/DetailScreen.kt), container progress and shared bounds around lines 295, 1924–1931, 2009–2016

### 10.6 Gallery screen visibility and controls

`GalleryScreen.kt` contains multiple `AnimatedVisibility` blocks:
- a simple fade using `snappySpring()`;
- fade + scale from `0.7f` for a compact control/overlay;
- bottom/overlay content using fade + vertical slide;
- scroll-to-top uses `animateScrollToItem(0, 0)`.

The file also imports infinite transitions and animated float state for its visual controls. The source lines for the main visibility blocks include approximately 484–516 and 931–937.

### 10.7 Search result state

`SearchScreen.kt` animates filter/result sections:
- filter visibility expands vertically with `gentleSpring()` and fades;
- result content uses `AnimatedContent`;
- incoming content fades and scales from `0.95f`;
- outgoing content fades and scales to `0.95f`;
- effects use `gentleSpring()`.

### 10.8 Album grid and pinch layout

`AlbumsScreen.kt` and `PhotonGrid.kt` animate pinch-driven grid scale using `Animatable.animateTo(...)` and spring specs. Album items also use shared bounds with fade effects and no-bounce bounds spring. `AlbumsScreen.kt` has an animated rotation value for a card/control.

### 10.9 Media viewer gestures and overlays

`DetailScreen.kt` contains the densest motion implementation:
- shared-element open/close container progress;
- predictive-back and dismiss offset animations;
- animated pager page changes;
- pan/zoom return-to-bounds and fling/settle behavior using shared-element springs;
- `graphicsLayer` transforms;
- animated overlay visibility with fade/slide/scale;
- a 500ms `FastOutSlowInEasing` spotlight alpha tween;
- a heart/favorite scale animation.

The source uses explicit spring calls for some gesture states in addition to the shared `MotionTokens` facade. Those spring parameters are local to the corresponding gesture code and should be read from the exact function before reproducing it.

### 10.10 Memory spotlight and reel

`MemoriesSpotlightCard.kt` uses `AnimatedContent` with:
- fade in/out using fast effect specs;
- scale from/to `0.96f` using gentle spring;
- animated pill width and color;
- pager/list scrolling with animated scroll methods.

`MemoryReelViewer.kt` uses:
- a 4500ms linear zoom-scale tween;
- dismiss offset animation with `snappySpring()`;
- controls/overlay entering and exiting with fade + vertical slide using `snappySpring()`.

### 10.11 Editor controls

`PhotonEditorScreen.kt` uses:
- image geometry transforms through `graphicsLayer`;
- an editor animation progress `Animatable` with a 280ms `FastOutSlowInEasing` tween;
- toolbar/overlay visibility fades using 120ms and 150ms tweens;
- `AnimatedContent` fade transitions with an effects spec.

### 10.12 Press/selection feedback

`ExpressiveButtons.kt`:
- normal button press: 1.0 → 0.95 scale;
- filled icon button press: 1.0 → 0.90 scale;
- both use `bouncySpring()`.

`PressScaleModifier.kt`:
- selected: default 0.88 scale;
- pressed: default 0.95 scale;
- spring animation through `bouncySpring()`;
- pressed scaling suppressed in standard-motion mode.

`LayeredToolPill.kt` also animates scale via `animateFloatAsState`.

### 10.13 Loading/progress motion

The onboarding flow imports and uses `LinearWavyProgressIndicator`. Wavy progress geometry/speed parameters are represented by `WavyProgressTokens` (24dp linear wavelength, 16dp circular wavelength, 4dp active speed, 2dp idle speed). Model download progress is represented in the onboarding AI model card/download area.

## 11. Transitions and interaction behavior

The animation system is interaction-driven:
- button press state is collected from `MutableInteractionSource`;
- selection state changes target scale and color/shape values;
- onboarding page index drives directional `AnimatedContent` transitions;
- theme preference changes drive animated color-scheme interpolation;
- route direction drives main-tab and sub-screen transitions;
- shared-element source bounds are recorded by the grid and resolved by the detail screen;
- pinch, pan, zoom, and dismiss gestures update `Animatable` state and `graphicsLayer` transforms;
- memory reel playback/preview uses a slow linear zoom;
- progress indicators animate according to active/idle progress state.

The code uses Compose animation primitives (`AnimatedContent`, `AnimatedVisibility`, `animate*AsState`, `Animatable`, `rememberInfiniteTransition`, `animateScrollToItem`, `animateScrollToPage`, `sharedBounds`) rather than one monolithic animation engine.

## 12. Animation timing and easing reference

| Behavior | Timing / spec | Easing / spring |
|---|---|---|
| Theme color roles | 150ms | `FastOutSlowInEasing` |
| Theme-change activation window | 180ms delay | coroutine `delay` |
| Onboarding indicator width | No fixed ms in call site | `gentleSpring()` |
| Onboarding indicator color | No fixed ms in call site | `fastEffectsSpec()` |
| Onboarding watermark vertical float | 6500ms | `FastOutSlowInEasing`, reverse repeat |
| Onboarding watermark sway | 8200ms | `FastOutSlowInEasing`, reverse repeat |
| Main route slide | 350ms token | emphasized or standard easing |
| Main route fade | 150ms / 250ms tokens | standard or emphasized decelerate |
| Sub-screen collections enter | 280ms | emphasized decelerate |
| Sub-screen collections exit | 230ms | emphasized accelerate |
| Album enter/exit fades | 150ms / 180ms | emphasized decelerate/accelerate |
| Memory reel zoom | 4500ms | `LinearEasing` |
| Editor progress | 280ms | `FastOutSlowInEasing` |
| Editor overlays | 120ms / 150ms | tween defaults at call site |
| Viewer spotlight alpha | 500ms | `FastOutSlowInEasing` |
| Shared bounds | Spring | no-bounce damping, medium stiffness |

Where a call uses `MotionTokens.*Spec()`, the actual spring parameters are provided by the Material 3 MotionScheme at runtime; the source intentionally does not replace those values with hard-coded local spring constants.

## 13. Dependencies and libraries

Relevant declared dependencies from `app/build.gradle.kts` and `gradle/libs.versions.toml`:

| Library | Declared version / source | Theme or motion relevance |
|---|---|---|
| Jetpack Compose BOM | `2026.02.01` | Aligns Compose UI/Foundation/Runtime |
| Material 3 | `1.5.0-alpha20` | `MaterialExpressiveTheme`, expressive components and MotionScheme |
| MaterialKolor | `4.1.1` | Generates tonal color schemes from seed colors |
| Compose Animation | BOM-managed | `AnimatedContent`, `AnimatedVisibility`, spring/tween, shared transitions |
| AndroidX Graphics Shapes | `1.1.0` | RoundedPolygon / expressive shapes |
| Navigation Compose | `2.9.8` | Animated navigation destinations |
| Coil 3 | `3.4.0` | Image loading, including GIF/WebP/HEIF/SVG/video thumbnail modules |
| Google Sans Flex | bundled font file | Variable typography |
| Material Symbols | vector drawables | Rounded icon assets; license documented in `LICENSES.md` |

Other app dependencies include Kotlin 2.2.10, Android Gradle Plugin 9.2.1, Room 2.7.1, Paging 3.3.6, ONNX Runtime 1.22.0, WorkManager 2.11.2, Media3 1.3.0, Biometric 1.2.0-alpha05, and osmdroid 6.1.20. These are application dependencies; not all are part of the theme/animation system.

Android build configuration in `app/build.gradle.kts`:
- compile SDK 37;
- min SDK 31;
- target SDK 37;
- Java source/target compatibility 11;
- Kotlin Compose plugin enabled.

## 14. Source file index

### Core theme
- `ui/theme/Theme.kt`
- `ui/theme/ThemePalettes.kt`
- `ui/theme/ExtendedColors.kt`
- `ui/theme/Type.kt`
- `ui/theme/Shape.kt`
- `ui/theme/ExpressiveShapes.kt`
- `ui/theme/ColorHarmonization.kt`
- `ui/theme/AlbumShapes.kt`
- `ui/theme/MotionTokens.kt`

### Onboarding and background
- `ui/PermissionsFlow.kt`
- `ui/components/FloatingGalleryBackground.kt`
- `ui/components/FourQuadrantColorSwatch.kt`
- `ui/components/LanguageSelector.kt`

### Navigation and interactions
- `ui/NavigationGraph.kt`
- `ui/NavigationDock.kt`
- `ui/MainAppLayout.kt`
- `ui/components/MediaTransitionRegistry.kt`
- `ui/components/ExpressiveButtons.kt`
- `ui/components/LayeredToolPill.kt`
- `ui/utils/PressScaleModifier.kt`
- `ui/utils/HapticUtils.kt`

### Gallery and media presentation
- `ui/GalleryScreen.kt`
- `ui/AlbumsScreen.kt`
- `ui/DetailScreen.kt`
- `ui/SearchScreen.kt`
- `ui/components/PhotonGrid.kt`
- `ui/components/NativePhotonGrid.kt`
- `ui/components/PhotonGridThumbnail.kt`
- `ui/components/MemoryReelViewer.kt`
- `ui/components/MemoriesSpotlightCard.kt`

### Other visual screens
- `ui/SettingsScreen.kt`
- `ui/editor/PhotonEditorScreen.kt`
- `ui/CollageScreen.kt`
- `ui/StitchScreen.kt`
- `ui/people/PeopleScreen.kt`
- `ui/PhotoMapScreen.kt`
- `ui/DuplicateCleanerScreen.kt`
- `ui/vault/PrivateSpaceScreen.kt`

### Android resources
- `app/src/main/res/font/google_sans_flex.ttf`
- `app/src/main/res/values/colors.xml`
- `app/src/main/res/values/themes.xml`
- `app/src/main/res/values-night/themes.xml`
- `app/src/main/res/drawable/` (Material Symbols vector assets and launcher drawables)
- `app/src/main/res/drawable-nodpi/onboarding_preview_botanical.webp`
- `app/src/main/res/drawable-nodpi/onboarding_preview_coast.webp`
- `app/src/main/res/drawable-nodpi/onboarding_preview_person.webp`

## 15. Extracted design tokens and implementation values

```text
THEME
  default preset (API < 31): default_blue
  default preset (API >= 31): dynamic
  default palette style: TonalSpot
  default AMOLED black: true
  default custom font: Google Sans Flex
  default font scale multiplier: 1.0
  default motion style: expressive
  theme transition enabled: true

SPACING
  XS=4dp, S=8dp, M=12dp, L=16dp, XL=24dp, XXL=32dp

ICON SIZE
  S=16dp, M=20dp, L=24dp, XL=32dp, XXL=48dp

SHAPES
  none=0dp
  extraSmall=4dp
  small=8dp
  medium=12dp
  large=16dp
  largeIncreased=20dp
  extraLarge=28dp
  extraLargeIncreased=32dp
  extraExtraLarge=48dp
  full=circle/100%
  edgeTop=28dp top corners, 0dp bottom corners

MOTION DURATION TOKENS
  short=150ms
  medium=250ms
  long=350ms
  xLong=500ms
  crossfade=150ms

MOTION EASINGS
  emphasized=(0.2, 0, 0, 1)
  emphasizedDecelerate=(0.05, 0.7, 0.1, 1)
  emphasizedAccelerate=(0.3, 0, 0.8, 0.15)
  standard=(0.2, 0, 0, 1)

WAVY PROGRESS
  linear wavelength=24dp
  circular wavelength=16dp
  active speed=4dp
  idle speed=2dp

PRESS FEEDBACK
  button pressed scale=0.95
  filled icon button pressed scale=0.90
  generic selected scale=0.88
  generic pressed scale=0.95
```

## 16. Missing, unavailable or unclear information

1. **Generated Material colors:** the runtime dynamic-color branch depends on the Android wallpaper/system palette. Those final values cannot be stated as one fixed hex set from source alone. Curated palettes expose fixed seeds and four swatch colors, while the complete semantic Material scheme is generated.
2. **Spring numerical parameters:** most spatial/effect springs are delegated to `MotionScheme.expressive()` or `MotionScheme.standard()`. Their concrete runtime parameters are not hard-coded in `MotionTokens.kt`; the source exposes the scheme calls, not a numeric damping/stiffness table for every spec.
3. **Per-screen local styling:** many screen files define their own padding, shape, surface, shadow, and animation parameters. This report records the shared system and high-impact examples; a component-specific reproduction should consult the cited file and exact local composable.
4. **Binary artwork:** the repository contains onboarding preview WebP files, launcher artwork, screenshots, and icon vector assets. This report records their paths but does not claim to have measured their pixel colors or inferred animation behavior from raster images.
5. **Hover behavior:** the inspected source evidence primarily uses touch/press/gesture interaction. A separate hover animation system was not established from the source sections documented here.
6. **Reduced-motion behavior:** the source exposes a `standard` motion style and suppresses the custom press-scale response when standard motion is selected. A system-wide Android reduced-motion setting integration was not established in the inspected theme/motion files.
7. **Animation behavior outside the cited inventory:** individual screen components may contain additional local animation calls. The source index identifies the UI files where the theme and motion system is concentrated; this report does not claim that every line of all 126 UI Kotlin files has been individually enumerated.

---

## Primary source links

- [Photon Gallery repository](https://github.com/Bn5prS/Photon_Gallery)
- [Theme engine](https://github.com/Bn5prS/Photon_Gallery/blob/main/app/src/main/java/com/inferno/gallery/ui/theme/Theme.kt)
- [Theme palettes](https://github.com/Bn5prS/Photon_Gallery/blob/main/app/src/main/java/com/inferno/gallery/ui/theme/ThemePalettes.kt)
- [Typography](https://github.com/Bn5prS/Photon_Gallery/blob/main/app/src/main/java/com/inferno/gallery/ui/theme/Type.kt)
- [Shapes](https://github.com/Bn5prS/Photon_Gallery/blob/main/app/src/main/java/com/inferno/gallery/ui/theme/Shape.kt)
- [Motion tokens](https://github.com/Bn5prS/Photon_Gallery/blob/main/app/src/main/java/com/inferno/gallery/ui/theme/MotionTokens.kt)
- [Onboarding flow](https://github.com/Bn5prS/Photon_Gallery/blob/main/app/src/main/java/com/inferno/gallery/ui/PermissionsFlow.kt)
- [Liquid background](https://github.com/Bn5prS/Photon_Gallery/blob/main/app/src/main/java/com/inferno/gallery/ui/components/FloatingGalleryBackground.kt)
- [Navigation graph](https://github.com/Bn5prS/Photon_Gallery/blob/main/app/src/main/java/com/inferno/gallery/ui/NavigationGraph.kt)
- [Navigation dock](https://github.com/Bn5prS/Photon_Gallery/blob/main/app/src/main/java/com/inferno/gallery/ui/NavigationDock.kt)
- [Viewer](https://github.com/Bn5prS/Photon_Gallery/blob/main/app/src/main/java/com/inferno/gallery/ui/DetailScreen.kt)
- [Grid shared transitions](https://github.com/Bn5prS/Photon_Gallery/blob/main/app/src/main/java/com/inferno/gallery/ui/components/PhotonGrid.kt)
- [Dependencies](https://github.com/Bn5prS/Photon_Gallery/blob/main/app/build.gradle.kts)
