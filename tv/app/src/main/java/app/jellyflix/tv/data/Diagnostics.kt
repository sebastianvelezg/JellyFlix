package app.jellyflix.tv.data

/**
 * A report for when something does not work, shown on the TV's own screen (Settings, Account) so it can be read out or copied by hand where
 * help is asked. It is made on the TV, from what is already there, and the app never sends it anywhere. It leaves out what is private: no
 * server address, no account name, no token and no title of anything watched. The web app has the same report (`diagnostics.ts`).
 */

private const val MAX_LENGTH = 300

private val HOST_OF_ADDRESS = Regex("""(https?://)[^\s"'<>/?#]+""")
private val QUERY_OF_ADDRESS = Regex("""(https?://<server>[^\s"'<>?#]*)[?#][^\s"'<>]*""")
private val TOKEN_PAIR = Regex("""(api_?key|access_?token|token)(=|":\s*")[^&\s"']+""", RegexOption.IGNORE_CASE)
private val TOKEN_HEADER = Regex("""Token="[^"]*"""", RegexOption.IGNORE_CASE)
private val BEARER = Regex("""Bearer\s+[A-Za-z0-9._~+/-]+=*""")
private val SPACES = Regex("""\s+""")

/**
 * A message made safe to show to somebody else: an address loses its host (the server's) and its query and hash (where a token or an id
 * would be), a token in any of the shapes the app and Jellyfin use is hidden, and it is cut to a reasonable length.
 */
fun cleanMessage(message: String): String =
    message
        .replace(HOST_OF_ADDRESS, "$1<server>")
        .replace(QUERY_OF_ADDRESS, "$1")
        .replace(TOKEN_PAIR, "$1$2***")
        .replace(TOKEN_HEADER, "Token=\"***\"")
        .replace(BEARER, "Bearer ***")
        .replace(SPACES, " ")
        .trim()
        .take(MAX_LENGTH)

/** One error the app met since it was opened. */
data class RecordedError(val atMs: Long, val kind: String, val message: String)

/** The latest errors, kept in memory only: closing the app forgets them. */
object ErrorLog {
    /** How many are kept. */
    const val KEEP = 20

    private val list = ArrayList<RecordedError>()

    @Synchronized
    fun record(kind: String, error: Throwable?, atMs: Long = System.currentTimeMillis()) {
        val text = cleanMessage(error?.let { "${it.javaClass.simpleName}: ${it.message.orEmpty()}" }.orEmpty())
        if (text.isEmpty()) return
        list.add(RecordedError(atMs, kind, text))
        while (list.size > KEEP) list.removeAt(0)
    }

    @Synchronized
    fun recent(): List<RecordedError> = list.toList()

    @Synchronized
    fun clear() = list.clear()
}

/** What the report says about this TV. [settings] are choices that change what plays and how, by name (nothing private). */
data class ReportInput(
    val appVersion: String,
    val language: String,
    /** The Android version and the device, e.g. "Android 14 (API 34), Google Television Streamer". */
    val device: String,
    val screen: String,
    val settings: Map<String, String>,
    val errors: List<RecordedError>,
    val nowMs: Long,
)

private fun clock(ms: Long): String = java.time.Instant.ofEpochMilli(ms).toString().substring(11, 19)

/** The report, as plain text lines. */
fun buildReport(input: ReportInput): List<String> = buildList {
    add("Jellyflix diagnostic report")
    add("Made: ${java.time.Instant.ofEpochMilli(input.nowMs)}")
    add("")
    add("App: Jellyflix TV ${input.appVersion}")
    add("Device: ${input.device}")
    add("Language: ${input.language}")
    add("Screen: ${input.screen}")
    add("")
    add("Settings:")
    input.settings.forEach { (name, value) -> add("  $name: $value") }
    add("")
    add(if (input.errors.isEmpty()) "Errors since the app was opened: none" else "Errors since the app was opened (${input.errors.size}, newest last):")
    input.errors.forEach { add("  ${clock(it.atMs)} ${it.kind}: ${it.message}") }
    add("")
    add("Nothing in this report leaves this TV unless you send it yourself. It has no server address, account name, token or title.")
}
