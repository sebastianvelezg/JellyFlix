package app.jellyflix.tv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SecondSubtitleTest {
    private val vtt = """
        WEBVTT

        NOTE a comment
        that goes on

        1
        00:00:01.000 --> 00:00:03.500 align:middle
        <i>Hello</i> there

        00:05.000 --> 00:07.000
        Second &amp; last
        line two

        STYLE
        ::cue { color: red }
    """.trimIndent()

    @Test
    fun readsWebVttWithNotesTagsAndShortTimes() {
        val cues = parseSubtitleCues(vtt)
        assertEquals(2, cues.size)
        assertEquals(SubtitleCue(1_000, 3_500, "Hello there"), cues[0])
        assertEquals(SubtitleCue(5_000, 7_000, "Second & last\nline two"), cues[1])
    }

    @Test
    fun readsSubRipWithCommasAndWindowsLineEnds() {
        val srt = "1\r\n01:02:03,004 --> 01:02:05,000\r\n{\\an8}Up here\r\n\r\n2\r\n00:00:01,000 --> 00:00:02,000\r\nFirst\r\n"
        val cues = parseSubtitleCues(srt)
        // Put in order of start, whatever the file's order.
        assertEquals(listOf("First", "Up here"), cues.map { it.text })
        assertEquals(3_723_004L, cues[1].startMs)
    }

    @Test
    fun skipsBrokenBlocksAndEmptyOnes() {
        assertTrue(parseSubtitleCues("").isEmpty())
        assertTrue(parseSubtitleCues("WEBVTT\n\nnot a cue\n\n00:01.000 --> 00:00.500\nbackwards\n\n00:02.000 --> 00:03.000\n<b></b>").isEmpty())
    }

    @Test
    fun aHugeFileKeepsAtMostTheLimit() {
        val big = buildString { for (i in 0 until SECOND_SUBTITLE_MAX_CUES + 50) append("00:00:01.000 --> 00:00:02.000\nx\n\n") }
        assertEquals(SECOND_SUBTITLE_MAX_CUES, parseSubtitleCues(big).size)
    }

    @Test
    fun findsWhatIsSaidAtAMoment() {
        val cues = parseSubtitleCues(vtt)
        assertNull(subtitleAt(cues, 500))
        assertEquals("Hello there", subtitleAt(cues, 1_000))
        assertEquals("Hello there", subtitleAt(cues, 3_499))
        assertNull(subtitleAt(cues, 3_500))
        assertEquals("Second & last\nline two", subtitleAt(cues, 6_000))
        assertNull(subtitleAt(cues, 9_000))
        assertNull(subtitleAt(emptyList(), 0))
    }

    @Test
    fun aLongCueStaysOnWhileAShorterOneStartsInsideIt() {
        val cues = listOf(SubtitleCue(0, 10_000, "long"), SubtitleCue(2_000, 3_000, "short"))
        assertEquals("long\nshort", subtitleAt(cues, 2_500))
        assertEquals("long", subtitleAt(cues, 5_000))
    }

    private val tracks = listOf(
        Track(1, "English", "eng"),
        Track(2, "Spanish", "spa"),
        Track(3, "Spanish PGS", "spa", text = false),
        Track(4, "French", "fra"),
    )

    @Test
    fun theSecondLineOffersTextTracksOtherThanTheFirst() {
        assertEquals(listOf(2, 4), secondChoices(tracks, primary = 1).map { it.index })
        assertEquals(listOf(1, 2, 4), secondChoices(tracks, primary = null).map { it.index })
    }

    @Test
    fun theRememberedLanguageStartsTheSecondLineUnlessItIsTheFirstOrNotText() {
        assertEquals(2, pickSecondSubtitle(tracks, 1, "spa")?.index)
        assertNull(pickSecondSubtitle(tracks, 2, "spa"))
        assertNull(pickSecondSubtitle(tracks, 1, SUBTITLES_OFF))
        assertNull(pickSecondSubtitle(tracks, 1, null))
        assertNull(pickSecondSubtitle(tracks, 1, "jpn"))
    }

    @Test
    fun theSecondLanguageIsKeptWithTheSeriesAndTheEntryIsNeverEmptyBecauseOfIt() {
        val all = withSeriesTracks(emptyMap(), "s1") { it.copy(secondLanguage = "spa") }
        val back = decodeSeriesTracks(encodeSeriesTracks(all))
        assertEquals("spa", back.getValue("s1").secondLanguage)
        // Changing the audio later keeps it.
        val more = withSeriesTracks(back, "s1") { it.copy(audioLanguage = "jpn") }
        assertEquals("spa", more.getValue("s1").secondLanguage)
        assertEquals("jpn", more.getValue("s1").audioLanguage)
    }
}
