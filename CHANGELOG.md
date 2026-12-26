# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- **Android XR headsets**: a new button in the top bar opens the app in an immersive view, where the main screen floats in front of you and Settings, About and Licenses open in a second panel beside it. The same button takes you back to the ordinary window. Phones and tablets look and work as before.

### Changed
- Anonymous usage data is sent less often: the vibration hardware report goes once per app and Android version instead of on every launch, and a tip jar that cannot load reports that once per session instead of every time the app is reopened. A check that finds root without access now records which root manager withheld it and whether the superuser prompt was shown, so detection can be improved where it falls short. Turning off **Share anonymous usage data** in Settings still stops all of it.
- Dependency refresh: Android Gradle plugin 9.5.3, Gradle 9.9.3, Kotlin 2.5.0, KSP 2.3.15, Compose BOM 2026.12.00 (Material 3 1.5.0), AppFunctions 1.0.0-rc01, Android-Shared 1.8.2, TelemetryDeck 7.3.1, kotlinx.serialization 1.13.0, DataStore 1.3.0, AndroidX Annotation 1.11.0, Core 1.19.1, Lifecycle 2.11.1, Navigation 3 1.2.2, UI Automator 2.4.1, Coil 3.6.3, OkHttp 5.5.1 and DeviceMarketingNames 1.0.11. No user-visible changes.

### Fixed
- On tablets and other large screens in **dark theme**, the edge of the Settings, About and Licenses card blended into the screen behind it. The card now has a thin outline, and the screen behind it is dimmed more.

## [2.6] - 2026-10-27

### Added
- Four new languages: **Dutch**, **Chinese (Simplified)**, **Malay** and **Tamil**. That brings the app to nine, and it covers all four of Singapore's official languages, English included. Pick one under Settings › Language, or let the app follow your system language.
- The **Email** link on the About screen now opens your mail app with the app's name already filled in as the subject, so a message about this app arrives labeled as such.

### Changed
- The **result icon** is animated: the spinner closes into a ring, fills with the result's color and then draws its symbol. Each result now has its own icon (a check for rooted, a cross for not rooted, a question mark when the status couldn't be determined, and an exclamation mark when root is installed but this app wasn't granted access), so an undetermined result no longer looks like a firm "no". The icons follow dark mode and your wallpaper colors, and stay sharp on every screen. The result vibration now arrives as the symbol finishes drawing, and an undetermined result gets the gentle vibration instead of the error one.
- The **Support development** card on the main screen is offered after five root checks of any result, so a device that turns out not to be rooted can reach it too. Nothing else about the card moves: it never appears alongside the rating card or an available update, it is never shown to anyone who has already tipped, and dismissing it stands it down for a month (Google Play builds only).
- Minimum supported version raised to Android 7.0 (API 24). Devices on Android 6.0 keep the version they already have and stop receiving updates. The AppFunctions library behind the assistant integration no longer supports Android 6.0, and nothing else in the app treated it specially.
- Dependency refresh: Android Gradle plugin 9.4.0, Gradle 9.6.0, Kotlin 2.4.20, TelemetryDeck 7.2.0, Coil 3.6.2, Compose BOM 2026.09.00, Navigation 3 1.2.0, AppFunctions 1.0.0-alpha11, Benchmark 1.5.0 and kotlinx.collections.immutable 0.5.2. No user-visible changes beyond the raised minimum above.

