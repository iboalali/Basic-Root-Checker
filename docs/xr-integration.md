# Android XR integration

Status: the Full Space layout is built on branch `xr-dependency-spike` and verified on the `XR_Headset` emulator, not on a headset. "What is left" at the end lists the open points.

## Goal

Basic Root Checker runs on Android XR as a flat 2D window in Home Space. The user can switch to a Full Space layout built from Jetpack Compose for XR and Material 3 for XR. Phones, tablets and Home Space keep the ordinary UI.

## Libraries

Versions verified against Google Maven on 2026-12-10.

| Library | Coordinates | Version | Notes |
|---|---|---|---|
| Compose for XR | `androidx.xr.compose:compose` | `1.0.0-rc01` (2026-11-18) | Pulls in `androidx.xr.runtime:runtime` and `androidx.xr.scenecore:scenecore` `1.0.0`, both stable. minSdk 24. |
| Material 3 for XR | `androidx.xr.compose.material3:material3` | `1.0.0-alpha18` (2026-11-18) | Every API needs `@OptIn(ExperimentalMaterial3XrApi::class)`. minSdk 24. |

Release notes: [xr-compose](https://developer.android.com/jetpack/androidx/releases/xr-compose), [xr-compose-material3](https://developer.android.com/jetpack/androidx/releases/xr-compose-material3).

Requirements the app already meets: minSdk 24, compile SDK 37.2 (Compose for XR needs 37.1 or higher), Kotlin (the XR libraries need 2.2 or higher).

SceneCore entities, 3D models and ARCore are out of scope.

### Material 3 comes from the Compose BOM

`androidx.xr.compose.material3:material3:1.0.0-alpha18` requires `androidx.compose.material3:material3` `1.5.0-beta02` or newer, and Gradle resolves to the highest requested version for every screen on every device, not only the XR path. Compose BOM `2026.12.00` brings the stable `1.5.0`, so no separate pin is needed. A later Material 3 for XR alpha can require a Material 3 beta again. Check the resolved version after every bump, because such a beta would reach every user.

### What the libraries cost

Measured on 2026-12-11 against `v2.6`, after R8:

| | Before | After |
|---|---|---|
| Universal `gplay` release APK | 3.86 MB | 35.5 MB |
| Phone download, arm64 split (gzip estimate of native code and DEX) | ~2.6 MB | ~5.9 MB |
| Native code installed on an arm64 device | 20 KB | 7.8 MB |

Almost all of it is native code that `androidx.xr.scenecore` brings in: `com.google.ar:impress` (the 3D renderer behind spatial panels, 6.4 MB on arm64), plus the OpenXR and ARCore runtimes. R8 removes nearly all the new JVM code (about 130 KB compressed). None of it can be excluded without breaking Compose for XR, and every phone user pays for it. A dynamic feature module delivered only to XR devices would avoid that, at the cost of more build work. Measure that before adopting it.

Other effects of the spike:

- **R8 needs the headset's system interfaces at build time.** They come from `com.android.extensions.xr:extensions-xr`, a set of stubs declared `compileOnly`, so nothing extra is packaged. The headset's system image provides the real library, and the merged manifest declares it as an optional `<uses-library>`. Do not replace this with `-dontwarn` rules: the build passes, but R8 then renames `Consumer.accept`, which the system calls, and the release build crashes at launch on a headset with an `AbstractMethodError`. Debug builds never show it, so run the release build on the XR emulator after every change to the XR libraries.
- **Material 3 `1.5.0` changes nothing visible.** `validateGplayDebugScreenshotTest` passes all 177 references.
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

The app starts in Home Space (no `android.window.PROPERTY_XR_ACTIVITY_START_MODE` in the manifest). A root check is a quick glance, so taking over the environment at launch is the wrong default. Full Space is entered and left through the `SpaceToggleButton` in the main screen's top bar (`FullSpaceToggle` in `ui/xr/FullSpace.kt`). It has its own icons and label, because the library's label is English only.

The layout decision reads `LocalSpatialCapabilities.current.isSpatialUiEnabled`. It is false on phones, tablets and in Home Space, so those keep today's tree unchanged. The toggle shows only when `LocalSession.current` is non-null.

**Screens pick their spatial components by `LocalInSpatialPanel`, not by the capability.** While the space changes, the flat window's copy of the main screen is still composed. An orbiter created there stays behind as a second top bar that a screen reader can reach. Only `navigation/AppNavigation.kt` and `ui/AppRoot.kt` read the capability, through `isFullSpace()`.

## Presentation of the secondary screens

`navigation/AppNavigation.kt` picks the presentation of Settings, About and Licenses by which scene strategy is active:

| Context | `isSpatialUiEnabled` | Width | Active strategy | Result |
|---|---|---|---|---|
| Phone, narrow window | false | < 840dp | none | Full-screen push |
| Tablet, desktop window, XR Home Space | false | ≥ 840dp | `DetailOverlaySceneStrategy` | The overlay card over the dimmed main screen |
| XR Full Space | true | any | `SpatialDetailSceneStrategy` | The detail screen in its own `SpatialPanel` beside the main panel |

The entries always carry the metadata for both strategies. Conditional metadata does not work here: `NavDisplay` (Navigation 3 1.2.1) builds the entries once per back stack, so metadata that changes while a detail screen is open is ignored. Leaving Full Space with Settings open would then show it across the whole window. A changed strategy list takes effect at once.

### Full Space: `SpatialDetailSceneStrategy`

`ui/xr/SpatialDetailSceneStrategy.kt` shows the main entry in one panel and the detail entry, if there is one, in a second panel at its end side, turned 20 degrees toward the user.

How each overlay behavior maps to Full Space:

| Overlay behavior | Full Space |
|---|---|
| Dimmed main screen, scrim tap dismisses | None. The main panel stays interactive beside the detail panel. |
| Close button (`DetailNavIcon.CLOSE`) | Kept, at the top of the detail panel. |
| Back | Pops the detail entry. |
| Swipe down to dismiss | None. Dragging moves a panel in XR. |
| Container transform from the overflow item (`LocalDetailAnchors`) | None. A morph cannot cross panels, so the detail panel fades in. |
| `isTraversalGroup` on the overlay root | Not needed. Each panel is its own accessibility window. |
| Back stack stays `[Main, oneDetail]` | Kept. The detail panel switches between the three screens instead of adding a third panel. |

Three rules keep it working:

- **One scene key for `[Main]` and `[Main, detail]`**, and value-based `equals` and `hashCode`. With two keys, Navigation 3 disposes the main panel and creates it again, and a panel the user has moved jumps back to its default position.
- **A `SpatialBox` with an offset detail panel, not a `SpatialRow`.** A row centers its children, so opening a detail slides the main panel sideways (by 360 units in the spike).
- **`ScreenPanel`, not a bare `SpatialPanel`.** In Compose for XR `1.0.0-rc01`, a removed `SpatialPanel` keeps its content composed until the garbage collector releases it. Opening Settings, closing it and opening it again then crashes with "Key SettingsRoute was used multiple times". `ScreenPanel` disposes the content at once. Its KDoc explains why emptying the content by state alone crashes too. Orbiters and elevated content have a milder form of the same problem, which `rememberIsPresent()` covers. Check both again after every library update.

### Windows that belong to the activity are invisible

In Full Space the activity's own window is hidden, and so is every ordinary `Dialog` opened from a panel. An ordinary `Popup` is visible but clipped to its panel, and the top bar's panel is only 64dp tall. So:

- Every dialog goes through `AppAlertDialog`, the debug ones included.
- The overflow menu goes through `AppDropdownMenu`, which uses a `SpatialPopup`.
- The app-wide tip snackbar host, owned by `ui/AppRoot.kt`, is drawn in the main panel. It sits above the check button, which floats in front of the panel. There is still one host state and one collector of `BillingController.events` (Structural fact 4 in `CLAUDE.md`).

### Home Space: the overlay stays

Home Space is a 1024×640dp window, so the overlay card is the right presentation there. It cannot be lifted toward the user: Home Space has no spatial elevation, and `SpatialElevation` and `SpatialDialog` draw flat there. In dark theme the card's edge is marked by an outline and a stronger scrim, both from `com.iboalali.nav3:overlay`.

## Component mapping in Full Space

| Piece | Phone, tablet, Home Space | Full Space |
|---|---|---|
| Main screen top bar (`CenterAlignedTopAppBar`) | unchanged | `SpatialTopAppBar` (title, navigation icon, actions) as an orbiter above the main panel |
| Overflow menu | unchanged | `SpatialPopup`, opened from the `SpatialTopAppBar` actions |
| Space toggle | absent on phones and tablets, in the top bar in Home Space | In the `SpatialTopAppBar` actions |
| Check button (`FloatingActionButton`) | unchanged | Wrapped in `SpatialElevation`. Material 3 for XR has no spatial FAB. |
| Tip jar, theme picker, language picker, Settings confirmation, debug demo dialogs (`AlertDialog`) | unchanged | `SpatialBasicAlertDialog`, laid out like an `AlertDialog` |

`SpatialListDetailPaneScaffold` is not used. It follows Material's list-detail scaffold model, which does not fit the app's Navigation 3 scene strategies.

## Where the code lives

Everything that touches the XR libraries is in `ui/xr/`, apart from the capability reads in `navigation/AppNavigation.kt`. `SpatialDetailSceneStrategy` stays in this repo while no other app uses it. If Billboard adopts it, move it to a module of its own in Android-Shared, so that `:overlay` stays free of the XR libraries.

## Telemetry

- `deviceType` reports `formFactor` = `"xr"` on a headset. Releases up to 2.6 report the same headset as `"tablet"`, because its window is 640dp at the smallest.
- `xrSpaceChanged` reports `space` = `"full"` or `"home"` on every switch. A launch reports nothing.

## What is left

- **A run on a real headset.**
- **Moving a panel by hand,** then opening and closing Settings. The main panel is never recreated and its layout position never changes, so it is expected to stay, but the emulator offers no way to script a drag.
- **Store listing:** upload the XR screenshots by hand (see below), and check in the Play Console that the app is not opted out of XR distribution.

## Store screenshots

`Play Store/XR Screenshots/<language>/` holds four JPEG files per language, 2552×1595 (8:5). Play asks for 4 to 8 screenshots at 8:5, at least 1920×1200, up to 8 MB each. Upload them in this order: `MainRootedShot`, `MainNotCheckedShot`, `SettingsShot`, `HomeSpaceShot`.

The upload is manual, in the Play Console's Android XR section of the store listing: `gplay images` has no image type for Android XR. The folder is separate from `Play Store/Generated Screenshots/`, because the export script empties a version folder before it writes, and the uploader only knows phones and tablets.

They are captured on the `XR_Headset` emulator, since Layoutlib cannot render Full Space. To capture them again, make a throwaway clone and change two things there:

- Replace "Basic Root Checker (Debug)" with "Basic Root Checker" in `app/src/debug/res/values*/strings.xml`.
- Give the `SpatialBox` in `SpatialDetailSceneStrategy` an offset. The emulator's viewpoint cannot be moved from a script, and the two panels are wider than its view. `z = -185.dp` fits the main panel. With a detail panel, use `z = -270.dp` and `x = -(DetailPanelWidth + PanelGap) / 2 - 45.dp`. The result looks the same as standing farther back.

Launch the debug build with the extras of `DemoDeviceOverride` and `DemoRootOverride` (device "Android XR headset", model `xr_headset`, Magisk 29.0), which also hides the debug controls. Set the language with `cmd locale set-app-locales`, switch the emulator to light theme before the launch, and crop the square capture to 8:5.

## Testing

- **Input in Full Space:** `adb shell input tap` moves the viewpoint instead of hitting a spatial panel. The emulator's gRPC hand events are rejected by this system image, and the system's accessibility window list drops panels at random. What works is an instrumentation in the app's own process (`am instrument --no-hidden-api-checks`) that reads `WindowManagerGlobal.mWindowlessRoots`, finds each panel's `AndroidComposeView`, and calls the semantics click actions. It also shows leftover panels. Force a garbage collection between steps: the panel crashes only show up then. A minified build has no readable Compose names, so drive that one through `UiAutomation` instead: search every window for the label, call `ACTION_CLICK`, and retry until the panel is listed. Stop the `android` CLI's helper app (`com.android.cli.interact.instrumentation`) first, because only one `UiAutomation` can be connected.
- **On device:** the `XR_Headset` emulator (`system-images;android-34;google-xr;x86_64`, 7.0.0) with `-gpu host`. On this host (Radeon 860M, Mesa 26.2.4, kernel 7.0.0-48, emulator 37.3.10) it boots in about 30 seconds and ran 26 minutes of mixed use on 2026-12-10 without a crash. Claim it with `devicelease` like any other emulator.
- **Screenshot tests:** Layoutlib has no XR session, so `isSpatialUiEnabled` is false and the tests cover the flat layout. Guard the XR path so no Layoutlib preview reaches `Subspace`.
- **Baseline Profile:** the journeys run on a phone and the `tabletApi36` managed device, so the Full Space path stays unprofiled. That is acceptable for a mode entered by an explicit toggle.
- **AppFunctions:** unaffected. They do not touch the UI.
