package com.iboalali.basicrootchecker.analytics

import android.content.Context
import android.util.Log
import com.iboalali.basicrootchecker.BuildConfig
import com.iboalali.telemetry.TelemetryConfig
import com.iboalali.telemetry.TelemetryController
import com.telemetrydeck.sdk.TelemetryDeck
import java.util.concurrent.ConcurrentHashMap

const val ERROR_CATEGORY_THROWN_EXCEPTION = "thrown-exception"
const val ERROR_CATEGORY_USER_INPUT = "user-input"
const val ERROR_CATEGORY_APP_STATE = "app-state"

// The "Other apps" telemetry vocabularies are owned by the shared catalog module
// (com.iboalali.appcatalog:data) and emitted verbatim. Both are cross-repo contracts, pinned there
// by OtherAppActionTest and CatalogRefreshResultTest:
//
//   otherAppClicked "action"    -> OtherAppAction:       "play_store", "launch", "website"
//   appCatalogRefresh "result"  -> CatalogRefreshResult: "updated", "not_modified", "failure"

object Analytics {

    /**
     * Owns the TelemetryDeck lifecycle: the startup buffer, when the SDK starts, and the
     * start-before-flush ordering between them. This object only adds the app's signal vocabulary.
     */
    private val controller =
        TelemetryController(
            TelemetryConfig(
                appId = BuildConfig.TELEMETRY_DECK_APP_ID,
                // Benchmark and profile runs drive the app like a user would, so they are test
                // traffic too, on any device.
                debug = BuildConfig.DEBUG || BuildConfig.BENCHMARK_BUILD,
                showDebugLogs = BuildConfig.DEBUG,
                onLookupFailure = { throwable, message -> Log.w(TAG, message, throwable) },
            )
        )

    private const val TAG = "Analytics"

    @Volatile private var deviceTypeReported = false

    private val tipProductFailuresReported = ConcurrentHashMap.newKeySet<String>()

    /**
     * Resolve the telemetry opt-out preference read asynchronously at startup: start the SDK if
     * enabled and release the buffered signals, or discard them and stay silent.
     *
     * **Call on the main thread**, because `TelemetryDeck.start` registers a process lifecycle
     * observer.
     */
    fun resolveStartupPreference(context: Context, enabled: Boolean) =
        controller.resolve(context, enabled)

    /**
     * The Settings opt-out toggle.
     *
     * Takes a [Context] because opting in has to be able to *start* the SDK: a session that
     * launched opted-out never started it, and without a start every signal would silently no-op
     * until the next launch. Call on the main thread, as with [resolveStartupPreference].
     */
    fun setEnabled(context: Context, enabled: Boolean) = controller.setEnabled(context, enabled)

    /**
     * Discard the persisted anonymous user identifier so future signals can't be linked to those
     * sent before. A fresh random identity is generated on the next signal. Performs file I/O, so
     * call off the main thread.
     */
    fun resetIdentity(context: Context) = controller.resetIdentity(context)

    /**
     * Run [action] now if telemetry is live, buffer it while the opt-out preference is still being
     * read at startup, or drop it once telemetry is known disabled.
     */
    private fun track(action: () -> Unit) = controller.submit(action)

    fun trackError(
        id: String,
        message: String? = null,
        category: String = ERROR_CATEGORY_THROWN_EXCEPTION,
    ) = track {
        val params = buildMap {
            put("TelemetryDeck.Error.id", id)
            if (!message.isNullOrEmpty()) put("TelemetryDeck.Error.message", message)
            put("TelemetryDeck.Error.category", category)
        }
        TelemetryDeck.signal("TelemetryDeck.Error.occurred", params)
    }

    /**
     * Reports [throwable] by its exception types only, never its message. A message carries
     * indices, paths and component names, so it is near-unique per event and can reveal the device.
     * The message field gets the class names along the cause chain instead (outermost first),
     * which stays low-cardinality. App classes in a release build appear under their R8 names, so
     * retrace them with that release's `mapping.txt`.
     */
    fun trackError(
        throwable: Throwable,
        id: String? = null,
        category: String = ERROR_CATEGORY_THROWN_EXCEPTION,
    ) {
        val errorId = id ?: throwable::class.simpleName ?: "UnknownThrowable"
        trackError(errorId, exceptionTypes(throwable), category)
    }

    fun trackNavigation(sourcePath: String, destinationPath: String) = track {
        TelemetryDeck.navigate(sourcePath, destinationPath)
    }

    fun trackRootCheckStarted() = track { TelemetryDeck.signal("rootCheckStarted") }

    fun trackRootRequested() = track { TelemetryDeck.signal("rootRequested") }

