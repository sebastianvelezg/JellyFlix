package app.jellyflix.tv.data

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * `AppViewModel` keeps growing every time something is added to the TV, and every change then touches the same file. This fails when it
 * passes a ceiling, to say: make a controller for the new zone (like `LiveTvController`, `SyncPlayController`, `KidsController`...) instead of
 * adding to it. Lower the ceiling when a zone is taken out; never raise it.
 */
class ViewModelSizeTest {
    private val ceiling = 2_520

    private fun source(name: String): File =
        listOf("src/main/java/app/jellyflix/tv/$name", "tv/app/src/main/java/app/jellyflix/tv/$name").map(::File).first { it.exists() }

    @Test
    fun theViewModelStaysUnderItsCeiling() {
        val lines = source("AppViewModel.kt").readLines().size
        assertTrue("AppViewModel.kt has $lines lines (ceiling $ceiling): put the new zone in a controller of its own", lines <= ceiling)
    }

    @Test
    fun theRepositoryStaysUnderItsCeiling() {
        val lines = source("data/JellyfinRepository.kt").readLines().size
        assertTrue("JellyfinRepository.kt has $lines lines (ceiling 1950): put the new area in a class of its own", lines <= 1_950)
    }
}
