package app.jellyflix.tv.data

import java.time.ZoneOffset
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.merge
import org.jellyfin.sdk.api.client.ApiClient
import org.jellyfin.sdk.api.client.extensions.syncPlayApi
import org.jellyfin.sdk.api.client.extensions.systemApi
import org.jellyfin.sdk.api.sockets.subscribe
import org.jellyfin.sdk.model.api.BufferRequestDto
import org.jellyfin.sdk.model.api.GroupInfoDto
import org.jellyfin.sdk.model.api.GroupStateType
import org.jellyfin.sdk.model.api.GroupUpdate
import org.jellyfin.sdk.model.api.JoinGroupRequestDto
import org.jellyfin.sdk.model.api.NewGroupRequestDto
import org.jellyfin.sdk.model.api.PingRequestDto
import org.jellyfin.sdk.model.api.PlayRequestDto
import org.jellyfin.sdk.model.api.ReadyRequestDto
import org.jellyfin.sdk.model.api.SeekRequestDto
import org.jellyfin.sdk.model.api.SendCommandType
import org.jellyfin.sdk.model.api.SyncPlayCommandMessage
import org.jellyfin.sdk.model.api.SyncPlayGroupDoesNotExistUpdate
import org.jellyfin.sdk.model.api.SyncPlayGroupJoinedUpdate
import org.jellyfin.sdk.model.api.SyncPlayGroupLeftUpdate
import org.jellyfin.sdk.model.api.SyncPlayGroupUpdateMessage
import org.jellyfin.sdk.model.api.SyncPlayLibraryAccessDeniedUpdate
import org.jellyfin.sdk.model.api.SyncPlayNotInGroupUpdate
import org.jellyfin.sdk.model.api.SyncPlayPlayQueueUpdate
import org.jellyfin.sdk.model.api.SyncPlayStateUpdate
import org.jellyfin.sdk.model.api.SyncPlayUserJoinedUpdate
import org.jellyfin.sdk.model.api.SyncPlayUserLeftUpdate

/**
 * The server's Watch together (SyncPlay) calls and the events its socket sends, kept apart from [JellyfinRepository] (which would otherwise
 * hold every call this TV makes). [apiOf] gives the client of a session; reach it as `repo.syncPlay`.
 */
class SyncPlayApi(private val apiOf: (Session) -> ApiClient) {
    /** What the server's socket says about the group this TV is in (and its commands); the socket reconnects by itself. */
    fun events(session: Session): Flow<SyncEvent> {
        val socket = apiOf(session).webSocket
        val commands = socket.subscribe<SyncPlayCommandMessage>().mapNotNull { message ->
            val c = message.data ?: return@mapNotNull null
            val kind = when (c.command) {
                SendCommandType.PAUSE -> CommandKind.Pause
                SendCommandType.UNPAUSE -> CommandKind.Unpause
                SendCommandType.SEEK -> CommandKind.Seek
                SendCommandType.STOP -> CommandKind.Stop
            }
            SyncEvent.Command(SyncCommand(kind, c.`when`.toEpochMs(), (c.positionTicks ?: 0L) / 10_000, c.playlistItemId))
        }
        val updates = socket.subscribe<SyncPlayGroupUpdateMessage>().mapNotNull { message -> message.data?.let(::toSyncEvent) }
        return merge(commands, updates)
    }

    private fun toSyncEvent(update: GroupUpdate): SyncEvent? = when (update) {
        is SyncPlayGroupJoinedUpdate -> SyncEvent.Joined(toGroup(update.data))
        is SyncPlayGroupLeftUpdate -> SyncEvent.Left
        is SyncPlayUserJoinedUpdate -> SyncEvent.UserJoined(update.data)
        is SyncPlayUserLeftUpdate -> SyncEvent.UserLeft(update.data)
        is SyncPlayStateUpdate -> SyncEvent.StateChanged(toGroupState(update.data.state))
        is SyncPlayPlayQueueUpdate -> update.data.playlist.takeIf { it.isNotEmpty() }?.let { list ->
            SyncEvent.QueueChanged(
                SyncQueue(
                    itemIds = list.map { it.itemId },
                    playlistItemIds = list.map { it.playlistItemId },
                    index = update.data.playingItemIndex.coerceIn(0, list.lastIndex),
                    startMs = update.data.startPositionTicks / 10_000,
                    playing = update.data.isPlaying,
                ),
            )
        }
        is SyncPlayNotInGroupUpdate -> SyncEvent.Problem(SyncProblem.NotInGroup)
        is SyncPlayGroupDoesNotExistUpdate -> SyncEvent.Problem(SyncProblem.GroupMissing)
        is SyncPlayLibraryAccessDeniedUpdate -> SyncEvent.Problem(SyncProblem.LibraryDenied)
        else -> null
    }

