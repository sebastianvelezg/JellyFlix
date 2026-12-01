package app.jellyflix.tv.data

import androidx.annotation.StringRes
import app.jellyflix.tv.R
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

/** The centre of the ten bands of the equalizer, in hertz (the same as in the web app). */
val EQ_BANDS_HZ: List<Int> = listOf(31, 62, 125, 250, 500, 1000, 2000, 4000, 8000, 16000)

/** The equalizer's presets: ten gains in decibels, the same curves as in the web app (which also lets its viewer draw their own). */
enum class EqPreset(@StringRes val label: Int, val gains: List<Float>) {
    Flat(R.string.eq_flat, listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f)),
    Bass(R.string.eq_bass, listOf(6f, 5f, 4f, 2f, 0f, 0f, 0f, 0f, 0f, 0f)),
    Treble(R.string.eq_treble, listOf(0f, 0f, 0f, 0f, 0f, 1f, 2f, 4f, 5f, 6f)),
    Vocal(R.string.eq_vocal, listOf(-2f, -2f, -1f, 1f, 3f, 4f, 3f, 1f, 0f, -1f)),
    Rock(R.string.eq_rock, listOf(5f, 4f, 2f, 0f, -1f, -1f, 1f, 3f, 4f, 5f)),
    Classical(R.string.eq_classical, listOf(0f, 0f, 0f, 0f, 0f, 0f, -2f, -2f, -2f, -4f)),
    Loudness(R.string.eq_loudness, listOf(5f, 3f, 0f, 0f, -1f, 0f, 0f, 1f, 3f, 4f)),
}

/**
 * The level (in millibels, a hundredth of a decibel) for each band of a device's equalizer, which has its own few bands (often five), from
 * the curve of ten gains: the gain at a band's centre is read off the curve between its two nearest points (straight on a scale of
 * pitch, not of hertz), then kept inside what the device allows. [centersMilliHz] is how Android reports the centres.
 */
fun deviceBandLevels(gains: List<Float>, centersMilliHz: List<Int>, minMb: Int, maxMb: Int): List<Int> {
    require(gains.size == EQ_BANDS_HZ.size) { "ten gains" }
    return centersMilliHz.map { milli ->
        val hz = max(1.0, milli / 1000.0)
        val gain = when {
            hz <= EQ_BANDS_HZ.first() -> gains.first()
            hz >= EQ_BANDS_HZ.last() -> gains.last()
            else -> {
                val upper = EQ_BANDS_HZ.indexOfFirst { it >= hz }
                val lower = upper - 1
                val t = ((ln(hz) - ln(EQ_BANDS_HZ[lower].toDouble())) / (ln(EQ_BANDS_HZ[upper].toDouble()) - ln(EQ_BANDS_HZ[lower].toDouble()))).toFloat()
                gains[lower] + (gains[upper] - gains[lower]) * t
            }
        }
        (gain * 100f).roundToInt().coerceIn(minMb, maxMb)
    }
}

/**
 * What a song's volume is multiplied by so songs sound about as loud as each other: the server measures each one and says how many decibels
 * it needs (mostly a negative number). Only lowering is done, never raising, because a boost could clip. Off, unknown or nonsense values leave the
 * song as it is; it is never lowered below a twentieth.
 */
fun levelingFactor(gainDb: Float?, on: Boolean): Float {
    if (!on || gainDb == null || gainDb.isNaN() || gainDb.isInfinite()) return 1f
    return 10.0.pow(gainDb / 20.0).toFloat().coerceIn(0.05f, 1f)
}
