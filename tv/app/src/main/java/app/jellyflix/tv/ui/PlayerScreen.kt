package app.jellyflix.tv.ui

import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.shape.CircleShape
import android.net.Uri
import android.os.SystemClock
import android.view.KeyEvent
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import app.jellyflix.tv.data.splitChannelName
import app.jellyflix.tv.data.TrickplayPictures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import app.jellyflix.tv.data.speedFor
import app.jellyflix.tv.data.driftFix
import app.jellyflix.tv.data.DriftFix
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem as PlayerMediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.session.MediaSession
import app.jellyflix.tv.authorizedHttp
import androidx.media3.ui.PlayerView
import androidx.tv.material3.Text
import app.jellyflix.tv.ChannelUi
import app.jellyflix.tv.PlayerCommand
import app.jellyflix.tv.data.isLive
import app.jellyflix.tv.R
import app.jellyflix.tv.data.Chapter
import app.jellyflix.tv.data.PlaybackPlan
import app.jellyflix.tv.data.FrameRateMode
import app.jellyflix.tv.data.TvSettings
import app.jellyflix.tv.data.MediaItem
import app.jellyflix.tv.data.Segment
import app.jellyflix.tv.data.SkipAction
import app.jellyflix.tv.data.SubtitleBackground
import app.jellyflix.tv.data.SegmentKind
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow

private const val SEEK_MS = 10_000L
private const val NEXT_EPISODE_MS = 25_000L

/** How far one press of left or right goes; [repeat] counts the key repeats while it is held down. */
private fun seekStep(repeat: Int): Long = when {
    repeat >= 20 -> 60_000L
    repeat >= 6 -> 30_000L
    else -> SEEK_MS
}
private const val HIDE_AFTER_MS = 4_000L
private const val REPORT_EVERY_MS = 10_000L
/** A converted stream that breaks is asked for again this many times, this long after each failure, before the viewer is told. */
private const val MAX_RETRIES = 2

/** A wait this long before the picture is more than a slow start: the screen says so, and how to leave. */
private const val SLOW_START_MS = 12_000L

/** And this long is a video that is not coming (its file or its drive is gone): the screen gives up and says why. */
private const val GIVE_UP_MS = 75_000L

/** The wait for a video's first picture, over all the ways it is asked for: as it is first, then converted, each with its tries. */
class FirstWait {
    val since = SystemClock.elapsedRealtime()

    /** It played: a later stop is a lost connection, not a file that is gone. */
    var over = false
}
private const val RETRY_AFTER_MS = 2_000L

/** What the player asks of the app around it. */
/**
 * What the player uses while this TV watches together with others (SyncPlay): its own presses (pause, play, seek) go to the group instead of
 * acting at once, and what it feels (buffering, ready) goes to the group, which waits for everybody. The group's commands come back through the
 * player's command channel.
 */
class GroupControl(
    val pause: () -> Unit,
    val unpause: () -> Unit,
    val seek: (positionMs: Long) -> Unit,
    val buffering: (positionMs: Long, playing: Boolean) -> Unit,
    val ready: (positionMs: Long, playing: Boolean) -> Unit,
    /** Where the group is now (ms), or null while it is paused. */
    val expectedPositionMs: () -> Long?,
    val groupName: String,
    val people: Int,
)

class PlayerActions(
    val onStart: (positionMs: Long) -> Unit,
    val onProgress: (positionMs: Long, paused: Boolean) -> Unit,
    val onStopped: (positionMs: Long) -> Unit,
    val onChangeTracks: (audio: Int?, subtitle: Int?, positionMs: Long) -> Unit,
    /** The stream could not be played as it is: ask the server for a converted one, from this position. */
    val onFallback: (positionMs: Long) -> Unit,
    /** Intro, recap and credits of the title, when the server knows them. */
    val loadSegments: suspend () -> List<Segment>,
    /** The chapters of the title, when the file has them. */
    val loadChapters: suspend () -> List<Chapter>,
    /** The small pictures for the seek bar, when the server has made them; asked for once, when the controls first show. */
    val loadTrickplay: suspend () -> TrickplayPictures?,
    /** The title played to its end. */
    val onEnded: () -> Unit,
    /** The "Next episode" button, shown in the last stretch of an episode. */
    val onNextEpisode: () -> Unit,
    val onExit: () -> Unit,
    /** The video failed for good (the converted stream broke and retrying did not help): say so, and leave. */
    val onFailed: (started: Boolean) -> Unit = { onExit() },
    /** A live channel: change to the one before (-1) or after (+1) this one. */
    val onChannelStep: (Int) -> Unit = {},
    /** A live channel: the names of the channels before and after it, for the hint that says what up and down do. */
    val liveNeighbours: () -> Pair<String, String>? = { null },
    /** "Search online…" in the subtitle menu: look for subtitles on the server's plugin, from this position. */
    val onSearchSubtitles: (positionMs: Long) -> Unit = {},
    /** The second line of subtitles: the track it starts with, the lines of a track, and the viewer's pick (null: none). */
    val secondSubtitleStart: () -> app.jellyflix.tv.data.Track? = { null },
    val loadSecondSubtitle: suspend (trackIndex: Int) -> List<app.jellyflix.tv.data.SubtitleCue> = { emptyList() },
    val onSecondSubtitle: (app.jellyflix.tv.data.Track?) -> Unit = {},
    /** The seasons of the series (an episode), and the episodes of one of them: the list that changes episode. */
    val loadSeasons: suspend () -> List<MediaItem> = { emptyList() },
    val loadEpisodes: suspend (seasonId: java.util.UUID) -> List<MediaItem> = { emptyList() },
    /** An episode was picked from that list. */
    val onPlayEpisode: (MediaItem) -> Unit = {},
    /** The sleep timer now set (null: off), and how to change it. */
    val sleepTimer: app.jellyflix.tv.data.SleepTimer? = null,
    val onSleep: (app.jellyflix.tv.data.SleepTimer?) -> Unit = {},
    /** Present when the video is a program of a retro TV channel: the channel's own controls, guide and on-screen graphics are added. */
    val channel: ChannelUi? = null,
    /** Set while this TV watches together with a group. */
    val group: GroupControl? = null,
    /** The video opens paused: the group starts it together once everyone is ready. */
    val startPaused: Boolean = false,
)

