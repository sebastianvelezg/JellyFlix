package app.jellyflix.tv

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.jellyflix.tv.data.JellyfinRepository
import app.jellyflix.tv.data.MediaItem
import app.jellyflix.tv.data.ScreensaverRating
import app.jellyflix.tv.data.ScreensaverSource
import app.jellyflix.tv.data.Session
import app.jellyflix.tv.data.TvSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * The screensaver: pictures from the library over the screen after the chosen time without a key press, when nothing is playing or being
 * started. Like the other controllers it is given only what it needs: the session, the settings, a way to launch work and whether something
 * (a video, the music player, a title being started) keeps the screen from being covered.
 */
class ScreensaverController(
    private val launch: (suspend CoroutineScope.() -> Unit) -> Job,
    private val repo: JellyfinRepository,
    private val session: () -> Session?,
    private val settings: () -> TvSettings,
    /** True while something that should not be covered is on screen or being started. */
    private val occupied: () -> Boolean,
    private val ioContext: kotlin.coroutines.CoroutineContext = Dispatchers.IO,
) {
    /** True while the screensaver covers the screen; any key takes it away. */
    var shown by mutableStateOf(false)
        private set
    var pictures by mutableStateOf<List<MediaItem>>(emptyList())
        private set

    private var lastInput = SystemClock.elapsedRealtime()
    private var picturesFor: Pair<ScreensaverSource, ScreensaverRating>? = null

    /** A key was pressed: the idle time starts again and a screensaver that was showing goes. */
    fun userActivity() {
        lastInput = SystemClock.elapsedRealtime()
        shown = false
    }

    /** Looks now and then whether it is time. */
    fun start() {
        launch {
            while (true) {
                delay(CHECK_MS)
                showIfIdle()
            }
        }
    }

    /** The pictures belong to the account that was signed in: the next one asks for its own. */
    fun reset() {
        shown = false
        pictures = emptyList()
        picturesFor = null
    }

    /** Shows the screensaver when it is on, nothing has been pressed for as long as chosen, and nothing is playing or being started. */
    private suspend fun showIfIdle() {
        val s = session() ?: return
        val current = settings()
        val minutes = current.screensaver.minutes
        if (minutes <= 0 || shown || occupied()) return
        if (SystemClock.elapsedRealtime() - lastInput < minutes * 60_000L) return
        val wanted = current.screensaverSource to current.screensaverRating
        if (picturesFor != wanted || pictures.isEmpty()) {
            pictures = runCatching { withContext(ioContext) { repo.screensaverPictures(s, wanted.first, wanted.second) } }.getOrDefault(emptyList())
            picturesFor = wanted
        }
        // Nothing to show (no backdrops, or none within the rating): wait the whole time again before looking once more.
        if (pictures.isEmpty()) lastInput = SystemClock.elapsedRealtime() else shown = true
    }

    private companion object {
        const val CHECK_MS = 10_000L
    }
}
