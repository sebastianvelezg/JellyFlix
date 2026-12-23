package app.jellyflix.tv.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import app.jellyflix.tv.AppViewModel
import app.jellyflix.tv.DialogChoice
import app.jellyflix.tv.DialogSpec
import app.jellyflix.tv.R
import app.jellyflix.tv.data.GuideChannel
import app.jellyflix.tv.data.ModuleChannel
import app.jellyflix.tv.data.ModuleProgram
import kotlinx.coroutines.delay

/** What a program is called on screen: its title, or a plain note when this account may not see the title (the container sends no name then). */
@Composable
fun ModuleProgram.shownTitle(): String = if (unavailable) stringResource(R.string.modules_program_unavailable) else title

/** A channel's number on its own colour. */
@Composable
internal fun ChannelBadge(number: Int, color: Int, size: Dp = 44.dp) {
    Box(Modifier.size(size).clip(Corners.Small).background(Color(color)), contentAlignment = Alignment.Center) {
        Text(number.toString(), fontSize = (size.value * 0.42f).sp, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

/** How far into [this] program [now] is, from 0 to 1. */
private fun ModuleProgram.progressAt(now: Long): Float = ((now - start).toFloat() / (end - start).coerceAtLeast(1)).coerceIn(0f, 1f)

/** Retro TV: what every channel is showing now, as pictures, or the guide of the evening. */
@Composable
fun RetroTvPage(vm: AppViewModel) {
    val modules = vm.modules
    // What is "on now" is worked out from the clock, and the list is asked for again every minute while the page is open.
    var now by remember { mutableLongStateOf(modules.liveSeconds()) }
    LaunchedEffect(modules.guide) {
        if (modules.guide) modules.loadSchedule()
        var ticks = 0
        while (true) {
            delay(15_000)
            now = modules.liveSeconds()
            ticks += 1
            if (ticks % 4 == 0) modules.loadChannels()
            if (modules.guide && ticks % 20 == 0) modules.loadSchedule()
        }
    }
    Column(Modifier.fillMaxSize().padding(top = ContentTop), verticalArrangement = Arrangement.spacedBy(Space.M)) {
        ChannelsHeader(vm)
        when {
            modules.channelsError != null -> Hint(modules.channelsError.orEmpty())
            !modules.channelsLoaded -> ChannelsSkeleton()
            modules.channels.isEmpty() -> Hint(stringResource(R.string.modules_channels_empty))
            modules.guide -> RetroGuide(vm, now)
            else -> ChannelGrid(vm, now)
        }
    }
}

@Composable
private fun ChannelsHeader(vm: AppViewModel) {
    val modules = vm.modules
    var hint by remember { mutableStateOf<String?>(null) }
    Row(
        Modifier.fillMaxWidth().padding(horizontal = Space.Inset),
        horizontalArrangement = Arrangement.spacedBy(Space.S),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.modules_retro_title), fontSize = TypeSize.Headline, letterSpacing = TightTracking, fontWeight = FontWeight.SemiBold, color = Color.White, modifier = Modifier.padding(end = Space.M))
        ChoiceTab(
            stringResource(R.string.modules_on_now), selected = !modules.guide, onClick = { modules.guide = false },
            modifier = if (modules.guide) Modifier else Modifier.focusRequester(vm.contentEntry),
        )
        ChoiceTab(
            stringResource(R.string.live_guide), selected = modules.guide, onClick = { modules.guide = true },
            modifier = if (modules.guide) Modifier.focusRequester(vm.contentEntry) else Modifier,
        )
        // What the picture button at the end does, while the remote is on it.
        Text(hint.orEmpty(), fontSize = TypeSize.Small, color = Palette.TextSoft, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.weight(1f))
        modules.channels.firstOrNull { it.id == modules.lastChannelId }?.let { last ->
            TvButton(last.name, onClick = { modules.tune(last) }, icon = R.drawable.ic_replay, modifier = Modifier.widthIn(max = 240.dp))
        }
        ActionIcon(
            R.drawable.ic_live,
            stringResource(if (modules.autoTune) R.string.modules_auto_tune_on else R.string.modules_auto_tune_off),
            onClick = { modules.chooseAutoTune(!modules.autoTune) },
            onFocus = { hint = it },
            on = modules.autoTune,
            diameter = ButtonSize.Medium.height,
        )
    }
}

@Composable
private fun ChannelsSkeleton() {
    LazyVerticalGrid(
        columns = GridCells.Fixed(Posters.columns(3)),
        contentPadding = PaddingValues(horizontal = Space.Inset),
        horizontalArrangement = Arrangement.spacedBy(Space.L),
        verticalArrangement = Arrangement.spacedBy(Space.XL),
        userScrollEnabled = false,
        modifier = Modifier.fillMaxSize(),
    ) { items(6) { GridCellSkeleton(landscape = true) } }
}

@Composable
private fun ChannelGrid(vm: AppViewModel, now: Long) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(Posters.columns(3)),
        // Room above the first row for a focused card to grow into.
        contentPadding = PaddingValues(start = Space.Inset, end = Space.Inset, top = Space.M, bottom = Space.XXXL),
        horizontalArrangement = Arrangement.spacedBy(Space.L),
        verticalArrangement = Arrangement.spacedBy(Space.XL),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(vm.modules.channels, key = { it.id }) { channel ->
            ChannelCard(vm, channel, channel.now?.let { vm.modules.artOf(it, 640) }.orEmpty(), now)
        }
    }
}

/**
 * A channel as a small television: a frame of what it is showing, its number on its colour, how far the program is, and under it the
 * channel's name and the program's.
 */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
