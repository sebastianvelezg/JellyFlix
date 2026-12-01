package app.jellyflix.tv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeasonProgressTest {
    @Test
    fun countsWhatIsWatchedFromWhatIsLeft() {
        assertEquals(SeasonProgress(3, 10), seasonProgress(10, 7))
        assertTrue(seasonProgress(8, 0)!!.complete)
        assertFalse(seasonProgress(8, 8)!!.complete)
    }

    @Test
    fun keepsNonsenseInsideTheSeason() {
        assertEquals(SeasonProgress(0, 5), seasonProgress(5, 9))
        assertEquals(SeasonProgress(5, 5), seasonProgress(5, -2))
    }

    @Test
    fun saysNothingWithoutCountsOrForAnEmptySeason() {
        assertNull(seasonProgress(null, 3))
        assertNull(seasonProgress(6, null))
        assertNull(seasonProgress(0, 0))
    }
}
