package app.jellyflix.tv

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.jellyflix.tv.data.ModulesClient
import app.jellyflix.tv.data.ModulesException
import app.jellyflix.tv.data.SeerrDetail
import app.jellyflix.tv.data.SeerrMe
import app.jellyflix.tv.data.SeerrRequestView
import app.jellyflix.tv.data.SeerrTitle
import app.jellyflix.tv.data.seerrMe
import app.jellyflix.tv.data.seerrMyRequests
import app.jellyflix.tv.data.seerrRequest
import app.jellyflix.tv.data.seerrSearch
import app.jellyflix.tv.data.seerrTitle
import app.jellyflix.tv.data.uuidOfHex
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.withContext
import java.util.UUID

/** The screens of the Seerr page: the search, one title, and the person's own requests. */
enum class SeerrView { Search, Title, Requests }

/**
 * Seerr on the TV: look a movie or series up and ask for it, with this person's own Seerr account (the container makes every call as
 * them, so Seerr's permissions and quota are theirs). Nothing here talks to Seerr: only to the modules container.
 */
class SeerrController(
    private val launch: (suspend CoroutineScope.() -> Unit) -> Job,
    private val client: () -> ModulesClient?,
    private val fail: (Exception) -> Unit,
    private val notify: (String) -> Unit,
    private val str: (Int, Array<out Any>) -> String,
    private val openItem: (UUID) -> Unit,
    private val ioContext: kotlin.coroutines.CoroutineContext = Dispatchers.IO,
) {
    var view by mutableStateOf(SeerrView.Search)
        private set
    var query by mutableStateOf("")
    var results by mutableStateOf<List<SeerrTitle>>(emptyList())
        private set
    /** Whether a search was made (so "nothing found" is not shown before the first one). */
    var searched by mutableStateOf(false)
        private set
    var page by mutableStateOf(1)
        private set
    var totalPages by mutableStateOf(1)
        private set
    var me by mutableStateOf<SeerrMe?>(null)
        private set
    var detail by mutableStateOf<SeerrDetail?>(null)
        private set
    var requests by mutableStateOf<List<SeerrRequestView>>(emptyList())
        private set
    var requestsLoaded by mutableStateOf(false)
        private set
    var working by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    private suspend fun <T> io(block: suspend () -> T): T = withContext(ioContext) { block() }

    private var call: Job? = null
    private var turn = 0

    /**
     * Runs one call of the container; a refusal it explains is shown as it says, anything else is the app's usual failure. What was asked
     * for last is what counts: a call that is still on its way (a search, the title opened before) is dropped, so its late answer cannot
     * land on another page.
     */
    private fun run(block: suspend (ModulesClient) -> Unit) {
        val c = client() ?: return
        call?.cancel()
        working = true
        error = null
        turn += 1
        val mine = turn
        call = launch {
            try {
                block(c)
            } catch (e: ModulesException) {
                error = e.message
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                fail(e)
            } finally {
                if (mine == turn) working = false
            }
        }
    }

    /** The page was opened: what this person may ask for (a failure here only means "unknown", the search still works). */
    fun opened() {
        view = SeerrView.Search
        error = null
        val c = client() ?: return
        launch { runCatching { io { c.seerrMe() } }.getOrNull()?.let { me = it } }
    }

    fun search() {
        val text = query.trim()
        if (text.isEmpty()) return
        run { c ->
            val found = io { c.seerrSearch(text, 1) }
            // The same title can come twice in one answer; the list on screen needs each once.
            results = found.results.distinctBy { it.mediaType to it.id }
            page = found.page
            totalPages = found.totalPages
            searched = true
        }
    }

    /** The next page of the same search, added below. */
    fun more() {
        val text = query.trim()
        if (working || page >= totalPages || text.isEmpty()) return
        run { c ->
            val found = io { c.seerrSearch(text, page + 1) }
            results = (results + found.results).distinctBy { it.mediaType to it.id }
            page = found.page
            totalPages = found.totalPages
        }
    }

    /** Whether the open title was chosen in the list of requests, where Back then returns. */
    private var fromRequests = false

    fun openTitle(title: SeerrTitle) {
        fromRequests = view == SeerrView.Requests
        view = SeerrView.Title
        detail = null
        run { c -> detail = io { c.seerrTitle(title.mediaType, title.id) } }
    }

    /** Asks for the open title (every season of a series), then reads it again so its status says what happened. */
    fun requestOpen() {
        val shown = detail?.title ?: return
        // (A second press while the first is on its way must not ask twice.)
        if (working) return
        run { c ->
            io { c.seerrRequest(shown.mediaType, shown.id) }
            notify(str(R.string.seerr_requested, arrayOf(shown.title)))
            detail = io { c.seerrTitle(shown.mediaType, shown.id) }
            runCatching { io { c.seerrMe() } }.getOrNull()?.let { me = it }
            requestsLoaded = false
        }
    }

    fun showRequests() {
        view = SeerrView.Requests
        if (requestsLoaded) return
        run { c ->
            requests = io { c.seerrMyRequests(1) }.results
            requestsLoaded = true
        }
    }

    /** A title Seerr says is in the library opens in the app. */
    fun openInLibrary(jellyfinId: String?) {
        val id = jellyfinId ?: return
        runCatching { uuidOfHex(id) }.getOrNull()?.let(openItem)
    }

    /** Back inside the page: true when it went to the page before (the title's own list, or the search). */
    fun back(): Boolean {
        if (view == SeerrView.Search) return false
        view = if (view == SeerrView.Title && fromRequests) SeerrView.Requests else SeerrView.Search
        fromRequests = false
        error = null
        return true
    }
}
