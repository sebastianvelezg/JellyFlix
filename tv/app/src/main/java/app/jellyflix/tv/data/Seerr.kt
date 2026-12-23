package app.jellyflix.tv.data

import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder

/**
 * What the Seerr module of the modules container says (see `modules/contract/index.ts`): a title Seerr knows, where it stands, what this
 * person may ask for, and their own requests. The container does the asking as this person's own Seerr account; the TV only reads.
 */

/** Where a title stands: "available", "partial", "processing", "pending", "blocked" or "none". */
data class SeerrTitle(
    /** "movie" or "tv". */
    val mediaType: String,
    /** The TMDb id (what a request uses). */
    val id: Int,
    val title: String,
    val year: Int?,
    val overview: String?,
    /** A TMDb picture path such as "/abc.jpg" (the container only sends paths of that form). */
    val posterPath: String?,
    val status: String,
    /** The title's id in Jellyfin, when Seerr says it is in the library. */
    val jellyfinId: String?,
) {
    val isSeries: Boolean get() = mediaType == "tv"
    /** Nothing of it is in the library or on its way: it can be asked for as a whole. */
    val canAsk: Boolean get() = status == "none"
    /** A series with some seasons missing can be asked for again. */
    val canAskMore: Boolean get() = status == "none" || status == "partial"
}

data class SeerrSeason(val number: Int, val name: String, val episodes: Int?, val status: String)

data class SeerrDetail(val title: SeerrTitle, val tagline: String?, val seasons: List<SeerrSeason>, val backdropPath: String? = null)

data class SeerrQuota(val limit: Int?, val days: Int?, val used: Int, val remaining: Int?, val restricted: Boolean)

data class SeerrMe(val canMovie: Boolean, val canTv: Boolean, val movieQuota: SeerrQuota?, val tvQuota: SeerrQuota?) {
    fun canRequest(type: String): Boolean = if (type == "tv") canTv else canMovie
    fun quotaOf(type: String): SeerrQuota? = if (type == "tv") tvQuota else movieQuota
}

data class SeerrSearch(val page: Int, val totalPages: Int, val results: List<SeerrTitle>)

data class SeerrRequestView(
    val id: Int,
    val mediaType: String,
    val mediaId: Int,
    val title: String,
    val posterPath: String?,
    /** "pending", "approved", "declined", "failed" or "completed". */
    val status: String,
    /** Where the title itself stands. */
    val mediaStatus: String,
    val jellyfinId: String?,
)

data class SeerrRequests(val page: Int, val totalPages: Int, val results: List<SeerrRequestView>)

private fun JSONObject.text(name: String): String? = if (isNull(name)) null else optString(name).takeIf { it.isNotEmpty() }
private fun JSONObject.number(name: String): Int? = if (isNull(name) || !has(name)) null else optInt(name)

/** A TMDb picture path is only kept when it is the plain form the container sends: it is put into an address. */
fun safePosterPath(path: String?): String? = path?.takeIf { Regex("^/[A-Za-z0-9._-]{1,120}$").matches(it) }

/** The address of a poster on TMDb's picture server, or null. */
fun seerrPosterUrl(path: String?): String? = safePosterPath(path)?.let { "https://image.tmdb.org/t/p/w342$it" }

/** The address of a wide picture on TMDb's picture server, or null. */
fun seerrBackdropUrl(path: String?): String? = safePosterPath(path)?.let { "https://image.tmdb.org/t/p/w1280$it" }

/** A Jellyfin id as the container sends it (letters, digits, dashes); anything else is dropped. */
private fun safeJellyfinId(id: String?): String? = id?.takeIf { Regex("^[A-Za-z0-9-]{4,64}$").matches(it) }

