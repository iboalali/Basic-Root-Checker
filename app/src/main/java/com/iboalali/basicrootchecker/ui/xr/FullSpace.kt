package com.iboalali.basicrootchecker.ui.xr

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.xr.compose.material3.ExperimentalMaterial3XrApi
import androidx.xr.compose.material3.SpaceToggleButton
import androidx.xr.compose.material3.SpatialTopAppBar
import androidx.xr.compose.platform.LocalSession
import androidx.xr.compose.platform.LocalSpatialCapabilities
import androidx.xr.compose.spatial.SpatialElevation
import androidx.xr.compose.spatial.SpatialElevationLevel
import com.iboalali.basicrootchecker.R

/**
 * Whether the app owns the whole space of an Android XR headset and draws its screens in panels.
 * False on phones and tablets, and in Home Space, where the app is a flat window.
 */
@Composable fun isFullSpace(): Boolean = LocalSpatialCapabilities.current.isSpatialUiEnabled

/**
 * Whether the content is drawn inside a Full Space panel. Screens choose their spatial components
 * by this, not by [isFullSpace]: while the space changes, the flat window's copy of a screen is
 * still composed, and an orbiter created there stays behind as a second top bar that a screen
 * reader can reach.
 */
val LocalInSpatialPanel = staticCompositionLocalOf { false }

/**
 * True while the caller is in the composition, and false from the moment it leaves.
 *
 * Content handed to a spatial component runs in a view of its own. That view outlives the component
 * until the garbage collector releases it, and can compose again in that time. Content that checks
 * this state is empty by then, so a removed panel or top bar holds nothing a screen reader can find.
 */
@Composable
internal fun rememberIsPresent(): State<Boolean> {
    val present = remember { mutableStateOf(true) }
    DisposableEffect(Unit) { onDispose { present.value = false } }
    return present
}

/** Lifts [content] off its panel in Full Space, and draws it as is everywhere else. */
@Composable
fun FullSpaceElevation(content: @Composable () -> Unit) {
    if (LocalInSpatialPanel.current) {
        val present by rememberIsPresent()
        SpatialElevation(SpatialElevationLevel.Level1) {
            // SpatialElevation does not support content without a size.
            if (present) content() else Spacer(Modifier.size(1.dp))
        }
    } else {
        content()
    }
}

/** The main screen's top bar in Full Space, floating above the panel it belongs to. */
@OptIn(ExperimentalMaterial3XrApi::class)
@Composable
fun FullSpaceTopAppBar(
    title: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit,
) {
    val present by rememberIsPresent()
    SpatialTopAppBar(
        title = { if (present) title() },
        actions = { if (present) actions() },
        // The bar is not under a status bar here, so the window's insets do not apply.
        windowInsets = WindowInsets(0, 0, 0, 0),
    )
}

/**
 * Switches between Home Space and Full Space. Draws nothing on a device without an XR session.
 *
 * The label stays the same in both states because the button is a toggle: a screen reader announces
 * the state itself. The library's default icons carry English-only labels.
 */
@Composable
fun FullSpaceToggle() {
    if (LocalSession.current == null) return
    SpaceToggleButton(modifier = Modifier.testTag("full_space_toggle")) { isFullSpace ->
        Icon(
            painter =
                painterResource(
                    if (isFullSpace) R.drawable.collapse_content_24px
                    else R.drawable.expand_content_24px
                ),
            contentDescription = stringResource(R.string.content_description_full_space),
        )
    }
}