    fun trackPrivacyPolicyClicked() = track { TelemetryDeck.signal("privacyPolicyClicked") }

    fun trackLanguageChanged(tag: String) = track {
        TelemetryDeck.signal(
            "languageChanged",
            mapOf("language" to tag),
        )
    }

    fun trackSocialLinkClicked(platform: String) = track {
        TelemetryDeck.signal(
            "socialLinkClicked",
            mapOf("platform" to platform),
        )
    }

    /**
     * The user acted on an entry in About → "Other apps". [action] is how they opened it:
     * `"play_store"`, `"launch"`, or `"website"` (owned by `OtherAppAction` in the shared catalog
     * module and emitted verbatim). [packageName] is the app's package, or its website/name for
     * entries without one (web apps).
     */
    fun trackOtherAppClicked(packageName: String, action: String) = track {
        TelemetryDeck.signal(
            "otherAppClicked",
            mapOf(
                "packageName" to packageName,
                "action" to action,
            ),
        )
    }

    /**
     * Outcome of the background "Other apps" catalog fetch run at launch. [result] is `"updated"`,
     * `"not_modified"`, or `"failure"` (owned by `CatalogRefreshResult` in the shared catalog
     * module and emitted verbatim); on failure [error] is the exception's simple name (e.g.
     * connectivity vs. parse), so offline launches can be told from real errors.
     */
    fun trackAppCatalogRefresh(result: String, error: String? = null) = track {
        val params = buildMap {
            put("result", result)
            if (!error.isNullOrEmpty()) put("error", error)
        }
        TelemetryDeck.signal("appCatalogRefresh", params)
    }

    /**
     * A root check finished. [trigger] is how it started: `"check"` (the FAB, which never
     * prompts), `"request"` (Request Root access, which shows the superuser prompt) or `"demo"`
     * (the debug-only result picker). [provider] and [manager] are set only for a result that
     * found root, granted or not, so a NOT_GRANTED result says which root solution withheld access
     * and whether the user was asked.
     */
    fun trackRootCheckResult(
        result: String,
        trigger: String,
        provider: String? = null,
        manager: String? = null,
    ) = track {
        val params = buildMap {
            put("result", result)
            put("trigger", trigger)
            if (provider != null) {
                put("provider", provider)
                put("manager", manager ?: provider)
            }
        }
        TelemetryDeck.signal("rootCheckCompleted", params)
    }

    fun trackRootProvider(provider: String, manager: String?, version: String?) = track {
        TelemetryDeck.signal(
            "rootProviderDetected",
            mapOf(
                "provider" to provider,
                "manager" to (manager ?: provider),
                "version" to (version ?: ""),
            ),
        )
    }

    fun trackUpdateAvailable() = track { TelemetryDeck.signal("updateAvailable") }

    fun trackUpdateStarted() = track { TelemetryDeck.signal("updateStarted") }

    fun trackUpdateDownloaded() = track { TelemetryDeck.signal("updateDownloaded") }

    fun trackUpdateFailed(error: String) = track {
        TelemetryDeck.signal(
            "updateFailed",
            mapOf("error" to error),
        )
    }

    /**
     * The in-app review gate opened and the Play-managed flow was requested (it may not actually
     * show).
     */
    fun trackReviewRequested() = track { TelemetryDeck.signal("reviewRequested") }

    /** The in-app review flow could not be launched (request/launch error from Play). */
    fun trackReviewFlowFailed(error: String) = track {
        TelemetryDeck.signal(
            "reviewFlowFailed",
            mapOf("error" to error),
        )
    }

    /** The explicit "Rate this app" link on the About screen was tapped. */
    fun trackRateLinkClicked() = track { TelemetryDeck.signal("rateLinkClicked") }

    /** [source] is where the tip jar was opened from: "settings" or "support_card". */
    fun trackTipJarOpened(source: String) = track {
        TelemetryDeck.signal(
            "tipJarOpened",
            mapOf("source" to source),
        )
    }

    /**
     * The main screen's support card actually appeared (the gate opened *and* nothing outranked
     * it). Reported from the UI rather than the gate so it can't claim a card the screen never
     * drew. Pair it with [trackTipJarOpened] to read the card's conversion.
     *
     * One signal per process, so the count is distinct offers rather than appearances: a rotation,
     * or an update card handing the slot back, re-runs the reporting effect. `MainViewModel` holds
     * that guard, since the state it protects outlives the composition.
     */
    fun trackSupportCardShown() = track { TelemetryDeck.signal("supportCardShown") }

