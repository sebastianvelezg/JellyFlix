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
}
