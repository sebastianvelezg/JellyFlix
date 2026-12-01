package app.jellyflix.tv.data

import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncPlayTest {
    private val gid = UUID.fromString("00000000-0000-0000-0000-000000000001")
    private val group = SyncGroup(gid, "Movie night", GroupState.Idle, listOf("Ana"))
    private val queue = SyncQueue(
        listOf(UUID.fromString("00000000-0000-0000-0000-0000000000a1"), UUID.fromString("00000000-0000-0000-0000-0000000000a2")),
        listOf(UUID.fromString("00000000-0000-0000-0000-0000000000b1"), UUID.fromString("00000000-0000-0000-0000-0000000000b2")),
        index = 1, startMs = 5_000, playing = false,
    )

    @Test
    fun joiningAGroupStartsFromItsInfoAndLeavingForgetsIt() {
        val joined = SyncState().after(SyncEvent.Joined(group))
        assertEquals(group, joined.group)
        assertNull(joined.queue)
        assertEquals(SyncState(), joined.after(SyncEvent.Left))
    }

    @Test
    fun peopleComingAndGoingAreCountedOneByOneEvenWithTheSameName() {
        var s = SyncState().after(SyncEvent.Joined(group))
        s = s.after(SyncEvent.UserJoined("Ana")).after(SyncEvent.UserJoined("Luis"))
        assertEquals(listOf("Ana", "Ana", "Luis"), s.group!!.participants)
        s = s.after(SyncEvent.UserLeft("Ana"))
        assertEquals(listOf("Ana", "Luis"), s.group!!.participants)
        // Someone who was never there leaves nothing changed.
        assertEquals(s, s.after(SyncEvent.UserLeft("Nobody")))
    }

    @Test
    fun theStateAndTheQueueFollowTheServerAndAreIgnoredOutsideAGroup() {
        assertEquals(SyncState(), SyncState().after(SyncEvent.StateChanged(GroupState.Playing)))
        assertEquals(SyncState(), SyncState().after(SyncEvent.QueueChanged(queue)))
        val s = SyncState().after(SyncEvent.Joined(group)).after(SyncEvent.StateChanged(GroupState.Waiting)).after(SyncEvent.QueueChanged(queue))
        assertEquals(GroupState.Waiting, s.group!!.state)
        assertEquals(queue, s.queue)
        assertEquals(queue.itemIds[1], queue.currentItem)
        assertEquals(queue.playlistItemIds[1], queue.currentPlaylistItem)
    }

    @Test
    fun aProblemDropsTheGroupExceptWhenOnlyALibraryIsDenied() {
        val s = SyncState().after(SyncEvent.Joined(group))
        assertEquals(s, s.after(SyncEvent.Problem(SyncProblem.LibraryDenied)))
        assertEquals(SyncState(), s.after(SyncEvent.Problem(SyncProblem.NotInGroup)))
        assertEquals(SyncState(), s.after(SyncEvent.Problem(SyncProblem.GroupMissing)))
    }

    @Test
    fun aCommandDoesNotChangeTheGroup() {
        val s = SyncState().after(SyncEvent.Joined(group))
        assertEquals(s, s.after(SyncEvent.Command(SyncCommand(CommandKind.Pause, 1, 2, null))))
    }

    @Test
    fun theClockOffsetAndTheRoundTripComeFromOneSample() {
        // The server is 500 ms ahead; the trip takes 40 ms each way and the server takes 10 ms to answer.
        val sample = TimeSample(sentMs = 1_000, serverReceivedMs = 1_540, serverSentMs = 1_550, receivedMs = 1_090)
        val reading = offsetOf(sample)
        assertEquals(500L, reading.offsetMs)
        assertEquals(80L, reading.roundTripMs)
    }

    @Test
    fun theQuickestRoundTripWins() {
        val slow = TimeSample(0, 900, 905, 400) // a noisy sample
        val quick = TimeSample(0, 505, 506, 11)
        assertEquals(offsetOf(quick), bestOffset(listOf(slow, quick)))
        assertNull(bestOffset(emptyList()))
    }

    @Test
    fun aMomentGoesBackAndForthBetweenTheTwoClocks() {
        assertEquals(1_000L, serverToLocalMs(1_500, 500))
        assertEquals(1_500L, localToServerMs(1_000, 500))
    }

    @Test
    fun unpauseWaitsForAMomentThatIsStillAhead() {
        // Server time 10_000 is local 9_500 (server 500 ms ahead); it is local 9_000 now: wait half a second.
        val action = planCommand(SyncCommand(CommandKind.Unpause, 10_000, 30_000, null), nowLocalMs = 9_000, offsetMs = 500)
        assertEquals(SyncAction.Play(30_000, 500), action)
    }

    @Test
    fun unpauseThatIsLateStartsNowWhereTheOthersHaveReached() {
        val action = planCommand(SyncCommand(CommandKind.Unpause, 10_000, 30_000, null), nowLocalMs = 10_000, offsetMs = 500)
        assertEquals(SyncAction.Play(30_500, 0), action)
    }

    @Test
    fun aStartMomentFarAheadIsNotWaitedFor() {
        val action = planCommand(SyncCommand(CommandKind.Unpause, 10_000_000, 1_000, null), nowLocalMs = 0, offsetMs = 0)
        assertEquals(SyncAction.Play(1_000, MAX_START_DELAY_MS), action)
    }

    @Test
    fun theOtherCommandsAreDoneAtOnce() {
        assertEquals(SyncAction.Pause(7_000), planCommand(SyncCommand(CommandKind.Pause, 1, 7_000, null), 0, 0))
        assertEquals(SyncAction.Seek(9_000), planCommand(SyncCommand(CommandKind.Seek, 1, 9_000, null), 0, 0))
        assertEquals(SyncAction.Stop, planCommand(SyncCommand(CommandKind.Stop, 1, 0, null), 0, 0))
    }

    @Test
    fun aSmallDriftIsLeftAloneAMiddleOneIsEasedAndABigOneIsJumped() {
        assertEquals(DriftFix.None, driftFix(10_000, 10_100))
        assertEquals(DriftFix.None, driftFix(10_100, 10_000))
        assertEquals(DriftFix.SpeedUp, driftFix(10_500, 10_000)) // behind the group
        assertEquals(DriftFix.SlowDown, driftFix(10_000, 10_500)) // ahead of it
        assertEquals(DriftFix.Seek, driftFix(12_000, 10_000))
        assertEquals(DriftFix.Seek, driftFix(10_000, 12_000))
    }

    @Test
    fun theSpeedsAreAFewPercentEitherWay() {
        assertTrue(speedFor(DriftFix.SpeedUp) > 1f)
        assertTrue(speedFor(DriftFix.SlowDown) < 1f)
        assertEquals(1f, speedFor(DriftFix.None), 0f)
        assertEquals(1f, speedFor(DriftFix.Seek), 0f)
    }

    @Test
    fun theGroupPositionAdvancesWithTheLocalClock() {
        assertEquals(35_000L, expectedPosition(30_000, 1_000, 6_000))
    }
}
