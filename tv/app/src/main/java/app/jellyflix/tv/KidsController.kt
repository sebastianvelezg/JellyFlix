package app.jellyflix.tv

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.jellyflix.tv.data.JellyfinRepository
import app.jellyflix.tv.data.Session
import app.jellyflix.tv.data.SessionStore
import app.jellyflix.tv.data.blockEverythingRated
import app.jellyflix.tv.data.kidsRatingChoices
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext

/**
 * Kids mode of the account in use: the highest age rating it may watch, the choices offered in Settings, and turning it on and off. The rules
 * (what a limit lets through) are in `data/Kids.kt`; the filter itself sits in the repository, the one place that makes a card. This class only
 * keeps the choice, reads the limit from the server and tells the screens when everything on them has to be asked for again.
 *
 * Like the other controllers it is given only what it needs: the session, a way to launch work for it, the store, whether the account has a PIN,
 * and what to do when the limit changes or cannot be read.
 */
class KidsController(
    private val launchFor: (Session, suspend CoroutineScope.() -> Unit) -> Job,
    private val repo: JellyfinRepository,
    private val store: SessionStore,
    private val session: () -> Session?,
    private val hasPin: () -> Boolean,
    /** The limit changed: what was on screen was made with another one, so it is dropped and read again. */
    private val onChanged: () -> Unit,
    /** The limit of an account that has Kids mode on has been read: the account can show its pages. */
    private val onReady: () -> Unit,
    /** The server would not give its ratings (string resource), so the account cannot be shown. */
    private val onUnavailable: (Int) -> Unit,
    private val ioContext: kotlin.coroutines.CoroutineContext = Dispatchers.IO,
) {
    /** The highest rating the account in use may watch ("PG"), or null when Kids mode is off. */
    var rating by mutableStateOf<String?>(null)
        private set

    val on: Boolean get() = rating != null

    /** The ratings that can be chosen as the limit, from the server (empty until asked). */
    var choices by mutableStateOf<List<String>>(emptyList())
        private set

    /** Something went wrong turning Kids mode on (a string resource shown in Settings), or null. */
    var error by mutableStateOf<Int?>(null)
        private set

    private suspend fun <T> io(block: suspend () -> T): T = withContext(ioContext) { block() }

    /** An account was opened: Kids mode is its own, and until its limit is read everything that has an age rating is blocked. */
    fun enter() {
        rating = store.kidsRating
        error = null
        repo.kids = rating?.let { blockEverythingRated(it) }
    }

    /** Reads the limit of an account that has Kids mode on, and only then lets it show anything; if the server cannot say, nothing is shown. */
    fun start(s: Session) {
        val wanted = rating ?: return
        launchFor(s) {
            val guard = runCatching { io { repo.kidsGuard(s, wanted) } }.getOrNull()
            if (guard == null) {
                onUnavailable(R.string.kids_no_ratings)
                return@launchFor
            }
            repo.kids = guard
            onReady()
        }
    }

    /** Reads the server's list of ratings, for the choices in Settings. */
    fun loadChoices() {
        val s = session() ?: return
        if (choices.isNotEmpty()) return
        launchFor(s) { choices = kidsRatingChoices(io { repo.parentalRatings(s) }).map { it.first } }
    }

    /**
     * Turns Kids mode on for the account in use, with [wanted] as the highest rating. It needs a PIN (so a child cannot turn it off) and a
     * server that gives its ratings; otherwise it stays off and says why.
     */
    fun turnOn(wanted: String) {
        val s = session() ?: return
        if (!hasPin()) {
            error = R.string.kids_needs_pin
            return
        }
        error = null
        launchFor(s) {
            val guard = runCatching { io { repo.kidsGuard(s, wanted) } }.getOrNull()
            if (guard == null) {
                error = R.string.kids_no_ratings
                return@launchFor
            }
            store.kidsRating = wanted
            repo.kids = guard
            rating = wanted
            onChanged()
        }
    }

    /** Turns Kids mode off (the caller has already asked the PIN). */
    fun turnOff() {
        if (session() == null) return
        store.kidsRating = null
        repo.kids = null
        rating = null
        onChanged()
    }
}