    /**
     * The support card was dismissed. [dismissCount] is the running total, capped by `SupportGate`.
     */
    fun trackSupportCardDismissed(dismissCount: Int) = track {
        TelemetryDeck.signal(
            "supportCardDismissed",
            mapOf("dismissCount" to dismissCount.toString()),
        )
    }

    fun trackTipSelected(tier: String) = track {
        TelemetryDeck.signal(
            "tipSelected",
            mapOf("tier" to tier),
        )
    }

    /** [variant] is "record" (first, durable) or "repeat" (consumable). */
    fun trackTipPurchased(productId: String, tier: String, variant: String) = track {
        TelemetryDeck.signal(
            "tipPurchased",
            mapOf(
                "productId" to productId,
                "tier" to tier,
                "variant" to variant,
            ),
        )
    }

    /** A deferred-payment purchase awaiting completion. */
    fun trackTipPending(productId: String, tier: String) = track {
        TelemetryDeck.signal(
            "tipPending",
            mapOf("productId" to productId, "tier" to tier),
        )
    }

    fun trackTipCanceled(tier: String) = track {
        TelemetryDeck.signal(
            "tipCanceled",
            mapOf("tier" to tier),
        )
    }

    fun trackTipFailed(reason: String) = track {
        TelemetryDeck.signal(
            "tipFailed",
            mapOf("reason" to reason),
        )
    }

    /**
     * The tip jar has nothing to offer. [reason] is the product query's Play response code,
     * `"empty"` when the query succeeded but returned no products, or `"setup_<code>"` when Play
     * Billing could not connect at all (e.g. no Play services).
     *
     * Once per process per reason. Billing reconnects on every return to the foreground, so the
     * same failure would otherwise be reported each time the app is reopened.
     */
    fun trackTipProductsUnavailable(reason: String) {
        if (!tipProductFailuresReported.add(reason)) return
        track {
            TelemetryDeck.signal(
                "tipProductsUnavailable",
                mapOf("reason" to reason),
            )
        }
    }

    /**
     * The device's actuator capabilities. Sent once per app version and Android version, by
     * `BasicRootCheckerApplication`, because neither changes between launches.
     */
    fun trackHapticCapabilities(
        hasVibrator: Boolean,
        primitiveClick: Boolean,
        envelopeEffectsSupported: Boolean,
        amplitudeControl: Boolean,
        sdkInt: Int,
    ) = track {
        TelemetryDeck.signal(
            "hapticCapabilities",
            mapOf(
                "hasVibrator" to hasVibrator.toString(),
                // Whether UI taps get the crisp click primitive (else a raw amplitude one-shot).
                "primitiveClick" to primitiveClick.toString(),
                "envelopeEffectsSupported" to envelopeEffectsSupported.toString(),
                "amplitudeControl" to amplitudeControl.toString(),
                "sdkInt" to sdkInt.toString(),
            ),
        )
    }

    /**
     * The user moved the app between Android XR's spaces. [space] is `"full"` (the app owns the
     * space and its screens are panels) or `"home"` (a flat window). A launch reports nothing,
     * because the app always starts in Home Space.
     */
    fun trackXrSpaceChanged(space: String) = track {
        TelemetryDeck.signal("xrSpaceChanged", mapOf("space" to space))
    }

    /**
     * One-shot per cold start: the device form factor, so the tablet / large-screen audience can be
     * sized (e.g. to decide whether the Baseline Profile should also cover the expanded-width
     * overlay path). Idempotent within a process: only the first call emits, so a rotation,
     * fold/unfold, or resize after launch can't inflate the count.
     *
     * - [formFactor]: "xr" for an Android XR headset, else "phone" or "tablet", from the device's
     *   stable smallest width (≥600dp = tablet).
     * - [widthSizeClass]: the launch-time window width class: "compact", "medium", or "expanded".
     *   "expanded" (≥840dp) is exactly when the secondary screens open as an overlay; a foldable
     *   registers by its posture at launch (folded ≈ compact, unfolded ≈ expanded).
     */
    fun trackDeviceType(formFactor: String, widthSizeClass: String) {
        if (deviceTypeReported) return
        deviceTypeReported = true
        track {
            TelemetryDeck.signal(
                "deviceType",
                mapOf(
                    "formFactor" to formFactor,
                    "widthSizeClass" to widthSizeClass,
                ),
            )
        }
    }
}

private const val MAX_CAUSE_DEPTH = 4

/** The class names along [throwable]'s cause chain, outermost first, joined by " < ". */
internal fun exceptionTypes(throwable: Throwable): String =
    generateSequence(throwable) { it.cause?.takeIf { cause -> cause !== it } }
        .take(MAX_CAUSE_DEPTH)
        .joinToString(" < ") { it.javaClass.name }
