package app.jellyflix.tv.data

import java.util.UUID
import kotlin.math.abs

/**
 * Watch together, on the server's own SyncPlay (the same rules as the web app's `core/syncplay.ts`): a group is made on the server, everyone in
 * it is told what to do (pause, play at a given moment, seek) and each one tells the server what happened to them (buffering, ready). This
 * file is plain data and decisions; the calls are in the repository and the video is in the player.
 */
enum class GroupState { Idle, Waiting, Paused, Playing }

data class SyncGroup(val id: UUID, val name: String, val state: GroupState, val participants: List<String>)

/** What the group is watching: one title or a list, with the one being played and where it starts (milliseconds). */
data class SyncQueue(val itemIds: List<UUID>, val playlistItemIds: List<UUID>, val index: Int, val startMs: Long, val playing: Boolean) {
    val currentItem: UUID? get() = itemIds.getOrNull(index)
    val currentPlaylistItem: UUID? get() = playlistItemIds.getOrNull(index)
}

data class SyncState(val group: SyncGroup? = null, val queue: SyncQueue? = null)

enum class CommandKind { Pause, Unpause, Seek, Stop }

/** A command from the group: [whenMs] is the moment it takes effect, on the server's clock. */
data class SyncCommand(val kind: CommandKind, val whenMs: Long, val positionMs: Long, val playlistItemId: UUID?)

enum class SyncProblem { NotInGroup, GroupMissing, LibraryDenied }

/** What the server's socket says about the group. */
sealed interface SyncEvent {
    data class Joined(val group: SyncGroup) : SyncEvent
    data object Left : SyncEvent
    data class UserJoined(val name: String) : SyncEvent
    data class UserLeft(val name: String) : SyncEvent
    data class StateChanged(val state: GroupState) : SyncEvent
    data class QueueChanged(val queue: SyncQueue) : SyncEvent
    data class Problem(val problem: SyncProblem) : SyncEvent
    data class Command(val command: SyncCommand) : SyncEvent
}

/** The group as this TV knows it, after a message from the server. A command does not change it (the state updates do). */
fun SyncState.after(event: SyncEvent): SyncState = when (event) {
    is SyncEvent.Joined -> SyncState(event.group, null)
    SyncEvent.Left -> SyncState()
    is SyncEvent.Problem -> if (event.problem == SyncProblem.LibraryDenied) this else SyncState()
    // (Two devices of one account are two entries with the same name: each join adds one, each leave takes one away.)
    is SyncEvent.UserJoined -> group?.let { copy(group = it.copy(participants = it.participants + event.name)) } ?: this
    is SyncEvent.UserLeft -> group?.let { g ->
        val at = g.participants.indexOf(event.name)
        if (at < 0) this else copy(group = g.copy(participants = g.participants.filterIndexed { i, _ -> i != at }))
    } ?: this
    is SyncEvent.StateChanged -> group?.let { copy(group = it.copy(state = event.state)) } ?: this
    is SyncEvent.QueueChanged -> if (group != null) copy(queue = event.queue) else this
    is SyncEvent.Command -> this
}

// ---- the clock -------------------------------------------------------------------------------------------------

/** One round trip to the server's clock: when it was sent, when the server got it and answered, when the answer arrived (all in ms). */
data class TimeSample(val sentMs: Long, val serverReceivedMs: Long, val serverSentMs: Long, val receivedMs: Long)

/** How far the server's clock is ahead of this one (negative when behind) and how long the round trip took. */
data class ClockReading(val offsetMs: Long, val roundTripMs: Long)

fun offsetOf(s: TimeSample): ClockReading {
    val roundTrip = s.receivedMs - s.sentMs - (s.serverSentMs - s.serverReceivedMs)
    val offset = ((s.serverReceivedMs - s.sentMs) + (s.serverSentMs - s.receivedMs)) / 2
    return ClockReading(offset, roundTrip)
}

/** The reading of the quickest round trip: the shortest one is the least disturbed by the network. Null without samples. */
fun bestOffset(samples: List<TimeSample>): ClockReading? = samples.map(::offsetOf).minByOrNull { it.roundTripMs }

fun serverToLocalMs(serverMs: Long, offsetMs: Long): Long = serverMs - offsetMs
fun localToServerMs(localMs: Long, offsetMs: Long): Long = localMs + offsetMs

// ---- what to do with a command ---------------------------------------------------------------------------------

sealed interface SyncAction {
    data class Pause(val positionMs: Long) : SyncAction
    /** Start at [positionMs] after waiting [delayMs] (zero: now). */
    data class Play(val positionMs: Long, val delayMs: Long) : SyncAction
    data class Seek(val positionMs: Long) : SyncAction
    data object Stop : SyncAction
}

/** The longest this TV waits for the moment a group starts at: the server picks one a few seconds ahead.
 */
const val MAX_START_DELAY_MS = 30_000L

/**
 * What this TV has to do for a command. "Unpause" says at what moment (the server's clock) to start: if that is still ahead, wait for it; if it
 * has gone by, start now at the place the others have reached by then.
 */
fun planCommand(c: SyncCommand, nowLocalMs: Long, offsetMs: Long): SyncAction = when (c.kind) {
    CommandKind.Pause -> SyncAction.Pause(c.positionMs)
    CommandKind.Seek -> SyncAction.Seek(c.positionMs)
    CommandKind.Stop -> SyncAction.Stop
    CommandKind.Unpause -> {
        val whenLocal = serverToLocalMs(c.whenMs, offsetMs)
        // A moment far ahead can only be a wrong clock (or a bad message): it is not waited for.
        if (whenLocal >= nowLocalMs) SyncAction.Play(c.positionMs, (whenLocal - nowLocalMs).coerceAtMost(MAX_START_DELAY_MS))
        else SyncAction.Play(c.positionMs + (nowLocalMs - whenLocal), 0)
    }
}

// ---- keeping in step while playing ------------------------------------------------------------------------------

/** How to bring a player that has drifted back to where the group is. */
enum class DriftFix { None, SpeedUp, SlowDown, Seek }

/** A drift smaller than this is not worth correcting. */
const val DRIFT_IGNORE_MS = 150L

/** A drift bigger than this is corrected by jumping; between the two, a slightly faster or slower speed catches up without a visible jump. */
const val DRIFT_JUMP_MS = 1_000L

/** [expectedMs] is where the group is now, [actualMs] where this player is. A player behind the group speeds up; one ahead slows down. */
fun driftFix(expectedMs: Long, actualMs: Long): DriftFix {
    val behind = expectedMs - actualMs
    return when {
        abs(behind) < DRIFT_IGNORE_MS -> DriftFix.None
        abs(behind) >= DRIFT_JUMP_MS -> DriftFix.Seek
        behind > 0 -> DriftFix.SpeedUp
        else -> DriftFix.SlowDown
    }
}

/** The playing speed that goes with a fix: a few percent either way is not heard or seen. */
fun speedFor(fix: DriftFix): Float = when (fix) {
    DriftFix.SpeedUp -> 1.05f
    DriftFix.SlowDown -> 0.95f
    else -> 1f
}

/** Where the group is now, if it started at [startedPositionMs] at the local moment [startedAtLocalMs]. */
fun expectedPosition(startedPositionMs: Long, startedAtLocalMs: Long, nowLocalMs: Long): Long = startedPositionMs + (nowLocalMs - startedAtLocalMs)
