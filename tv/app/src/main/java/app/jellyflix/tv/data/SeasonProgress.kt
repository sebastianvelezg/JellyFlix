package app.jellyflix.tv.data

/** How much of a season has been watched: [watched] of [total] episodes. */
data class SeasonProgress(val watched: Int, val total: Int) {
    val complete: Boolean get() = watched >= total
}

/**
 * How much of a season is watched, from the counts the server gives: its episodes and how many are not watched yet. Null when the server gave
 * no counts or the season is empty. Nonsense is kept inside the season.
 */
fun seasonProgress(episodeCount: Int?, unwatchedCount: Int?): SeasonProgress? {
    if (episodeCount == null || unwatchedCount == null || episodeCount <= 0) return null
    val left = unwatchedCount.coerceIn(0, episodeCount)
    return SeasonProgress(episodeCount - left, episodeCount)
}