    private fun toGroupState(state: GroupStateType) = when (state) {
        GroupStateType.IDLE -> GroupState.Idle
        GroupStateType.WAITING -> GroupState.Waiting
        GroupStateType.PAUSED -> GroupState.Paused
        GroupStateType.PLAYING -> GroupState.Playing
    }

    private fun toGroup(dto: GroupInfoDto) = SyncGroup(dto.groupId, dto.groupName, toGroupState(dto.state), dto.participants)

    private fun Long.toUtcDateTime(): java.time.LocalDateTime = java.time.LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(this), ZoneOffset.UTC)

    suspend fun groups(session: Session): List<SyncGroup> = apiOf(session).syncPlayApi.syncPlayGetGroups().content.map(::toGroup)
    suspend fun createGroup(session: Session, name: String) { apiOf(session).syncPlayApi.syncPlayCreateGroup(NewGroupRequestDto(groupName = name)) }
    suspend fun join(session: Session, groupId: UUID) { apiOf(session).syncPlayApi.syncPlayJoinGroup(JoinGroupRequestDto(groupId = groupId)) }
    suspend fun leave(session: Session) { apiOf(session).syncPlayApi.syncPlayLeaveGroup() }

    /** A new title for the whole group: every TV and browser in it opens it, waits for the others and starts together. */
    suspend fun setQueue(session: Session, itemIds: List<UUID>, startIndex: Int = 0, startMs: Long = 0L) {
        apiOf(session).syncPlayApi.syncPlaySetNewQueue(PlayRequestDto(playingQueue = itemIds, playingItemPosition = startIndex, startPositionTicks = startMs * 10_000))
    }

    suspend fun pause(session: Session) { apiOf(session).syncPlayApi.syncPlayPause() }
    suspend fun unpause(session: Session) { apiOf(session).syncPlayApi.syncPlayUnpause() }
    suspend fun stop(session: Session) { apiOf(session).syncPlayApi.syncPlayStop() }
    suspend fun seek(session: Session, positionMs: Long) { apiOf(session).syncPlayApi.syncPlaySeek(SeekRequestDto(positionTicks = positionMs * 10_000)) }

    /** This player stopped to load more (so the group waits for it), or is ready to go: where it is, whether it is playing, and when (server clock). */
    suspend fun buffering(session: Session, serverNowMs: Long, positionMs: Long, playing: Boolean, playlistItemId: UUID) {
        apiOf(session).syncPlayApi.syncPlayBuffering(BufferRequestDto(`when` = serverNowMs.toUtcDateTime(), positionTicks = positionMs * 10_000, isPlaying = playing, playlistItemId = playlistItemId))
    }

    suspend fun ready(session: Session, serverNowMs: Long, positionMs: Long, playing: Boolean, playlistItemId: UUID) {
        apiOf(session).syncPlayApi.syncPlayReady(ReadyRequestDto(`when` = serverNowMs.toUtcDateTime(), positionTicks = positionMs * 10_000, isPlaying = playing, playlistItemId = playlistItemId))
    }

    /** Tells the server how long this TV takes to answer, so that it can pick a start moment everybody can meet. */
    suspend fun ping(session: Session, pingMs: Long) { apiOf(session).syncPlayApi.syncPlayPing(PingRequestDto(ping = pingMs)) }

    /** The server's clock against this one: a few round trips, the quickest kept. Null when the server did not answer. */
    suspend fun clock(session: Session, rounds: Int = 5): ClockReading? {
        val api = apiOf(session)
        val samples = ArrayList<TimeSample>()
        repeat(rounds) {
            val sent = System.currentTimeMillis()
            runCatching {
                val reply = api.systemApi.getUtcTime().content
                TimeSample(sent, reply.requestReceptionTime.toEpochMs(), reply.responseTransmissionTime.toEpochMs(), System.currentTimeMillis())
            }.onSuccess { samples.add(it) }
        }
        return bestOffset(samples)
    }
}
