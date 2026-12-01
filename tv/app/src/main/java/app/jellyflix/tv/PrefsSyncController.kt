package app.jellyflix.tv

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.jellyflix.tv.data.FirstActivation
import app.jellyflix.tv.data.JellyfinRepository
import app.jellyflix.tv.data.Session
import app.jellyflix.tv.data.SessionStore
import app.jellyflix.tv.data.SyncEngine
import app.jellyflix.tv.data.SyncPrefsState
import app.jellyflix.tv.data.SyncReport
import app.jellyflix.tv.data.SyncSection
import app.jellyflix.tv.data.SyncValues
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Sync of the TV's choices with the account (the look and the playback choices; the rules are in `data/SyncPrefs.kt`). Like the other
 * controllers it is given only what it needs: the session, the values it reads and writes, and a way to talk to the viewer.
 */
class PrefsSyncController(
    private val launch: (suspend CoroutineScope.() -> Unit) -> Job,
    private val repo: JellyfinRepository,
    private val store: SessionStore,
    private val session: () -> Session?,
    /** The choices now in use. */
    private val values: () -> SyncValues,
    /** Puts what came from the account in place, without announcing it as a change of this TV's (that would send it back). */
    private val setValues: (SyncValues) -> Unit,
    private val tell: (messageRes: Int) -> Unit,
    private val ask: (what: String, useAccount: () -> Unit, upload: () -> Unit) -> Unit,
    private val sectionName: (SyncSection) -> String,
) {
    /** Whether the sync is on, whether it is running, and how the last run went. */
    var status by mutableStateOf(SyncStatus())
        private set
    private var job: Job? = null
    private var running = false

    /** Stops a run whose account was left: what it holds and writes is the account in use's, which must stay untouched. */
    private fun stillIn(s: Session) {
        if (session()?.accessToken != s.accessToken) throw CancellationException("The account was left")
    }

    private suspend fun <T> io(block: suspend () -> T): T = withContext(Dispatchers.IO) { block() }

    private fun engine(s: Session) = SyncEngine(
        load = { io { repo.loadSyncText(s) } },
        save = { text -> io { repo.saveSyncText(s, text) } },
        values = { stillIn(s); values() },
        setValues = { v -> stillIn(s); setValues(v) },
        state = { stillIn(s); store.syncState },
        setState = { stillIn(s); store.syncState = it },
    )

    /** Runs the sync now (when it is on), and says what changed if something came from another device. */
    fun now() {
        val s = session() ?: return
        if (!store.syncState.enabled || running) return
        running = true
        status = status.copy(enabled = true, busy = true)
        launch {
            try {
                val report = engine(s).run()
                status = SyncStatus(store.syncState.enabled, false, report)
                when {
                    report.conflicts.isNotEmpty() -> tell(R.string.sync_conflict)
                    report.applied.isNotEmpty() -> tell(R.string.sync_applied)
                }
            } finally {
                running = false
                status = status.copy(busy = false)
            }
        }
    }

    /** A synced choice changed on this TV: it is sent a few seconds after the last change, so going through choices makes one request. */
    fun schedule() {
        if (session() == null || !store.syncState.enabled) return
        job?.cancel()
        job = launch {
            delay(SETTLE_MS)
            now()
        }
    }

    /** "Sync with my account": looks at the account first, and asks which side to use when it already has different choices. */
    fun start() {
        val s = session() ?: return
        launch {
            val preview = runCatching { engine(s).preview() }.getOrElse {
                if (it is CancellationException) throw it
                tell(R.string.sync_failed)
                return@launch
            }
            if (preview is FirstActivation.Ask) {
                ask(preview.sections.joinToString(", ") { sectionName(it.section) }, { enable(useAccount = true) }, { enable(useAccount = false) })
            } else {
                enable(useAccount = false)
            }
        }
    }

    private fun enable(useAccount: Boolean) {
        val s = session() ?: return
        status = SyncStatus(true, true, null)
        launch {
            val report = runCatching { engine(s).enable(useAccount) }.getOrElse {
                if (it is CancellationException) throw it
                tell(R.string.sync_failed)
                SyncReport(error = it.message ?: "", at = System.currentTimeMillis())
            }
            status = SyncStatus(store.syncState.enabled, false, report)
        }
    }

    fun stop() {
        store.syncState = SyncPrefsState()
        job?.cancel()
        status = SyncStatus()
    }

    /** The account was left: nothing is pending and the status starts over (the setting itself stays with the account that had it). */
    fun reset() {
        job?.cancel()
        status = SyncStatus()
    }

    private companion object {
        /** A synced choice is sent this long after the last change. */
        const val SETTLE_MS = 4_000L
    }
}
