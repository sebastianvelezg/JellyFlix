package app.jellyflix.tv.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.graphics.graphicsLayer

// How the long pages scroll under the remote. A page is either at its very top, with its header (a banner, a title's first screen)
// whole, or moved on to a row, with the header gone: never a header cut in half at the top edge.

/** Where a row's cards stop when the page scrolls to them: room above for the row's title, clear of the screen's top edge. */
val RowTop = 96.dp

/** How long a header takes to fade out when the page moves past it, and back in when it returns. */
const val HeaderFadeMs = Motion.Base

/**
 * Keeps whatever takes the remote's focus between [top] and [bottomMargin] from the bottom of the list. Moving up past the top edge,
 * it stops [top] below it, so the title of its row stays in sight; moving down past the bottom edge, its row jumps up to the same
 * place, so the next row arrives whole and the one before it leaves whole, instead of creeping in a few pixels at a time.
 */
@OptIn(ExperimentalFoundationApi::class)
class KeepBelowTop(private val top: Float, private val bottomMargin: Float) : BringIntoViewSpec {
    /**
     * The size of what is rising to [top], while it rises. The list asks again on every frame of the scroll; half-way up the row is
     * already clear of the bottom edge, and without this the scroll would stop there and leave the row above it cut in half.
     */
    private var rising: Float? = null

    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val bottom = containerSize - bottomMargin
        val trailing = offset + size
        return when {
            offset < top -> {
                rising = null
                offset - top
            }
            trailing > bottom -> {
                rising = size
                offset - top
            }
            rising == size && offset > top + 0.5f -> offset - top
            else -> {
                if (rising == size) rising = null
                0f
            }
        }
    }
}

/**
 * Sideways, a row moves only as far as the next card needs, so the cards slide along one at a time; the page's [KeepBelowTop] would
 * make it jump a whole screen. [start] and [end] are the room kept at either edge.
 */
@OptIn(ExperimentalFoundationApi::class)
private class Sideways(private val start: Float, private val end: Float) : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val right = containerSize - end
        val trailing = offset + size
        return when {
            offset < start && trailing <= right -> offset - start
            trailing > right && offset >= start -> minOf(trailing - right, offset - start)
            else -> 0f
        }
    }
}

/**
 * A row of cards inside a page that scrolls by [KeepBelowTop]: it scrolls sideways one card at a time (see [Sideways]).
 *
 * It remembers the card the remote was on, so coming back to the row (from the row below, or from the side menu) lands there. The
 * section's own memory (MainScreen) only works through this one: a list cannot take the focus itself, only a card in it can.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SidewaysRow(
    contentPadding: PaddingValues,
    horizontalArrangement: Arrangement.Horizontal,
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit,
) {
    val density = LocalDensity.current
    val spec = remember(density) { with(density) { Sideways(56.dp.toPx(), 88.dp.toPx()) } }
    CompositionLocalProvider(LocalBringIntoViewSpec provides spec) {
        LazyRow(modifier = modifier.focusRestorer(), contentPadding = contentPadding, horizontalArrangement = horizontalArrangement, content = content)
    }
}

/**
 * Room after the last row of a page, so that row too can rise to the place every row takes (with too little below it the list would
 * stop short and leave the row above it cut in half at the top edge).
 */
fun LazyListScope.endRoom() {
    item(key = "end-room") { Spacer(Modifier.fillParentMaxHeight(0.5f)) }
}

/** True while the list shows its first item from its very top. */
@Composable
fun LazyListState.isAtTop(): Boolean {
    val atTop by remember(this) { derivedStateOf { firstVisibleItemIndex == 0 && firstVisibleItemScrollOffset == 0 } }
    return atTop
}

/** True while the grid shows its first row from its very top. */
@Composable
fun LazyGridState.isAtTop(): Boolean {
    val atTop by remember(this) { derivedStateOf { firstVisibleItemIndex == 0 && firstVisibleItemScrollOffset == 0 } }
    return atTop
}

/**
 * Fades this out while [hidden]: a header's words and buttons once the page has moved past it, so what is left of it at the top edge
 * is only its darkened picture. It still takes the focus, and comes back as the page returns to the top.
 */
@Composable
fun Modifier.fadeOutWhen(hidden: Boolean): Modifier {
    val alpha by animateFloatAsState(if (hidden) 0f else 1f, motion(HeaderFadeMs), label = "header")
    return this.graphicsLayer { this.alpha = alpha }
}

/**
 * A dark fade along the top edge of a page that has scrolled down to a row, so the end of the row before it (the last lines of its
 * cards) melts away above the row's title instead of showing as a cut strip. [top] is where the page's content starts (under a top
 * menu). Gone while the page is at its top, where the header reaches the edge.
 */
@Composable
fun TopEdgeFade(visible: Boolean, top: Dp = 0.dp) {
    val alpha by animateFloatAsState(if (visible) 1f else 0f, motion(HeaderFadeMs), label = "edge")
    Box(
        Modifier
            .padding(top = top)
            .fillMaxWidth()
            .height(RowTop - 40.dp)
            .graphicsLayer { this.alpha = alpha }
            .background(Brush.verticalGradient(0f to Palette.Black, 0.6f to Palette.Black.copy(alpha = 0.85f), 1f to Palette.Black.copy(alpha = 0f))),
    )
}
