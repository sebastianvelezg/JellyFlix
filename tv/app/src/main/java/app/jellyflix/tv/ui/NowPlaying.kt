package app.jellyflix.tv.ui

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.jellyflix.tv.AppViewModel
import app.jellyflix.tv.NowPlayingPanel
import app.jellyflix.tv.R
import app.jellyflix.tv.data.Lyrics
import app.jellyflix.tv.data.SleepChoice
import app.jellyflix.tv.data.Song
import app.jellyflix.tv.data.sleepMinutesLeft
import app.jellyflix.tv.data.stepLine
import app.jellyflix.tv.music.MusicPlayer
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.coroutines.launch

/**
 * The full-screen player for music, over a blur of the cover. Above, one of three faces: the cover with what is playing, the same with the
 * queue beside it, or the words of the song. Below, always in the same place and like the video player's: the timeline, the transport and
 * the tools. Back closes it and the music goes on.
 */
@Composable
fun NowPlayingScreen(vm: AppViewModel) {
    val music = vm.music ?: return
    val song = music.current
    val playPause = remember { FocusRequester() }
    LaunchedEffect(Unit) { playPause.requestFocusSoon() }

    // The lyrics of the song on now: the Lyrics tool only exists when there are some.
    var lyrics by remember(song?.id) { mutableStateOf<Lyrics?>(null) }
    var lyricsLoaded by remember(song?.id) { mutableStateOf(false) }
    LaunchedEffect(song?.id) {
        song?.let {
            lyrics = vm.lyricsFor(it.id)
            lyricsLoaded = true
        }
    }
    // A song without words cannot show the lyrics face: it falls back to where the lyrics go back to.
    val panel = if (vm.nowPlayingPanel == NowPlayingPanel.Lyrics && lyricsLoaded && lyrics == null) vm.nowPlayingHome else vm.nowPlayingPanel

    CoverGlow(song?.coverUrl)
    Column(Modifier.fillMaxSize().padding(start = 64.dp, end = 64.dp, top = 40.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(Space.M)) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (panel) {
                NowPlayingPanel.Player -> SongFace(music, song, Modifier.fillMaxSize())
                NowPlayingPanel.Queue -> Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(Space.XXXL)) {
                    SongColumn(song, Modifier.width(260.dp).fillMaxHeight())
                    QueueList(music, Modifier.weight(1f).fillMaxHeight())
                }
                NowPlayingPanel.Lyrics -> LyricsFace(vm, music, song, lyrics, Modifier.fillMaxSize())
            }
        }
        // With the words filling the screen, the song is named by its timeline.
        if (panel == NowPlayingPanel.Lyrics) Text(
            listOfNotNull(song?.name, song?.artist).joinToString(" · "),
            fontSize = TypeSize.Body, fontWeight = FontWeight.Medium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
        Timeline(music, Modifier.fillMaxWidth())
        Controls(vm, music, panel, hasLyrics = lyrics != null, playPause = playPause)
    }
}

/**
 * The colours of the cover behind the page. The picture is asked for at a few pixels and drawn across the screen, which blurs it on every
 * TV at no cost (a real blur needs Android 12), and it is darkened enough for the words over it.
 */
@Composable
private fun CoverGlow(url: String?) {
    val context = LocalContext.current
    Box(Modifier.fillMaxSize().background(Palette.Black)) {
        if (url != null) AsyncImage(
            model = remember(url) { ImageRequest.Builder(context).data(url).size(24).memoryCacheKey("$url#glow").crossfade(Motion.Slow).build() },
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.5f,
            modifier = Modifier.fillMaxSize(),
        )
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.45f), 1f to Color.Black.copy(alpha = 0.85f))))
    }
}

