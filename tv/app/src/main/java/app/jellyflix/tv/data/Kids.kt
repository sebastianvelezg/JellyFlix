package app.jellyflix.tv.data

/**
 * Kids mode: what a child may see on this TV. The rules are pure and live here (the same as the web app's `core/parental.ts`); the
 * repository asks [blockedByKids] about every title it is about to show, so a blocked one never reaches a screen.
 *
 * The limit is the age rating chosen (its number comes from the server's own list, so "PG" or "TV-14" mean what the server says).
 * A title with no rating, or one the server cannot rank, is blocked: a child's view is the cautious one. The mode guards the use of this
 * TV; for real protection the administrator also sets the account's highest rating in Jellyfin.
 */
class KidsGuard(
    /** The highest rating allowed, as the server writes it ("PG"). */
    val maxName: String,
    /** Its number in the server's list of ratings. */
    val maxValue: Int,
    /** Every rating the server knows, lower case, with its number. */
    val ratings: Map<String, Int>,
    /** The series that pass the limit, so that their episodes and seasons (which often carry no rating of their own) pass too. */
    val allowedSeries: Set<String>,
)

/**
 * The limit in force while the real one is still being read from the server (or could not be): every title that carries a rating is blocked, and
 * music, channels and the like pass. A child's view is never left open for the moment it takes to ask.
 */
fun blockEverythingRated(maxName: String): KidsGuard = KidsGuard(maxName, -1, emptyMap(), emptySet())

/** The number of a rating, or null when the server has no such rating. */
fun ratingValue(name: String?, ratings: Map<String, Int>): Int? = name?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }?.let { ratings[it] }

/** What kinds of title carry an age rating (Jellyfin's type names); music, folders, people and channels do not, and always pass. */
private val RATED = setOf("Movie", "Series", "MusicVideo", "BoxSet", "Video", "Trailer", "Book", "AudioBook", "Program")

/** These usually have none of their own: they follow their series. */
private val FOLLOWS_SERIES = setOf("Season", "Episode")

/** True when a title (by its kind, rating, id and the series it belongs to) may not be shown to a child. Ids as the server writes them, in any case. */
fun blockedByKids(type: String?, officialRating: String?, id: String?, seriesId: String?, g: KidsGuard): Boolean {
    val kind = type.orEmpty()
    if (kind in FOLLOWS_SERIES) {
        if (seriesId != null && seriesId.normalizedId() in g.allowedSeries) return false
        val own = ratingValue(officialRating, g.ratings)
        return own == null || own > g.maxValue
    }
    if (kind !in RATED) return false
    if (kind == "Series" && id != null && id.normalizedId() in g.allowedSeries) return false
    val value = ratingValue(officialRating, g.ratings)
    return value == null || value > g.maxValue
}

/** An id the way the guard compares them: lower case, no dashes. */
fun String.normalizedId(): String = lowercase().replace("-", "")

/**
 * The ratings a person can choose as the limit, from the server's list: one name for each number, the lowest first, and only a handful of
 * the lowest ones (a child's limit is never "adults only"). [list] is (name, number) pairs as the server sends them.
 */
fun kidsRatingChoices(list: List<Pair<String, Int>>, most: Int = 6): List<Pair<String, Int>> =
    list.filter { it.first.isNotBlank() }
        .groupBy { it.second }
        .toSortedMap()
        .map { (_, same) -> same.first() }
        .take(most)
