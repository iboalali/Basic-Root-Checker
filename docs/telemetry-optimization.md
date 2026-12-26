# Telemetry Optimization

**What** the app sends to TelemetryDeck and **why**: the signal set, its volume and its quality. Companion to [`Basic-Root-Checker-StructuralData.json`](./Basic-Root-Checker-StructuralData.json) (the exported event/parameter inventory) and [`telemetry-dashboard-queries.json`](./telemetry-dashboard-queries.json) (the dashboard panels). For the query language itself, use the `telemetry-and-tql` skill, which bundles the complete TQL reference.

**Basic Root Checker has no background or periodic work.** Every signal is user-initiated (FAB tap, navigation, tip, link), so volume is bounded by real actions and there is no churn signal to collapse. That leaves two levers: keeping **non-user, synthetic traffic** out of production, and keeping the **error channel** clean.

`Analytics.kt` (`analytics/`) holds this app's signal vocabulary. The TelemetryDeck lifecycle, including test-traffic detection, lives in `com.iboalali.telemetry:core`.

## Synthetic traffic is flagged as test mode

Release builds running under **Firebase Test Lab** and the **Play Console pre-launch report robot** (which runs on Test Lab) would otherwise count as real users. That inflates every production metric (installs, sessions, `rootCheckStarted` / `rootCheckCompleted`) and surfaces bogus devices and locales.

So TelemetryDeck **test mode** is on for `BuildConfig.DEBUG` builds and for any device where `com.iboalali.telemetry:core` detects Test Lab. Detection reads Google's documented `firebase.test.lab` system setting and **fails open**: any read failure means `false`, so an odd device is treated as a real user rather than misfiled. Baseline Profile and macrobenchmark runs are flagged too, on any device: the `nonMinified*` and `benchmark*` build types the Baseline Profile plugin adds set `BuildConfig.BENCHMARK_BUILD` (see `app/build.gradle.kts`), and `Analytics` treats that like a debug build. Test-mode signals are kept out of all production charts (including the premade dashboards) and stay visible through the dashboard's Test Mode toggle.

Why test mode rather than the alternatives:

- **Per-insight `isBot` filter: rejected.** TelemetryDeck filters are **per-insight only**. There is no app-level filter, and the **premade dashboards can't be filtered at all**. `isBot` is also a server-side heuristic based largely on the user-agent string, which a native Android app doesn't send, so it may not flag this traffic at all.
- **Dropping the signals client-side: rejected.** A false positive (an odd device that exposes the setting) would **silently and permanently destroy a real user's analytics**.
- **Test mode: chosen.** `testMode` is a first-class TelemetryDeck flag. A false positive only misfiles a real user's data into the test bucket, which is recoverable. It also matches how debug builds are treated.

Data caveat: signals ingested before v2.5 (2026-06-29) still count Test Lab and pre-launch traffic as production, so historical charts from before then read slightly high.

## The developer's own devices are excluded by id

Release builds on the developer's phones report as production, so every live dashboard insight ANDs in this filter, and every query for reported numbers should too:

```json
{ "type": "not", "field": { "type": "in", "dimension": "clientUser", "values": [
  "9cbd08c48d2018df47ecf9b592cd5e148748bb0a8fd9ec00d9bcb80f103e7242",
  "80509c2d5bf1f93ff1e27e4c03e036a7ae5525f6c114f9426f2b4fd1ca99b25f"
] } }
```

| `clientUser` | Device | Seen | Why it is the developer's |
|---|---|---|---|
| `9cbd08c4…` | Pixel 9 Pro XL (komodo) | 2026-04-26 to 2026-08-12 | Ran 2.0 vc43 five days before 2.0's public release, and the internal 2.3.1 and 2.3.2 builds; Berlin time zone, English (Germany) locale |
| `80509c2d…` | Pixel 11 Pro XL (kodiak) | 2026-08-20 to 2026-08-28 | Appears eight days after the Pixel 9 id stops, on Berlin time |

Confirmed by the developer on 2026-11-27. `clientUser` is hashed per app, so these ids apply to Basic Root Checker only. A reinstall gives a phone a new id: a production id running a build before its public release is the marker to look for. The other ids on these two models are in other countries and locales, so they are real users.

## One auto-tapped session spikes the week of 2026-12-06

On 2026-12-06 one fresh 2.6 install (SM-A057M, Android 15, pt-BR, `clientUser` `4c37fd3f…`) sent 15,326 `rootRequested` and 15,390 `rootCheckCompleted` (all NOT_GRANTED) in a single session, at a flat 2,475 per hour from 03:00 to 09:00 UTC. That is one request per check cycle, the fastest the app allows, which points to an auto-tapper rather than a person or an app loop: the button is the only caller of `requestRoot`. Its 30,788 signals are roughly three times a normal week, so event-count panels (1.1, 1.3, 1.7) spike that week while device counts and funnels are unaffected. The device is deliberately not in the exclusion filter above, which is for the developer's devices only.

