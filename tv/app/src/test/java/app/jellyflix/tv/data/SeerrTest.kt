package app.jellyflix.tv.data

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeerrTest {
    @Test
    fun `a title is read with its picture path and library id, and can be asked for only when nothing is there`() {
        val t = parseSeerrTitle(JSONObject("""{"mediaType":"movie","id":603,"title":"The Matrix","year":1999,"posterPath":"/matrix.jpg","status":"available","jellyfinId":"abcd1234abcd1234abcd1234abcd1234"}"""))!!
        assertEquals("The Matrix", t.title)
        assertEquals(1999, t.year)
        assertEquals("https://image.tmdb.org/t/p/w342/matrix.jpg", seerrPosterUrl(t.posterPath))
        assertFalse(t.canAsk)
        assertTrue(parseSeerrTitle(JSONObject("""{"mediaType":"tv","id":1,"title":"A","status":"none"}"""))!!.canAsk)
        val partial = parseSeerrTitle(JSONObject("""{"mediaType":"tv","id":1,"title":"A","status":"partial"}"""))!!
        assertTrue(partial.canAskMore)
        assertFalse(partial.canAsk)
    }

    @Test
    fun `what is not a movie or a series, or has no title, is dropped`() {
        assertNull(parseSeerrTitle(JSONObject("""{"mediaType":"person","id":9,"title":"Somebody"}""")))
        assertNull(parseSeerrTitle(JSONObject("""{"mediaType":"movie","id":0,"title":"Zero"}""")))
        assertNull(parseSeerrTitle(JSONObject("""{"mediaType":"movie","id":5}""")))
        val search = parseSeerrSearch(JSONObject("""{"page":1,"totalPages":3,"results":[{"mediaType":"movie","id":1,"title":"A","status":"none"},{"mediaType":"person","id":2,"title":"B"}]}"""))
        assertEquals(listOf("A"), search.results.map { it.title })
        assertEquals(3, search.totalPages)
    }

    @Test
    fun `a picture path or library id that is not plain is never kept, because it goes into an address`() {
        assertNull(safePosterPath("/../evil.jpg"))
        assertNull(safePosterPath("https://elsewhere.example/x.jpg"))
        assertNull(seerrPosterUrl(null))
        val t = parseSeerrTitle(JSONObject("""{"mediaType":"movie","id":1,"title":"A","posterPath":"/a/b.jpg","jellyfinId":"x/../y"}"""))!!
        assertNull(t.posterPath)
        assertNull(t.jellyfinId)
    }

    @Test
    fun `a series carries its seasons, and a person's permissions and quota are read`() {
        val d = parseSeerrDetail(JSONObject("""{"mediaType":"tv","id":1396,"title":"Breaking Bad","status":"partial","tagline":"Chemistry","seasons":[{"number":1,"name":"Season 1","episodes":7,"status":"available"},{"number":2,"name":"Season 2","status":"none"}]}"""))!!
        assertEquals("Chemistry", d.tagline)
        assertEquals(listOf(1, 2), d.seasons.map { it.number })
        assertEquals(7, d.seasons[0].episodes)
        val me = parseSeerrMe(JSONObject("""{"canRequest":{"movie":true,"tv":false},"quota":{"movie":{"limit":5,"days":7,"used":5,"remaining":0,"restricted":true}}}"""))
        assertTrue(me.canRequest("movie"))
        assertFalse(me.canRequest("tv"))
        assertTrue(me.quotaOf("movie")!!.restricted)
        assertNull(me.quotaOf("tv"))
    }

    @Test
    fun `the person's requests are read with where each one stands`() {
        val r = parseSeerrRequests(JSONObject("""{"page":1,"totalPages":1,"results":[{"id":5,"mediaType":"movie","mediaId":603,"title":"The Matrix","status":"approved","mediaStatus":"processing","createdAt":"2026-11-26"},{"id":6,"mediaType":"book","mediaId":1,"title":"x"}]}"""))
        assertEquals(1, r.results.size)
        assertEquals("approved", r.results[0].status)
        assertEquals("processing", r.results[0].mediaStatus)
    }
}

class RatingsTest {
    @Test
    fun `ratings are kept in the order they are shown, once per site, and only when sensible`() {
        val list = parseRatings(JSONObject("""{"ratings":[{"source":"tmdb","score":82,"votes":25000},{"source":"imdb","score":87},{"source":"imdb","score":10},{"source":"trakt","score":0},{"source":"unknown","score":50},{"source":"metacritic","score":140}]}"""))
        assertEquals(listOf("imdb", "tmdb"), list.map { it.source })
        assertEquals("IMDb 87 · TMDb 82", ratingsLine(list))
        assertNull(ratingsLine(emptyList()))
    }

    @Test
    fun `the wide picture is taken only when it is a path of the picture site`() {
        fun detail(path: String) = parseSeerrDetail(JSONObject("""{"mediaType":"movie","id":1,"title":"Up","status":"none","backdropPath":"$path"}"""))!!
        assertEquals("/abc.jpg", detail("/abc.jpg").backdropPath)
        assertNull(detail("https://elsewhere.example/abc.jpg").backdropPath)
        assertNull(detail("/../abc.jpg").backdropPath)
    }
}
