package app.jellyflix.tv.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Text
import app.jellyflix.tv.ChannelUi
import app.jellyflix.tv.R
import app.jellyflix.tv.data.Chapter
import app.jellyflix.tv.data.MediaItem
import app.jellyflix.tv.data.ModuleProgram
import app.jellyflix.tv.data.PlaybackPlan
import app.jellyflix.tv.data.SLEEP_MINUTES
import app.jellyflix.tv.data.SleepTimer
import app.jellyflix.tv.data.Track
import app.jellyflix.tv.data.secondChoices
import app.jellyflix.tv.data.sleepAfterMinutes
import java.util.UUID

/**
 * The list of a panel, opened with the line in use ([at]) in sight and the remote on it. The line has to be drawn before it can take the
 * focus, and a long list (a season, a day of programmes) draws only what fits: so the list moves there first.
 */
@Composable
private fun rememberListAt(at: Int, first: FocusRequester, ready: Boolean = true): LazyListState {
    val state = rememberLazyListState((at - 2).coerceAtLeast(0))
    LaunchedEffect(ready, at) {
        if (!ready) return@LaunchedEffect
        state.scrollToItem((at - 2).coerceAtLeast(0))
        first.requestFocusSoon()
    }
    return state
}

/** Audio and subtitle choices. Picking one asks the server for a stream with it and carries on from the same moment. */
@Composable
internal fun TracksPanel(
    plan: PlaybackPlan,
    onChoose: (audio: Int?, subtitle: Int?) -> Unit,
    onSearch: () -> Unit,
    second: Track?,
    secondAllowed: Boolean,
    onSecond: (Track?) -> Unit,
) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.requestFocusSoon() }
    val more = secondChoices(plan.subtitleTracks, plan.subtitleIndex)
    // With one audio track or none there is nothing to choose there: the remote starts on the subtitles.
    val startOnAudio = plan.audioTracks.size > 1
    val audioAt = plan.audioTracks.indexOfFirst { it.index == plan.audioIndex }.coerceAtLeast(0)
    SidePanel(stringResource(R.string.player_audio_subtitles)) {
        if (plan.audioTracks.isNotEmpty()) {
            item { PanelHeading(stringResource(R.string.player_audio)) }
            items(plan.audioTracks.size) { i ->
                val track = plan.audioTracks[i]
                PanelRow(
                    track.label,
                    onClick = { onChoose(track.index, null) },
                    selected = track.index == plan.audioIndex,
                    modifier = if (startOnAudio && i == audioAt) Modifier.focusRequester(first) else Modifier,
                )
            }
        }
        item { PanelHeading(stringResource(R.string.player_subtitles)) }
        item {
            PanelRow(
                stringResource(R.string.player_subtitles_off),
                onClick = { onChoose(null, -1) },
                selected = plan.subtitleIndex == null,
                modifier = if (startOnAudio) Modifier else Modifier.focusRequester(first),
            )
        }
        items(plan.subtitleTracks.size) { i ->
            val track = plan.subtitleTracks[i]
            PanelRow(track.label, onClick = { onChoose(null, track.index) }, selected = track.index == plan.subtitleIndex)
        }
        if (!plan.item.isChannel) item { PanelRow(stringResource(R.string.player_subtitles_search), onClick = onSearch, icon = R.drawable.ic_nav_search) }
        if (plan.subtitleIndex != null && more.isNotEmpty()) {
            item { PanelHeading(stringResource(R.string.player_second_subtitle)) }
            if (!secondAllowed) {
                item { PanelNote(stringResource(R.string.player_second_styled)) }
            } else {
                item { PanelRow(stringResource(R.string.player_subtitles_off), onClick = { onSecond(null) }, selected = second == null) }
                items(more.size) { i -> PanelRow(more[i].label, onClick = { onSecond(more[i]) }, selected = more[i].index == second?.index) }
            }
        }
    }
}

/** Chapter choices. Picking one jumps there. */
@Composable
internal fun ChaptersPanel(chapters: List<Chapter>, current: Chapter?, onChoose: (Chapter) -> Unit) {
    val first = remember { FocusRequester() }
    // Where it was when the panel opened: the film goes on behind it, and a new chapter must not take the remote with it.
    val start = remember { chapters.indexOf(current).coerceAtLeast(0) }
    SidePanel(stringResource(R.string.player_chapters), state = rememberListAt(start, first)) {
        items(chapters.size) { i ->
            val chapter = chapters[i]
            PanelRow(
                chapterName(i, chapter),
                lead = formatTime(chapter.startMs),
                onClick = { onChoose(chapter) },
                selected = chapter == current,
                modifier = if (i == start) Modifier.focusRequester(first) else Modifier,
            )
        }
    }
}

/** A chapter's name, or "Chapter N" when the file gives none. */
@Composable
internal fun chapterName(index: Int, chapter: Chapter): String = chapter.name.ifBlank { stringResource(R.string.player_chapter, index + 1) }

