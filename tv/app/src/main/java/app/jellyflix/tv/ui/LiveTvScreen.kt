package app.jellyflix.tv.ui

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import app.jellyflix.tv.AppViewModel
import app.jellyflix.tv.LiveTvController
import app.jellyflix.tv.R
import app.jellyflix.tv.data.ChannelCategory
import app.jellyflix.tv.data.EpgRow
import app.jellyflix.tv.data.TvChannel
import app.jellyflix.tv.data.TvProgram
import app.jellyflix.tv.data.toEpg
import kotlinx.coroutines.delay
import java.util.Date

/** "9:30 PM" or "21:30": a moment as the TV's own clock would show it. */
@Composable
private fun clock(ms: Long): String = DateFormat.getTimeFormat(LocalContext.current).format(Date(ms))

/**
 * Live TV: the channels as cards with what is on each (OK watches), or the guide, every channel's evening on one scale of hours. A page
 * of channels is read at a time, and the next one when the end is near.
 */
@Composable
fun LiveTvScreen(vm: AppViewModel) {
    val state = vm.live.state
    // What is "on now" is worked out from the clock, which moves on while the page is open.
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state.guide) {
        while (true) {
            if (state.guide) vm.live.loadGuide()
            delay(30_000)
            now = System.currentTimeMillis()
        }
    }
    LaunchedEffect(state.guide) {
        snapshotFlow {
            if (state.guide) state.list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            else state.grid.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
        }.collect { last -> if (last >= state.channels.size - 8) vm.live.load() }
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Space.S)) {
        // The two ways to see the channels, and the way back to the one watched last.
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = Space.Inset),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.XS),
        ) {
            ChoiceTab(
                stringResource(R.string.live_channels),
                onClick = { vm.live.showGuide(false) },
                selected = !state.guide,
                modifier = Modifier.offset(x = (-18).dp).focusRequester(vm.contentEntry),
            )
            ChoiceTab(stringResource(R.string.live_guide), onClick = { vm.live.showGuide(true) }, selected = state.guide, modifier = Modifier.offset(x = (-18).dp))
            Spacer(Modifier.weight(1f))
            vm.live.lastChannel?.let { last -> TvButton(stringResource(R.string.live_last, last.name), onClick = { vm.live.watchLast() }, icon = R.drawable.ic_play) }
        }
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Space.Inset),
            horizontalArrangement = Arrangement.spacedBy(Space.S),
        ) {
            ChannelCategory.entries.forEach { category ->
                TvButton(
                    stringResource(categoryLabel(category)),
                    onClick = { vm.live.setCategory(category) },
                    style = if (state.category == category) ButtonStyle.Selected else ButtonStyle.Secondary,
                )
            }
        }
        when {
            !state.loaded && state.loading -> CardsSkeleton(landscape = true)
            state.loaded && state.channels.isEmpty() -> Hint(
                stringResource(
                    when (state.category) {
                        ChannelCategory.Favorites -> R.string.live_no_favorites
                        ChannelCategory.All -> R.string.live_empty
                        else -> R.string.live_empty_category
                    },
                ),
            )
            state.guide -> LiveGuide(vm, now)
            else -> ChannelGrid(vm, now)
        }
    }
}

private fun categoryLabel(category: ChannelCategory): Int = when (category) {
    ChannelCategory.All -> R.string.live_all
    ChannelCategory.Favorites -> R.string.live_favorites
    ChannelCategory.Movies -> R.string.live_movies
    ChannelCategory.Series -> R.string.live_series
    ChannelCategory.Sports -> R.string.live_sports
    ChannelCategory.News -> R.string.live_news
    ChannelCategory.Kids -> R.string.live_kids
}

