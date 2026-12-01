package app.jellyflix.tv.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DiagnosticsTest {
    @Before
    fun clear() = ErrorLog.clear()

    @Test
    fun anAddressLosesItsQueryAndATokenIsHidden() {
        assertEquals(
            "Failed https://<server>/Videos/abc/stream",
            cleanMessage("Failed https://tv.example.com:8096/Videos/abc/stream?api_key=SECRET&static=true#frag"),
        )
        assertEquals("api_key=*** ok", cleanMessage("api_key=SECRET123 ok"))
        assertEquals("Authorization: MediaBrowser Client=\"x\", Token=\"***\"", cleanMessage("Authorization: MediaBrowser Client=\"x\", Token=\"abc123\""))
        assertEquals("Bearer ***", cleanMessage("Bearer abc.def-ghi=="))
        assertEquals("""{"AccessToken":"***"}""", cleanMessage("""{"AccessToken":"hunter2"}"""))
    }

    @Test
    fun aMessageIsOneLineAndNotLong() {
        val cleaned = cleanMessage("a\n\n  b\t" + "x".repeat(500))
        assertFalse(cleaned.contains("\n"))
        assertTrue(cleaned.length <= 300)
        assertTrue(cleaned.startsWith("a b x"))
    }

    @Test
    fun onlyTheLatestErrorsAreKeptAndAnEmptyOneIsNotRecorded() {
        for (i in 0 until ErrorLog.KEEP + 5) ErrorLog.record("request", RuntimeException("n$i"), atMs = i.toLong())
        ErrorLog.record("request", null)
        val recent = ErrorLog.recent()
        assertEquals(ErrorLog.KEEP, recent.size)
        assertEquals("RuntimeException: n24", recent.last().message)
        assertEquals("RuntimeException: n5", recent.first().message)
    }

    @Test
    fun theReportHasWhatHelpsAndNothingPrivate() {
        ErrorLog.record("request", java.io.IOException("Unable to resolve https://secret.example.org/Items?api_key=ABC"), atMs = 1_700_000_000_000)
        val report = buildReport(
            ReportInput("2.1.0", "es", "Android 14 (API 34), Test Device", "1920x1080 @60 Hz", mapOf("directOnly" to "false", "eq" to "Flat"), ErrorLog.recent(), 1_700_000_100_000),
        ).joinToString("\n")
        assertTrue(report.contains("App: Jellyflix TV 2.1.0"))
        assertTrue(report.contains("Device: Android 14 (API 34), Test Device"))
        assertTrue(report.contains("  directOnly: false"))
        assertTrue(report.contains("IOException: Unable to resolve https://<server>/Items"))
        assertFalse(report.contains("secret.example.org"))
        assertFalse(report.contains("api_key"))
        assertFalse(report.contains("ABC"))
        assertTrue(report.contains("Errors since the app was opened (1, newest last)"))
    }

    @Test
    fun withoutErrorsTheReportSaysSo() {
        val report = buildReport(ReportInput("2.1.0", "en", "d", "s", emptyMap(), emptyList(), 0)).joinToString("\n")
        assertTrue(report.contains("Errors since the app was opened: none"))
    }
}