fun parseSeerrTitle(o: JSONObject): SeerrTitle? {
    val type = o.optString("mediaType")
    val id = o.number("id") ?: return null
    if ((type != "movie" && type != "tv") || id < 1) return null
    val name = o.text("title") ?: return null
    return SeerrTitle(
        mediaType = type,
        id = id,
        title = name,
        year = o.number("year"),
        overview = o.text("overview"),
        posterPath = safePosterPath(o.text("posterPath")),
        status = o.text("status") ?: "none",
        jellyfinId = safeJellyfinId(o.text("jellyfinId")),
    )
}

fun parseSeerrDetail(o: JSONObject): SeerrDetail? {
    val title = parseSeerrTitle(o) ?: return null
    val seasons = o.optJSONArray("seasons")?.let { a ->
        (0 until a.length()).mapNotNull { i ->
            val s = a.optJSONObject(i) ?: return@mapNotNull null
            val n = s.number("number") ?: return@mapNotNull null
            SeerrSeason(n, s.optString("name"), s.number("episodes"), s.text("status") ?: "none")
        }
    } ?: emptyList()
    return SeerrDetail(title, o.text("tagline"), seasons, safePosterPath(o.text("backdropPath")))
}

private fun parseQuota(o: JSONObject?): SeerrQuota? = o?.let {
    SeerrQuota(it.number("limit"), it.number("days"), it.optInt("used", 0), it.number("remaining"), it.optBoolean("restricted"))
}

fun parseSeerrMe(o: JSONObject): SeerrMe {
    val can = o.optJSONObject("canRequest")
    val quota = o.optJSONObject("quota")
    return SeerrMe(can?.optBoolean("movie") == true, can?.optBoolean("tv") == true, parseQuota(quota?.optJSONObject("movie")), parseQuota(quota?.optJSONObject("tv")))
}

fun parseSeerrSearch(o: JSONObject): SeerrSearch {
    val list = o.optJSONArray("results") ?: JSONArray()
    return SeerrSearch(o.optInt("page", 1), o.optInt("totalPages", 1), (0 until list.length()).mapNotNull { i -> list.optJSONObject(i)?.let(::parseSeerrTitle) })
}

fun parseSeerrRequests(o: JSONObject): SeerrRequests {
    val list = o.optJSONArray("results") ?: JSONArray()
    val rows = (0 until list.length()).mapNotNull { i ->
        val r = list.optJSONObject(i) ?: return@mapNotNull null
        val type = r.optString("mediaType")
        val id = r.number("id") ?: return@mapNotNull null
        val media = r.number("mediaId") ?: return@mapNotNull null
        if (type != "movie" && type != "tv") return@mapNotNull null
        SeerrRequestView(id, type, media, r.optString("title"), safePosterPath(r.text("posterPath")), r.text("status") ?: "pending", r.text("mediaStatus") ?: "none", safeJellyfinId(r.text("jellyfinId")))
    }
    return SeerrRequests(o.optInt("page", 1), o.optInt("totalPages", 1), rows)
}

// ---- The calls ------------------------------------------------------------------------------------------------------

suspend fun ModulesClient.seerrMe(): SeerrMe = parseSeerrMe(getObject("/v1/seerr/me"))

suspend fun ModulesClient.seerrSearch(query: String, page: Int = 1): SeerrSearch =
    parseSeerrSearch(getObject("/v1/seerr/search?query=${URLEncoder.encode(query, "UTF-8").replace("+", "%20")}&page=$page"))

suspend fun ModulesClient.seerrTitle(type: String, id: Int): SeerrDetail =
    parseSeerrDetail(getObject("/v1/seerr/title/$type/$id")) ?: throw ModulesException(502, "Seerr sent a title that could not be read.")

/** Asks for the title (every season of a series). Answers the new request's number. */
suspend fun ModulesClient.seerrRequest(type: String, id: Int): Int {
    val body = JSONObject().put("mediaType", type).put("mediaId", id)
    if (type == "tv") body.put("seasons", "all")
    return postObject("/v1/seerr/requests", body).optInt("requestId", 0)
}

suspend fun ModulesClient.seerrMyRequests(page: Int = 1): SeerrRequests = parseSeerrRequests(getObject("/v1/seerr/requests?page=$page"))