/** The series' seasons as tabs, and the episodes of the chosen one below, each with a frame of it: picking one plays it in place of this one. */
@Composable
internal fun EpisodesPanel(
    current: MediaItem,
    loadSeasons: suspend () -> List<MediaItem>,
    loadEpisodes: suspend (UUID) -> List<MediaItem>,
    onChoose: (MediaItem) -> Unit,
) {
    val first = remember { FocusRequester() }
    var seasons by remember { mutableStateOf<List<MediaItem>>(emptyList()) }
    var seasonId by remember { mutableStateOf(current.seasonId) }
    var episodes by remember { mutableStateOf<List<MediaItem>?>(null) }
    LaunchedEffect(current.id) {
        seasons = loadSeasons()
        if (seasonId == null) seasonId = seasons.firstOrNull { it.seasonNumber == current.seasonNumber }?.id ?: seasons.firstOrNull()?.id
    }
    LaunchedEffect(seasonId) {
        val id = seasonId ?: return@LaunchedEffect
        episodes = null
        episodes = loadEpisodes(id)
    }
    val list = episodes
    val start = list?.indexOfFirst { it.id == current.id }?.coerceAtLeast(0) ?: 0
    SidePanel(
        current.title,
        // The focus goes to the episode on, once the list is there.
        state = rememberListAt(start, first, ready = !list.isNullOrEmpty()),
        width = 480.dp,
        header = if (seasons.size > 1) ({
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = Space.M), horizontalArrangement = Arrangement.spacedBy(Space.XS)) {
                seasons.forEach { season -> ChoiceTab(season.name, selected = season.id == seasonId, onClick = { seasonId = season.id }) }
            }
        }) else null,
    ) {
        if (list == null) {
            items(5) { SkeletonBlock(Modifier.fillMaxWidth().padding(bottom = Space.S).height(72.dp), Corners.Card) }
        } else {
            items(list.size, key = { list[it].id }) { i ->
                val episode = list[i]
                PanelRow(
                    episode.name,
                    note = listOfNotNull(
                        episode.episodeNumber?.let { "E$it" },
                        episode.runtimeMinutes?.let { stringResource(R.string.modules_minutes, it) },
                        if (episode.played) stringResource(R.string.pick_watched) else null,
                    ).joinToString(" · ").ifEmpty { null },
                    picture = episode.landscapeUrl.orEmpty(),
                    progress = episode.progress,
                    onClick = { onChoose(episode) },
                    selected = episode.id == current.id,
                    modifier = if (i == start) Modifier.focusRequester(first) else Modifier,
                )
            }
        }
    }
}

/** The guide of the channel being watched, over the picture: what was on, what is on and what comes next. Picking a program goes to it. */
@Composable
internal fun ChannelGuidePanel(channel: ChannelUi, onPick: (ModuleProgram) -> Unit, onAll: () -> Unit) {
    val view = channel.view
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { channel.loadGuide() }
    val live = channel.liveSeconds()
    val liveStart = view.programs.firstOrNull { it.start <= live && live < it.end }?.start
    val shown = view.programs.filter { liveStart == null || it.start >= liveStart - 3 * 3600 }
    // One line down: the way to every channel is the first.
    val at = shown.indexOfFirst { it.start == view.currentStart }.let { if (it < 0) shown.indexOfFirst { p -> p.start == liveStart } else it }.coerceAtLeast(0)
    SidePanel(stringResource(R.string.modules_guide_title, view.name), state = rememberListAt(at + 1, first, ready = shown.isNotEmpty()), width = 460.dp) {
        item { PanelRow(stringResource(R.string.modules_player_all_channels), onClick = onAll, icon = R.drawable.ic_guide) }
        items(shown.size, key = { shown[it].start }) { i ->
            val program = shown[i]
            val isLiveNow = program.start == liveStart
            val viewing = program.start == view.currentStart
            PanelRow(
                program.title.ifEmpty { program.shownTitle() },
                note = program.subtitle,
                lead = clockOf(program.start),
                tag = when {
                    isLiveNow -> stringResource(R.string.modules_guide_live)
                    viewing -> stringResource(R.string.modules_guide_watching)
                    else -> null
                },
                selected = viewing,
                onClick = { onPick(program) },
                modifier = if (i == at) Modifier.focusRequester(first) else Modifier,
            )
        }
    }
}

/** The sleep timer: off, a time, or the end of this title. Picking one sets it and closes the panel. */
@Composable
internal fun SleepPanel(current: SleepTimer?, onChoose: (SleepTimer?) -> Unit) {
    val first = remember { FocusRequester() }
    LaunchedEffect(Unit) { first.requestFocusSoon() }
    val left = (current as? SleepTimer.At)?.let { ((it.endsAt - System.currentTimeMillis()) / 60_000L).toInt() }
    // The choice that is on is the one nearest to what is left of the timer.
    val on = left?.let { minutes -> SLEEP_MINUTES.firstOrNull { minutes <= it } }
    SidePanel(stringResource(R.string.player_sleep)) {
        item { PanelRow(stringResource(R.string.sleep_off), onClick = { onChoose(null) }, selected = current == null, modifier = Modifier.focusRequester(first)) }
        items(SLEEP_MINUTES.size) { i ->
            val minutes = SLEEP_MINUTES[i]
            PanelRow(
                stringResource(R.string.sleep_minutes, minutes),
                onClick = { onChoose(sleepAfterMinutes(minutes, System.currentTimeMillis())) },
                selected = minutes == on,
            )
        }
        item { PanelRow(stringResource(R.string.sleep_episode_end), onClick = { onChoose(SleepTimer.EpisodeEnd) }, selected = current is SleepTimer.EpisodeEnd) }
        item { PanelNote(stringResource(R.string.sleep_note)) }
    }
}

/** A few words of explanation among the rows of a panel. */
@Composable
private fun PanelNote(text: String) {
    Text(text, fontSize = TypeSize.Small, color = Palette.TextDim, modifier = Modifier.padding(horizontal = 14.dp, vertical = Space.S))
}