/**
 * Full-screen video with our own controls. With the controls hidden the remote works like a TV remote: OK pauses,
 * left and right skip, up and down show the controls. With them shown, the D-pad moves between the buttons.
 */
@Composable
fun PlayerScreen(
    plan: PlaybackPlan,
    accessToken: String,
    settings: TvSettings,
    insetX: Dp,
    insetY: Dp,
    firstWait: FirstWait,
    commands: Flow<PlayerCommand>,
    actions: PlayerActions,
) {
    val context = LocalContext.current
    val player = remember(plan) {
        val http = authorizedHttp(plan.url, accessToken)
        val item = PlayerMediaItem.Builder().setUri(plan.url).apply {
            plan.subtitleUrl?.let { url ->
                setSubtitleConfigurations(
                    listOf(
                        PlayerMediaItem.SubtitleConfiguration.Builder(Uri.parse(url))
                            .setMimeType(if (plan.subtitleStyled) MimeTypes.TEXT_SSA else MimeTypes.TEXT_VTT)
                            .setLanguage(plan.subtitleLanguage)
                            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
                            .build(),
                    ),
                )
            }
        }.build()
        // Start sooner than the defaults (a home network is fast) while still keeping a minute ahead for big files.
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(30_000, 60_000, 1_500, 3_000)
            .build()
        ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(context).setDataSourceFactory(http))
            .setLoadControl(loadControl)
            // A video takes the audio away from the music (which pauses), and pauses itself if the sound output is unplugged.
            .setAudioAttributes(
                AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                // "Seamless only" lets the player ask the screen for the video's rate when that does not blink; "Off" never asks.
                setVideoChangeFrameRateStrategy(
                    if (settings.frameRate == FrameRateMode.Off) C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_OFF else C.VIDEO_CHANGE_FRAME_RATE_STRATEGY_ONLY_IF_SEAMLESS,
                )
                // Subtitles are chosen in our own menu: show only the file we attached, never one embedded in the video.
                trackSelectionParameters = trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, plan.subtitleUrl == null)
                    .build()
                // A converted stream is a full-length playlist too: the server converts from wherever we seek to.
                setMediaItem(item, plan.startMs)
                prepare()
                playWhenReady = !actions.startPaused
            }
    }

    // A second line of subtitles, drawn by the app over the picture (the player draws only one text track). A styled (.ass) first track
    // already carries its own look and places, so there is no second line with it.
    val secondAllowed = !plan.subtitleStyled
    var second by remember(plan) { mutableStateOf(if (secondAllowed) actions.secondSubtitleStart() else null) }
    var secondCues by remember(plan) { mutableStateOf<List<app.jellyflix.tv.data.SubtitleCue>>(emptyList()) }
    LaunchedEffect(second?.index) { secondCues = second?.let { actions.loadSecondSubtitle(it.index) } ?: emptyList() }
    var secondText by remember(plan) { mutableStateOf<String?>(null) }
    LaunchedEffect(secondCues) {
        secondText = null
        while (secondCues.isNotEmpty()) {
            secondText = app.jellyflix.tv.data.subtitleAt(secondCues, player.currentPosition)
            delay(150)
        }
    }

    val density = LocalDensity.current
    val insetXPx = with(density) { insetX.roundToPx() }
    val insetYPx = with(density) { insetY.roundToPx() }
    var controlsVisible by remember { mutableStateOf(false) }
    // Which side panel is open: audio and subtitles, chapters, or the episodes.
    var panel by remember { mutableStateOf(Panel.None) }
    val panelOpen = panel != Panel.None
    var showInfo by remember { mutableStateOf(false) }
    // The video's frame rate: what the server said, then what the player found in the stream.
    var fps by remember { mutableStateOf(plan.info.fps) }
    MatchDisplayRate(settings.frameRate, fps)
    var playing by remember { mutableStateOf(true) }
    var buffering by remember { mutableStateOf(true) }
    var position by remember { mutableLongStateOf(plan.startMs) }
    var duration by remember { mutableLongStateOf(0L) }
    var interaction by remember { mutableLongStateOf(0L) }
    val root = remember { FocusRequester() }
    val playPause = remember { FocusRequester() }
    val skipFocus = remember { FocusRequester() }
    val joinFocus = remember { FocusRequester() }
    // A retro TV channel: what it is showing for a moment (now and next, and the offer to start over when the viewer joined late).
    val channel = actions.channel
    val osd = channel?.view?.osd
    var osdShown by remember { mutableStateOf(osd != null) }
    LaunchedEffect(osd?.key) {
        if (osd != null) {
            osdShown = true
            delay(if (osd.joinedMinute != null) 10_000L else 6_000L)
            osdShown = false
        }
    }
    // The channel being changed to: its name is on the screen from the press, long before its picture.
    val tuning = channel?.tuning?.invoke()
    val bannerShown = !controlsVisible && !panelOpen && (tuning != null || (osdShown && osd != null))
    val joinShown = osdShown && tuning == null && osd?.joinedMinute != null
    // Up and down change channel on a live channel and on a retro TV channel.
    val zap: ((Int) -> Unit)? = when {
        plan.liveStreamId != null -> actions.onChannelStep
        channel != null -> channel.onStep
        else -> null
    }
    var segments by remember { mutableStateOf<List<Segment>>(emptyList()) }
    LaunchedEffect(plan.item.id) { segments = actions.loadSegments() }
    var chapters by remember { mutableStateOf<List<Chapter>>(emptyList()) }
    LaunchedEffect(plan.item.id) { chapters = actions.loadChapters() }
    val currentChapter by remember { derivedStateOf { chapters.lastOrNull { it.startMs <= position } } }
    // Pictures on the seek bar: nothing is asked of the server until the bar first shows, and only the sheet being looked at is fetched.
    var pictures by remember { mutableStateOf<TrickplayPictures?>(null) }
    var picturesAsked by remember { mutableStateOf(false) }
    var picture by remember { mutableStateOf<ImageBitmap?>(null) }
    val pictureIndex by remember { derivedStateOf { pictures?.indexAt(position) } }
    // The stretch the playhead is in (the last second of it does not count, so a skip does not re-trigger).
    // Read through derivedStateOf: the clock ticks twice a second, but this only changes when a stretch starts or ends.
    // A kind set to "do nothing" in Settings is never active: no button, no skipping.
    val activeSegment by remember {
        derivedStateOf {
            segments.firstOrNull { position >= it.startMs - 250 && position < it.endMs - 1000 && settings.skipFor(it.kind) != SkipAction.Off }
        }
    }
    val active = activeSegment
    // Only a kind set to "ask" draws the button; one set to "skip" is gone in half a second.
    val askActive = active?.takeIf { settings.skipFor(it.kind) == SkipAction.Ask }
    // The last stretch of an episode (when the server has no credits marker) offers the next one.
    val nearEnd by remember { derivedStateOf { plan.item.isEpisodeLike() && duration > 0 && duration - position in 0L..NEXT_EPISODE_MS } }
    val nextShown = nearEnd && askActive == null

    fun now() = player.currentPosition

    // Watching together: the viewer's own pause, play and seek are asked of the group, which then tells every player (this one too).
    val groupNow by rememberUpdatedState(actions.group)
    fun userSeekTo(ms: Long) {
        val g = groupNow
        if (g != null) g.seek(ms.coerceAtLeast(0)) else player.seekTo(ms)
    }
    fun userToggle() {
        val g = groupNow
        when {
            g != null -> if (player.isPlaying) g.pause() else g.unpause()
            player.isPlaying -> player.pause()
            else -> player.play()
        }
    }
    fun poke() {
        interaction = System.nanoTime()
    }
    fun showControls() {
        controlsVisible = true
        poke()
    }
    /** The chapter after the playhead, or before the one it is in (a press shortly after a chapter began goes to the one before). */
    fun jumpChapter(forward: Boolean) {
        if (chapters.isEmpty()) return
        val here = player.currentPosition
        val target = if (forward) chapters.firstOrNull { it.startMs > here + 1_000 }
        else chapters.lastOrNull { it.startMs < here - 3_000 } ?: chapters.first()
        if (target != null) {
            userSeekTo(target.startMs)
            showControls()
        }
    }
    fun seekBy(deltaMs: Long) {
        userSeekTo((player.currentPosition + deltaMs).coerceAtLeast(0))
        showControls()
    }

    // Failed tries since the picture last played, and the signal to try again (after a short wait, cancelled if the screen goes).
    var retries by remember(player) { mutableStateOf(0) }
    var retryTick by remember(player) { mutableStateOf(0) }
    LaunchedEffect(retryTick) {
        if (retryTick > 0) {
            delay(RETRY_AFTER_MS)
            player.prepare()
        }
    }

    DisposableEffect(player) {
        var audioApplied = false
        val listener = object : Player.Listener {
            /**
             * A file played as it is carries all its audio tracks and the player would pick one on its own, so choose the
             * one the menu shows. (A converted stream already holds only the chosen one.)
             */
            override fun onTracksChanged(tracks: Tracks) {
                if (plan.transcoding || audioApplied) return
                val position = plan.audioTracks.indexOfFirst { it.index == plan.audioIndex }
                val group = tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }.getOrNull(position) ?: return
                audioApplied = true
                // This TV cannot decode that audio (for example Dolby on a box without the licence): let the server convert it.
                if (!group.isTrackSupported(0)) {
                    actions.onFallback(now())
                    return
                }
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                    .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, 0))
                    .build()
            }

            override fun onVideoSizeChanged(size: androidx.media3.common.VideoSize) {
                // The server did not say how fast the picture runs: take it from the stream.
                if (fps == null) fps = player.videoFormat?.frameRate?.takeIf { it > 0f }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                playing = isPlaying
                if (isPlaying) {
                    retries = 0
                    firstWait.over = true
                }
            }

            override fun onPlaybackStateChanged(state: Int) {
                buffering = state == Player.STATE_BUFFERING || state == Player.STATE_IDLE
                groupNow?.let { g ->
                    if (state == Player.STATE_BUFFERING) g.buffering(player.currentPosition, player.playWhenReady)
                    if (state == Player.STATE_READY) g.ready(player.currentPosition, player.playWhenReady)
                }
                if (state == Player.STATE_READY && duration == 0L) actions.onStart(now())
                if (state == Player.STATE_ENDED) actions.onEnded()
            }

            override fun onPlayerError(error: PlaybackException) {
                app.jellyflix.tv.data.ErrorLog.record("player", error)
                if (!plan.transcoding) {
                    actions.onFallback(now())
                } else if (retries < if (firstWait.over) MAX_RETRIES else 1) {
                    // A converted stream that breaks (a Wi-Fi hiccup) is asked for again, from where it was, before giving up.
                    retries += 1
                    retryTick += 1
                } else {
                    actions.onFailed(firstWait.over)
                }
            }
        }
        player.addListener(listener)
        // The system knows a video is playing: voice commands, Bluetooth and HDMI-CEC remotes and the "Now playing" card reach it.
        val mediaSession = MediaSession.Builder(context, player).setId("jellyflix-video").build()
        onDispose {
            player.removeListener(listener)
            actions.onStopped(player.currentPosition)
            mediaSession.release()
            player.release()
        }
    }

    // Home, another app or the TV going to sleep stop the activity but leave this screen composed: without this the picture would play on
    // unseen (the sound over the launcher, the next episode chained and marked as watched). It is paused and the server told where it was;
    // it is not resumed by itself, the viewer presses play.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (player.playWhenReady) player.pause()
        actions.onProgress(player.currentPosition, true)
    }

    // Watching together: a few percent faster or slower catches up a small drift without a visible jump; a big one is jumped over.
    LaunchedEffect(player) {
        var eased = false
        while (true) {
            delay(2_000)
            // Outside a group the speed is nobody's business but the viewer's (only a speed this loop set is put back).
            val group = groupNow
            val expected = group?.expectedPositionMs()
            if (group == null || expected == null || !player.isPlaying) {
                if (eased) {
                    player.setPlaybackSpeed(1f)
                    eased = false
                }
                continue
            }
            val fix = driftFix(expected, player.currentPosition)
            if (fix == DriftFix.Seek) player.seekTo(expected)
            val speed = speedFor(fix)
            if (player.playbackParameters.speed != speed) player.setPlaybackSpeed(speed)
            eased = speed != 1f
        }
    }

    // What another Jellyfin app asks of this video ("Play on the TV" from the web: pause, resume, seek, stop, next).
    LaunchedEffect(player) {
        commands.collect { command ->
            when (command) {
                PlayerCommand.Pause -> player.pause()
                PlayerCommand.Resume -> player.play()
                PlayerCommand.Toggle -> if (player.isPlaying) player.pause() else player.play()
                PlayerCommand.Stop -> actions.onExit()
                PlayerCommand.Next -> actions.onNextEpisode()
                is PlayerCommand.SeekTo -> player.seekTo(command.ms.coerceAtLeast(0))
                is PlayerCommand.SeekBy -> player.seekTo((player.currentPosition + command.ms).coerceAtLeast(0))
            }
            showControls()
        }
    }

    // Keep the clock and the server in step.
    LaunchedEffect(player) {
        var sinceReport = 0L
        while (true) {
            delay(500)
            position = player.currentPosition
            duration = if (player.duration > 0) player.duration else duration
            sinceReport += 500
            channel?.onTick?.invoke(position, duration)
            if (sinceReport >= REPORT_EVERY_MS) {
                sinceReport = 0
                actions.onProgress(position, !player.isPlaying)
            }
        }
    }
    LaunchedEffect(controlsVisible) {
        if (controlsVisible && !picturesAsked) {
            picturesAsked = true
            pictures = actions.loadTrickplay()
        }
    }
    LaunchedEffect(pictures, pictureIndex, controlsVisible) {
        val source = pictures ?: return@LaunchedEffect
        if (controlsVisible) picture = source.pictureAt(position)?.asImageBitmap()
    }
    LaunchedEffect(controlsVisible, interaction, playing, panelOpen) {
        if (controlsVisible && playing && !panelOpen) {
            delay(HIDE_AFTER_MS)
            controlsVisible = false
        }
    }
    LaunchedEffect(Unit) { root.requestFocusSoon() }
    LaunchedEffect(active?.startMs, active?.kind) {
        val segment = active ?: return@LaunchedEffect
        if (settings.skipFor(segment.kind) == SkipAction.Auto) {
            delay(500)
            userSeekTo(segment.endMs)
        }
    }
    LaunchedEffect(controlsVisible, panelOpen, askActive?.startMs, nextShown, joinShown) {
        when {
            controlsVisible && !panelOpen -> playPause.requestFocusSoon()
            !controlsVisible && !panelOpen && joinShown && askActive == null && !nextShown -> joinFocus.requestFocusSoon()
            !controlsVisible && !panelOpen && (askActive != null || nextShown) -> skipFocus.requestFocusSoon()
            !controlsVisible && !panelOpen -> root.requestFocusSoon()
        }
    }

    fun goBack() {
        when {
            panelOpen -> panel = Panel.None
            showInfo -> showInfo = false
            controlsVisible -> controlsVisible = false
            else -> actions.onExit()
        }
    }
    BackHandler { goBack() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .focusRequester(root)
            .focusable()
            .onPreviewKeyEvent { event ->
                if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                // Taken here and not left to the BackHandler: with the remote on a button, Compose spends a first Back on moving the focus
                // out to this box, and the viewer would have to press it twice.
                if (event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_BACK) {
                    if (event.nativeKeyEvent.repeatCount == 0) goBack()
                    return@onPreviewKeyEvent true
                }
                poke()
                // These work with or without the controls: chapters on the remote's next and previous keys, Info on its own key.
                when (event.nativeKeyEvent.keyCode) {
                    KeyEvent.KEYCODE_MEDIA_NEXT -> if (chapters.isNotEmpty()) { jumpChapter(true); return@onPreviewKeyEvent true }
                    KeyEvent.KEYCODE_MEDIA_PREVIOUS -> if (chapters.isNotEmpty()) { jumpChapter(false); return@onPreviewKeyEvent true }
                    KeyEvent.KEYCODE_INFO -> { showInfo = !showInfo; return@onPreviewKeyEvent true }
                }
                if (controlsVisible || panelOpen) return@onPreviewKeyEvent false
                when (event.nativeKeyEvent.keyCode) {
                    // With a "Skip" button on screen, OK presses it.
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                        if (active != null || nextShown || joinShown) return@onPreviewKeyEvent false
                        // OK on a live channel only shows the controls (pausing live TV by accident leaves the picture behind); the Pause button pauses.
                        if (plan.liveStreamId == null) {
                            userToggle()
                        }
                        showControls()
                        true
                    }
                    KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> {
                        userToggle()
                        showControls()
                        true
                    }
                    // A live channel cannot be skipped through; up and down (or the remote's channel keys) change channel.
                    KeyEvent.KEYCODE_CHANNEL_UP -> { zap?.invoke(1); zap != null }
                    KeyEvent.KEYCODE_CHANNEL_DOWN -> { zap?.invoke(-1); zap != null }
                    KeyEvent.KEYCODE_DPAD_UP -> { if (zap != null) zap(-1) else showControls(); true }
                    KeyEvent.KEYCODE_DPAD_DOWN -> { if (zap != null) zap(1) else showControls(); true }
                    KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_MEDIA_REWIND, KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> {
                        if (plan.liveStreamId != null) showControls()
                        else {
                            // Holding the key skips in bigger and bigger steps, so a long film is crossed in a few seconds.
                            val forward = event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT || event.nativeKeyEvent.keyCode == KeyEvent.KEYCODE_MEDIA_FAST_FORWARD
                            seekBy((if (forward) 1 else -1) * seekStep(event.nativeKeyEvent.repeatCount))
                        }
                        true
                    }
                    KeyEvent.KEYCODE_MENU -> { showControls(); true }
                    else -> false
                }
            },
    ) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                PlayerView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    useController = false
                    isFocusable = false
                    this.player = player
                }
            },
            update = {
                it.player = player
                it.applySubtitleStyle(settings, insetXPx, insetYPx, plan.subtitleStyled)
            },
        )

        if (channel != null) AnimatedVisibility(bannerShown, enter = fadeIn(motion(Motion.Fast)), exit = fadeOut(motion(Motion.Slow)), modifier = Modifier.align(Alignment.TopCenter)) {
            val to = tuning
            // The button would be left without the remote while the banner fades: the offer goes first.
            if (to != null) ChannelBanner(to.number, to.name, to.color, to.now, to.next, null, {}, joinFocus)
            else ChannelBanner(
                channel.view.number, channel.view.name, channel.view.color, osd?.now ?: channel.view.current, osd?.next ?: channel.view.upNext,
                osd?.joinedMinute, onStartOver = { osdShown = false; channel.onStartOver() }, joinFocus = joinFocus,
            )
        }

        // Everything the viewer presses sits inside the screen margin, in case the TV cuts the edges off.
        Box(Modifier.fillMaxSize().padding(horizontal = insetX, vertical = insetY)) {
        // Starting a stream, or waiting for data after a seek: say so instead of leaving a black screen.
        if (buffering) {
            var slow by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                val waited = if (firstWait.over) 0 else SystemClock.elapsedRealtime() - firstWait.since
                delay(SLOW_START_MS - waited)
                slow = true
                delay(GIVE_UP_MS - maxOf(waited, SLOW_START_MS))
                if (!firstWait.over) actions.onFailed(false)
            }
            // A quiet white ring with the title under it, so the wait says what it is waiting for.
            Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                androidx.compose.material3.CircularProgressIndicator(
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.15f),
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(44.dp),
                )
                if (!controlsVisible && !bannerShown) Text(plan.item.title, fontSize = TypeSize.Body, color = Palette.TextSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (slow && !controlsVisible) {
                    Text(
                        stringResource(R.string.player_slow),
                        fontSize = TypeSize.Small,
                        color = Palette.TextDim,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                }
            }
        }
        if ((askActive != null || nextShown) && !panelOpen) {
            TvButton(
                stringResource(
                    when (askActive?.kind) {
                        SegmentKind.Intro -> R.string.skip_intro
                        SegmentKind.Recap -> R.string.skip_recap
                        SegmentKind.Outro -> R.string.skip_credits
                        SegmentKind.Preview -> R.string.skip_preview
                        null -> R.string.next_episode
                    },
                ),
                onClick = { if (askActive != null) { userSeekTo(askActive.endMs); poke() } else actions.onNextEpisode() },
                icon = R.drawable.ic_skip_next,
                size = ButtonSize.Large,
                style = ButtonStyle.Primary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 48.dp, bottom = if (controlsVisible) 150.dp else 48.dp)
                    .focusRequester(skipFocus),
            )
        }
        secondText?.takeIf { !panelOpen }?.let { line ->
            Text(
                line,
                fontSize = TypeSize.Headline, letterSpacing = TightTracking,
                color = Color(settings.subtitleColor.argb),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
                    .fillMaxWidth(0.8f)
                    .background(if (settings.subtitleBackground == SubtitleBackground.Box) Palette.ScrimStrong else Palette.Scrim, Corners.Small)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
            )
        }
        if (channel != null && !panelOpen && !bannerShown) {
            // The number of the channel in a corner, like the logo of a television channel.
            Text(
                channel.view.number.toString(),
                fontSize = TypeSize.Headline, letterSpacing = TightTracking,
                fontWeight = FontWeight.Black,
                color = Color.White.copy(alpha = 0.6f),
                modifier = Modifier.align(Alignment.TopEnd).padding(end = 48.dp, top = 28.dp),
            )
        }
        if (controlsVisible && !panelOpen) {
            Controls(
                channel = channel,
                onGuide = { panel = Panel.Guide },
                plan = plan,
                position = { position },
                duration = duration,
                playing = playing,
                playPause = playPause,
                onTogglePlay = {
                    userToggle()
                    poke()
                },
                onBack = { seekBy(-SEEK_MS) },
                onForward = { seekBy(SEEK_MS) },
                onTracks = { panel = Panel.Tracks },
                chapters = chapters,
                currentChapter = currentChapter,
                onChapters = { panel = Panel.Chapters },
                onSleep = { panel = Panel.Sleep },
                onEpisodes = if (plan.item.isEpisodeLike() && plan.item.seriesId != null) ({ panel = Panel.Episodes }) else null,
                showInfo = showInfo,
                onInfo = { showInfo = !showInfo },
                picture = picture,
                pictureRatio = pictures?.info?.let { it.height.toFloat() / it.width } ?: (9f / 16f),
            )
        }
        if (controlsVisible && !panelOpen && plan.liveStreamId != null) {
            actions.liveNeighbours()?.let { (before, after) ->
                Text(
                    stringResource(R.string.live_neighbours, before, after),
                    fontSize = TypeSize.Body,
                    color = Palette.TextDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.TopEnd).padding(end = 48.dp, top = 32.dp).fillMaxWidth(0.5f),
                    textAlign = TextAlign.End,
                )
            }
        }
        groupNow?.let { g ->
            if (!panelOpen) {
                Text(
                    stringResource(R.string.together_badge, g.groupName, g.people),
                    fontSize = TypeSize.Small,
                    color = Color.White,
                    modifier = Modifier.align(Alignment.TopEnd).padding(end = 48.dp, top = 24.dp).background(Palette.Scrim, Corners.Small).padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }
        if (showInfo && !panelOpen) {
            InfoOverlay(plan, player, tick = position, modifier = Modifier.align(Alignment.TopStart).padding(start = 48.dp, top = 32.dp))
        }
        when (panel) {
            Panel.Tracks -> TracksPanel(
                plan = plan,
                onChoose = { audio, subtitle ->
                    panel = Panel.None
                    controlsVisible = false
                    actions.onChangeTracks(audio, subtitle, now())
                },
                onSearch = {
                    panel = Panel.None
                    controlsVisible = false
                    actions.onSearchSubtitles(now())
                },
                second = second,
                secondAllowed = secondAllowed,
                onSecond = {
                    second = it
                    actions.onSecondSubtitle(it)
                    panel = Panel.None
                    controlsVisible = false
                },
            )
            Panel.Chapters -> ChaptersPanel(
                chapters = chapters,
                current = currentChapter,
                onChoose = { chapter ->
                    panel = Panel.None
                    controlsVisible = false
                    userSeekTo(chapter.startMs)
                },
            )
            Panel.Episodes -> EpisodesPanel(
                current = plan.item,
                loadSeasons = actions.loadSeasons,
                loadEpisodes = actions.loadEpisodes,
                onChoose = { episode ->
                    panel = Panel.None
                    controlsVisible = false
                    if (episode.id != plan.item.id) actions.onPlayEpisode(episode)
                },
            )
            Panel.Guide -> if (channel != null) ChannelGuidePanel(
                channel = channel,
                onPick = { program ->
                    panel = Panel.None
                    controlsVisible = false
                    channel.onPick(program)
                },
                onAll = channel.onAllChannels,
            )
            Panel.Sleep -> SleepPanel(
                current = actions.sleepTimer,
                onChoose = { timer ->
                    panel = Panel.None
                    controlsVisible = false
                    actions.onSleep(timer)
                },
            )
            Panel.None -> Unit
        }
        }
    }
}

