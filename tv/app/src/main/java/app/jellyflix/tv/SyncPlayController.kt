package app.jellyflix.tv

import android.os.SystemClock
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.jellyflix.tv.data.ClockReading
import app.jellyflix.tv.data.JellyfinRepository
import app.jellyflix.tv.data.Session
import app.jellyflix.tv.data.SyncAction
import app.jellyflix.tv.data.SyncEvent
import app.jellyflix.tv.data.SyncGroup
import app.jellyflix.tv.data.SyncState
import app.jellyflix.tv.data.after
import app.jellyflix.tv.data.expectedPosition
import app.jellyflix.tv.data.localToServerMs
import app.jellyflix.tv.data.planCommand
import app.jellyflix.tv.ui.GroupControl
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.withContext

private const val TAG = "SyncPlay"
private const val PING_EVERY_MS = 5_000L

/**
 * Watching together: this TV in a group of the server's own SyncPlay, with the browsers and TVs of the people it is shared with. It keeps the
 * group (see [SyncState]), measures the server's clock, turns what the group says into what the player does, and tells the group what happens
 * to this TV. The rules (what a command means, how far a player may drift) are in `data/SyncPlay.kt`; the video itself is in the player.
 *
 * Like [LiveTvController] it is given only what it needs: the session, a way to launch work, the player's command channel and a way to open a title.
 */
