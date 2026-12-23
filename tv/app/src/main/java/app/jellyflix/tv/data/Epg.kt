package app.jellyflix.tv.data

/** One programme of a guide, whatever it comes from (a retro TV channel or a live one). Times are seconds since the epoch. */
data class EpgProgram(
    val id: String,
    val start: Long,
    val end: Long,
    val title: String,
    /** The episode, or whatever else goes under the title. */
    val note: String? = null,
    /** Its title may not be shown to this account. */
    val unavailable: Boolean = false,
)

/** A channel's line of the guide. */
data class EpgRow(val id: String, val programs: List<EpgProgram>)

/** A piece of a guide's line: a programme, or (when [program] is null) a stretch the guide knows nothing about. */
data class EpgCell(val start: Long, val end: Long, val program: EpgProgram?)

/** The half hour that [time] is in: where a guide starts. */
fun halfHourOf(time: Long): Long = time - Math.floorMod(time, 1800L)

/** The times written along the top of a guide from [from] to [to]: every half hour. */
fun epgMarks(from: Long, to: Long): List<Long> = generateSequence(from) { it + 1800 }.takeWhile { it < to }.toList()

/**
 * A channel's line between [from] and [to] without holes, so that every cell sits under its time: what began earlier is cut at [from],
 * what goes on is cut at [to], programmes that overlap give way to the one that started first, and the gaps become empty cells.
 */
fun epgCells(programs: List<EpgProgram>, from: Long, to: Long): List<EpgCell> {
    val cells = ArrayList<EpgCell>()
    var at = from
    for (program in programs.sortedBy { it.start }) {
        val start = maxOf(program.start, at)
        val end = minOf(program.end, to)
        if (end <= start) continue
        // A gap of a few seconds is only rounding: the next programme is stretched back over it.
        if (start - at >= 60) cells += EpgCell(at, start, null)
        cells += EpgCell(if (start - at >= 60) start else at, end, program)
        at = end
    }
    if (to - at >= 60) cells += EpgCell(at, to, null)
    return cells
}
