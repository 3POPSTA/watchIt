package com.popsta.watchit.presentation.navigation

import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.popsta.watchit.R
import com.popsta.watchit.presentation.components.ArtworkTheme
import com.popsta.watchit.presentation.components.ExpressiveMotion
import com.popsta.watchit.presentation.components.squish

/** The three places the app is made of. */
enum class DockTab(val route: String, @StringRes val label: Int, val icon: ImageVector, val selectedIcon: ImageVector) {
    HOME("home", R.string.nav_home, Icons.Outlined.Home, Icons.Filled.Home),
    SEARCH("search", R.string.nav_search, Icons.Outlined.Search, Icons.Filled.Search),
    LIBRARY("library", R.string.nav_your_stuff, Icons.Outlined.VideoLibrary, Icons.Filled.VideoLibrary);

    companion object {
        /** The tab a screen belongs to; Saved, Downloads and History all live in Your stuff. */
        fun of(route: String?): DockTab? = when (route) {
            Screen.WatchLater.route, Screen.Downloads.route, Screen.History.route -> LIBRARY
            else -> entries.firstOrNull { it.route == route }
        }
    }
}

/** Whether the dock has folded out of the way of scrolling, and how far a finger is pulling it up. */
@Stable
class DockState(private val foldAfterPx: Float, private val unfoldAfterPx: Float, private val canFold: Boolean) {
    var folded by mutableStateOf(false)
        private set
    var lift by mutableFloatStateOf(0f)
    private var travel = 0f

    fun unfold() {
        folded = false
        travel = 0f
    }

    /** Watches lists scroll without taking any of it. Small corrections of the thumb don't count. */
    val connection = object : NestedScrollConnection {
        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            if (!canFold || consumed.y == 0f) {
                // Pushing against the top of a list always brings the dock back.
                if (available.y > 0f) unfold()
                return Offset.Zero
            }
            if ((consumed.y > 0f) != (travel > 0f)) travel = 0f
            travel += consumed.y
            if (travel < -foldAfterPx) folded = true
            if (travel > unfoldAfterPx) folded = false
            return Offset.Zero
        }
    }
}

@Composable
fun rememberDockState(): DockState {
    val density = LocalDensity.current
    val context = LocalContext.current
    return remember(density) {
        // With a screen reader on, tabs that come and go would be hard to find again.
        val reader = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
        with(density) { DockState(56.dp.toPx(), 28.dp.toPx(), canFold = reader?.isTouchExplorationEnabled != true) }
    }
}

/**
 * The bar at the foot of the phone: three named tabs, with whatever is playing on a card above them in
 * the colours of its poster.
 *
 * [attached], it is joined to the bottom edge, as wide as the screen, and always there; [footRoom] is
 * the part of it that lies under the system's own bar. Otherwise it floats and folds as lists scroll:
 * the tabs tuck away under a playing video, or lose their names when nothing is playing.
 */
@Composable
fun AppDock(
    state: DockState,
    showTabs: Boolean,
    selected: DockTab?,
    onTab: (DockTab) -> Unit,
    playingArtwork: String?,
    showPlayer: Boolean,
    attached: Boolean,
    footRoom: Dp,
    modifier: Modifier = Modifier,
    player: @Composable () -> Unit
) {
    val folded = state.folded && !attached
    val still = ExpressiveMotion.reducedMotion()
    val expand = if (still) snap() else spring<IntSize>(dampingRatio = 0.9f, stiffness = 420f)
    val fade = ExpressiveMotion.finiteEffectsSpec()
    val container = MaterialTheme.colorScheme.surfaceContainer
    Surface(
        shape = if (attached) RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp) else RoundedCornerShape(24.dp),
        color = container,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = if (attached) 0.dp else 6.dp,
        modifier = modifier
            // Fills what a pull upwards would otherwise open between the bar and the edge.
            .drawBehind { if (attached && state.lift < 0f) drawRect(container, topLeft = Offset(0f, size.height + state.lift), size = Size(size.width, -state.lift)) }
            .graphicsLayer { translationY = state.lift }
            .widthIn(max = if (attached) Dp.Unspecified else 520.dp)
            .fillMaxWidth()
    ) {
        Column(Modifier.padding(bottom = footRoom)) {
            AnimatedVisibility(
                visible = showPlayer,
                enter = expandVertically(expand, expandFrom = Alignment.Top) + fadeIn(fade),
                exit = shrinkVertically(expand, shrinkTowards = Alignment.Top) + fadeOut(fade)
            ) {
                ArtworkTheme(path = playingArtwork) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(6.dp).fillMaxWidth()
                    ) {
                        // Held open while the video leaves, so the dock closes smoothly over it.
                        Box(Modifier.fillMaxWidth().heightIn(min = 76.dp)) { player() }
                    }
                }
            }
            AnimatedVisibility(
                visible = showTabs && !(folded && showPlayer),
                enter = expandVertically(expand, expandFrom = Alignment.Bottom) + fadeIn(fade),
                exit = shrinkVertically(expand, shrinkTowards = Alignment.Bottom) + fadeOut(fade)
            ) {
                DockTabs(selected = selected, named = !folded, onTab = onTab)
            }
        }
    }
}

