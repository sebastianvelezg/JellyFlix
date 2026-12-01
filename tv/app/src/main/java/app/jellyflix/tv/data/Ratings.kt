package app.jellyflix.tv.data

import org.json.JSONObject

/** A score from another site, from the ratings module of the modules container (always 0 to 100, whatever the site's own scale). */
data class ExternalRating(val source: String, val score: Int, val votes: Int?)

/** The sites' names (brand names: the same in every language), in the order they are shown. */
private val RATING_ORDER = listOf("imdb" to "IMDb", "rottenTomatoes" to "Rotten Tomatoes", "metacritic" to "Metacritic", "letterboxd" to "Letterboxd", "trakt" to "Trakt", "tmdb" to "TMDb")

fun parseRatings(o: JSONObject): List<ExternalRating> {
    val list = o.optJSONArray("ratings") ?: return emptyList()
    return (0 until list.length()).mapNotNull { i ->
        val r = list.optJSONObject(i) ?: return@mapNotNull null
        val source = r.optString("source")
        val score = r.optInt("score", 0)
        if (RATING_ORDER.none { it.first == source } || score !in 1..100) return@mapNotNull null
        ExternalRating(source, score, if (r.has("votes")) r.optInt("votes").takeIf { it > 0 } else null)
    }.distinctBy { it.source }.sortedBy { r -> RATING_ORDER.indexOfFirst { it.first == r.source } }
}

/** "IMDb 87 · Rotten Tomatoes 83": the scores as one line, in the order they are shown. */
fun ratingsLine(ratings: List<ExternalRating>): String? =
    ratings.joinToString(" · ") { r -> "${RATING_ORDER.first { it.first == r.source }.second} ${r.score}" }.takeIf { it.isNotEmpty() }

/** [type] is "movie" or "tv"; [tmdbId] is the title's id on TMDb. */
suspend fun ModulesClient.ratings(type: String, tmdbId: Int): List<ExternalRating> = parseRatings(getObject("/v1/ratings/$type/$tmdbId"))
