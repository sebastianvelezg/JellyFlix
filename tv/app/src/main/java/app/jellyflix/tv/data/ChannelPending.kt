package app.jellyflix.tv.data

import kotlin.math.abs
import org.json.JSONArray
import org.json.JSONObject

/**
 * Watching a retro TV channel plays a title like any other, so Jellyfin would keep the place where the viewer left it and offer it in
 * "Continue watching". A channel is not a place to resume: when the viewer leaves a program before the end, the place the title had before the
 * channel touched it is put back (the same rules as the web app's `core/modules/channelWatch.ts`). If the TV dies first (power cut, crash, the
 * network lost) what was written down here is used the next time the account is opened.
 */

/** A program played this far counts as watched (Jellyfin marks a title played near its end on its own). */
const val WATCHED_FRACTION = 0.9

/**
 * How far the place Jellyfin holds may be from where the channel's own playback left off and still count as "what the channel did". The
 * player reports its place every few seconds, so a little slack is normal; more means somebody else moved it.
 */
const val OWN_PLACE_SLACK_MS = 90_000L

/** An entry not touched for this long belongs to a viewer who is gone (the one watching keeps it fresh), so it is safe to tidy. */
const val PENDING_STALE_MS = 120_000L

/** How often the place being watched is written down. */
const val PENDING_SAVE_EVERY_MS = 10_000L

/**
 * Whether to put the place back: not for a program watched to the end, not when the title is already where it was, and not when Jellyfin holds a
 * place that is not where the channel left it (the same title was being watched meanwhile on another device: that is progress the viewer made).
 */
fun shouldPutBack(nowMs: Long, previousMs: Long, playedMs: Long, runtimeMs: Long): Boolean {
    if (runtimeMs > 0 && playedMs.toDouble() / runtimeMs >= WATCHED_FRACTION) return false
    if (nowMs == previousMs) return false
    if (abs(nowMs - playedMs) > OWN_PLACE_SLACK_MS) return false
    return true
}

/** A restore that has not happened yet: [resumeMs] is the place the title had before, [playedMs] how far the channel played it. */
data class PendingRestore(
    val userId: String,
    val itemId: String,
    val resumeMs: Long,
    val runtimeMs: Long,
    val playedMs: Long,
    /** The last time this entry was written (ms since the epoch). */
    val atMs: Long,
) {
    val key: String get() = "$userId|$itemId"
}

/** The pending restores, kept as text on the TV. All functions return a new copy. */
object ChannelPending {
    /** At most this many entries are kept (a channel leaves one at a time; a few means the TV died a few times). */
    private const val MAX = 40

    fun decode(text: String?): Map<String, PendingRestore> {
        if (text.isNullOrBlank()) return emptyMap()
        return runCatching {
            val array = JSONArray(text)
            buildMap {
                for (i in 0 until array.length()) {
                    val o = array.getJSONObject(i)
                    val e = PendingRestore(o.getString("userId"), o.getString("itemId"), o.getLong("resumeMs"), o.getLong("runtimeMs"), o.getLong("playedMs"), o.getLong("atMs"))
                    put(e.key, e)
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun encode(all: Map<String, PendingRestore>): String? {
        if (all.isEmpty()) return null
        val array = JSONArray()
        all.values.sortedByDescending { it.atMs }.take(MAX).forEach { e ->
            array.put(JSONObject().put("userId", e.userId).put("itemId", e.itemId).put("resumeMs", e.resumeMs).put("runtimeMs", e.runtimeMs).put("playedMs", e.playedMs).put("atMs", e.atMs))
        }
        return array.toString()
    }

    /**
     * A title starts to be watched on a channel, [playedMs] in (a program is joined where it is). Jellyfin is told that place as soon as the
     * player opens, so it has to be known here too: with 0, leaving before the picture came looked like progress made on another device.
     *
     * A title started over on the channel is still waiting for its own place: that one is kept, since [resumeMs] is by now the channel's.
     */
    fun mark(all: Map<String, PendingRestore>, userId: String, itemId: String, resumeMs: Long, runtimeMs: Long, nowMs: Long, playedMs: Long = 0): Map<String, PendingRestore> {
        val waiting = all["$userId|$itemId"]?.takeIf { nowMs - it.atMs < PENDING_STALE_MS }
        val e = PendingRestore(userId, itemId, waiting?.resumeMs ?: resumeMs, runtimeMs, playedMs, nowMs)
        return all + (e.key to e)
    }

    /** How far the channel has played the title (kept fresh while it is watched). */
    fun note(all: Map<String, PendingRestore>, userId: String, itemId: String, playedMs: Long, nowMs: Long): Map<String, PendingRestore> {
        val key = "$userId|$itemId"
        val e = all[key] ?: return all
        return all + (key to e.copy(playedMs = playedMs, atMs = nowMs))
    }

    /** The place was put back (or there was nothing to put back). */
    fun done(all: Map<String, PendingRestore>, userId: String, itemId: String): Map<String, PendingRestore> = all - "$userId|$itemId"

    /** What is left over for this account: entries that nobody has touched for a while. */
    fun due(all: Map<String, PendingRestore>, userId: String, nowMs: Long): List<PendingRestore> =
        all.values.filter { it.userId == userId && nowMs - it.atMs >= PENDING_STALE_MS }
}
