package app.jellyflix.tv.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.jellyflix.tv.R
import app.jellyflix.tv.data.EpgCell
import app.jellyflix.tv.data.EpgProgram
import app.jellyflix.tv.data.EpgRow
import app.jellyflix.tv.data.epgCells
import app.jellyflix.tv.data.epgMarks
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** How wide a minute is: two hours fill the room beside the channels. */
private val MinuteWidth = 5.4.dp
private val RowHeight = 52.dp
private val CellGap = 3.dp

private fun widthOf(seconds: Long): Dp = MinuteWidth * (seconds / 60f)

/**
 * Sideways the guide moves only when the cell under the remote is hardly in sight. A film that began before the edge stays where it is
 * (its title follows the edge, see [EpgCellView]), so going down the channels never makes the hours jump.
 */
@OptIn(ExperimentalFoundationApi::class)
private object GuideSideways : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val trailing = offset + size
        val inSight = minOf(trailing, containerSize) - maxOf(offset, 0f)
        return when {
            inSight >= minOf(size, containerSize * 0.25f) -> 0f
            offset < 0f -> maxOf(offset, trailing - containerSize * 0.6f)
            else -> offset - containerSize * 0.15f
        }
    }
}

/** Up and down it moves only as far as the line needs to be whole, clear of the screen's edge by [below]. */
@OptIn(ExperimentalFoundationApi::class)
private class GuideUpDown(private val below: Float) : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float = when {
        offset < 0f -> offset
        offset + size > containerSize - below -> offset + size - (containerSize - below)
        else -> 0f
    }
}

