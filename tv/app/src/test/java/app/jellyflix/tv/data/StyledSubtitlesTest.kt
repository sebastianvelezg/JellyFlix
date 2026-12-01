package app.jellyflix.tv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StyledSubtitlesTest {
    @Test
    fun aStyledFileIsRecognisedByTheEndOfItsPath() {
        assertTrue(isStyledSubtitleFile("/Videos/1/ms/Subtitles/5/0/Stream.ass?api_key=x"))
        assertTrue(isStyledSubtitleFile("/Videos/1/ms/Subtitles/5/0/Stream.SSA"))
        assertFalse(isStyledSubtitleFile("/Videos/1/ms/Subtitles/5/0/Stream.vtt"))
        assertFalse(isStyledSubtitleFile("/Videos/1/ms/Subtitles/5/0/Stream.srt?name=.ass"))
        assertFalse(isStyledSubtitleFile(null))
    }

    @Test
    fun theProfilesAskForTheScriptAsItIsOnlyWhenTheViewerWantsTheStyle() {
        assertEquals(listOf("ass", "ssa"), styledSubtitleProfiles(true).map { it.format })
        assertTrue(styledSubtitleProfiles(false).isEmpty())
    }

    @Test
    fun theChoiceIsRememberedAndOnByDefault() {
        assertTrue(TvSettings().styledSubtitles)
        assertTrue(TvSettings().limits.styledSubtitles)
        val off = TvSettings(styledSubtitles = false)
        val stored = off.encode()
        assertFalse(TvSettings.decode { stored[it] }.styledSubtitles)
        // Settings saved before this existed have no value: the style is kept.
        assertTrue(TvSettings.decode { null }.styledSubtitles)
    }
}
