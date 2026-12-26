package com.iboalali.basicrootchecker

import android.app.Application
import android.os.Build
import android.util.Log
import com.iboalali.appcatalog.data.AppCatalogRepository
import com.iboalali.appcatalog.data.CatalogAnalytics
import com.iboalali.appcatalog.data.CatalogLogLevel
import com.iboalali.appcatalog.data.CatalogLogger
import com.iboalali.basicrootchecker.analytics.Analytics
import com.iboalali.basicrootchecker.billing.BillingController
import com.iboalali.basicrootchecker.billing.createBillingController
import com.iboalali.basicrootchecker.data.UserPreferences
import com.iboalali.basicrootchecker.review.ReviewController
import com.iboalali.basicrootchecker.review.createReviewController
import com.iboalali.basicrootchecker.update.AppUpdateController
import com.iboalali.basicrootchecker.update.createAppUpdateController
import com.iboalali.basicrootchecker.util.RootHaptics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class BasicRootCheckerApplication : Application() {

    private companion object {
        const val CATALOG_LOG_TAG = "AppCatalogRepository"
    }

    val appUpdateController: AppUpdateController by lazy { createAppUpdateController(this) }

    val billingController: BillingController by lazy { createBillingController(this) }

    val reviewController: ReviewController by lazy { createReviewController(this) }

    val rootHaptics: RootHaptics by lazy { RootHaptics(this) }

    /**
     * Source of truth for the About screen's "Other apps" list. Seeds from cache/bundled snapshot
     * on first access; `MainActivity` calls [AppCatalogRepository.refresh] once at app start to
     * revalidate it in the background.
     */
    val appCatalogRepository: AppCatalogRepository by lazy {
        AppCatalogRepository(
            context = this,
            analytics =
                CatalogAnalytics { result, error ->
                    Analytics.trackAppCatalogRefresh(result, error)
                },
            logger =
                CatalogLogger { level, throwable, message ->
                    when (level) {
                        CatalogLogLevel.INFO -> Log.i(CATALOG_LOG_TAG, message, throwable)
                        CatalogLogLevel.WARN -> Log.w(CATALOG_LOG_TAG, message, throwable)
                    }
                },
        )
    }

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()

        // Best effort. A crash before the opt-out preference resolves is only buffered in memory,
        // and the previous handler kills the process at once, so it is lost. After that the SDK
        // writes its cache from a background coroutine, which a dying process often never runs.
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            Analytics.trackError(throwable, id = "uncaughtException")
            previous?.uncaughtException(thread, throwable)
        }

        // Read the opt-out preference off the main thread, so the (potentially slow) DataStore read
        // never blocks cold start; then hop back to Main to apply it, because TelemetryDeck.start()
        // registers a lifecycle observer. That hop is posted to the main queue, so it runs after
        // the first frame rather than inside onCreate.
        //
        // Signals fired in the meantime are buffered. resolveStartupPreference() starts the SDK and
        // then releases them, or discards them if the user opted out. The start-before-flush
        // ordering is guaranteed by com.iboalali.telemetry.TelemetryController.
        applicationScope.launch {
            val enabled =
                runCatching {
                        UserPreferences(this@BasicRootCheckerApplication).telemetryEnabled.first()
                    }
                    .getOrDefault(false)
            withContext(Dispatchers.Main) {
                Analytics.resolveStartupPreference(applicationContext, enabled)
            }
        }

        applicationScope.launch { reportHapticCapabilitiesOnce() }
    }

    /**
     * The actuator capabilities change only with the hardware or the OS, so they are reported once
     * per app version and Android version rather than on every launch. Nothing is recorded while
     * telemetry is off, so opting in reports them on the next launch.
     */
    private suspend fun reportHapticCapabilitiesOnce() {
        val preferences = UserPreferences(this)
        val key = "${BuildConfig.VERSION_CODE}:${Build.VERSION.SDK_INT}"
        val reportedFor =
            runCatching {
                    if (!preferences.telemetryEnabled.first()) return
                    preferences.hapticCapabilitiesReportedFor.first()
                }
                .getOrNull()
        if (reportedFor == key) return
        rootHaptics.reportCapabilities()
        runCatching { preferences.setHapticCapabilitiesReportedFor(key) }
    }
}
