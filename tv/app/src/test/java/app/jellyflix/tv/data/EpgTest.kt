package app.jellyflix.tv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EpgTest {
    private fun program(id: String, start: Long, end: Long) = EpgProgram(id, start, end, id)

    @Test
    fun `a guide starts on the half hour the time is in`() {
        assertEquals(3600L, halfHourOf(3600))
        assertEquals(3600L, halfHourOf(5399))
        assertEquals(5400L, halfHourOf(5400))
    }

    @Test
    fun `it is marked every half hour, without the end`() {
        assertEquals(listOf(0L, 1800L, 3600L), epgMarks(0, 5400))
        assertEquals(emptyList<Long>(), epgMarks(5400, 5400))
    }

    @Test
    fun `a line has no holes, and is cut at both ends`() {
        val cells = epgCells(listOf(program("b", 3000, 9000), program("a", -500, 1200)), 0, 7200)
        assertEquals(listOf("a", null, "b"), cells.map { it.program?.id })
        assertEquals(listOf(0L to 1200L, 1200L to 3000L, 3000L to 7200L), cells.map { it.start to it.end })
    }

    @Test
    fun `an overlap gives way to what started first, and a gap of seconds is closed`() {
        val cells = epgCells(listOf(program("a", 0, 1800), program("b", 1200, 3600), program("c", 3630, 7200)), 0, 7200)
        assertEquals(listOf("a", "b", "c"), cells.map { it.program?.id })
        assertEquals(listOf(0L, 1800L, 3600L), cells.map { it.start })
        assertTrue(cells.zipWithNext().all { (one, two) -> one.end == two.start })
    }

    @Test
    fun `a channel nothing is known about is one empty cell`() {
        assertEquals(listOf(EpgCell(0, 7200, null)), epgCells(emptyList(), 0, 7200))
        // Something that ended before the guide starts, or begins after it ends, is not in it.
        assertEquals(listOf(EpgCell(0, 7200, null)), epgCells(listOf(program("old", -900, 0), program("later", 7200, 9000)), 0, 7200))
    }
}