internal fun ChannelCard(vm: AppViewModel, channel: ModuleChannel, art: List<String>, now: Long, modifier: Modifier = Modifier) {
    val on = channel.now
    // Leaving the channel, the remote comes back to its card, as it does to a title's.
    val self = remember(channel.id) { java.util.UUID.nameUUIDFromBytes("channel:${channel.id}".toByteArray()) }
    val requester = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    val back = vm.cardToRestore == self
    LaunchedEffect(back) {
        if (back) {
            requester.takeFocusBack { focused }
            vm.restoreTarget = null
        }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Space.M)) {
        Card(
            onClick = { vm.modules.tune(channel) },
            modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f).focusRequester(requester).onFocusChanged {
                focused = it.hasFocus
                if (it.hasFocus) vm.onCard(self)
            },
            shape = CardDefaults.shape(Corners.Card),
            scale = CardDefaults.scale(focusedScale = CardFocus.Scale),
            border = CardDefaults.border(focusedBorder = Border(BorderStroke(CardFocus.Ring, CardFocus.RingColor), shape = Corners.Card)),
        ) {
            Box(Modifier.fillMaxSize()) {
                FirstPicture(art, Modifier.fillMaxSize()) {
                    // No picture to show: the channel's own colour, like a station's test card.
                    Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(channel.color), Palette.Surface2))))
                }
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.6f to Color.Transparent, 1f to Palette.ScrimStrong)))
                Box(Modifier.padding(Space.M)) { ChannelBadge(channel.number, channel.color, 34.dp) }
                if (on != null) WatchedBar(on.progressAt(now), Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(Space.M))
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(Space.Hair)) {
            Text(channel.name, fontSize = TypeSize.Body, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                on?.let { "${it.shownTitle()} · ${clockOf(it.start)} – ${clockOf(it.end)}" } ?: stringResource(R.string.modules_nothing_on),
                fontSize = TypeSize.Small, color = Palette.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** The guide of every channel, with what the remote is on told above it. OK on what is on now tunes in; on anything else it asks. */
@Composable
private fun RetroGuide(vm: AppViewModel, now: Long) {
    val modules = vm.modules
    val schedule = modules.schedule
    if (schedule == null) {
        Column(Modifier.padding(horizontal = Space.Inset), verticalArrangement = Arrangement.spacedBy(Space.S)) {
            repeat(6) { SkeletonBlock(Modifier.fillMaxWidth().height(52.dp), Corners.Small) }
        }
        return
    }
    val rows = remember(schedule) { schedule.channels.map { it.toRow() } }
    val byId = remember(schedule) { schedule.channels.associateBy { it.id } }
    var at by remember { mutableStateOf<Pair<String, Long>?>(null) }
    val channel = byId[at?.first] ?: schedule.channels.firstOrNull() ?: return
    val program = channel.programs.firstOrNull { it.start == at?.second } ?: channel.programs.firstOrNull { now >= it.start && now < it.end }
    val resources = LocalResources.current

    Column(Modifier.fillMaxSize().padding(start = Space.Inset), verticalArrangement = Arrangement.spacedBy(Space.S)) {
        GuideInfo(channel, program, program?.let { modules.artOf(it, 480) }.orEmpty(), now)
        EpgGrid(
            rows = rows,
            from = schedule.from,
            to = schedule.to,
            now = now,
            channel = { row ->
                byId[row.id]?.let { c ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.M)) {
                        ChannelBadge(c.number, c.color, 34.dp)
                        Text(c.name, fontSize = TypeSize.Small, fontWeight = FontWeight.Medium, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            },
            onFocus = { row, cell -> at = row.id to (cell?.start ?: 0L) },
            onClick = { row, cell ->
                val chosen = byId[row.id]
                val picked = chosen?.programs?.firstOrNull { it.start == cell?.start }
                when {
                    chosen == null -> Unit
                    picked == null || picked.unavailable || now in picked.start until picked.end -> modules.tune(chosen.id)
                    else -> vm.showDialog(
                        DialogSpec(
                            picked.title,
                            listOf(
                                DialogChoice(resources.getString(R.string.guide_watch_channel, chosen.name)) { modules.tune(chosen.id) },
                                DialogChoice(resources.getString(R.string.guide_about)) { modules.about(picked) },
                            ),
                        ),
                    )
                }
            },
        )
    }
}

/** The program under the remote: its picture, its name, when it is on and where. The words keep their place while they change. */
@Composable
private fun GuideInfo(channel: GuideChannel, program: ModuleProgram?, art: List<String>, now: Long) {
    Row(
        Modifier.fillMaxWidth().height(100.dp).padding(end = Space.Inset),
        horizontalArrangement = Arrangement.spacedBy(Space.XL),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FirstPicture(art, Modifier.height(100.dp).aspectRatio(16f / 9f).clip(Corners.Card)) {
            Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(Color(channel.color), Palette.Surface2))))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.XS)) {
            Text(program?.shownTitle() ?: stringResource(R.string.modules_nothing_on), fontSize = TypeSize.Title, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            program?.subtitle?.takeIf { !program.unavailable }?.let { Text(it, fontSize = TypeSize.Body, color = Palette.TextSoft, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            Text(
                listOfNotNull(
                    channel.name,
                    program?.let { "${clockOf(it.start)} – ${clockOf(it.end)}" },
                    program?.let { stringResource(R.string.modules_minutes, ((it.end - it.start) / 60).toInt()) },
                ).joinToString(" · "),
                fontSize = TypeSize.Small, color = Palette.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (program != null && now in program.start until program.end) WatchedBar(program.progressAt(now), Modifier.width(220.dp).padding(top = Space.XS))
            else Spacer(Modifier.height(Space.S))
        }
    }
}