private enum class Panel { None, Tracks, Chapters, Episodes, Guide, Sleep }

/** The time labels on both sides of the seek bar have one width, so a picture above the bar lines up with it. */
private val TIME_LABEL_WIDTH = 64.dp
private val BAR_GAP = 14.dp

@Composable
private fun Controls(
    channel: ChannelUi?,
    onGuide: () -> Unit,
    plan: PlaybackPlan,
    position: () -> Long,
    duration: Long,
    playing: Boolean,
    playPause: FocusRequester,
    onTogglePlay: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onTracks: () -> Unit,
    chapters: List<Chapter>,
    currentChapter: Chapter?,
    onChapters: () -> Unit,
    onSleep: () -> Unit,
    /** Present for an episode: opens the list of the series' seasons and episodes. */
    onEpisodes: (() -> Unit)?,
    showInfo: Boolean,
    onInfo: () -> Unit,
    picture: ImageBitmap?,
    pictureRatio: Float,
) {
    // Only the controls follow the clock; the rest of the screen is not redrawn twice a second.
    val position = position()
    Box(Modifier.fillMaxSize()) {
        // No panel: the picture darkens towards the bottom, and the words and buttons sit straight on it.
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.55f).background(
                Brush.verticalGradient(0f to Color.Transparent, 0.45f to Color.Black.copy(alpha = 0.6f), 1f to Color.Black.copy(alpha = 0.92f)),
            ),
        )
        Column(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 64.dp, end = 64.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (channel != null) {
                ChannelInfo(channel, position)
            } else {
                // A channel is named without the quality and notes playlists put in its name; those go beneath.
                val channelName = remember(plan.item.id) { if (plan.item.isChannel) splitChannelName(plan.item.title) else null }
                Text(channelName?.title ?: plan.item.title, fontSize = TypeSize.Headline, fontWeight = FontWeight.SemiBold, letterSpacing = TightTracking, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                // One quiet line under the title: the episode, the chapter, the notes a playlist puts in a channel's name.
                val under = listOfNotNull(
                    plan.item.subtitle?.takeIf { plan.item.isEpisodeLike() },
                    currentChapter?.let { chapterName(chapters.indexOf(it), it) },
                ) + (channelName?.tags ?: emptyList())
                if (under.isNotEmpty()) Text(under.joinToString(" · "), fontSize = TypeSize.Body, color = Palette.TextSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (plan.transcoding) Text(stringResource(R.string.player_converting), fontSize = TypeSize.Small, color = Palette.TextDim)

            // Where the playhead is, pictured: on the same line as the bar (the time labels have a fixed width on both sides).
            if (picture != null) {
                val pictureWidth = 200.dp
                Row(Modifier.fillMaxWidth().height(pictureWidth * pictureRatio)) {
                    Spacer(Modifier.width(TIME_LABEL_WIDTH + BAR_GAP))
                    BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
                        val fraction = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
                        val x = (maxWidth * fraction - pictureWidth / 2).coerceIn(0.dp, (maxWidth - pictureWidth).coerceAtLeast(0.dp))
                        Image(
                            bitmap = picture,
                            contentDescription = null,
                            modifier = Modifier
                                .offset(x = x)
                                .width(pictureWidth)
                                .fillMaxHeight()
                                .clip(Corners.Small)
                                .border(2.dp, Color.White, Corners.Small),
                        )
                    }
                    Spacer(Modifier.width(TIME_LABEL_WIDTH + BAR_GAP))
                }
            }
            if (plan.liveStreamId != null) {
                // A live channel has no length: say so instead of a bar.
                LiveTag()
            } else Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(BAR_GAP)) {
                val tabular = TextStyle(fontFeatureSettings = "tnum")
                Text(formatTime(position), style = tabular, fontSize = TypeSize.Small, color = Color.White, modifier = Modifier.width(TIME_LABEL_WIDTH))
                val fraction = if (duration > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else 0f
                Box(Modifier.weight(1f).height(16.dp), contentAlignment = Alignment.CenterStart) {
                    // The bar: what is left in a faint white, what was played in the accent, a thin gap at every chapter.
                    Box(
                        Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color.White.copy(alpha = 0.22f)).drawBehind {
                            drawRect(Palette.Accent, size = Size(size.width * fraction, size.height))
                            if (duration > 0) chapters.drop(1).forEach {
                                val x = size.width * (it.startMs.toFloat() / duration).coerceIn(0f, 1f)
                                drawRect(Color.Black.copy(alpha = 0.7f), Offset(x - 2f, 0f), Size(4f, size.height))
                            }
                        },
                    )
                    // The playhead.
                    BoxWithConstraints(Modifier.fillMaxWidth()) {
                        Box(
                            Modifier
                                .offset(x = (maxWidth * fraction - 7.dp).coerceIn(0.dp, (maxWidth - 14.dp).coerceAtLeast(0.dp)))
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                        )
                    }
                }
                Text(formatTime(duration), style = tabular, fontSize = TypeSize.Small, color = Palette.TextSoft, textAlign = TextAlign.End, modifier = Modifier.width(TIME_LABEL_WIDTH))
            }
            // The transport on the left (back, play, forward), the rest on the right, all round buttons; the name of the one the remote is on
            // shows under it.
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                val live = plan.liveStreamId != null
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (channel != null) ActionIcon(R.drawable.ic_skip_previous, stringResource(R.string.modules_player_previous), channel.onPrevious)
                    if (channel != null) ActionIcon(R.drawable.ic_replay, stringResource(R.string.modules_player_start_over), channel.onStartOver)
                    if (channel == null && !live) ActionIcon(R.drawable.ic_replay, stringResource(R.string.player_back_10), onBack, badge = "10")
                    ActionIcon(
                        if (playing) R.drawable.ic_pause else R.drawable.ic_play,
                        stringResource(if (playing) R.string.player_pause else R.string.player_play),
                        onTogglePlay,
                        primary = true,
                        diameter = 60.dp,
                        modifier = Modifier.focusRequester(playPause),
                    )
                    if (channel == null && !live) ActionIcon(R.drawable.ic_replay, stringResource(R.string.player_forward_10), onForward, badge = "10", mirrored = true)
                    if (channel != null) {
                        ActionIcon(R.drawable.ic_skip_next, stringResource(R.string.modules_player_next), channel.onNext)
                        // Pressed, it goes away with its reason: the remote goes back to the play button first.
                        if (!isLive(channel.behindSeconds(position))) ActionIcon(
                            R.drawable.ic_live, stringResource(R.string.modules_player_go_live), { playPause.requestFocus(); channel.onLive() },
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    if (channel != null) {
                        ActionIcon(R.drawable.ic_chevron_down, stringResource(R.string.modules_player_channel_down), { channel.onStep(-1) })
                        ActionIcon(R.drawable.ic_chevron_up, stringResource(R.string.modules_player_channel_up), { channel.onStep(1) })
                        ActionIcon(R.drawable.ic_guide, stringResource(R.string.modules_player_guide), onGuide)
                    }
                    ActionIcon(R.drawable.ic_subtitles, stringResource(R.string.player_audio_subtitles), onTracks)
                    if (chapters.size > 1) ActionIcon(R.drawable.ic_chapters, stringResource(R.string.player_chapters), onChapters)
                    if (channel == null && !live) ActionIcon(R.drawable.ic_timer, stringResource(R.string.player_sleep), onSleep)
                    if (channel == null && onEpisodes != null) ActionIcon(R.drawable.ic_episodes, stringResource(R.string.player_episodes), onEpisodes)
                    ActionIcon(R.drawable.ic_info, stringResource(R.string.player_info), onInfo, on = showInfo)
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

private fun app.jellyflix.tv.data.MediaItem.isEpisodeLike() =
    kind == org.jellyfin.sdk.model.api.BaseItemKind.EPISODE