/**
 * A television guide: the channels down the left, the hours along the top, and every programme as wide as it is long. All the lines move
 * sideways together, and what is on now is shaded as far as it has got. [channel] draws the name of a line; the remote moves over the programmes, and
 * [onFocus] says which one it is on so the page can tell more about it. Up and down keep to the same time of the evening, whatever the
 * length of the programmes in between.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun EpgGrid(
    rows: List<EpgRow>,
    from: Long,
    to: Long,
    now: Long,
    channel: @Composable (EpgRow) -> Unit,
    onFocus: (EpgRow, EpgProgram?) -> Unit,
    onClick: (EpgRow, EpgProgram?) -> Unit,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    channelWidth: Dp = 190.dp,
) {
    val hours = rememberScrollState()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val total = widthOf(to - from)
    val upDown = remember(density) { GuideUpDown(with(density) { 28.dp.toPx() }) }
    // The time the remote is at, and the way into every line at that time.
    var anchor by remember { mutableLongStateOf(now) }
    val entries = remember(rows.size) { List(rows.size) { FocusRequester() } }
    var line by remember { mutableIntStateOf(-1) }
    var move by remember { mutableStateOf<Job?>(null) }
    val step = with(density) { (RowHeight + Space.XS).toPx() }

    fun goTo(next: Int) {
        line = next
        move?.cancel()
        move = scope.launch {
            // A line beyond the edge is not drawn yet: the list moves on first, then the remote lands on it.
            val seen = state.layoutInfo.visibleItemsInfo
            val first = seen.firstOrNull()?.index ?: 0
            val last = seen.lastOrNull()?.index ?: 0
            if (next < first) state.animateScrollBy(-step * (first - next), motion(Motion.Fast))
            if (next > last) state.animateScrollBy(step * (next - last), motion(Motion.Fast))
            entries.getOrNull(next)?.requestFocusSoon()
        }
    }

    Column(modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(28.dp), verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.width(channelWidth))
            Row(
                Modifier.weight(1f).horizontalScroll(hours, enabled = false).drawBehind {
                    // Now, on the scale of the hours: a short bar under them. In the lines below, it is where each programme's shade ends.
                    if (now in from until to) drawRoundRect(Palette.Accent, Offset(0f, size.height - 3.dp.toPx()), Size(widthOf(now - from).toPx(), 3.dp.toPx()), CornerRadius(2.dp.toPx()))
                },
            ) {
                epgMarks(from, to).forEach { mark ->
                    Text(clockOf(mark), fontSize = TypeSize.Small, color = Palette.TextDim, maxLines = 1, modifier = Modifier.width(widthOf(minOf(1800L, to - mark))))
                }
            }
        }
        CompositionLocalProvider(LocalBringIntoViewSpec provides upDown) {
            LazyColumn(
                state = state,
                contentPadding = PaddingValues(top = Space.XS, bottom = 40.dp),
                verticalArrangement = Arrangement.spacedBy(Space.XS),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clipToBounds()
                    .onPreviewKeyEvent { event ->
                        val by = when (event.key) {
                            Key.DirectionDown -> 1
                            Key.DirectionUp -> -1
                            else -> return@onPreviewKeyEvent false
                        }
                        // Past the first or the last line the remote leaves the guide the usual way.
                        val next = line + by
                        if (line < 0 || next !in rows.indices) return@onPreviewKeyEvent false
                        if (event.type == KeyEventType.KeyDown) goTo(next)
                        true
                    },
            ) {
                items(rows.size, key = { rows[it].id }) { index ->
                    val row = rows[index]
                    val cells = remember(row, from, to) { epgCells(row.programs, from, to) }
                    val here = cells.indexOfFirst { anchor >= it.start && anchor < it.end }.let { if (it < 0) cells.lastIndex else it }
                    Row(Modifier.fillMaxWidth().height(RowHeight)) {
                        Box(Modifier.width(channelWidth).fillMaxHeight().padding(end = Space.M), contentAlignment = Alignment.CenterStart) { channel(row) }
                        CompositionLocalProvider(LocalBringIntoViewSpec provides GuideSideways) {
                            Row(Modifier.weight(1f).horizontalScroll(hours)) {
                                Row(Modifier.width(total)) {
                                    cells.forEachIndexed { at, cell ->
                                        EpgCellView(
                                            cell = cell,
                                            startX = widthOf(cell.start - from),
                                            past = if (now >= cell.start && now < cell.end) (now - cell.start).toFloat() / (cell.end - cell.start) else null,
                                            hours = hours,
                                            onFocus = {
                                                line = index
                                                if (anchor < cell.start || anchor >= cell.end) anchor = cell.start
                                                onFocus(row, cell.program)
                                            },
                                            onClick = { onClick(row, cell.program) },
                                            modifier = if (at == here) Modifier.focusRequester(entries[index]) else Modifier,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun EpgCellView(cell: EpgCell, startX: Dp, past: Float?, hours: ScrollState, onFocus: () -> Unit, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val program = cell.program
    /** What is on now stands out, and is shaded as far as it has got. */
    val onNow = past != null
    var focused by remember { mutableStateOf(false) }
    val title = when {
        program == null -> stringResource(R.string.live_no_info)
        program.unavailable -> stringResource(R.string.modules_program_unavailable)
        else -> program.title
    }
    val width = widthOf(cell.end - cell.start)
    val spoken = "$title, ${clockOf(cell.start)} – ${clockOf(cell.end)}"
    val quiet = program == null || program.unavailable
    Surface(
        onClick = onClick,
        modifier = modifier
            .width(width)
            .padding(end = CellGap)
            .fillMaxHeight()
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocus()
            }
            .semantics { contentDescription = spoken },
        shape = ClickableSurfaceDefaults.shape(Corners.Small),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (onNow && !quiet) Palette.Surface4 else Palette.Surface2,
            contentColor = if (quiet) Palette.TextDim else Color.White,
            focusedContainerColor = Color.White,
            focusedContentColor = Color.Black,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
    ) {
        if (past != null && !quiet) Box(Modifier.fillMaxHeight().fillMaxWidth(past).background(Palette.Accent.copy(alpha = if (focused) 0.3f else 0.38f)))
        // A programme of a few minutes is too narrow for words: the page says its name when the remote is on it.
        if (width >= 44.dp) {
            val density = LocalDensity.current
            val start = with(density) { startX.roundToPx() }
            val room = with(density) { (width - 72.dp).roundToPx().coerceAtLeast(0) }
            Column(
                Modifier
                    .fillMaxHeight()
                    // A programme that started beyond the left edge keeps its title in sight.
                    .offset { IntOffset((hours.value - start).coerceIn(0, room), 0) }
                    .padding(horizontal = 10.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(title, fontSize = TypeSize.Small, fontWeight = if (onNow && !quiet) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                program?.note?.takeIf { !program.unavailable && width >= 90.dp }?.let {
                    Text(it, fontSize = TypeSize.Tiny, color = androidx.tv.material3.LocalContentColor.current.copy(alpha = 0.66f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
