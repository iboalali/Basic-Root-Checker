package com.iboalali.basicrootchecker.ui.xr

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.xr.compose.spatial.SpatialPopup
import com.iboalali.ui.menu.HapticDropdownMenu

/** Clears the top bar's 48dp buttons, so the menu opens below them. */
private val MenuTopOffset = 56.dp

/**
 * The overflow menu. In a Full Space panel it opens in a panel of its own: the top bar there is a
 * floating strip as tall as its buttons, and an ordinary popup is clipped to it, which leaves only
 * the first item visible.
 */
@Composable
fun AppDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    shape: Shape,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!LocalInSpatialPanel.current) {
        HapticDropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            shape = shape,
            content = content,
        )
        return
    }
    if (!expanded) return
    SpatialPopup(
        alignment = Alignment.TopEnd,
        offset = IntOffset(0, with(LocalDensity.current) { MenuTopOffset.roundToPx() }),
        onDismissRequest = onDismissRequest,
    ) {
        Surface(shape = shape, color = MenuDefaults.containerColor) {
            Column(
                modifier = Modifier.width(IntrinsicSize.Max).padding(vertical = 8.dp),
                content = content,
            )
        }
    }
}
