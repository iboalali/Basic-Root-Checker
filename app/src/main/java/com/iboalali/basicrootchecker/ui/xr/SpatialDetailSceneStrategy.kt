package com.iboalali.basicrootchecker.ui.xr

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.AbstractComposeView
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import androidx.xr.compose.spatial.Subspace
import androidx.xr.compose.subspace.SpatialBox
import androidx.xr.compose.subspace.SpatialPanel
import androidx.xr.compose.subspace.SubspaceComposable
import androidx.xr.compose.subspace.draw.alpha
import androidx.xr.compose.subspace.layout.SubspaceModifier
import androidx.xr.compose.subspace.layout.height
import androidx.xr.compose.subspace.layout.movable
import androidx.xr.compose.subspace.layout.offset
import androidx.xr.compose.subspace.layout.resizable
import androidx.xr.compose.subspace.layout.rotate
import androidx.xr.compose.subspace.layout.width
import java.util.concurrent.atomic.AtomicReference

private const val SPATIAL_DETAIL_KEY = "spatial-detail"

private val MainPanelWidth = 720.dp
private val DetailPanelWidth = 640.dp
private val PanelHeight = 800.dp
private val PanelGap = 32.dp

/** How far the detail panel turns toward the user. */
private const val DETAIL_PANEL_YAW_DEGREES = 20f

/** The forward shift that keeps the turned panel's inner edge level with the main panel. */
private val DetailPanelForward = 100.dp

private const val DETAIL_FADE_MILLIS = 300

/** Metadata for an entry that opens in its own panel beside the main panel in Full Space. */
fun spatialDetail(): Map<String, Any> = mapOf(SPATIAL_DETAIL_KEY to true)

/**
 * Full Space presentation: the root entry in one panel, and the top entry, if it is a
 * [spatialDetail], in a second panel beside it.
 *
 * Add this strategy only while spatial UI is enabled. It claims every back stack whose root is
 * followed by at most one detail entry, including the root alone, so `[Main]` and
 * `[Main, Settings]` resolve to the same scene key and the main panel stays composed across opening
 * and closing a detail screen. A different key would make `NavDisplay` dispose the main panel and
 * create it again at its default position.
 *
 * @param mainPanelOverlay drawn above the main panel's content, for app-wide UI such as a snackbar
 *   host. The activity's own window is hidden while panels are showing, so anything drawn there is
 *   not visible.
 */
class SpatialDetailSceneStrategy<T : Any>(
    private val mainPanelOverlay: @Composable BoxScope.() -> Unit = {}
) : SceneStrategy<T> {
    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        val main = entries.firstOrNull() ?: return null
        return when {
            entries.size == 1 -> SpatialDetailScene(main, detail = null, mainPanelOverlay)
            entries.size == 2 && entries[1].metadata[SPATIAL_DETAIL_KEY] == true ->
                SpatialDetailScene(main, detail = entries[1], mainPanelOverlay)
            else -> null
        }
    }
}

/**
 * Equality is by value, so a recomposition that recalculates the scene does not look like a new one
 * to `NavDisplay`.
 */
private class SpatialDetailScene<T : Any>(
    private val main: NavEntry<T>,
    private val detail: NavEntry<T>?,
    private val mainPanelOverlay: @Composable BoxScope.() -> Unit,
) : Scene<T> {
    override val key: Any = SPATIAL_DETAIL_KEY

    override val entries: List<NavEntry<T>> = listOfNotNull(main, detail)

    override val previousEntries: List<NavEntry<T>> =
        if (detail != null) listOf(main) else emptyList()

    override val content: @Composable () -> Unit = {
        // A SpatialBox, not a SpatialRow: a row centers its children, so adding the detail panel
        // would slide the main panel sideways.
        Subspace {
            SpatialBox {
                ScreenPanel(
                    SubspaceModifier.width(MainPanelWidth)
                        .height(PanelHeight)
                        .movable()
                        .resizable()
                ) {
                    Box(Modifier.fillMaxSize()) {
                        main.Content()
                        mainPanelOverlay()
                    }
                }
                if (detail != null) DetailPanel(detail)
            }
        }
    }

    override fun equals(other: Any?): Boolean =
        other is SpatialDetailScene<*> &&
            main.contentKey == other.main.contentKey &&
            detail?.contentKey == other.detail?.contentKey

    override fun hashCode(): Int =
        31 * main.contentKey.hashCode() + (detail?.contentKey?.hashCode() ?: 0)
}

/**
 * A [SpatialPanel] that disposes its content as soon as it leaves the composition.
 *
 * [SpatialPanel] alone (Compose for XR 1.0.0-rc01) keeps its content composed until the garbage
 * collector releases the panel, which can be many seconds after it is gone from view. Until then a
 * closed screen goes on running and stays readable by a screen reader, and opening it again
 * crashes, because its saved state is still registered under the same key.
 *
 * Emptying the content by state alone also crashes. Navigation 3 wraps each entry in movable
 * content, which the runtime prepares for release when the panel is removed, and it requires that
 * the panel's composition is disposed after that without composing again.
 */
@Composable
@SubspaceComposable
private fun ScreenPanel(modifier: SubspaceModifier, content: @Composable () -> Unit) {
    val present by rememberIsPresent()
    val composeView = remember { AtomicReference<AbstractComposeView?>() }
    DisposableEffect(Unit) { onDispose { composeView.get()?.disposeComposition() } }
    SpatialPanel(modifier) {
        if (present) {
            val view = LocalView.current
            SideEffect { composeView.set(view.parent as? AbstractComposeView) }
            CompositionLocalProvider(LocalInSpatialPanel provides true, content = content)
        }
    }
}

/** The detail screen, at the end side of the main panel and angled toward the user. */
@Composable
@SubspaceComposable
private fun <T : Any> DetailPanel(detail: NavEntry<T>) {
    val fade = remember { Animatable(0f) }
    LaunchedEffect(Unit) { fade.animateTo(1f, tween(DETAIL_FADE_MILLIS)) }
    // offset() mirrors in a right-to-left layout, and rotate() does not.
    val yaw =
        if (LocalLayoutDirection.current == LayoutDirection.Rtl) DETAIL_PANEL_YAW_DEGREES
        else -DETAIL_PANEL_YAW_DEGREES
    ScreenPanel(
        SubspaceModifier.width(DetailPanelWidth)
            .height(PanelHeight)
            .offset(
                x = (MainPanelWidth + DetailPanelWidth) / 2 + PanelGap,
                z = DetailPanelForward,
            )
            .rotate(yaw = yaw)
            .alpha(fade.value)
            .movable()
            .resizable()
    ) {
        key(detail.contentKey) { detail.Content() }
    }
}