@Composable
private fun DockTabs(selected: DockTab?, named: Boolean, onTab: (DockTab) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val tabs = DockTab.entries
    val latestSelected by rememberUpdatedState(selected)
    val latestTab by rememberUpdatedState(onTab)
    // Dragging along the bar previews each tab and opens the one the finger lifts from.
    var scrub by remember { mutableStateOf<DockTab?>(null) }
    val shown = scrub ?: selected
    val index = tabs.indexOf(shown)
    val at by animateFloatAsState(index.coerceAtLeast(0).toFloat(), ExpressiveMotion.spatialSpec(), label = "Marker")
    val marker = MaterialTheme.colorScheme.primary
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                if (index < 0) return@drawBehind
                // A short bar on the top edge, over the middle of the open tab.
                val slot = size.width / tabs.size
                val width = 32.dp.toPx()
                val middle = slot * (at + 0.5f)
                drawRoundRect(
                    color = marker,
                    topLeft = Offset((if (rtl) size.width - middle else middle) - width / 2f, 0f),
                    size = Size(width, 4.dp.toPx()),
                    cornerRadius = CornerRadius(2.dp.toPx())
                )
            }
            .pointerInput(Unit) {
                fun under(x: Float): DockTab {
                    val share = (if (rtl) size.width - x else x) / size.width
                    return tabs[(share * tabs.size).toInt().coerceIn(0, tabs.lastIndex)]
                }
                detectHorizontalDragGestures(
                    onDragStart = { scrub = latestSelected },
                    onDragEnd = {
                        val target = scrub
                        scrub = null
                        if (target != null && target != latestSelected) latestTab(target)
                    },
                    onDragCancel = { scrub = null }
                ) { change, _ ->
                    change.consume()
                    val next = under(change.position.x)
                    if (next != scrub) {
                        scrub = next
                        haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                    }
                }
            }
    ) {
        tabs.forEach { tab ->
            val open = tab == shown
            val interaction = remember { MutableInteractionSource() }
            val tint by animateColorAsState(
                if (open) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                ExpressiveMotion.effectsSpec(),
                label = "Tab colour"
            )
            val name = stringResource(tab.label)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .selectable(
                        selected = open,
                        interactionSource = interaction,
                        // It gives under the finger instead of rippling.
                        indication = null,
                        role = Role.Tab
                    ) {
                        if (tab != latestSelected) haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                        onTab(tab)
                    }
                    .squish(interaction, 0.92f)
                    .heightIn(min = 48.dp)
                    .padding(top = 12.dp, bottom = 10.dp, start = 4.dp, end = 4.dp)
            ) {
                Icon(
                    if (open) tab.selectedIcon else tab.icon,
                    // Its name is written under it, except when the bar is folded.
                    contentDescription = name.takeIf { !named },
                    tint = tint,
                    modifier = Modifier.size(24.dp)
                )
                AnimatedVisibility(visible = named) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (open) FontWeight.Bold else FontWeight.SemiBold,
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }
    }
}
