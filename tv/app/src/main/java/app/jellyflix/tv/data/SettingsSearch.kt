package app.jellyflix.tv.data

import java.text.Normalizer

/** Lower case and without accents, so "subtitulos" finds "Subt\u00edtulos". */
private fun String.plain(): String = Normalizer.normalize(lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")

/**
 * The places in [labels] that a typed search finds, in order: every word typed must be in the label (case and accents do not matter).
 * An empty search finds nothing.
 */
fun settingsMatches(query: String, labels: List<String>): List<Int> {
    val words = query.plain().split(' ').filter { it.isNotBlank() }
    if (words.isEmpty()) return emptyList()
    return labels.indices.filter { i ->
        val label = labels[i].plain()
        words.all { it in label }
    }
}