## Review: error channel and parameter cardinality

Rank signals by volume and by fires per user, then prune the noisy ones. The result of the 2026-11-26 pull is under [Audit findings](#audit-findings-2026-11-26). Look at two things first:

1. **Error channel.** Audit the `Analytics.trackError` sites for *expected fallbacks* reported as errors. The candidates are the `RootHaptics` catch blocks (`haptic-*`) and the `RootChecker` filesystem probes (`probeSuBinary` / `probeMagiskPaths` `SecurityException`s, `probeMagiskMounts`). On locked-down devices or devices with odd actuators these can throw routinely and are *expected*, not bugs. If any is high-volume, demote it to a `Log` and drop it from the error channel. Also check that `TelemetryDeck.Error.message` doesn't carry high-cardinality or device-revealing strings.
2. **Parameter cardinality.** `rootProviderDetected.version` and `otherAppClicked.packageName` are bounded (real root-manager versions; the curated catalog). Confirm nothing new carries an unbounded per-instance key.

Diagnostic queries. Set `relativeIntervals` to taste. This app's `appID` is `613251CD-B223-443A-9583-3A18586FAB55`. Add `{"type":"selector","dimension":"isTestMode","value":"False"}` to any filter for production-only numbers.

**Signals ranked by volume** (what dominates?):

```json
{
  "queryType": "topN", "granularity": "all", "threshold": 25,
  "dimension": { "type": "default", "dimension": "type", "outputName": "Signal" },
  "metric": { "type": "numeric", "metric": "count" },
  "aggregations": [{ "type": "eventCount", "name": "count" }],
  "filter": null,
  "baseFilters": "thisApp", "appID": "613251CD-B223-443A-9583-3A18586FAB55"
}
```

**Same, ranked by distinct users:** swap `eventCount` for `userCount` above. `eventCount ÷ userCount` per signal is fires per user, the redundancy detector. A signal that is large on `eventCount` but small on `userCount` is per-user churn.

**Errors by id** (find a noisy expected-fallback error):

```json
{
  "queryType": "topN", "granularity": "all", "threshold": 25,
  "dimension": { "type": "default", "dimension": "TelemetryDeck.Error.id", "outputName": "errorId" },
  "metric": { "type": "numeric", "metric": "count" },
  "aggregations": [{ "type": "eventCount", "name": "count" }],
  "filter": { "type": "selector", "dimension": "type", "value": "TelemetryDeck.Error.occurred" },
  "baseFilters": "thisApp", "appID": "613251CD-B223-443A-9583-3A18586FAB55"
}
```

## The support-card funnel counts offers, not appearances

The main screen's tip-jar card emits three signals, which together are the funnel:

| Signal | Params | Meaning |
|---|---|---|
| `supportCardShown` | none | one offer reached the screen |
| `tipJarOpened` | `source=support_card` | the offer was taken |
| `supportCardDismissed` | `dismissCount` | the offer was declined, with the running total |

`supportCardShown` is emitted **once per process**. `MainViewModel.onSupportPromptShown` holds the guard, and `MainScreen` calls it from a `LaunchedEffect` keyed on the card's visibility.

The guard is needed because two things make the card become visible more than once for a single offer, and each re-runs the reporting effect:

1. **Activity recreation** (rotation, fold/unfold, resize). `MainActivity` sets no `configChanges`, so the activity is rebuilt and the composition restarts, while the `MainViewModel` holding `supportPromptVisible` survives.
2. **An update card taking the slot.** `MainScreen` gives the slot to a pending in-app update, because that card is functional and time-sensitive while the ask can wait. When the update resolves, the support card comes back.

Without the guard both would inflate `supportCardShown`, while `tipJarOpened` and `supportCardDismissed` stay accurate (both are tap-driven). The conversion rate would then read low for a reason unrelated to the card.

One offer per process is the correct ceiling: answering the card either way snoozes it for a month (`SupportGate.snoozeUntil`), so a second real offer cannot happen in the same process.

This is the same one-shot shape as `deviceType` (`Analytics.trackDeviceType`) and the `reviewRequestedThisSession` flag: three places where a config change would otherwise be counted as a user action.

Reading the conversion:

```json
{
  "queryType": "timeseries", "granularity": "week",
  "aggregations": [
    { "type": "filtered",
      "filter": { "type": "selector", "dimension": "type", "value": "supportCardShown" },
      "aggregator": { "type": "longSum", "name": "shown", "fieldName": "count" } },
    { "type": "filtered",
      "filter": { "type": "and", "fields": [
        { "type": "selector", "dimension": "type", "value": "tipJarOpened" },
        { "type": "selector", "dimension": "source", "value": "support_card" }
      ]},
      "aggregator": { "type": "longSum", "name": "opened", "fieldName": "count" } }
  ],
  "filter": { "type": "selector", "dimension": "isTestMode", "value": "False" },
  "baseFilters": "thisApp", "appID": "613251CD-B223-443A-9583-3A18586FAB55"
}
```

Keep the `isTestMode` filter. The debug-only **Demo: support card** overflow item drives the same state, so it emits `supportCardShown` too, as test-flagged data.

## The structural-data export is a window, not an inventory

`Basic-Root-Checker-StructuralData.json` lists what the dashboard has **recently ingested**, so it cannot serve as the app's signal vocabulary. A signal missing from the export can mean it was removed from the app, or that nobody triggered it in the window. Both happen: `websiteClicked` is absent because it no longer exists, while `rateLinkClicked` and `tipPurchased` have been absent while still live.

In the 2026-08-27 export, eight signals in `Analytics.kt` were missing, for two different reasons:

- **Too new to have data:** `supportCardShown`, `supportCardDismissed`, `rateLinkClicked`, `reviewRequested`, `reviewFlowFailed` shipped in 2.5 on 2026-08-26, one day before the export.
- **Live since 2.3 or earlier, so the absence is an outcome:** `tipPurchased` (nobody completed a tip in the window), `billingUnavailable` (Play Billing connected for everyone) and `updateFailed` (no in-app update failed).

The export also contradicts itself: it lists the `dismissCount` parameter while omitting `supportCardDismissed`, the only signal that carries it.

**`Analytics.kt` is the source of truth for dashboard work.** Build panels from it, and use the export only to predict which panels have data yet. The panels are in [`telemetry-dashboard-queries.json`](./telemetry-dashboard-queries.json): 35 queries in seven sections, with the two data-quality levers above as section 7.

## `socialLinkClicked` `platform` is stored as `_platform`

`platform` is a reserved name in TelemetryDeck, so the `platform` parameter `Analytics.trackSocialLinkClicked` sends is stored as **`_platform`**. Query `_platform`: it holds email, mastodon, bluesky and website with full history from 2.4 on. Querying `platform` returns one blank row, which is why the parameter looked missing from the structural-data export. No app-side rename is needed, and a rename would split the dimension.

## `rootCheckCompleted` counts two kinds of start

`rootCheckCompleted` fires from `MainViewModel.applyResult`, which both `checkRoot` (`rootCheckStarted`) and `requestRoot` (`rootRequested`) reach. A completion rate must divide by the sum of the two. Dividing by `rootCheckStarted` alone reads about 170%. Over 2026-08-28 to 2026-11-26 the real rate was 98.6% (45,811 completed of 46,451 started).

From the release after 2.6, `rootCheckCompleted` also carries `trigger` (`check`, `request` or `demo`), so each kind of start can be matched to its own completions. On a ROOTED or NOT_GRANTED result it carries `provider` and `manager` too. That answers why a check ends NOT_GRANTED, which was 32% of checking devices in the audit: NOT_GRANTED after `trigger=request` means the user denied or ignored the superuser prompt, and after `trigger=check` it means access was never granted. Panel 1.8 reads it.

Inside a `filtered` aggregation, count signals with `{"type":"longSum","fieldName":"count"}` and devices with `{"type":"thetaSketch","fieldName":"clientUser"}`. `eventCount` and `userCount` work only at the top level, and the API rejects them inside `filtered`.

## Audit findings, 2026-11-26

A 90-day production pull (2026-08-28 to 2026-11-26) settled the open review above:

- **Error channel is clean.** 34 error events from 20 users. `probeMagiskMounts` is the only repeat (2.6: 14 events, 4 users), from devices where `/proc/self/mounts` is missing. That is an expected fallback, low enough to leave. 2.5 still carries device-revealing messages (raw intent strings on `ActivityNotFoundException`, "Can't open <url>"); 2.6 sends only exception class names, so those age out.
- **Parameter cardinality is bounded.** No parameter carries a per-instance key.
- **`tipProductsUnavailable` is the noisiest signal for its meaning** (4,938 events, 1,969 users). It fires on every foreground, because `GPlayBillingController` connects in `onStart`. 735 of the 795 users with `reason=empty` are in Russia, where Play billing is suspended. Response code 3 (billing unavailable) arrives through the product query, not the connection, so it shows up here as `reason=3` and `billingUnavailable` never fires. From the release after 2.6, `tipProductsUnavailable` fires once per process per reason, and a failed connection arrives as `reason=setup_<code>` in place of `billingUnavailable`.
- **Three per-launch signals are 26% of the app's volume:** `hapticCapabilities` (18.2k), `appCatalogRefresh` (17.0k) and `deviceType` (15.4k) of about 197k. `hapticCapabilities` describes the device, which doesn't change, so from the release after 2.6 it is sent once per app version and Android version. `appCatalogRefresh` stays per launch. Over the 90 days to 2026-12-10, 12.3k of its 20.9k events were `updated` (about one per device), 7.3k were `not_modified`, and 1.3k were failures, mostly offline launches (`UnknownHostException`, `SocketTimeoutException`). Dropping `not_modified` would leave no denominator for the failure rate, and its values are a cross-repo contract.
