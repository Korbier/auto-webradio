package fr.korbier.autowebradio

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.InetAddress
import java.net.InetSocketAddress
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Teste la sonde contre un vrai serveur HTTP local (JDK), sans Android. */
class StreamProbeTest {
    private lateinit var server: HttpServer
    private val base get() = "http://127.0.0.1:${server.address.port}"

    @Before
    fun setUp() {
        server = HttpServer.create(InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0)
        server.start()
    }

    @After
    fun tearDown() = server.stop(0)

    private fun serve(path: String, code: Int = 200, type: String? = null, body: String = "", headers: Map<String, String> = emptyMap()) {
        server.createContext(path) { exchange: HttpExchange ->
            type?.let { exchange.responseHeaders.add("Content-Type", it) }
            headers.forEach { (k, v) -> exchange.responseHeaders.add(k, v) }
            val bytes = body.toByteArray()
            exchange.sendResponseHeaders(code, if (bytes.isEmpty()) -1 else bytes.size.toLong())
            if (bytes.isNotEmpty()) exchange.responseBody.use { it.write(bytes) }
            exchange.close()
        }
    }

    private fun failure(result: ProbeResult) = (result as ProbeResult.Failure).reason

    @Test
    fun `un flux audio valide est accepte avec le nom ICY`() {
        serve("/live", type = "audio/mpeg", body = "AUDIO", headers = mapOf("icy-name" to " Ma Radio "))
        assertEquals(ProbeResult.Success("$base/live", "Ma Radio"), StreamProbe.probe("$base/live"))
    }

    @Test
    fun `un flux sans nom ICY est accepte sans nom`() {
        serve("/live", type = "audio/aacp", body = "AUDIO")
        assertEquals(ProbeResult.Success("$base/live", null), StreamProbe.probe("$base/live"))
    }

    @Test
    fun `une url invalide est refusee sans reseau`() {
        assertEquals(ProbeFailure.INVALID_URL, failure(StreamProbe.probe("ftp://x.example/a")))
    }

    @Test
    fun `une erreur http est signalee avec son code`() {
        serve("/missing", code = 404, type = "text/plain", body = "nope")
        val result = StreamProbe.probe("$base/missing") as ProbeResult.Failure
        assertEquals(ProbeFailure.HTTP_ERROR, result.reason)
        assertEquals(404, result.httpCode)
    }

    @Test
    fun `une page web n'est pas un flux`() {
        serve("/page", type = "text/html; charset=utf-8", body = "<html></html>")
        assertEquals(ProbeFailure.NOT_A_STREAM, failure(StreamProbe.probe("$base/page")))
    }

    @Test
    fun `un flux qui n'envoie rien est refuse`() {
        serve("/empty", type = "audio/mpeg")
        assertEquals(ProbeFailure.NO_DATA, failure(StreamProbe.probe("$base/empty")))
    }

    @Test
    fun `un serveur injoignable est signale`() {
        val port = server.address.port
        server.stop(0)
        assertEquals(ProbeFailure.UNREACHABLE, failure(StreamProbe.probe("http://127.0.0.1:$port/live")))
    }

    @Test
    fun `les redirections sont suivies`() {
        serve("/live", type = "audio/mpeg", body = "AUDIO")
        serve("/go", code = 302, headers = mapOf("Location" to "/live"))
        assertTrue(StreamProbe.probe("$base/go") is ProbeResult.Success)
    }

    @Test
    fun `une playlist pls est remplacee par l'url du flux avec son titre`() {
        serve("/live", type = "audio/mpeg", body = "AUDIO")
        serve("/radio.pls", type = "audio/x-scpls", body = "[playlist]\nFile1=$base/live\nTitle1=Radio PLS\n")
        assertEquals(ProbeResult.Success("$base/live", "Radio PLS"), StreamProbe.probe("$base/radio.pls"))
    }

    @Test
    fun `une playlist m3u a url relative est resolue`() {
        serve("/live", type = "audio/mpeg", body = "AUDIO", headers = mapOf("icy-name" to "Nom ICY"))
        serve("/lists/radio.m3u", type = "text/plain", body = "#EXTINF:-1,Titre M3U\n../live\n")
        assertEquals(ProbeResult.Success("$base/live", "Nom ICY"), StreamProbe.probe("$base/lists/radio.m3u"))
    }

    @Test
    fun `un flux HLS est garde tel quel`() {
        serve("/hls/index.m3u8", type = "application/vnd.apple.mpegurl", body = "#EXTM3U\n#EXT-X-VERSION:3\n#EXTINF:10,\nseg.ts\n")
        assertEquals(ProbeResult.Success("$base/hls/index.m3u8", null), StreamProbe.probe("$base/hls/index.m3u8"))
    }

    @Test
    fun `une playlist vide est signalee`() {
        serve("/empty.m3u", type = "audio/x-mpegurl", body = "#EXTM3U\n")
        assertEquals(ProbeFailure.EMPTY_PLAYLIST, failure(StreamProbe.probe("$base/empty.m3u")))
    }

    @Test
    fun `une playlist qui pointe vers une playlist en boucle est abandonnee`() {
        serve("/loop.m3u", type = "audio/x-mpegurl", body = "$base/loop.m3u\n")
        assertEquals(ProbeFailure.NOT_A_STREAM, failure(StreamProbe.probe("$base/loop.m3u")))
    }
}
