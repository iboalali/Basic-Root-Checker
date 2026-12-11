# Android XR integration plan

Status: step 1 (dependency spike) done on branch `xr-dependency-spike`. The libraries are declared, but no XR UI exists in code yet.

## Goal

Basic Root Checker already runs on Android XR as a flat 2D window in Home Space. This plan adds a Full Space layout built from Jetpack Compose for XR and Material 3 for XR, while leaving phones, tablets and Home Space on today's UI.

## Libraries

Versions verified against Google Maven on 2026-12-10.

| Library | Coordinates | Version | Notes |
|---|---|---|---|
| Compose for XR | `androidx.xr.compose:compose` | `1.0.0-rc01` (2026-11-18) | Pulls in `androidx.xr.runtime:runtime` and `androidx.xr.scenecore:scenecore` `1.0.0`, both stable. minSdk 24. |
| Material 3 for XR | `androidx.xr.compose.material3:material3` | `1.0.0-alpha18` (2026-11-18) | Every API needs `@OptIn(ExperimentalMaterial3XrApi::class)`. minSdk 24. |

Release notes: [xr-compose](https://developer.android.com/jetpack/androidx/releases/xr-compose), [xr-compose-material3](https://developer.android.com/jetpack/androidx/releases/xr-compose-material3).

Requirements the app already meets: minSdk 24, compile SDK 37.2 (Compose for XR needs 37.1 or higher), Kotlin 2.4.21 (the XR libraries need 2.2 or higher).

SceneCore entities, 3D models and ARCore are out of scope.

### Material 3 moves to a beta, app-wide

`androidx.xr.compose.material3:material3:1.0.0-alpha18` depends on:

| Dependency | Required | Resolved without it |
|---|---|---|
| `androidx.compose.material3:material3` | `1.5.0-beta02` | `1.4.0` (Compose BOM `2026.09.00`) |
| `androidx.compose.material3:material3-adaptive-navigation-suite` | `1.5.0-beta02` | not a dependency |
| `androidx.compose.material3.adaptive:adaptive`, `adaptive-layout` | `1.3.0` | `1.3.0` |
| `androidx.xr.compose:compose` | `1.0.0-beta02` | raised to `1.0.0-rc01` by the direct declaration |
| `androidx.compose.ui:ui-unit` | `1.12.1` | `1.12.1` |

Gradle resolves to the highest requested version, so every screen on every device runs Material 3 `1.5.0-beta02`, not only the XR path. This is accepted. Pin `material3` to `1.5.0-beta02` explicitly in `gradle/libs.versions.toml`, so the version is a deliberate choice rather than a transitive one.

What to check after the bump:

- The shared AARs (`com.iboalali.ui:menu`, `com.iboalali.ui:licences`, `com.iboalali.nav3:overlay`, `com.iboalali.appcatalog:ui`) are compiled against Material 3 `1.4.x`. Build both flavors and run them.
- Screenshot references may shift. Review the diffs from `validateGplayDebugScreenshotTest` before running `updateGplayDebugScreenshotTest`.

### What the libraries cost

Measured on 2026-12-11 against `v2.6`, after R8:

| | Before | After |
|---|---|---|
| Universal `gplay` release APK | 3.86 MB | 35.5 MB |
| Phone download, arm64 split (gzip estimate of native code and DEX) | ~2.6 MB | ~5.9 MB |
| Native code installed on an arm64 device | 20 KB | 7.8 MB |

Almost all of it is native code that `androidx.xr.scenecore` brings in: `com.google.ar:impress` (the 3D renderer behind spatial panels, 6.4 MB on arm64), plus the OpenXR and ARCore runtimes. R8 removes nearly all the new JVM code (about 130 KB compressed). None of it can be excluded without breaking Compose for XR, and every phone user pays for it. A dynamic feature module delivered only to XR devices would avoid that, at the cost of more build work. Measure that before adopting it.

Other effects of the spike:

- **R8 needs two `-dontwarn` rules** for `com.android.extensions.xr.**` and `android.extensions.xr.**`. The headset's system image provides that library, and the merged manifest declares it as an optional `<uses-library>`. See `app/proguard-rules.pro`.
- **Material 3 `1.5.0-beta02` changes nothing visible.** `validateGplayDebugScreenshotTest` passed all 177 references. Both flavors' unit tests pass, and the existing Home Space UI (overflow menu, Settings overlay, dialogs) behaves as before on the `XR_Headset` emulator.
- **`androidx.media3` arrives transitively** through `scenecore`. R8 strips it, since nothing uses it.

### The foss flavor and ARCore

`androidx.xr.arcore:arcore` depends on two perception backends: `arcore-openxr` for headsets and `arcore-play-services` for phones. The second pulls in `com.google.ar:core`, the client for Google Play Services for AR, which is under the proprietary ARCore Additional Terms of Service. That breaks the `foss` flavor's "no Google services" promise, so `app/build.gradle.kts` excludes `arcore-play-services` from every `foss` configuration.

This is safe because `androidx.xr.runtime.Session` picks its perception runtime from a fixed list of factory class names (OpenXR, Play Services, a test fake, a stub) and uses whichever is present and matches the device. Without the Play Services factory, a headset uses OpenXR and a phone gets the stub. The app uses no AR features (planes, anchors, camera), so it loses nothing. Verified on 2026-12-11: a `foss` debug build created a session on the `XR_Headset` emulator, entered Full Space (`FULL_SPACE_MANAGED`, `isSpatialUiEnabled` true) and rendered inside a `SpatialPanel` without crashing.

`com.google.ar:impress` stays in `foss`. It is Apache 2.0, it comes from `maven.google.com`, and it talks to no Google service. F-Droid's scanner flags neither it nor `com.google.ar:core`, and accepts prebuilt dependencies from `google()`.

### Alpha API hygiene

alpha18 alone renamed `OrbiterAlignment` to `OrbiterPosition`, prefixed the components with `Spatial`, and removed `EnableXrComponentOverrides`. To contain the next breaking alpha:

- Keep every `@OptIn(ExperimentalMaterial3XrApi::class)` use in one package, `ui/xr/`.
- Pin the exact version, with the release-notes URL in the catalog comment like every other entry.
- There is no automatic component override. Each spatial component is chosen explicitly through the capability check below.

## Spaces and the capability check

- **Home Space** is the default. The app is a 2D window next to other apps. Spatial UI is off. The window is 1024×640dp (`sw640dp`, freeform), measured on the `XR_Headset` emulator.
- **Full Space** gives the app the whole environment. Panels, orbiters and spatial elevation work only here.

The app starts in Home Space (no `android.window.PROPERTY_XR_ACTIVITY_START_MODE` in the manifest). A root check is a quick glance, so taking over the environment at launch is the wrong default. Full Space is entered from a `SpaceToggleButton`, which calls `session.scene.requestFullSpace()` and `requestHomeSpace()`.

The layout decision reads `LocalSpatialCapabilities.current.isSpatialUiEnabled`. It is false on phones, tablets and in Home Space, so those keep today's tree unchanged. The toggle shows only when `LocalSession.current` is non-null.

## Presentation of the secondary screens

Settings, About and Licenses keep their presentation in entry metadata, which `entryProvider` recomputes on every change (Structural fact 2 in `CLAUDE.md`). The two-way choice in `navigation/AppNavigation.kt` becomes three-way:

| Context | `isSpatialUiEnabled` | Width | Detail metadata | Result |
|---|---|---|---|---|
| Phone, narrow window | false | < 840dp | none | Full-screen push |
| Tablet, desktop window, XR Home Space | false | ≥ 840dp | `detailOverlay()` | The overlay card over the dimmed main screen |
| XR Full Space | true | any | `spatialDetail()` | The detail screen in its own `SpatialPanel` beside the main panel |

Switching spaces flips `isSpatialUiEnabled`, `entryProvider` runs again, and the presentation follows, the same way it follows a fold or unfold.

### Full Space: `SpatialDetailSceneStrategy`

A new strategy sits first in `sceneStrategies`, ahead of `DetailOverlaySceneStrategy`. Its scene renders both the main entry and the optional detail entry:

```kotlin
Subspace {
    SpatialRow {
        SpatialPanel(SubspaceModifier.movable().resizable()) { main.Content() }
        detail?.let { SpatialPanel(SubspaceModifier.movable().resizable()) { it.Content() } }
    }
}
```

How each overlay behavior maps to Full Space:

| Overlay behavior | Full Space |
|---|---|
| Dimmed main screen, scrim tap dismisses | None. The main panel stays interactive beside the detail panel. |
| Close button (`DetailNavIcon.CLOSE`) | Kept, at the top of the detail panel. |
| Back and predictive back | Back pops the detail entry. Panels receive back events because the manifest already sets `android:enableOnBackInvokedCallback="true"`. |
| Swipe down to dismiss | None. Dragging moves a panel in XR. |
| Container transform from the overflow item (`LocalDetailAnchors`) | None. A morph cannot cross panels, so the detail panel fades in. |
| `isTraversalGroup` on the overlay root | Not needed. Each panel is its own accessibility window. |
| Back stack stays `[Main, oneDetail]` | Kept. The detail panel switches between the three screens instead of adding a third panel. |

**Panel identity is the main risk.** If `[Main]` and `[Main, Settings]` resolve to different scenes, Navigation 3 disposes the main panel and creates it again, and a panel the user has moved jumps back to its default position. The scene needs a key that stays stable with or without a detail entry, and value-based `equals` and `hashCode`, the same rule the overlay scene follows. If Navigation 3 cannot keep the panel alive, the fallback is a `Subspace` built in `ui/AppRoot.kt`, with only the detail panel driven by the back stack.

### Home Space: the overlay stays

Home Space is a 1024×640dp window, so the overlay card is the right presentation there. In dark theme the card, its rows and the main screen's cards are close in tone, and the card's edge disappears into the content behind it. Give the card a clearly distinct elevation or tone in dark theme. That change lives in `com.iboalali.nav3:overlay` and reaches Billboard too.

## Component mapping in Full Space

| Piece | Phone, tablet, Home Space | Full Space |
|---|---|---|
| Main screen top bar (`CenterAlignedTopAppBar`) | unchanged | `SpatialTopAppBar` (title, navigation icon, actions) as an orbiter above the main panel |
| Overflow menu | unchanged | In the `SpatialTopAppBar` actions |
| Space toggle | absent | `SpaceToggleButton` in the `SpatialTopAppBar` actions |
| Check button (`FloatingActionButton`) | unchanged | Wrapped in `SpatialElevation`. Material 3 for XR has no spatial FAB. |
| Tip jar, theme picker, language picker, Settings confirmation (`AlertDialog`) | unchanged | `SpatialBasicAlertDialog` |
| Debug demo dialogs | unchanged | unchanged |

`SpatialListDetailPaneScaffold` is not used. It follows Material's list-detail scaffold model, which does not fit the app's Navigation 3 scene strategies.

Ownership in `ui/AppRoot.kt` does not change: one `SnackbarHost` and one collector of `BillingController.events` for the whole app (Structural fact 4 in `CLAUDE.md`).

## Where the code lives

- **`SpatialDetailSceneStrategy`** goes in a new module, `com.iboalali.nav3:spatial`, in Android-Shared, next to `:overlay`. A separate module keeps the XR libraries and the Material 3 beta out of Billboard until it adopts the module, and keeps `:overlay` free of XR dependencies. Prototype it with `-PandroidShared.composite=true`, then publish a version before committing anything here that depends on it.
- **This repo** gets the three-way metadata choice and the extra strategy in `navigation/AppNavigation.kt`, the Full Space branches in `ui/main/` and `ui/settings/`, and the `ui/xr/` package for the opt-in Material 3 for XR calls.

## Steps

1. **Dependency spike.** Add `androidx.xr.compose:compose` `1.0.0-rc01` and `androidx.xr.compose.material3:material3` `1.0.0-alpha18`, and pin `androidx.compose.material3:material3` `1.5.0-beta02`. Build both flavors, run `validateGplayDebugScreenshotTest`, and measure the release APK size after R8 against the current release.
2. **Panel-identity spike.** Build a minimal `SpatialDetailSceneStrategy` and confirm on the emulator that moving the main panel, then opening and closing Settings, leaves the main panel where it was. Decide between the Navigation 3 scene and the `AppRoot` fallback.
3. **Full Space layout.** The two-panel scene, the three-way metadata, the close button and back handling.
4. **Component swaps.** `SpatialTopAppBar`, `SpaceToggleButton`, `SpatialBasicAlertDialog`, `SpatialElevation` on the check button.
5. **Home Space contrast.** The overlay card's dark-theme tone in `com.iboalali.nav3:overlay`.
6. **Telemetry.** `trackDeviceType` reports the headset as `"tablet"`, because the XR window's smallest width is 640dp. Decide whether to add an `"xr"` value, which splits a dashboard series, and read [`telemetry-optimization.md`](telemetry-optimization.md) first. Add signals for entering and leaving Full Space.
7. **Definition of done.** Changelog and release notes, XR screenshots for the store listing, accessibility of the top bar orbiter and the toggle (labels and traversal order), and confirming in Play Console that the app is not opted out of XR distribution.

## Testing

- **Input in Full Space:** `adb shell input tap` moves the viewpoint instead of hitting a spatial panel, so Full Space interaction has to be tested by hand in the emulator window.
- **On device:** the `XR_Headset` emulator (`system-images;android-34;google-xr;x86_64`, 7.0.0) with `-gpu host`. On this host (Radeon 860M, Mesa 26.2.4, kernel 7.0.0-48, emulator 37.3.10) it boots in about 30 seconds and ran 26 minutes of mixed use on 2026-12-10 without a crash. Claim it with `devicelease` like any other emulator.
- **Screenshot tests:** Layoutlib has no XR session, so `isSpatialUiEnabled` is false and the tests cover the flat layout. Guard the XR path so no Layoutlib preview reaches `Subspace`.
- **Baseline Profile:** the journeys run on a phone and the `tabletApi36` managed device, so the Full Space path stays unprofiled. That is acceptable for a mode entered by an explicit toggle.
- **AppFunctions:** unaffected. They do not touch the UI.