@Composable
private fun ChannelGrid(vm: AppViewModel, now: Long) {
    val state = vm.live.state
    LazyVerticalGrid(
        columns = GridCells.Fixed(Posters.columns(4)),
        state = state.grid,
        contentPadding = PaddingValues(start = Space.Inset, end = Space.Inset, top = Space.M, bottom = 40.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(state.channels.size, key = { state.channels[it].id }) { index ->
            val channel = state.channels[index]
            val program = channel.onAt(now)
            MediaCard(
                item = channel.item,
                landscape = true,
                fillWidth = true,
                contain = true,
                title = channel.label,
                // What is on, or else the notes of the name ("1080p · Not 24/7"); nothing when the server has neither.
                subtitle = program?.let { "${it.title} · ${clock(it.startMs)} – ${clock(it.endMs)}" } ?: channel.name.tags.joinToString(" · ").ifEmpty { null },
                progress = program?.progressAt(now),
                onClick = { vm.live.watch(channel) },
                restoreFocusTo = vm.restoreTarget,
                onRestored = { vm.restoreTarget = null },
                onFocused = { vm.lastFocused = it },
            )
        }
        if (state.loading) item(span = { GridItemSpan(maxLineSpan) }) { Hint(stringResource(R.string.loading)) }
    }
}

/** Every channel's next hours on one scale, with more about the programme under the remote over them. OK on any of them watches the channel. */
@Composable
private fun LiveGuide(vm: AppViewModel, now: Long) {
    val state = vm.live.state
    val from = state.guideFrom
    // What each line holds; a channel whose programmes are still on their way has an empty line.
    val rows = state.channels.map { channel -> remember(channel.id, state.programs[channel.id]) { EpgRow(channel.id.toString(), state.programs[channel.id].orEmpty().map { it.toEpg() }) } }
    val byId = state.channels.associateBy { it.id.toString() }
    var at by remember { mutableStateOf<Pair<String, String?>?>(null) }
    val channel = byId[at?.first] ?: state.channels.firstOrNull() ?: return
    val programs = state.programs[channel.id].orEmpty()
    val program = programs.firstOrNull { it.id.toString() == at?.second } ?: programs.firstOrNull { it.isOn(now) } ?: channel.onAt(now)
    if (from == 0L) return

    Column(Modifier.fillMaxSize().padding(start = Space.Inset, top = Space.XS), verticalArrangement = Arrangement.spacedBy(Space.S)) {
        LiveGuideInfo(channel, program, now)
        EpgGrid(
            rows = rows,
            from = from,
            to = from + LiveTvController.GUIDE_SECONDS,
            now = now / 1000,
            state = state.list,
            channel = { row -> byId[row.id]?.let { ChannelLine(it) } },
            onFocus = { row, cell -> at = row.id to cell?.id },
            onClick = { row, _ -> byId[row.id]?.let(vm.live::watch) },
        )
    }
}

/** A channel at the start of its line: its logo, or its number, and its name. */
@Composable
private fun ChannelLine(channel: TvChannel) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.M)) {
        ChannelLogo(channel, Modifier.size(width = 52.dp, height = 34.dp), padding = 4)
        Text(channel.name.title, fontSize = TypeSize.Small, fontWeight = FontWeight.Medium, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

/** A channel's logo whole on a plain ground, with its number under it for when there is none. */
@Composable
private fun ChannelLogo(channel: TvChannel, modifier: Modifier, padding: Int) {
    val logo = channel.item.posterUrl ?: channel.item.landscapeUrl
    Box(modifier.clip(Corners.Small).background(Palette.Surface3), contentAlignment = Alignment.Center) {
        if (logo == null) Text(channel.number ?: channel.name.title.take(2), fontSize = TypeSize.Small, fontWeight = FontWeight.SemiBold, color = Palette.TextSoft, maxLines = 1)
        else FirstPicture(listOf(logo), Modifier.fillMaxSize().padding(padding.dp), contentScale = ContentScale.Fit)
    }
}

/** More about what the remote is on in the guide: the channel's logo, the programme, its hours and what it is about. */
@Composable
private fun LiveGuideInfo(channel: TvChannel, program: TvProgram?, now: Long) {
    Row(
        Modifier.fillMaxWidth().height(100.dp).padding(end = Space.Inset),
        horizontalArrangement = Arrangement.spacedBy(Space.XL),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ChannelLogo(channel, Modifier.height(100.dp).aspectRatio(16f / 9f), padding = 14)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.XS)) {
            Text(program?.title ?: stringResource(R.string.live_no_info), fontSize = TypeSize.Title, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                listOfNotNull(channel.label, program?.let { "${clock(it.startMs)} – ${clock(it.endMs)}" }, program?.episodeTitle).joinToString(" · "),
                fontSize = TypeSize.Small, color = Palette.TextDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            program?.overview?.takeIf { it.isNotBlank() }?.let { Text(it, fontSize = TypeSize.Small, color = Palette.TextSoft, maxLines = 2, overflow = TextOverflow.Ellipsis) }
            if (program != null && program.isOn(now)) WatchedBar(program.progressAt(now), Modifier.width(220.dp).padding(top = Space.Hair))
        }
    }
}
