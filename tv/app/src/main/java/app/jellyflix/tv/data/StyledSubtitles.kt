package app.jellyflix.tv.data

import org.jellyfin.sdk.model.api.SubtitleDeliveryMethod
import org.jellyfin.sdk.model.api.SubtitleProfile

/**
 * The subtitle profiles that ask the server for SubStation Alpha subtitles (`.ass` and `.ssa`) as they are, which the player
 * then draws with their own colours and places. Empty when the viewer wants every subtitle in their own style: the server then
 * converts them to WebVTT, as for any other text format.
 */
internal fun styledSubtitleProfiles(wanted: Boolean): List<SubtitleProfile> =
    if (wanted) listOf("ass", "ssa").map { SubtitleProfile(format = it, method = SubtitleDeliveryMethod.EXTERNAL) } else emptyList()

/** Whether a subtitle file's address (the server's delivery URL) names a SubStation Alpha file, by the end of its path. */
internal fun isStyledSubtitleFile(deliveryUrl: String?): Boolean {
    val path = deliveryUrl?.substringBefore('?')?.lowercase() ?: return false
    return path.endsWith(".ass") || path.endsWith(".ssa")
}
