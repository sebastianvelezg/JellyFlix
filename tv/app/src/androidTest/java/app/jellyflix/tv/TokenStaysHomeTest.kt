package app.jellyflix.tv

import android.net.Uri
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.net.InetAddress
import java.net.ServerSocket
import java.util.concurrent.atomic.AtomicReference
import kotlin.concurrent.thread
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** A server of one line of HTTP on this device: it tells the test what it was asked and with which `Authorization`, and answers as told. */
private class TinyServer(private val answer: (path: String) -> String) {
    private val socket = ServerSocket(0, 5, InetAddress.getByName("127.0.0.1"))
    val port: Int get() = socket.localPort
    val sawAuthorization = AtomicReference<String?>("not asked")

    init {
        thread(isDaemon = true) {
            while (!socket.isClosed) {
                val client = try { socket.accept() } catch (_: Exception) { break }
                runCatching {
                    client.use { c ->
                        val reader = c.getInputStream().bufferedReader()
                        val path = reader.readLine().split(' ')[1]
                        var auth: String? = null
                        while (true) {
                            val line = reader.readLine()
                            if (line.isNullOrEmpty()) break
                            if (line.startsWith("Authorization:", ignoreCase = true)) auth = line.substringAfter(':').trim()
                        }
                        sawAuthorization.set(auth)
                        c.getOutputStream().apply { write(answer(path).toByteArray()); flush() }
                    }
                }
            }
        }
    }

    fun stop() = socket.close()
}

/**
 * The sign-in token goes to the Jellyfin server and nowhere else, not even when the server sends the player somewhere else with a redirect.
 * Two small servers on this device: "the Jellyfin server" (which answers a redirect) and "another host" (which writes down what it was sent).
 */
@UnstableApi
@RunWith(AndroidJUnit4::class)
class TokenStaysHomeTest {
    private lateinit var jellyfin: TinyServer
    private lateinit var elsewhere: TinyServer

    private fun ok(body: String) = "HTTP/1.1 200 OK\r\nContent-Length: ${body.length}\r\nConnection: close\r\n\r\n$body"

    @Before
    fun startServers() {
        elsewhere = TinyServer { ok("far away") }
        // Another name for the same device, so it is another host.
        jellyfin = TinyServer { path ->
            if (path == "/redirect") "HTTP/1.1 302 Found\r\nLocation: http://localhost:${elsewhere.port}/stolen\r\nContent-Length: 0\r\nConnection: close\r\n\r\n" else ok("home")
        }
    }

    @After
    fun stopServers() {
        jellyfin.stop()
        elsewhere.stop()
    }

    private fun read(url: String) {
        val source = authorizedHttp("http://127.0.0.1:${jellyfin.port}", "SECRET").createDataSource()
        try {
            source.open(DataSpec(Uri.parse(url)))
            source.read(ByteArray(64), 0, 64)
        } finally {
            source.close()
        }
    }

    @Test
    fun theServerItselfGetsTheToken() {
        read("http://127.0.0.1:${jellyfin.port}/direct")
        assertEquals("MediaBrowser Token=\"SECRET\"", jellyfin.sawAuthorization.get())
    }

    @Test
    fun aRedirectToAnotherHostDoesNotCarryTheTokenAway() {
        read("http://127.0.0.1:${jellyfin.port}/redirect")
        assertEquals("the server was asked first, with the token", "MediaBrowser Token=\"SECRET\"", jellyfin.sawAuthorization.get())
        assertNull("the other host was reached, and without the token", elsewhere.sawAuthorization.get())
    }

    @Test
    fun anAddressOnAnotherHostNeverGetsItEither() {
        read("http://localhost:${elsewhere.port}/direct")
        assertNull(elsewhere.sawAuthorization.get())
    }
}