@Composable
private fun Cover(song: Song?, modifier: Modifier) {
    Box(modifier.aspectRatio(1f).clip(Corners.Card).background(Palette.Surface3)) {
        AsyncImage(model = song?.coverUrl, contentDescription = song?.album, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
    }
}

/** What is playing, large: the cover as tall as the room allows, and beside it the song, who sings it and what comes next. */
@Composable
private fun SongFace(music: MusicPlayer, song: Song?, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Space.XXXL), verticalAlignment = Alignment.CenterVertically) {
        Cover(song, Modifier.fillMaxHeight())
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.S)) {
            Text(song?.name.orEmpty(), fontSize = TypeSize.Big, lineHeight = 50.sp, letterSpacing = TightTracking, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Text(song?.artist.orEmpty(), fontSize = TypeSize.Title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            song?.album?.takeIf { it.isNotBlank() }?.let { Text(it, fontSize = TypeSize.Body, color = Palette.TextSoft, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            music.queue.getOrNull(music.index + 1)?.let { next ->
                Column(Modifier.padding(top = Space.XL), verticalArrangement = Arrangement.spacedBy(Space.Hair)) {
                    Text(stringResource(R.string.music_up_next), fontSize = TypeSize.Small, color = Palette.TextSoft)
                    Text("${next.name} · ${next.artist}", fontSize = TypeSize.Body, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** What is playing, beside the queue: the cover with its words under it. */
@Composable
private fun SongColumn(song: Song?, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Space.XS)) {
        Cover(song, Modifier.width(220.dp))
        Text(song?.name.orEmpty(), fontSize = TypeSize.Title, lineHeight = 27.sp, letterSpacing = TightTracking, fontWeight = FontWeight.SemiBold, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = Space.M))
        Text(song?.artist.orEmpty(), fontSize = TypeSize.Body, color = Palette.TextSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** Where the song is. With the remote on it, Left and Right go back and on ten seconds. */
@Composable
private fun Timeline(music: MusicPlayer, modifier: Modifier = Modifier) {
    var focused by remember { mutableStateOf(false) }
    val fraction = if (music.durationMs > 0) (music.positionMs.toFloat() / music.durationMs).coerceIn(0f, 1f) else 0f
    val figures = TextStyle(fontFeatureSettings = "tnum")
    val label = stringResource(R.string.music_position)
    Row(
        modifier
            .onFocusChanged { focused = it.isFocused }
            .onPreviewKeyEvent { event ->
                val by = when (event.key) {
                    Key.DirectionLeft -> -SEEK_STEP_MS
                    Key.DirectionRight -> SEEK_STEP_MS
                    else -> return@onPreviewKeyEvent false
                }
                if (event.type == KeyEventType.KeyDown) music.seekBy(by)
                true
            }
            .semantics {
                contentDescription = label
                progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                setProgress { to -> music.seekTo((to * music.durationMs).toLong()); true }
            }
            .focusable(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.L),
    ) {
        Text(formatTime(music.positionMs), style = figures, fontSize = TypeSize.Small, color = Color.White, modifier = Modifier.width(48.dp))
        BoxWithConstraints(Modifier.weight(1f).height(20.dp), contentAlignment = Alignment.CenterStart) {
            Box(Modifier.fillMaxWidth().height(if (focused) 8.dp else 5.dp).clip(RoundedCornerShape(4.dp)).background(Color.White.copy(alpha = 0.22f))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).background(if (focused) Color.White else Palette.Accent))
            }
            if (focused) Box(Modifier.offset(x = (maxWidth * fraction - 9.dp).coerceIn(0.dp, maxWidth - 18.dp)).size(18.dp).background(Color.White, CircleShape))
        }
        Text(formatTime(music.durationMs), style = figures, fontSize = TypeSize.Small, color = Palette.TextSoft, textAlign = TextAlign.End, modifier = Modifier.width(48.dp))
    }
}

private const val SEEK_STEP_MS = 10_000L

/** Previous, play and next on the left; lyrics, queue, sleep timer and stop on the right, with the name of the one the remote is on under them. */
@Composable
private fun Controls(vm: AppViewModel, music: MusicPlayer, panel: NowPlayingPanel, hasLyrics: Boolean, playPause: FocusRequester) {
    val sleepLabel = when (music.sleep) {
        SleepChoice.Off -> stringResource(R.string.music_sleep)
        SleepChoice.AfterSong -> stringResource(R.string.music_sleep_after)
        else -> stringResource(R.string.music_sleep_minutes, sleepMinutesLeft(music.sleepEndsAt, SystemClock.elapsedRealtime()))
    }
    Column(verticalArrangement = Arrangement.spacedBy(Space.S)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Row(horizontalArrangement = Arrangement.spacedBy(Space.L), verticalAlignment = Alignment.CenterVertically) {
                ActionIcon(R.drawable.ic_skip_previous, stringResource(R.string.music_previous), music::previous)
                ActionIcon(
                    if (music.playing) R.drawable.ic_pause else R.drawable.ic_play,
                    stringResource(if (music.playing) R.string.player_pause else R.string.player_play),
                    music::toggle, primary = true, diameter = 60.dp, modifier = Modifier.focusRequester(playPause),
                )
                ActionIcon(R.drawable.ic_skip_next, stringResource(R.string.music_next), music::next)
            }
            Spacer(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                if (hasLyrics) ActionIcon(
                    R.drawable.ic_mic, stringResource(R.string.music_lyrics),
                    { vm.showNowPlayingPanel(if (panel == NowPlayingPanel.Lyrics) vm.nowPlayingHome else NowPlayingPanel.Lyrics) },
                    on = panel == NowPlayingPanel.Lyrics,
                )
                ActionIcon(
                    R.drawable.ic_queue, stringResource(R.string.music_queue),
                    { vm.showNowPlayingPanel(if (panel == NowPlayingPanel.Queue) NowPlayingPanel.Player else NowPlayingPanel.Queue) },
                    on = panel == NowPlayingPanel.Queue,
                )
                ActionIcon(R.drawable.ic_timer, sleepLabel, music::cycleSleep, on = music.sleep != SleepChoice.Off)
                ActionIcon(R.drawable.ic_close, stringResource(R.string.music_stop), { music.stop(); vm.back() })
            }
        }
        // Room for the name of the button the remote is on.
        Spacer(Modifier.height(20.dp))
    }
}

/** "Up next": the queue, with a Reorder mode (OK picks a song up, Up and Down move it, OK puts it down). */
@Composable
private fun QueueList(music: MusicPlayer, modifier: Modifier = Modifier) {
    var reorder by remember { mutableStateOf(false) }
    var lifted by remember { mutableStateOf<Int?>(null) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(stringResource(R.string.music_up_next), fontSize = TypeSize.Lead, fontWeight = FontWeight.SemiBold, color = Color.White)
            TvButton(
                stringResource(if (reorder) R.string.music_reorder_done else R.string.music_reorder),
                onClick = { reorder = !reorder; lifted = null },
                style = if (reorder) ButtonStyle.Selected else ButtonStyle.Secondary,
            )
        }
        if (reorder) Text(stringResource(R.string.music_reorder_hint), fontSize = TypeSize.Small, color = Palette.TextDim)
        val listState = rememberLazyListState()
        // Follow the song that is playing, except while a song is being carried (its place changes under the remote).
        LaunchedEffect(music.index, lifted == null) { if (lifted == null) listState.animateScrollToItem(music.index.coerceAtLeast(0)) }
        LazyColumn(
            state = listState,
            modifier = Modifier.onPreviewKeyEvent { event ->
                val from = lifted ?: return@onPreviewKeyEvent false
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                // The song moves one place and the remote's focus follows it onto its new row (the rows are keyed by place).
                val to = when (event.key) {
                    Key.DirectionUp -> from - 1
                    Key.DirectionDown -> from + 1
                    else -> return@onPreviewKeyEvent false
                }
                if (to !in music.queue.indices) return@onPreviewKeyEvent true // the end of the list: stay on the song
                music.move(from, to)
                lifted = to
                false
            },
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            items(music.queue.size, key = { it }) { index ->
                SongRow(
                    index + 1,
                    music.queue[index],
                    current = index == music.index,
                    lifted = lifted == index,
                    onClick = { if (reorder) lifted = if (lifted == index) null else index else music.playAt(index) },
                )
            }
        }
    }
}

/** The words of the song filling the screen (see [LyricsPanel]), and for lyrics without times a button that looks for a timed version. */
@Composable
private fun LyricsFace(vm: AppViewModel, music: MusicPlayer, song: Song?, lyrics: Lyrics?, modifier: Modifier = Modifier) {
    // Plain lyrics cannot follow the song: the server's lyrics plugin may have a timed version, which one button saves and shows.
    var found by remember(song?.id) { mutableStateOf<Lyrics?>(null) }
    var finding by remember(song?.id) { mutableStateOf(false) }
    var findNote by remember(song?.id) { mutableStateOf<Int?>(null) }
    val scope = rememberCoroutineScope()
    val shown = found ?: lyrics
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        LyricsPanel(
            shown,
            music.positionMs,
            onSeek = { ms ->
                music.seekTo(ms)
                if (!music.playing) music.toggle()
            },
            modifier = Modifier.weight(1f).fillMaxWidth(),
        )
        if (shown?.synced == false && song != null) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally)) {
                Text(stringResource(findNote ?: R.string.music_not_timed), fontSize = TypeSize.Small, lineHeight = 20.sp, color = Palette.TextDim, modifier = Modifier.weight(1f, fill = false))
                TvButton(
                    stringResource(if (finding) R.string.music_finding_timed else R.string.music_find_timed),
                    onClick = {
                        if (finding) return@TvButton
                        finding = true
                        findNote = null
                        scope.launch {
                            when (val result = vm.findTimedLyrics(song.id)) {
                                is AppViewModel.TimedLyricsResult.Found -> found = result.lyrics
                                AppViewModel.TimedLyricsResult.None -> findNote = R.string.music_timed_none
                                AppViewModel.TimedLyricsResult.Denied -> findNote = R.string.music_timed_denied
                                AppViewModel.TimedLyricsResult.Failed -> findNote = R.string.music_timed_failed
                            }
                            finding = false
                        }
                    },
                )
            }
        }
    }
}

