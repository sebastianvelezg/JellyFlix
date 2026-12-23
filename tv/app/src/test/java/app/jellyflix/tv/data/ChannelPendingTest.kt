package app.jellyflix.tv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChannelPendingTest {
    private val minute = 60_000L

    @Test
    fun theOldPlaceIsPutBackWhenTheChannelLeftTheTitleWhereItPlayed() {
        // It was at 5 min, the channel played it up to 30 min and left it there.
        assertTrue(shouldPutBack(nowMs = 30 * minute, previousMs = 5 * minute, playedMs = 30 * minute, runtimeMs = 100 * minute))
        // The player reports every few seconds: a little off is still the channel's own.
        assertTrue(shouldPutBack(nowMs = 29 * minute, previousMs = 0, playedMs = 30 * minute, runtimeMs = 100 * minute))
    }

    @Test
    fun aTitleThatNeverHadAPlaceGoesBackToNotStarted() {
        assertTrue(shouldPutBack(nowMs = 10 * minute, previousMs = 0, playedMs = 10 * minute + 5_000, runtimeMs = 100 * minute))
    }

    @Test
    fun aProgramWatchedToTheEndIsLeftAlone() {
        assertFalse(shouldPutBack(nowMs = 95 * minute, previousMs = 5 * minute, playedMs = 95 * minute, runtimeMs = 100 * minute))
    }

    @Test
    fun nothingToDoWhenTheTitleIsAlreadyWhereItWas() {
        assertFalse(shouldPutBack(nowMs = 5 * minute, previousMs = 5 * minute, playedMs = 30 * minute, runtimeMs = 100 * minute))
    }

    @Test
    fun progressMadeSomewhereElseMeanwhileIsNotOverwritten() {
        // The channel left it near 30 min; another device has since taken it to 70 min.
        assertFalse(shouldPutBack(nowMs = 70 * minute, previousMs = 5 * minute, playedMs = 30 * minute, runtimeMs = 100 * minute))
    }

    @Test
    fun theListIsKeptAsTextAndComesBackTheSame() {
        var all = ChannelPending.mark(emptyMap(), "u1", "i1", resumeMs = 5_000, runtimeMs = 6_000_000, nowMs = 1_000)
        all = ChannelPending.note(all, "u1", "i1", playedMs = 40_000, nowMs = 2_000)
        val text = ChannelPending.encode(all)
        assertEquals(all, ChannelPending.decode(text))
        assertEquals(40_000L, all.getValue("u1|i1").playedMs)
        assertEquals(2_000L, all.getValue("u1|i1").atMs)
    }

    /** A program joined nine minutes in and left before its picture came: Jellyfin has the nine minutes, and they are the channel's. */
    @Test
    fun aProgramLeftBeforeItsPictureCameIsPutBackToo() {
        val joined = 9 * minute
        val entry = ChannelPending.mark(emptyMap(), "u1", "i1", resumeMs = 0, runtimeMs = 145 * minute, nowMs = 1_000, playedMs = joined).getValue("u1|i1")
        assertTrue(shouldPutBack(nowMs = joined, previousMs = entry.resumeMs, playedMs = entry.playedMs, runtimeMs = entry.runtimeMs))
    }

    @Test
    fun startingTheProgramOverKeepsThePlaceTheTitleHadBeforeTheChannel() {
        var all = ChannelPending.mark(emptyMap(), "u1", "i1", resumeMs = 23 * minute, runtimeMs = 108 * minute, nowMs = 0, playedMs = 40 * minute)
        // By now Jellyfin says 40 minutes: where the channel is, not where the viewer was.
        all = ChannelPending.mark(all, "u1", "i1", resumeMs = 40 * minute, runtimeMs = 108 * minute, nowMs = 60_000)
        assertEquals(23 * minute, all.getValue("u1|i1").resumeMs)
        assertEquals(0L, all.getValue("u1|i1").playedMs)
        // Long after, what was left over says nothing about where the title is today.
        all = ChannelPending.mark(all, "u1", "i1", resumeMs = 50 * minute, runtimeMs = 108 * minute, nowMs = 60_000 + PENDING_STALE_MS)
        assertEquals(50 * minute, all.getValue("u1|i1").resumeMs)
    }

    @Test
    fun anEmptyListIsNoText_AndBadTextIsAnEmptyList() {
        assertNull(ChannelPending.encode(emptyMap()))
        assertTrue(ChannelPending.decode(null).isEmpty())
        assertTrue(ChannelPending.decode("not json").isEmpty())
    }

    @Test
    fun aNoteForATitleNotMarkedChangesNothing() {
        assertEquals(emptyMap<String, PendingRestore>(), ChannelPending.note(emptyMap(), "u1", "i1", 1, 1))
    }

    @Test
    fun onlyEntriesOfThisAccountThatNobodyTouchedForAWhileAreDue() {
        var all = ChannelPending.mark(emptyMap(), "u1", "old", 0, 100, nowMs = 0)
        all = ChannelPending.mark(all, "u1", "fresh", 0, 100, nowMs = 190_000)
        all = ChannelPending.mark(all, "u2", "other", 0, 100, nowMs = 0)
        val due = ChannelPending.due(all, "u1", nowMs = 200_000)
        assertEquals(listOf("old"), due.map { it.itemId })
    }

    @Test
    fun doneTakesTheEntryAway() {
        val all = ChannelPending.mark(emptyMap(), "u1", "i1", 0, 100, nowMs = 0)
        assertTrue(ChannelPending.done(all, "u1", "i1").isEmpty())
    }

    @Test
    fun theListNeverGrowsWithoutEnd() {
        var all = emptyMap<String, PendingRestore>()
        for (i in 0 until 60) all = ChannelPending.mark(all, "u1", "i$i", 0, 100, nowMs = i.toLong())
        assertEquals(40, ChannelPending.decode(ChannelPending.encode(all)).size)
    }
}
