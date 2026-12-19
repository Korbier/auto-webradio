package fr.korbier.autowebradio

import java.io.IOException
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import kotlin.concurrent.thread
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** Teste la sonde contre un mini serveur HTTP local (sockets du JDK), sans Android. */
class StreamProbeTest {
    private class Route(val code: Int, val headers: Map<String, String>, val body: String)

    private lateinit var server: ServerSocket
    private val routes = mutableMapOf<String, Route>()
    private val base get() = "http://127.0.0.1:${server.localPort}"

    @Before
    fun setUp() {
        server = ServerSocket(0, 50, InetAddress.getLoopbackAddress())
        thread(isDaemon = true) {
            try {
                while (true) {
                    val socket = server.accept()
                    thread(isDaemon = true) { socket.use { handle(it) } }
                }
            } catch (ignored: SocketException) {
                // Serveur arrêté par le test.
            }
        }
    }

    @After
    fun tearDown() = server.close()

    /** Port local dont la connexion est refusee, verifiee (un port rendu peut etre repris aussitot par un autre processus). */
    private fun closedPort(): Int {
        repeat(CLOSED_PORT_ATTEMPTS) {
            val port = ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { it.localPort }
            val refused = try {
                Socket(InetAddress.getLoopbackAddress(), port).use { false }
            } catch (ignored: IOException) {
                true
            }
            if (refused) return port
        }
        error("Aucun port ferme trouve")
    }

    private fun handle(socket: Socket) {
        val reader = socket.getInputStream().bufferedReader()
        val path = reader.readLine().split(" ")[1]
        while (reader.readLine().orEmpty().isNotEmpty()) {
            // En-têtes de la requête ignorés.
        }
        val route = routes[path] ?: Route(404, mapOf("Content-Type" to "text/plain"), "")
        val bytes = route.body.toByteArray()
        val head = buildString {
            append("HTTP/1.1 ${route.code} X\r\n")
            route.headers.forEach { (k, v) -> append("$k: $v\r\n") }
            append("Content-Length: ${bytes.size}\r\nConnection: close\r\n\r\n")
        }
        socket.getOutputStream().apply {
            write(head.toByteArray())
            write(bytes)
            flush()
        }
    }

    private fun serve(path: String, code: Int = 200, type: String? = null, body: String = "", headers: Map<String, String> = emptyMap()) {
        routes[path] = Route(code, headers + listOfNotNull(type?.let { "Content-Type" to it }), body)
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
        server.close()
        val port = closedPort()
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

    private companion object {
        const val CLOSED_PORT_ATTEMPTS = 20
    }
}