/**
 * The words of the song, large and centred. Timed lyrics follow the music with the line being sung in white and bigger. With the panel
 * focused, OK starts choosing a line (Up and Down move, OK jumps the song to it, Left stops choosing); up and down otherwise leave the
 * panel as usual. Plain lyrics are scrolled by Up and Down until their ends.
 */
@Composable
private fun LyricsPanel(lyrics: Lyrics?, positionMs: Long, onSeek: (Long) -> Unit, modifier: Modifier = Modifier) {
    val state = rememberLazyListState()
    if (lyrics == null) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.loading), fontSize = TypeSize.Lead, color = Palette.TextDim)
        }
        return
    }
    val current = lyrics.currentAt(positionMs)
    var cursor by remember(lyrics) { mutableStateOf<Int?>(null) }
    var focused by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    if (lyrics.synced) {
        // Keep the line being sung (or the one being chosen) in the middle: the list has half a box of room above and below.
        val target = (cursor ?: current).coerceAtLeast(0)
        LaunchedEffect(target, lyrics) { state.animateScrollToItem(target) }
    }
    BoxWithConstraints(
        modifier
            .then(if (focused) Modifier.border(2.dp, Palette.Accent.copy(alpha = 0.6f), Corners.Card) else Modifier)
            .onFocusChanged {
                focused = it.isFocused
                if (!it.isFocused) cursor = null
            }
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                val choosing = cursor
                if (lyrics.synced) {
                    when (event.key) {
                        Key.DirectionCenter, Key.Enter -> {
                            if (choosing == null) cursor = current.coerceAtLeast(0)
                            else {
                                lyrics.lines[choosing].startMs?.let(onSeek)
                                cursor = null
                            }
                            true
                        }
                        Key.DirectionDown -> choosing?.let { cursor = stepLine(it, +1, lyrics.lines.size); true } ?: false
                        Key.DirectionUp -> choosing?.let { cursor = stepLine(it, -1, lyrics.lines.size); true } ?: false
                        Key.DirectionLeft -> choosing?.let { cursor = null; true } ?: false
                        else -> false
                    }
                } else {
                    when (event.key) {
                        Key.DirectionDown -> state.canScrollForward.also { if (it) scope.launch { state.animateScrollBy(280f) } }
                        Key.DirectionUp -> state.canScrollBackward.also { if (it) scope.launch { state.animateScrollBy(-280f) } }
                        else -> false
                    }
                }
            }
            .focusable(),
    ) {
        val halfBox = (maxHeight / 2 - 30.dp).coerceAtLeast(0.dp)
        Column(Modifier.fillMaxSize()) {
            LazyColumn(
                state = state,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(vertical = if (lyrics.synced) halfBox else 24.dp, horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(if (lyrics.synced) 10.dp else 6.dp),
            ) {
                items(lyrics.lines.size, key = { it }) { index ->
                    val line = lyrics.lines[index]
                    if (lyrics.synced) {
                        val now = index == current
                        val chosen = index == cursor
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .clip(Corners.Card)
                                .background(if (chosen) Palette.Line else Color.Transparent)
                                .padding(horizontal = 24.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                line.text.ifBlank { "♪" },
                                fontSize = if (now) TypeSize.Display else TypeSize.Headline,
                                lineHeight = if (now) 42.sp else 34.sp,
                                fontWeight = if (now) FontWeight.Bold else FontWeight.Normal,
                                color = if (now || chosen) Color.White else Palette.TextDim,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        Text(
                            line.text.ifBlank { " " },
                            fontSize = TypeSize.Title,
                            lineHeight = 30.sp,
                            color = if (focused) Color.White else Palette.TextSoft,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            // A line of its own under the words, so it never covers one.
            Box(Modifier.fillMaxWidth().height(26.dp), contentAlignment = Alignment.Center) {
                if (focused && lyrics.synced && cursor == null) {
                    Text(stringResource(R.string.music_lyrics_hint), fontSize = TypeSize.Small, color = Palette.TextDim)
                }
            }
        }
    }
}

/** A thin bar at the bottom of the main screens while music is queued: what is playing (OK opens the player), and the few buttons used most. */
@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun NowPlayingBar(vm: AppViewModel, modifier: Modifier = Modifier) {
    val music = vm.music ?: return
    val song = music.current ?: return
    var hasLyrics by remember(song.id) { mutableStateOf(false) }
    LaunchedEffect(song.id) { hasLyrics = vm.hasLyrics(song.id) }
    Row(
        modifier.fillMaxWidth().padding(end = Space.Inset, top = Space.S, bottom = Space.S).clip(Corners.Card).background(Palette.Surface2).padding(end = Space.M),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Space.M),
    ) {
        Surface(
            onClick = { vm.openNowPlaying() },
            modifier = Modifier.weight(1f),
            shape = ClickableSurfaceDefaults.shape(Corners.Card),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                contentColor = Color.White,
                focusedContainerColor = Color.White,
                focusedContentColor = Color.Black,
            ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        ) {
            Row(Modifier.padding(Space.S), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                AsyncImage(
                    model = song.coverUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.size(40.dp).clip(Corners.Small).background(Palette.Surface4),
                )
                Column(Modifier.weight(1f)) {
                    Text(song.name, fontSize = TypeSize.Body, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(song.artist, fontSize = TypeSize.Small, maxLines = 1, overflow = TextOverflow.Ellipsis, color = LocalContentColor.current.copy(alpha = 0.66f))
                }
                BarProgress(music)
            }
        }
        if (hasLyrics) TvIconButton(R.drawable.ic_mic, stringResource(R.string.music_lyrics), onClick = { vm.openNowPlaying(NowPlayingPanel.Lyrics) })
        TvIconButton(R.drawable.ic_queue, stringResource(R.string.music_queue), onClick = { vm.openNowPlaying(NowPlayingPanel.Queue) })
        TvIconButton(
            if (music.playing) R.drawable.ic_pause else R.drawable.ic_play,
            stringResource(if (music.playing) R.string.player_pause else R.string.player_play),
            onClick = music::toggle,
            primary = true,
        )
    }
}

/** How far the song is. On its own, so that only these figures are drawn again as they change. */
@Composable
private fun BarProgress(music: MusicPlayer) {
    Text(
        "${formatTime(music.positionMs)} / ${formatTime(music.durationMs)}",
        style = TextStyle(fontFeatureSettings = "tnum"),
        fontSize = TypeSize.Small,
        color = LocalContentColor.current.copy(alpha = 0.66f),
    )
}