### Fixed
- A device that had already granted this app root access was reported as **"root installed, access not granted"** on the first check after opening the app, until **Request Root access** was tapped. A check now confirms an earlier grant by itself, so it reports rooted straight away, and the assistant integration gives the same answer. A device that has never granted access is still checked without any superuser prompt. If you were affected, tap **Request Root access** once; checks after that are correct.
- On a device rooted with **KernelSU** (or a fork such as KernelSU Next or SukiSU Ultra) or **APatch**, a check with root access granted could report **"via Magisk"** instead of the root manager actually installed. Both keep their modules in the same folder Magisk uses, and the app took that folder as a sign of Magisk. It now relies only on folders that belong to Magisk alone, so these devices are reported with their own root manager.
- The **update card** could stay on an endless "Downloading" bar: after declining Google Play's update dialog, after canceling the download, or when the download finished while the app was in the background. Declining or canceling now brings back the **Update** button, and a download that finished in the background offers **Install** when you return (Google Play builds only).
- On a device without a web browser, tapping **Privacy policy** in Settings, **Mastodon**, **Bluesky** or **Website** on the About screen, a row under **Other apps**, or a library on the **Licences** screen closed the app. Those links now do nothing there instead.
- After denying or ignoring the superuser prompt, **Request Root access** did nothing until the app was restarted. It now asks again.
- Tapping the check button twice quickly ran two checks at once. A second tap while a check is running is now ignored.
- The main screen kept its result only through a rotation. It now also keeps it when Android closes the app in the background.
- The **"Checking for root…"** message stayed on screen over the result. It no longer appears; the status card already says the check is running.
- The **Android version** row kept the previous language after switching the app's language. It now follows the switch right away.
- The **language picker** in Settings could not scroll, so in landscape or with large text most languages could not be chosen. It now scrolls.
- If the app's language was set to a regional variant in system settings, such as Deutsch (Österreich), the language picker showed nothing selected. It now marks the matching language.
- Dialogs in Settings, and the tip dialog opened from the support card, closed when the device was rotated, folded or resized. They now stay open.
- The tip jar could show "Loading…" forever when tip options could not be loaded. It now says so and offers **Retry** (Google Play builds only).
- A failed tip purchase showed its error twice, and a tip that finished clearing could be announced twice. Each now shows once (Google Play builds only).
- A failed update download left a card with no way forward. Returning to the app now offers the update again, or removes the card if the update is no longer available (Google Play builds only).
- Restoring a backup or moving to a new phone brought the old phone's last root result along. It now stays on the device that produced it.
- Crash reports no longer include the error's message text, only its type, so they can't carry details about the device.
- The usage data setting said a change takes effect on the next launch, which wasn't true. The description no longer says it.
- The main screen's hint said the check button is at the bottom right, which is wrong in right-to-left languages. The hint no longer names a position.
- Turning off **usage data** in Settings now stops the analytics library right away. Until the app was restarted, it could still send signals it had already collected.
- The license texts on the **Licences** screen flow to the width of the screen instead of breaking into short, ragged lines.
- With large text, the buttons under **Other apps** on the About screen broke their labels mid-word and lost their icons. Each label now stays on one line.
- On a tablet or unfolded phone in Arabic, closing About, Settings or Licences briefly showed the menu icon on the wrong side.
- The German description of Hide Persistent Notification under **Other apps** addresses the reader consistently.
- Stray spaces at the start of lines on the About screen are gone, and several Arabic and German texts are corrected. In Arabic, the Mastodon and Bluesky handles show their "@" in the right place.

## [2.5] - 2026-08-26

### Added
- Two how-to videos, and the debug-only recording tooling they need. `Play Store/Video/howto/request-access.json` covers the state people write in about: the app can see a root manager and still be refused by it, and the message saying so reads like a broken app until you find the button. `Play Store/Video/howto/analytics.json` covers turning usage data off and resetting the anonymous ID, and is filmed on a debug build; request-access is filmed on release against a genuinely rooted emulator, so its refused state, Magisk's Superuser Request dialog and the grant are all real. A debug build therefore has to know when it is being recorded, and three things now do: `DemoDeviceOverride` takes the device name and model from the launch intent (an emulator otherwise reads "emulator" and "emu64xa" under a Pixel bezel), and the "Demo:" overflow items and the "Debug: record products" card hide themselves while it is armed. An armed root result now also governs the Request Root access button, which previously ran a real su request and answered "not rooted" in the middle of a demo of the opposite, and the FAB runs the real check rather than opening the demo picker, which on a rooted device needs no arming at all. All of it is behind `BuildConfig.DEBUG`.
- On large screens (tablets, unfolded foldables, desktop windows, and XR panels), opening Settings, About, or Licenses now shows it as a dialog over the main screen instead of replacing the whole screen — dismiss it with the close button, by tapping outside, with Back, or by swiping the card down. Phones are unchanged.
- Rate this app: after the app has confirmed root a few times, it may show Google Play's in-app rating card so you can rate without leaving the app, and a new **Rate this app** link on the About screen opens the Play Store listing on demand (Google Play builds only).
- Anonymous usage analytics now notes whether the app is running on a phone or a larger screen (tablet or unfolded foldable) and the current window size, so phone and tablet support can be prioritized by real usage. It collects no personal information and follows the existing **anonymous usage data** opt-out in Settings.
- After the app has confirmed root a few times, the main screen may offer a small **Support development** card that opens the tip jar in one tap (Google Play builds only). It never appears alongside the rating card or an available update, it's never shown to anyone who has already tipped, and dismissing it stands it down for a month — after a few dismissals it stops appearing for good.

