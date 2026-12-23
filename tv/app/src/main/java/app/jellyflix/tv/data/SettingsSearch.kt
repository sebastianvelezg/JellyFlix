package app.jellyflix.tv.data

import java.text.Normalizer

/** Lower case and without accents, so "subtitulos" finds "Subt\u00edtulos". */
private fun String.plain(): String = Normalizer.normalize(lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

/**
 * The places in [labels] that a typed search finds: every word typed must be in the label (case and accents do not matter). Then come
 * those found with the help of what is known about them ([about], one for each label: their section's name and other words for them), so
 * "subtitles" also finds the size and the colour of the subtitles, and "audio" the volume, whose own names do not say it. An empty search
 * finds nothing.
 */
fun settingsMatches(query: String, labels: List<String>, about: List<String> = emptyList()): List<Int> {
    val words = query.plain().split(' ').filter { it.isNotBlank() }
    if (words.isEmpty()) return emptyList()
    val byLabel = labels.indices.filter { i -> labels[i].plain().let { label -> words.all { it in label } } }
    val byAbout = labels.indices.filter { i -> "${labels[i]} ${about.getOrElse(i) { "" }}".plain().let { both -> words.all { it in both } } }
    return byLabel + (byAbout - byLabel.toSet())
}
