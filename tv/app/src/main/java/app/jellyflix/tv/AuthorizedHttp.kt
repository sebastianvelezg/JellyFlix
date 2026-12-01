package app.jellyflix.tv

import android.net.Uri
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import okhttp3.OkHttpClient

/** One client for every player: it keeps its connections, and it follows the redirects that a server or a reverse proxy sends (http to https). */
private val client: OkHttpClient by lazy { OkHttpClient.Builder().followRedirects(true).followSslRedirects(true).build() }

/**
 * The data source the players load from. The sign-in token is added only to requests for the Jellyfin server's own host: an address that points
 * somewhere else (a link inside a playlist, say) never gets it. A redirect that the server itself sends is followed (a reverse proxy may send
 * http to https), and OkHttp takes the `Authorization` header off the request when the redirect leads to another host or port, so the token
 * does not travel with it. (The data source that comes with Media3 repeated every header on every hop.)
 */
fun authorizedHttp(serverUrl: String, token: String): DataSource.Factory {
    val serverHost = Uri.parse(serverUrl).host?.lowercase()
    val http = OkHttpDataSource.Factory(client).setUserAgent("Jellyflix TV")
    val header = mapOf("Authorization" to "MediaBrowser Token=\"$token\"")
    return ResolvingDataSource.Factory(http) { spec ->
        if (serverHost != null && spec.uri.host?.lowercase() == serverHost) spec.withAdditionalHeaders(header) else spec
    }
}