### Changed

- **`ThemeMode` moved to the shared module too**, along with the four-line `when` that resolves it against the system setting, which all three apps had written out. **This app's naming and its test both won**: `fromStorage` is the shared parse function's name, and `ThemeModeTest` moved to the library with the enum, gaining a case that asserts the persisted names literally so a rename fails in CI rather than on a device. The stored values are untouched, so nobody's saved Light/Dark choice resets.
- **The Licenses screen was crediting two libraries while the app shipped seven, and now credits all of them.** Missing were the TelemetryDeck Kotlin SDK, Coil, OkHttp, kotlinx.collections.immutable and kotlinx.serialization. Four of those five are **Apache 2.0, whose §4(a) requires the license be passed on to whoever receives the app** — that is the part that actually mattered. (TelemetryDeck, the fifth, turns out to publish a *modified* MIT with the attribution clause explicitly removed, so crediting it is courtesy rather than obligation; it is credited anyway, with its own verbatim text.) Four of the five were invisible from this repo — they arrive through the shared `com.iboalali.appcatalog:data` and `com.iboalali.telemetry:core` modules, so nothing in `app/build.gradle.kts` ever named them and nothing prompted anyone to credit them. The screen also **named the wrong project**: it credited "AndroidDeviceNames" by Jared Rummler, while the dependency is and was `de.boehrsi:devicemarketingnames`, a different library by a different author. That entry is corrected, and its Apache 2.0 classification was verified against the upstream repository — which took looking, because the published artifact carries no license metadata at all: no LICENSE file in the AAR, no `<licenses>` block in its POM, and no header in its sources.
- **The Licenses screen moved to the shared `com.iboalali.ui:licences` module** and now groups libraries under a heading per license instead of running them together as prose. Each group offers the verbatim license text behind a "Show full license text" disclosure, and each library row is a link to its project. This app keeps its collapsing large title bar and the `license_list` test tag the startup benchmark flings. The `TextView`/`Linkify` Android View embedded in the old screen is gone — it existed only to autolink URLs inside the license prose, and it captured its text and link colours once at first composition with no update path.
- **The theme cross-fade moved to the shared `com.iboalali.ui:theme` module.** `BasicRootCheckerTheme` keeps its palettes and its dynamic-color decision; what moved is the `copy(…)` that drives every colour role through `animateColorAsState`. All three apps had hand-written that function, all three covered **the same 36 roles, and Material 3 has 48** — the twelve fixed-accent roles had never been animated in any of them. Nothing looks different here, because those roles are constant between light and dark by definition; a dynamic-color change is where the gap showed. The shared version covers all 48, and a test in the library enumerates the roles reflectively so it fails when Material adds one. All 75 reference screenshots validate byte-identical.
- **The store-screenshot export moved to the shared kit.** `scripts/generate-store-screenshots.sh` is now a thin launcher for `render-store-screenshots.py` in the `iboalali-apps` plugin; everything app-specific — the flavoured Gradle task, the reference path, the app-name pair, the slot aliases — lives in the new `screenshots.render` block of `Play Store/store.json`. Three repos held three copies of that script and they had drifted into three different restore strategies; **this app's was the best of them and is the one that survived**, restoring the regression baseline from a byte-exact backup rather than re-rendering it. The export is unchanged: same 75 PNGs, same layout, and the baseline is verified byte-for-byte after every run. The three hand-listed debug strings files are now found by glob, so a fourth localized debug app name joins automatically instead of being missed.
- **Fixed a latent break in the screenshot uploader that had never been reached.** `screenshots.order` names `SettingsShot` and `AboutShot`, neither of which exists for `Tablet10` — at ≥840dp those screens render as `SettingsDialogShot` / `AboutDialogShot` — so the first real upload would have died in preflight with `missing sources: .../Tablet10/AboutShot.png`. Nothing caught it because this app has never uploaded screenshots through the script. The new `render.slotAliases` maps the ten-inch names onto their slot names on the way out, leaving `reference/` honest, and all 60 files the order requires now exist.
- The items in the overflow (more options) menu now give the same subtle tap feedback as every other control in the app. They were the only tappable things in any of the three apps that stayed silent: this app's own menu-item component never wrapped its click handler, and nobody noticed because a missing haptic looks like nothing at all.
- **The overflow menu moved to the shared `com.iboalali.ui:menu` module**, the sixth area of the Android-Shared build, and is now shared with Billboard and Hide Persistent Notification. `ui/components/AppBarDropdownMenuItem.kt` is gone; `MainScreen`'s bare `DropdownMenu` became `HapticDropdownMenu`, which sets `testTagsAsResourceId` itself, and this app's 16dp menu corner is passed as a parameter so the shape is unchanged. **This is the one adoption so far that changed behaviour here** — the shared item wraps its own `onClick` in `rememberHapticClick`, which is the fix above — so the five call sites dropped their own `rememberHapticClick` wrappers, which would otherwise have ticked twice. All 75 committed reference screenshots validate byte-identical.
- **The screenshot matrices moved to the shared `com.iboalali.previews:matrix` module**, the fifth area of the Android-Shared build, and are now shared with Billboard and Hide Persistent Notification. `util/PreviewPlayStoreNative.kt` and `util/PreviewConstrainedDevices.kt` are gone. **This app won the naming** — Billboard renamed its `PreviewStore*` onto this app's `PreviewPlayStore*` — and the constrained-device stress specs, which only this app and HPN had, are now available to all three. Every rendered image is unchanged: all 75 committed reference screenshots validate byte-identical, because a reference filename's hash comes from the preview configuration rather than from where its annotation is declared. `util/PreviewPlayStoreListing.kt` stays as-is: it is the older dp-based matrix, unusable for store uploads but still useful for browsing previews in the IDE.
- **The large-screen Settings/About/Licenses dialog moved to the shared `com.iboalali.nav3:overlay` module**, the fourth area of the Android-Shared build. The scene, the card, the anchor state and the leading navigation icon are no longer in this repo; `navigation/AppNavigation.kt` stays, because it is this app's own nav host. **Billboard was the donor this time, not this app** — its copy carried two fixes this one never had, both listed under Fixed below. What this app contributes back is the removal of a redundant corner clip that Billboard still had. The dialog's motion, gestures and dismissal are otherwise unchanged, and all three secondary screens now draw one shared navigation icon instead of three copies of the same code.
- **`appCatalogRefresh` result values are now owned by the shared catalog module** rather than declared here. No change to what this app emits — `updated` / `not_modified` / `failure` are exactly as before — but Billboard, which used to emit `notModified`, was migrated onto this app's spelling, so all three now agree. The per-app `CATALOG_REFRESH_*` constants and the `catalogResultToAnalyticsToken` bridge that existed only to protect against that divergence are deleted; `CatalogRefreshResult` in the library is the single source, pinned there by `CatalogRefreshResultTest`. Billboard's `otherAppClicked` `action` value was likewise renamed `install` → `play_store` to match this app's.
- **The telemetry opt-out lifecycle moved to the shared `com.iboalali.telemetry:core` module**, the second area of the Android-Shared build after the app catalog. `analytics/SignalGate.kt` (and its seven tests) and `util/TestEnvironment.kt` are deleted here; what stays is this app's own signal vocabulary. The startup buffer, when the SDK starts, the automated-test-traffic detection, the identity reset, and — the reason it is worth centralising — the **start-before-flush ordering** are all the library's now, covered by tests there rather than by a comment in each of three apps. Two of the three pieces originated in this repo (the buffer and its tests, the identity reset); the test-traffic detection came from Billboard, which is where this app's two Fixed entries above come from. No change to any signal this app emits.
- **`otherAppClicked` action values are now owned by the shared module too**, and moved from `:ui` down to `:data` to get there. No change to what this app emits — `play_store` / `launch` / `website` as before — and the local `OTHER_APP_ACTION_*` constants, unused since the rows became the library's, are deleted. The move matters for Hide Persistent Notification, which takes `:data` only and so had no way to reference a vocabulary that lived in `:ui`: it was keeping its own copy of the same three strings, which is exactly the divergence that had just cost Billboard two dashboards. `OtherAppActionTest` pins them alongside `CatalogRefreshResultTest`.
- On large screens, the Settings/About/Licenses dialog now animates: it grows out of the menu item you tapped and, when dismissed, collapses back into the overflow (more options) button. Swiping the card down resists and shows a "Release to close" hint before it closes, and the Back gesture previews the close as you swipe and finishes it when you let go.
- The About screen's **Other Apps** list now updates itself from the web instead of being fixed in the app: it shows each app's current description and latest highlights in your language, includes web apps, and adds Open / Install / Website buttons (Open launches the app if it's already installed). It works offline from a bundled copy and refreshes quietly in the background.
- Faster cold start and smoother first scroll: the app now ships a baseline profile, so Android ahead-of-time compiles the hot startup and scrolling code paths when the app is installed instead of warming them up on the first few launches.
- Corrected the About screen's privacy line to say the app collects no personal information (it previously claimed no data at all, which overstated it given the optional anonymous usage analytics).
- The overflow (more options) menu now has rounded corners to match the rest of the app.

### Fixed
- **The Magisk version on the root result reads as a version again.** It showed Magisk's own channel and build fields alongside it — "via Magisk v27.0:MAGISK:R" instead of "via Magisk v27.0" — because `magisk -v` answers `<version>:<channel>[:R]` and the whole line was taken as the version. Every Magisk user saw it, on every rooted device. Suffixes that belong to the version are kept, so a fork or a canary build still identifies itself (for example "26.4-delta").
- **Screen readers now announce the large-screen Settings/About/Licenses dialog as one unit.** TalkBack treated the dialog and the dimmed screen behind it as a single flat list, so swiping through the dialog could wander off into the main screen underneath it mid-way. The dialog is now marked as its own group and is read first, ahead of anything behind it. Sighted use is unaffected. (This is not a platform dialog window — that is what allows the swipe-down dismissal and the grow/collapse animation — so the screen behind it stays reachable on purpose; the dimmed area still announces its "dismiss dialog" action.)
- **The large-screen dialog could briefly be built twice at once.** The navigation framework decides whether a re-calculated dialog is the *same* dialog by comparing them, and this app's copy compared by identity, so every recomposition looked like a brand-new dialog. Nothing failed visibly, but it left the framework's transition tracking inconsistent and could compose the screen inside the dialog twice simultaneously. The shared version compares by content, which is what Billboard had already fixed.
- **Turning "anonymous usage data" back on in Settings now takes effect immediately.** If the app started with the setting off, switching it on only reopened the internal signal queue — the analytics SDK itself was never started, so nothing was actually sent until the next time the app was launched. Turning it *off* always worked, so the failure was one-directional and invisible. Fixed by the move to the shared telemetry module below, whose opt-in path starts the SDK.
- **Play's pre-launch test robots were being counted as real users.** Automated runs are meant to be filed separately from real usage, but this app detected only Google's documented `firebase.test.lab` marker, which a large share of the pre-launch device pool doesn't report. Those runs were inflating install, session and root-check counts. The shared telemetry module adds emulator fingerprints, all three system-settings namespaces, a spoofed-device-farm check, and a live automation check. No user-visible change; the data was never anyone's personal information, only counts.
- The in-app update download bar now fills smoothly as the download progresses, instead of jumping between values.
- The **Highlights** label on the About screen's Other Apps list kept its shimmer animation but no longer redraws the whole label sixty times a second while the screen is open, so it costs less battery.

## [2.4] - 2026-06-19

### Added
- Subtle haptic feedback on buttons and other controls throughout the app — taps, switches, list selections, and the device-info copy long-press now give a gentle tick. Governed by the existing **Haptic feedback** setting, alongside the root-check vibrations, and tuned to fire reliably on Samsung and other devices that suppress the standard tap haptic.
- Assistants and other apps can now check this device's root status without opening the app, via Android AppFunctions (Android 16+): run a fresh root check, see the last check and when it was taken, or request root access. Available in both Google Play and FOSS builds.
- New **Theme** option in Settings (above **Language**): force light or dark mode, or follow the system (default). The choice persists across launches, and switching cross-fades the colors smoothly instead of snapping.
- New **Reset analytics identity** option in Settings (under the anonymous-usage-data switch): generate a fresh anonymous ID so future usage data can't be linked to anything shared before. Shown only while sharing usage data is enabled.

### Changed
- Redesigned the Settings screen so the options read as one connected group: the first and last items keep their rounded outer corners while the corners where items meet are squared off, and the items sit closer together.
- Moved the tip jar (support development) to the top of Settings.

### Fixed
- Fixed a rare crash when navigating back: pressing back twice in quick succession on Settings, About, or Licenses (or a fast back-swipe) could close the app with an error instead of returning to the main screen.
- Detect more root managers that were previously reported as not rooted — Kitsune Mask, SukiSU Ultra, ReSukiSU, KernelSU Next, and legacy managers (SuperSU, KingRoot, Superuser, phh) — and show each by its own name instead of a generic "Magisk"/"KernelSU"/"Other" label.
- On the "no root" result, the app now notes that hidden or renamed root managers may need access granted first, and offers a button to request it.
- Accessibility: screen readers now announce the main-screen overflow (more options) button and the back buttons on Settings, About, and Licenses, which were previously unlabeled.
- Accessibility: screen readers now read out the root-check result automatically when it changes, instead of leaving it silent until the user navigates back to the status card.
- Accessibility: copying a device-info row (device name, model, Android version) is now available to screen readers as a labeled "Copy" action, alongside the existing long-press for everyone.
- Accessibility: the "anonymous usage data" and "haptic feedback" switches in Settings are now labeled by their row title for screen readers, and the whole row toggles them, giving a larger touch target.
- Accessibility: the in-app update card now announces its state changes (available, downloading, downloaded, failed) to screen readers, and the result icon no longer produces a redundant generic announcement.

## [2.3] - 2026-06-08

### Added
- Tip jar in Settings: leave an optional tip through Google Play, and tip again whenever you like (Google Play builds only; not shown in FOSS builds).
- In-app language picker in Settings (Android 13+): tap **Language** to switch the app between English, German, Arabic, Spanish, and Russian, or follow the system default. The choice is applied immediately, persists across launches, and stays in sync with Android's per-app language setting.

### Changed
- The app now starts faster, especially on slower devices: analytics initialization no longer blocks the launch sequence.
- The back-swipe animation now follows the side you swipe from: swiping from the left edge slides the screen off to the right, swiping from the right edge slides it off to the left.

### Fixed
- The current screen is now preserved when the app is recreated — for example after switching the in-app language or rotating the device — instead of jumping back to the main screen.
- Fixed a startup crash on Android 7.x and other devices below Android 8.0 where the app closed immediately on launch. Enabled core library desugaring so the modern date/time APIs used by the analytics SDK resolve on older Android versions.

## [2.2] - 2026-05-29

### Added
- Haptic feedback for the root check, toggleable with a new "Haptic feedback" switch in Settings (on by default). Every device gives a short outcome buzz — a positive "dot-daaat" when rooted, a "dot-dot" when not rooted or unknown, and a single soft pulse when a root provider is detected but access has not yet been granted. Devices with advanced haptic actuators additionally feel a rising-frequency vibration while the check runs.
- Debug builds only: developer demo modes for exercising the UI without the real conditions. The root-check button opens a picker that forces any result (rooted with each provider, not granted, not rooted, unknown) through the real check flow, and an overflow-menu "Demo: in-app update" entry drives the update card through its states (available, animated downloading, downloaded, failed). Not included in release builds.
- Russian (`ru`) localization, selectable from the Android 13+ per-app language picker alongside English, German, and Arabic.
- Spanish (`es`) localization using neutral Spanish, also selectable from the per-app language picker.
- Email, Mastodon, and Bluesky contact links on the About screen, grouped with the website link inside a single tonal card.
- App settings (the telemetry preference) are now included in Android's automatic backup, so they are restored after reinstalling the app or moving to a new device.

### Changed
- Privacy policy link now points to the dedicated `iboalali.com/app/basic_root_checker/privacy` page instead of the in-page section on the product page.
- Main screen overflow menu items now show leading icons next to Licenses, Settings, and About.
- About screen contact section has been redesigned as a grouped icon-led list instead of plain auto-linked text.

### Fixed
- Translated the "Content Copied" toast and the marketing-name / model-name / Android-version accessibility labels in German and Arabic, which had been left as English fallbacks.

## [2.1] - 2026-05-17

### Added
- Root provider detection: when the device is rooted, the app now identifies whether root is provided by [Magisk](https://github.com/topjohnwu/Magisk), [KernelSU](https://github.com/tiann/KernelSU), [APatch](https://github.com/bmax121/APatch), or an unknown superuser, and displays the provider on the result card.
- Magisk version detection — shown alongside the provider when the app has been granted root.
- Generic `su` binary detection across the common system paths, so devices rooted without one of the recognized managers are still detected.
- "Request Root access" action — when a root provider is detected but the app has not yet been granted access, the result card surfaces a button that triggers the superuser allow dialog directly from the app.
- Error telemetry: previously silent failures inside the root probes and unhandled crashes are now reported via [TelemetryDeck](https://telemetrydeck.com/)'s preset-errors signal, gated by the existing in-app telemetry preference.
- Added support for Android 17 (API 37). Minimum supported version is unchanged (Android 6.0, API 23).

### Changed
- Root status now distinguishes four outcomes: *Rooted*, *Not granted*, *Not rooted*, and *Unknown*. *Not granted* is new and means a root provider was detected on the device but the app has not been granted access to it yet.
- Root probes (installed-package query, `/proc/self/mounts`, `su` binary check) now run regardless of whether libsu reports the app as already granted, closing a detection gap where rooted devices were reported as not rooted on the first check.
- Dependencies updated.
- Debug-build telemetry signals are now marked as test data so they no longer mix into production statistics.
- About and License screens now extend behind the navigation bar for a true edge-to-edge appearance, with the bottom system inset added as breathing room below the last item.

### Fixed
- Magisk version detection now recognizes the modern `/debug_ramdisk/.magisk` path and falls back from `magisk -v` to decoding `magisk -V` when only the numeric version code is available.
- Privacy policy menu item points to the correct URL.

### Removed
- Vendored `libs/AndroidDeviceNames` source — unused since v1.14 when device-name lookup moved to the `boehrsi/devicemarketingnames` Maven dependency.

## [2.0] - 2026-05-01

### Added
- TelemetryDeck integration for privacy-friendly analytics, with an in-app settings toggle to opt out.
- In-app update flow on the Google Play build variant, including a snackbar when an update has been installed.
- Privacy policy menu item on the main screen.
- App-referral link for the website.

### Changed
- Complete rewrite in Kotlin + Jetpack Compose, with Navigation 3, Material 3, dynamic colors, and a redesigned app-bar menu.
- Split the build into a Google Play flavor (`gplay`) and a FOSS flavor (`foss`).
- Minimum supported version raised to Android 6.0 (API 23).

## [1.14] - 2026-03-28

### Added
- Android system language settings hook (Android 13+ per-app language preference exposed in system Settings).

### Changed
- Switched device-name lookup from `jaredrummler/android-device-names` to `boehrsi/devicemarketingnames`.

### Removed
- `INTERNET` and `ACCESS_NETWORK_STATE` permissions — the app no longer needs network access.

## [1.13] - 2025-10-01

### Changed
- Internal cleanup release; no user-visible changes beyond the version bump.

## [1.12] - 2025-07-26

### Added
- Separate debug build variant with its own application ID and version suffix.

## [1.11] - 2025-07-25

### Changed
- Compiled against Android 16 (API 36).

## [1.10] - 2024-11-25

### Changed
- Dependency refresh; no user-visible changes.

## [1.9] - 2024-04-22

### Added
- New "Couldn't get root status" state shown when the root check cannot reach a definitive answer.

### Changed
- Compiled against Android 14 (API 34); minimum supported version raised to Android 4.4 (API 19).
- Switched root probe from the deprecated `Shell.rootAccess()` to `Shell.isAppGrantedRoot()`.

## [1.8] - 2023-11-25

### Added
- Initial Android system language settings hook (Android 13+ per-app language preference exposed in system Settings).
- Predictive back-gesture support.
- Monochrome launcher icon for themed icons on Android 13+.

### Changed
- Compiled against Android 13 (API 33).
- Material 3 dynamic colors applied across all screens.

### Fixed
- Dynamic theme is now applied consistently on every activity.

## [1.7] - 2022-10-09

### Added
- Pre-Android 12 splash screen support (so the custom splash now appears on older devices too).

### Changed
- Material 3 theming reworked; navigation-bar color now follows the active theme.

### Fixed
- Splash-screen theme is applied correctly on cold start.

## [1.6] - 2022-06-03

### Added
- Custom splash screen with exit animation.
- Vector-drawable support on API levels below 19.
- First-pass Material 3 theming.

### Changed
- Compiled against Android 11 (API 30); main launcher activity declared explicitly for Android 12 compatibility.
- About and License screens redesigned with toolbars and a single layout that scales across screen sizes.
- Main screen layout is now scrollable.
- Switched to the Noto font.

### Fixed
- Startup crash on certain devices.

## [1.5] - 2020-08-24

### Changed
- Migrated the project to AndroidX.
- Compiled against Android 10 (API 29).

## [1.4] - 2018-10-20

### Changed
- New UI and updated to the latest Android SDK.
- Replaced the SuperSU / chainfire library with `libsu` for the root check.

### Removed
- All SuperSU / chainfire code paths.

## [1.3] - 2018-06-09

### Added
- Adaptive launcher icon (Android 8.0+).

### Changed
- Compiled against Android 8.1 (API 27) with updated build tools.
- Updated device-name database.

## [1.2.2] - 2017-09-10

### Changed
- Compiled against Android 8.0 (API 26).

### Removed
- In-app advertisements.

## [1.2.1] - 2017-09-06

### Changed
- Rebuilt with the latest build tools; no user-facing changes.

## [1.2] - 2017-05-17

### Added
- License screen now lists the AndroidDeviceLibrary license.
- Round launcher icon resources for Android 7.1+.

### Changed
- Compiled against Android 7.1 (API 25); updated the SuperSU library and Play Services.
- Switched to the external `DeviceName` library for marketing names.

## [1.1] - 2016-11-05

### Added
- Initial public release: detects root access via SuperSU, shows device model, marketing name, and Android version, includes an About/License screen.
