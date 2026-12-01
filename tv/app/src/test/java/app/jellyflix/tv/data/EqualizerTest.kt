package app.jellyflix.tv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EqualizerTest {
    @Test
    fun everyPresetHasOneGainPerBandInsideTheRange() {
        for (preset in EqPreset.entries) {
            assertEquals(EQ_BANDS_HZ.size, preset.gains.size)
            assertTrue(preset.gains.all { it in -12f..12f })
        }
        assertTrue(EqPreset.Flat.gains.all { it == 0f })
    }

    @Test
    fun aFlatCurveLeavesEveryDeviceBandAtZero() {
        val levels = deviceBandLevels(EqPreset.Flat.gains, listOf(60_000, 230_000, 910_000, 3_600_000, 14_000_000), -1500, 1500)
        assertEquals(listOf(0, 0, 0, 0, 0), levels)
    }

    @Test
    fun aBassBoostRaisesTheLowBandsMostAndLeavesTheHighOnesAlone() {
        val levels = deviceBandLevels(EqPreset.Bass.gains, listOf(60_000, 230_000, 910_000, 3_600_000, 14_000_000), -1500, 1500)
        assertTrue(levels[0] > levels[1])
        assertTrue(levels[1] > levels[2])
        assertEquals(0, levels[4])
    }

    @Test
    fun aBandBetweenTwoPointsTakesAValueBetweenThem() {
        // 707 Hz is half way (in pitch) between the 500 and the 1000 Hz bands: gains 3 and 4 in the vocal curve.
        val level = deviceBandLevels(EqPreset.Vocal.gains, listOf(707_000), -1500, 1500).single()
        assertTrue(level in 300..400)
        assertEquals(350.0, level.toDouble(), 5.0)
    }

    @Test
    fun theLevelStaysInsideWhatTheDeviceAllows() {
        val levels = deviceBandLevels(EqPreset.Bass.gains, listOf(31_000), -300, 300)
        assertEquals(300, levels.single())
    }

    @Test
    fun levellingOnlyLowersAndOnlyWhenAsked() {
        assertEquals(1f, levelingFactor(-6f, false), 0f)
        assertEquals(1f, levelingFactor(null, true), 0f)
        assertEquals(1f, levelingFactor(Float.NaN, true), 0f)
        assertEquals(0.501f, levelingFactor(-6f, true), 0.002f)
        assertEquals(1f, levelingFactor(8f, true), 0f)
        assertEquals(0.05f, levelingFactor(-80f, true), 0f)
    }

    @Test
    fun theChoicesAreRememberedAndOffByDefault() {
        assertEquals(EqPreset.Flat, TvSettings().eq)
        assertFalse(TvSettings().volumeLeveling)
        val chosen = TvSettings(eq = EqPreset.Rock, volumeLeveling = true)
        val stored = chosen.encode()
        assertEquals(chosen, TvSettings.decode { stored[it] })
    }
}
