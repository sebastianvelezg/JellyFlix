package app.jellyflix.tv.data

import androidx.annotation.StringRes
import app.jellyflix.tv.R
import org.jellyfin.sdk.model.api.BaseItemKind
import java.util.UUID

/** A title ready to show: everything the screens need, with no SDK types leaking out. */
data class MediaItem(
    val id: UUID,
    val title: String,
    /** The item's own name: for an episode that is the episode title, while [title] is the series. */
    val name: String,
    val subtitle: String?,
    val kind: BaseItemKind,
    val posterUrl: String?,
    val landscapeUrl: String?,
    val backdropUrl: String?,
    val overview: String?,
    val year: Int?,
    val runtimeMinutes: Int?,
    val genres: List<String>,
    val rating: Float?,
    val officialRating: String?,
    val progress: Float?,
    val resumeMs: Long,
    val played: Boolean,
    val favorite: Boolean,
    val seriesId: UUID?,
    val seasonId: UUID?,
    val episodeNumber: Int?,
    val seasonNumber: Int?,
    /** When it was last played (ms since the epoch), to order mixed lists such as "Continue watching". */
    val lastPlayedAt: Long? = null,
    /** Collections: how many titles it holds. */
    val childCount: Int? = null,
    /** A season or series: how many of its episodes are not watched yet (null when the server did not say). */
    val unplayedCount: Int? = null,
    val cast: List<CastMember> = emptyList(),
    /** The files of a title that has several (only filled in when the full title is loaded); fewer than two means no choice. */
    val versions: List<VersionOption> = emptyList(),
    /** What Play gives, per file (version id, in the file order); only filled in when the full title is loaded. */
    val playsAs: Map<String, PlaysAs> = emptyMap(),
    /** A movie: the id of the TMDb collection it belongs to, when the server knows it (only filled in when the full title is loaded). */
    val tmdbCollection: String? = null,
    /** The title's id on TMDb, when the server knows it (only filled in when the full title is loaded); the ratings module asks other sites by it. */
    val tmdbId: Int? = null,
    /** A music video: who performs it. A book or an audiobook: who wrote it, when the server says. */
    val artist: String? = null,
    /** A book: the format of its file in lower case ("epub", "pdf"), when the server says. */
    val format: String? = null,
    /** How long it runs, in milliseconds (an audiobook is played as a long song). */
    val runtimeMs: Long? = null,
    /** A music video: the folder it is in, whose other videos follow it when it is played on its own. */
    val parentId: UUID? = null,
    /** My rating: true is a thumb up, false a thumb down, null none. */
    val likes: Boolean? = null,
    /** Trailers kept on the server (they play here) and the YouTube address of one the server only knows by link (only filled in when the full title is loaded). */
    val localTrailers: Int = 0,
    val youtubeTrailer: String? = null,
    /** The title's name drawn as artwork (transparent), shown in place of the plain title where there is one; an episode has its series'. */
    val logoUrl: String? = null,
) {
    val isPlayable get() = kind == BaseItemKind.MOVIE || kind == BaseItemKind.EPISODE || kind == BaseItemKind.MUSIC_VIDEO || kind == BaseItemKind.TV_CHANNEL

    /** A live TV channel: it has no end and no place to resume from. */
    val isChannel get() = kind == BaseItemKind.TV_CHANNEL

    /** A book to read (this TV cannot show one: it offers audiobooks only). */
    val isBook get() = kind == BaseItemKind.BOOK

    /** A book read aloud: it plays in the music player. */
    val isAudiobook get() = kind == BaseItemKind.AUDIO_BOOK

    /** The audiobook as an item of the music player's queue. */
    fun toAudiobookSong() = Song(
        id = id,
        name = name,
        artist = artist.orEmpty(),
        album = "",
        albumId = null,
        trackNumber = null,
        durationMs = runtimeMs,
        coverUrl = posterUrl,
    )
}

/** [total] is null when the page was asked for without a count: the first page of a list says how many there are, the next ones do not. */
data class Page<T>(val items: List<T>, val total: Int?)

/** What a library list shows. */
enum class Section { Movies, Series, Anime, MusicVideos, Books, Collections }

data class Lib(val id: UUID, val name: String)

/** The user's libraries by kind. Anime is a TV library whose name says so ("Animation" stays under Series). */
data class Libraries(
    val movies: List<Lib>,
    val series: List<Lib>,
    val anime: List<Lib>,
    val music: List<Lib>,
    val musicVideos: List<Lib> = emptyList(),
    val books: List<Lib> = emptyList(),
    /** The server's Live TV view, when the account has channels. */
    val liveTv: List<Lib> = emptyList(),
) {
    /** Series and anime together, for rows and picks that mix them. */
    val shows: List<Lib> get() = series + anime
    val hasVideo: Boolean get() = movies.isNotEmpty() || shows.isNotEmpty() || musicVideos.isNotEmpty()
    /** Something to put on the main page: video, or books (whose rows have no banner). */
    val hasTitles: Boolean get() = hasVideo || books.isNotEmpty()
    val isEmpty: Boolean get() = !hasTitles && music.isEmpty() && liveTv.isEmpty()
}

/** Someone credited on a title (an actor), with their picture when the server has one. */
data class CastMember(val id: UUID, val name: String, val role: String?, val imageUrl: String?)

/** A random series nobody has started, and the episode to begin with. */
data class FreshSeries(val show: MediaItem, val episode: MediaItem)

/** A stretch of a video the viewer may want to skip. */
enum class SegmentKind { Intro, Recap, Outro, Preview }

data class Segment(val kind: SegmentKind, val startMs: Long, val endMs: Long)

/** How a library can be ordered; the labels live in strings.xml. */
enum class SortOption(@StringRes val label: Int) {
    Added(R.string.sort_added),
    Name(R.string.sort_name),
    Year(R.string.sort_year),
    Rating(R.string.sort_rating),
}

/** One audio or subtitle choice in a file. */
data class Track(
    val index: Int,
    val label: String,
    val language: String?,
    /** A subtitle made of text (not a picture): only those can be read and drawn as a second line. */
    val text: Boolean = true,
)

/**
 * How to play one title: where to load it and which tracks it has.
 * [transcoding] is true when the server converts the video (a stream the TV cannot play as it is).
 */
data class PlaybackPlan(
    val item: MediaItem,
    val url: String,
    val transcoding: Boolean,
    val mediaSourceId: String,
    val playSessionId: String?,
    val audioTracks: List<Track>,
    val subtitleTracks: List<Track>,
    val audioIndex: Int?,
    val subtitleIndex: Int?,
    /** A text subtitle delivered as a separate file; null when off, burned in or inside the stream. */
    val subtitleUrl: String?,
    val subtitleLanguage: String?,
    /** The subtitle file is SubStation Alpha (`.ass`) as the file has it: the player draws its colours and places. */
    val subtitleStyled: Boolean = false,
    val startMs: Long,
    /** A live channel: the id of the stream the server opened for it (no end, no seeking, no resume point). */
    val liveStreamId: String? = null,
    /** False after a direct play failed on this TV, so later plans for the same title ask for a converted stream. */
    val directAllowed: Boolean,
    /** What the server said about the stream, for the Info panel. */
    val info: StreamInfo = StreamInfo(),
)

/** One collection pinned to Home: its name and the titles in it. */
data class PinnedRow(val id: String, val name: String, val items: List<MediaItem>)
