package app.jellyflix.tv

import app.jellyflix.tv.data.JellyfinRepository
import app.jellyflix.tv.data.PlaybackPlan
import app.jellyflix.tv.data.SUBTITLES_OFF
import app.jellyflix.tv.data.SessionStore
import app.jellyflix.tv.data.Session
import app.jellyflix.tv.data.SubtitleCue
import app.jellyflix.tv.data.Track
import app.jellyflix.tv.data.pickSecondSubtitle
import app.jellyflix.tv.data.withSeriesTracks

/**
 * The second line of subtitles of the player: which track it starts with (the language the viewer last chose for the series), the lines of
 * a track, and what to remember when the viewer picks one. See `data/SecondSubtitle.kt` for how it is read and drawn.
 */
class SecondSubtitleController(
    private val repo: JellyfinRepository,
    private val store: SessionStore,
    private val session: () -> Session?,
) {
    /** The track the second line starts with in [plan]'s episode, or null (none remembered, or turned off, or the episode has none). */
    fun initial(plan: PlaybackPlan): Track? {
        val series = plan.item.seriesId?.toString() ?: return null
        val language = store.seriesTracks[series]?.secondLanguage
        return pickSecondSubtitle(plan.subtitleTracks, plan.subtitleIndex, language)
    }

    /** The lines of [trackIndex] of [plan]'s title (empty if they cannot be had). */
    suspend fun cues(plan: PlaybackPlan, trackIndex: Int): List<SubtitleCue> {
        val s = session() ?: return emptyList()
        return repo.secondSubtitle(s, plan, trackIndex)
    }

    /** The viewer picked [track] (null: none) as the second line: for an episode, the series remembers its language. */
    fun chosen(plan: PlaybackPlan, track: Track?) {
        val series = plan.item.seriesId?.toString() ?: return
        val language = if (track == null) SUBTITLES_OFF else track.language ?: return
        store.seriesTracks = withSeriesTracks(store.seriesTracks, series) { it.copy(secondLanguage = language) }
    }
}
