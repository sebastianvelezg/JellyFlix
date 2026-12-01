package app.jellyflix.tv.data

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KidsTest {
    private val ratings = mapOf("g" to 1, "pg" to 5, "pg-13" to 7, "r" to 9, "tv-y" to 1, "tv-14" to 8)
    private val series = "11111111-2222-3333-4444-555555555555"
    private val guard = KidsGuard("PG", 5, ratings, setOf(series.normalizedId()))

    private fun blocked(type: String, rating: String?, id: String? = "99999999-0000-0000-0000-000000000000", seriesId: String? = null) =
        blockedByKids(type, rating, id, seriesId, guard)

    @Test
    fun aTitleUpToTheLimitPassesAndOneAboveItDoesNot() {
        assertFalse(blocked("Movie", "G"))
        assertFalse(blocked("Movie", "pg"))
        assertTrue(blocked("Movie", "PG-13"))
        assertTrue(blocked("Movie", "R"))
    }

    @Test
    fun aTitleWithNoRatingOrOneTheServerDoesNotKnowIsBlocked() {
        assertTrue(blocked("Movie", null))
        assertTrue(blocked("Movie", ""))
        assertTrue(blocked("Movie", "XYZ"))
        assertTrue(blocked("BoxSet", null))
        assertTrue(blocked("AudioBook", null))
    }

    @Test
    fun episodesAndSeasonsFollowTheirSeries() {
        assertFalse(blocked("Episode", null, seriesId = series.uppercase()))
        assertFalse(blocked("Season", null, seriesId = series))
        // A series that is not allowed: its episodes are judged by their own rating, which they usually lack.
        assertTrue(blocked("Episode", null, seriesId = "aaaaaaaa-0000-0000-0000-000000000000"))
        assertTrue(blocked("Episode", "TV-14", seriesId = "aaaaaaaa-0000-0000-0000-000000000000"))
        assertFalse(blocked("Episode", "TV-Y", seriesId = "aaaaaaaa-0000-0000-0000-000000000000"))
    }

    @Test
    fun anAllowedSeriesPassesEvenWithoutItsOwnRating() {
        assertFalse(blocked("Series", null, id = series))
        assertTrue(blocked("Series", null, id = "bbbbbbbb-0000-0000-0000-000000000000"))
    }

    @Test
    fun musicAndOtherUnratedKindsAlwaysPass() {
        for (type in listOf("Audio", "MusicAlbum", "MusicArtist", "Folder", "CollectionFolder", "Person", "TvChannel", "Playlist")) assertFalse(type, blocked(type, null))
    }

    @Test
    fun whileTheLimitIsStillBeingReadEverythingWithARatingIsBlocked() {
        val waiting = blockEverythingRated("PG")
        assertTrue(blockedByKids("Movie", "G", "1", null, waiting))
        assertTrue(blockedByKids("Series", "TV-Y", "1", null, waiting))
        assertTrue(blockedByKids("Episode", null, "1", series, waiting))
        assertFalse(blockedByKids("Audio", null, "1", null, waiting))
        assertFalse(blockedByKids("TvChannel", null, "1", null, waiting))
    }

    @Test
    fun theChoicesAreOneNamePerNumberLowestFirstAndOnlyAFew() {
        val list = listOf("R" to 9, "PG" to 5, "TV-Y" to 1, "G" to 1, "PG-13" to 7, "NC-17" to 10, "X" to 11, "TV-14" to 8, "" to 0)
        assertEquals(listOf("TV-Y", "PG", "PG-13", "TV-14", "R", "NC-17"), kidsRatingChoices(list).map { it.first })
    }

    @Test
    fun noTitleCanBeMadeWithoutAskingTheGuard() {
        // The repository leaves blocked titles out of every list before mapping, and its one mapping function refuses a blocked title: so a list
        // that forgets to ask cannot put one on a screen. This reads the source to make sure nobody adds a way around that.
        val source = listOf("src/main/java/app/jellyflix/tv/data/JellyfinRepository.kt", "tv/app/src/main/java/app/jellyflix/tv/data/JellyfinRepository.kt")
            .map(::File).first { it.exists() }.readText()
        assertTrue("buildItem is only called by toItem", Regex("""buildItem\(""").findAll(source).count() == 2) // its definition and the one call
        assertTrue("toItem checks the guard first", source.contains("kids?.let { if (dto.blockedFor(it)) throw KidsBlockedException() }"))
        // Every list of the server's titles is cut down before it is mapped.
        val unguarded = Regex("""\.items\.map \{ toItem""").findAll(source).count() + Regex("""\.content\.map \{ toItem""").findAll(source).count()
        assertEquals("a list is mapped without `shown()`", 0, unguarded)
    }
}
