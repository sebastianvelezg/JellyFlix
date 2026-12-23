package app.jellyflix.tv.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsSearchTest {
    private val labels = listOf("Subtitle size", "Subtitle colour", "Screen margin", "Music equalizer", "Subt\u00edtulos")

    @Test
    fun everyWordHasToBeInTheLabel() {
        assertEquals(listOf(0, 1), settingsMatches("subtitle", labels))
        assertEquals(listOf(1), settingsMatches("sub colour", labels))
        assertEquals(listOf(3), settingsMatches("EQUAL", labels))
    }

    @Test
    fun caseAndAccentsDoNotMatter() {
        assertEquals(listOf(4), settingsMatches("subtitulos", labels))
        assertEquals(listOf(4), settingsMatches("SUBT\u00cdTULOS", labels))
    }

    @Test
    fun nothingTypedFindsNothing() {
        assertEquals(emptyList<Int>(), settingsMatches("", labels))
        assertEquals(emptyList<Int>(), settingsMatches("   ", labels))
        assertEquals(emptyList<Int>(), settingsMatches("zzz", labels))
    }

    @Test
    fun `the section's name finds its settings too, after those named so themselves`() {
        val labels = listOf("Size", "Colour", "Text size", "Keep the style of .ass subtitles")
        val sections = listOf("Subtitles", "Subtitles", "Display", "Subtitles")
        assertEquals(listOf(3, 0, 1), settingsMatches("subtitles", labels, sections))
        assertEquals(listOf(0), settingsMatches("subtitles size", labels, sections))
        assertEquals(emptyList<Int>(), settingsMatches("sound", labels, sections))
    }

    @Test
    fun `other words for a setting find it`() {
        val labels = listOf("Even out the volume", "Text size")
        val about = listOf("Playback audio sonido", "Display letras")
        assertEquals(listOf(0), settingsMatches("audio", labels, about))
        assertEquals(listOf(1), settingsMatches("letras", labels, about))
    }
}
