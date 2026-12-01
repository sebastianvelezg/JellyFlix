package app.jellyflix.tv.data

/**
 * A second line of subtitles (the web app has one too): the player draws a single text track, so the second one is read from the server as
 * plain text and drawn by the app above the picture, following the player's clock. It is for a viewer learning a language, who wants the
 * original and their own at once.
 */

/** One line of dialogue and the stretch of the video it is shown in. */
data class SubtitleCue(val startMs: Long, val endMs: Long, val text: String)

/** A subtitle file bigger than this is not read (a real one is a few hundred kilobytes). */
const val SECOND_SUBTITLE_MAX_BYTES = 4L * 1024 * 1024

/** At most this many cues are kept, so a broken file cannot fill the memory. */
const val SECOND_SUBTITLE_MAX_CUES = 20_000

private val TIMING = Regex("""(?:(\d{1,2}):)?(\d{1,2}):(\d{2})[.,](\d{1,3})\s*-->\s*(?:(\d{1,2}):)?(\d{1,2}):(\d{2})[.,](\d{1,3})""")
private val MARKUP = Regex("""<[^>]*>|\{\\[^}]*\}""")

private fun toMs(hours: String, minutes: String, seconds: String, fraction: String): Long {
    val ms = fraction.padEnd(3, '0').take(3).toLong()
    return ((hours.ifEmpty { "0" }.toLong() * 60 + minutes.toLong()) * 60 + seconds.toLong()) * 1000 + ms
}

private fun clean(line: String): String =
    MARKUP.replace(line, "")
        .replace("&nbsp;", " ").replace("&lt;", "<").replace("&gt;", ">").replace("&amp;", "&")
        .trim()

/**
 * The cues of a WebVTT or SubRip (`.srt`) file, in order of start. Notes, styles and anything unreadable are skipped; markup (`<i>`, `{\an8}`)
 * is dropped, since the second line is drawn in the viewer's own style.
 */
fun parseSubtitleCues(text: String): List<SubtitleCue> {
    val out = ArrayList<SubtitleCue>()
    val blocks = text.replace("\r\n", "\n").replace('\r', '\n').split(Regex("\n{2,}"))
    for (block in blocks) {
        if (out.size >= SECOND_SUBTITLE_MAX_CUES) break
        val lines = block.split('\n')
        val at = lines.indexOfFirst { it.contains("-->") }
        if (at < 0) continue
        val m = TIMING.find(lines[at]) ?: continue
        val g = m.groupValues
        val start = toMs(g[1], g[2], g[3], g[4])
        val end = toMs(g[5], g[6], g[7], g[8])
        val body = lines.drop(at + 1).map { clean(it) }.filter { it.isNotEmpty() }.joinToString("\n")
        if (body.isEmpty() || end <= start) continue
        out.add(SubtitleCue(start, end, body))
    }
    out.sortBy { it.startMs }
    return out
}

/** What is said at [ms] (two cues that overlap are both shown), or null when nothing is. [cues] must be in order of start. */
fun subtitleAt(cues: List<SubtitleCue>, ms: Long): String? {
    if (cues.isEmpty()) return null
    var lo = 0
    var hi = cues.size - 1
    var last = -1
    while (lo <= hi) {
        val mid = (lo + hi) ushr 1
        if (cues[mid].startMs <= ms) { last = mid; lo = mid + 1 } else hi = mid - 1
    }
    if (last < 0) return null
    // A cue that began earlier may still be on: look back a few.
    val active = (last downTo maxOf(0, last - 3)).map { cues[it] }.filter { ms < it.endMs }.reversed()
    return active.takeIf { it.isNotEmpty() }?.joinToString("\n") { it.text }
}

/** The subtitle tracks that can be the second line: text ones (a picture-based subtitle cannot be read), other than the one on screen. */
fun secondChoices(tracks: List<Track>, primary: Int?): List<Track> = tracks.filter { it.text && it.index != primary }

/**
 * The track to switch on as a second line at the start of an episode: the one in the remembered [language] (see [SeriesTracks]), if it is
 * one of [secondChoices]. Null when none was remembered, the viewer turned it off, or the episode has none in that language.
 */
fun pickSecondSubtitle(tracks: List<Track>, primary: Int?, language: String?): Track? {
    if (language.isNullOrBlank()) return null
    val choices = secondChoices(tracks, primary)
    val index = pickSubtitleIndex(choices, language) ?: return null
    return choices.firstOrNull { it.index == index }
}