class SyncPlayController(
    private val launch: (suspend CoroutineScope.() -> Unit) -> Job,
    private val repo: JellyfinRepository,
    private val session: () -> Session?,
    private val commands: MutableSharedFlow<PlayerCommand>,
    /** Opens a title in the player, paused, at [startMs]: the group starts it together once everyone is ready. */
    private val openTitle: (itemId: UUID, startMs: Long) -> Unit,
    /** Whether the player is on screen. */
    private val playerOpen: () -> Boolean,
    private val fail: (Exception) -> Unit,
) {
    /** The group this TV is in, and what it is watching. */
    var state by mutableStateOf(SyncState())
        private set

    /** A short note about what the server refused, as a string resource, or null. */
    var problem by mutableStateOf<Int?>(null)
        private set

    private var clock = ClockReading(0, 0)
    private var listening: Job? = null
    private var pinging: Job? = null
    private var starting: Job? = null

    // Where the group is: it was at [startedPositionMs] when this TV's clock read [startedAtMs]; null while the group is paused.
    private var startedPositionMs = 0L
    private var startedAtMs = 0L
    private var groupPlaying = false

    val inGroup: Boolean get() = state.group != null

    /** Starts listening to the group's messages (once the account is open). */
    fun start() {
        val s = session() ?: return
        listening?.cancel()
        listening = launch {
            repo.syncPlay.events(s).collect { handle(s, it) }
        }
    }

    /** Stops listening and forgets the group (the account is going away). */
    fun stop() {
        listening?.cancel()
        pinging?.cancel()
        starting?.cancel()
        state = SyncState()
        groupPlaying = false
    }

    private fun handle(s: Session, event: SyncEvent) {
        val before = state
        state = state.after(event)
        when (event) {
            is SyncEvent.Joined -> {
                problem = null
                measureClock(s)
                startPinging(s)
            }
            SyncEvent.Left -> {
                pinging?.cancel()
                groupPlaying = false
            }
            is SyncEvent.Problem -> {
                if (state.group == null) {
                    pinging?.cancel()
                    groupPlaying = false
                }
                problem = when (event.problem) {
                    app.jellyflix.tv.data.SyncProblem.LibraryDenied -> R.string.together_denied
                    else -> R.string.together_gone
                }
            }
            is SyncEvent.QueueChanged -> {
                // The group has a new title (or this TV just joined one that is already on): open it, paused, and say when it is ready.
                val item = event.queue.currentItem
                if (item != null && (before.queue?.currentPlaylistItem != event.queue.currentPlaylistItem || !playerOpen())) {
                    groupPlaying = false
                    openTitle(item, event.queue.startMs)
                }
            }
            is SyncEvent.Command -> run(s, planCommand(event.command, System.currentTimeMillis(), clock.offsetMs))
            else -> Unit
        }
    }

    private fun run(s: Session, action: SyncAction) {
        starting?.cancel()
        when (action) {
            is SyncAction.Pause -> {
                groupPlaying = false
                commands.tryEmit(PlayerCommand.SeekTo(action.positionMs))
                commands.tryEmit(PlayerCommand.Pause)
            }
            is SyncAction.Seek -> {
                // The group moved: carry on from there, with the same play or pause state as before.
                if (groupPlaying) {
                    startedPositionMs = action.positionMs
                    startedAtMs = SystemClock.elapsedRealtime()
                }
                commands.tryEmit(PlayerCommand.SeekTo(action.positionMs))
            }
            SyncAction.Stop -> {
                groupPlaying = false
                commands.tryEmit(PlayerCommand.Stop)
            }
            is SyncAction.Play -> {
                starting = launch {
                    if (action.delayMs > 0) delay(action.delayMs)
                    startedPositionMs = action.positionMs
                    startedAtMs = SystemClock.elapsedRealtime()
                    groupPlaying = true
                    commands.tryEmit(PlayerCommand.SeekTo(action.positionMs))
                    commands.tryEmit(PlayerCommand.Resume)
                }
            }
        }
    }

    /** Reads the server's clock again (a few round trips; the quickest is kept). */
    private fun measureClock(s: Session) {
        launch {
            val reading = runCatching { withContext(Dispatchers.IO) { repo.syncPlay.clock(s) } }.getOrNull()
            if (reading != null) clock = reading
        }
    }

    private fun startPinging(s: Session) {
        pinging?.cancel()
        pinging = launch {
            while (true) {
                delay(PING_EVERY_MS)
                runCatching { withContext(Dispatchers.IO) { repo.syncPlay.ping(s, clock.roundTripMs.coerceAtLeast(1)) } }
            }
        }
    }

    // ---- what the viewer does ---------------------------------------------------------------------------------------

    /** Makes a group named [name] and joins it; if [itemId] is given, the group starts it. */
    fun create(name: String, itemId: UUID?) {
        val s = session() ?: return
        launch {
            try {
                withContext(Dispatchers.IO) { repo.syncPlay.createGroup(s, name) }
                if (itemId != null) {
                    // The server tells this TV it joined (by the socket) before it can queue anything.
                    var waited = 0
                    while (state.group == null && waited < 5_000) {
                        delay(100)
                        waited += 100
                    }
                    if (state.group != null) withContext(Dispatchers.IO) { repo.syncPlay.setQueue(s, listOf(itemId)) }
                }
            } catch (e: Exception) {
                problem = if (isDenied(e)) R.string.together_denied else R.string.together_error
                Log.w(TAG, "Could not make the group", e)
            }
        }
    }

    fun join(group: SyncGroup) {
        val s = session() ?: return
        launch {
            try {
                withContext(Dispatchers.IO) { repo.syncPlay.join(s, group.id) }
            } catch (e: Exception) {
                problem = if (isDenied(e)) R.string.together_denied else R.string.together_error
            }
        }
    }

    fun leave() {
        val s = session() ?: return
        launch {
            runCatching { withContext(Dispatchers.IO) { repo.syncPlay.leave(s) } }
            state = SyncState()
            pinging?.cancel()
            groupPlaying = false
        }
    }

    /** Everybody in the group starts this title. */
    fun playForGroup(itemId: UUID) {
        val s = session() ?: return
        launch {
            try {
                withContext(Dispatchers.IO) { repo.syncPlay.setQueue(s, listOf(itemId)) }
            } catch (e: Exception) {
                problem = if (isDenied(e)) R.string.together_denied else R.string.together_error
            }
        }
    }

    private fun isDenied(e: Exception): Boolean = e.message?.contains("403") == true || e.message?.contains("401") == true

    /** What the player uses while this TV is in a group: its own presses go to the group, and what it feels goes to the group. */
    fun control(): GroupControl? {
        val s = session() ?: return null
        val group = state.group ?: return null
        fun serverNow() = localToServerMs(System.currentTimeMillis(), clock.offsetMs)
        fun call(block: suspend () -> Unit) {
            launch {
                try {
                    withContext(Dispatchers.IO) { block() }
                } catch (e: Exception) {
                    Log.w(TAG, "The group could not be told", e)
                }
            }
        }
        val playlistItem = state.queue?.currentPlaylistItem
        return GroupControl(
            pause = { call { repo.syncPlay.pause(s) } },
            unpause = { call { repo.syncPlay.unpause(s) } },
            seek = { ms -> call { repo.syncPlay.seek(s, ms) } },
            buffering = { ms, playing -> if (playlistItem != null) call { repo.syncPlay.buffering(s, serverNow(), ms, playing, playlistItem) } },
            ready = { ms, playing -> if (playlistItem != null) call { repo.syncPlay.ready(s, serverNow(), ms, playing, playlistItem) } },
            expectedPositionMs = { if (groupPlaying) expectedPosition(startedPositionMs, startedAtMs, SystemClock.elapsedRealtime()) else null },
            groupName = group.name,
            people = group.participants.size,
        )
    }
}
