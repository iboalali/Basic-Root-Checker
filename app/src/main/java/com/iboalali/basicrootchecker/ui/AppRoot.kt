package com.iboalali.basicrootchecker.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.iboalali.basicrootchecker.R
import com.iboalali.basicrootchecker.billing.TipEvent
import com.iboalali.basicrootchecker.billing.TipTier
import com.iboalali.basicrootchecker.navigation.AppNavigation
import com.iboalali.basicrootchecker.ui.xr.isFullSpace
import com.iboalali.nav3.overlay.LocalDetailAnchors
import com.iboalali.nav3.overlay.rememberDetailAnchorState
import kotlinx.coroutines.flow.Flow

/**
 * App root: hosts [AppNavigation] and overlays a single app-wide [SnackbarHost] so tip outcomes can
 * be announced over whatever screen is currently showing. Each screen still owns its own
 * Scaffold/snackbars; this is a thin overlay (a [Box], not a nested Scaffold) reserved for signals
 * that aren't tied to any one screen.
 *
 * Both tip flows are owned here rather than by a screen:
 * - [tipCleared] fires long after the purchase, typically away from Settings.
 * - [tipEvents] is **single-consumer** (a [kotlinx.coroutines.channels.Channel]), and a tip can be
 *   started from either Settings or the main screen's support card. Two collectors would *split*
 *   the events between them (not duplicate them), and at expanded width the secondary screens are
 *   composed as an overlay over a live main screen, so both would be active at once. One consumer
 *   at the root is correct regardless of which surface opened the tip jar, and this host draws
 *   above the overlay card.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AppRoot(tipCleared: Flow<TipTier>, tipEvents: Flow<TipEvent>) {
    val snackbarHostState = remember { SnackbarHostState() }
    val tipClearedMessage = stringResource(R.string.tip_jar_cleared)
    val tipThanksMessage = stringResource(R.string.tip_jar_thanks)
    val tipPendingMessage = stringResource(R.string.tip_jar_pending)
    val tipErrorMessage = stringResource(R.string.tip_jar_error)
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(tipCleared, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            tipCleared.collect { snackbarHostState.showSnackbar(tipClearedMessage) }
        }
    }
    LaunchedEffect(tipEvents, lifecycleOwner) {
        // One-shot events: collect only while at least STARTED, so a snackbar can't fire for an
        // event delivered while the app is in the background.
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            tipEvents.collect { event ->
                snackbarHostState.showSnackbar(
                    when (event) {
                        TipEvent.Thanks -> tipThanksMessage
                        TipEvent.Pending -> tipPendingMessage
                        TipEvent.Error -> tipErrorMessage
                    }
                )
            }
        }
    }

    // One host state and one place that draws it: this window, or in XR Full Space the main panel,
    // because the window is hidden there.
    val tipSnackbarHost: @Composable BoxScope.() -> Unit =
        remember(snackbarHostState) {
            {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier =
                        Modifier.align(Alignment.BottomCenter)
                            .windowInsetsPadding(WindowInsets.safeDrawing),
                )
            }
        }

    Box(
        modifier =
            Modifier.fillMaxSize()
                // Surfaces every descendant Modifier.testTag as a resource-id so the Macrobenchmark
                // and Baseline Profile UI Automator journeys can target elements via By.res(...)
                // regardless of the active locale.
                .semantics { testTagsAsResourceId = true }
                .background(MaterialTheme.colorScheme.background)
    ) {
        // Shared anchor rects let the large-screen detail overlay grow out of the tapped overflow
        // menu item and collapse back into the overflow icon (a container transform). AppRoot is
        // the screen-space root both the main screen and the overlay live under.
        CompositionLocalProvider(LocalDetailAnchors provides rememberDetailAnchorState()) {
            AppNavigation(
                mainPanelOverlay = {
                    // The check button floats in front of the panel and would cover the snackbar.
                    Box(Modifier.fillMaxSize().padding(bottom = 72.dp)) { tipSnackbarHost() }
                }
            )
        }
        if (!isFullSpace()) tipSnackbarHost()
    }
}
