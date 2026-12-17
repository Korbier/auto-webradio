package fr.korbier.autowebradio

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL

/** Raison pour laquelle un flux n'a pas pu être validé (affichée à l'utilisateur, ST-05). */
enum class ProbeFailure { INVALID_URL, UNREACHABLE, HTTP_ERROR, NOT_A_STREAM, EMPTY_PLAYLIST, NO_DATA }

/** Résultat du test de lecture : flux validé (avec nom éventuel fourni par le flux, ST-06) ou échec. */
sealed interface ProbeResult {
    data class Success(val streamUrl: String, val name: String?) : ProbeResult

    data class Failure(val reason: ProbeFailure, val httpCode: Int? = null) : ProbeResult
}

/**
 * Vérifie qu'une URL répond avec un vrai flux audio avant l'enregistrement (ST-05) : suit les redirections,
 * extrait l'URL du flux des playlists .m3u / .pls (ST-04), laisse les flux HLS tels quels (ST-03) et lit
 * le nom de la station dans l'en-tête ICY (ST-06). Appel bloquant : à lancer hors du thread principal.
 */
object StreamProbe {
    private const val TIMEOUT_MS = 8_000
    private const val MAX_REDIRECTS = 5
    private const val MAX_PLAYLIST_DEPTH = 2
    private const val MAX_PLAYLIST_BYTES = 64 * 1024
    private const val USER_AGENT = "AutoWebradio"
    private val PLAYLIST_EXTENSIONS = setOf("m3u", "m3u8", "pls")
    private val PLAYLIST_TYPES = setOf(
        "audio/x-mpegurl",
        "audio/mpegurl",
        "application/x-mpegurl",
        "application/vnd.apple.mpegurl",
        "audio/x-scpls",
        "application/pls+xml"
    )

    fun probe(input: String): ProbeResult {
        val url = StreamUrl.normalize(input)
        return if (url == null) {
            ProbeResult.Failure(ProbeFailure.INVALID_URL)
        } else {
            try {
                probeUrl(url, depth = 0, titleHint = null)
            } catch (ignored: IOException) {
                ProbeResult.Failure(ProbeFailure.UNREACHABLE)
            }
        }
    }

    private fun probeUrl(url: String, depth: Int, titleHint: String?): ProbeResult {
        val connection = open(url)
        return try {
            inspect(connection, url, depth, titleHint)
        } finally {
            connection.disconnect()
        }
    }

    private fun inspect(connection: HttpURLConnection, url: String, depth: Int, titleHint: String?): ProbeResult {
        val code = connection.responseCode
        val type = connection.contentType?.substringBefore(';')?.trim()?.lowercase().orEmpty()
        val icyName = connection.getHeaderField("icy-name")?.trim()?.ifEmpty { null }
        val isPlaylist = type in PLAYLIST_TYPES || extensionOf(url) in PLAYLIST_EXTENSIONS
        return when {
            code !in 200..299 -> ProbeResult.Failure(ProbeFailure.HTTP_ERROR, code)
            isPlaylist -> inspectPlaylist(connection, url, depth, titleHint)
            type == "text/html" || type.startsWith("image/") -> ProbeResult.Failure(ProbeFailure.NOT_A_STREAM)
            else -> {
                val firstByte = connection.inputStream.use { it.read() }
                if (firstByte < 0) {
                    ProbeResult.Failure(ProbeFailure.NO_DATA)
                } else {
                    ProbeResult.Success(url, icyName ?: titleHint)
                }
            }
        }
    }

    private fun inspectPlaylist(connection: HttpURLConnection, url: String, depth: Int, titleHint: String?): ProbeResult {
        val text = String(connection.inputStream.use { readLimited(it) }, Charsets.UTF_8)
        val entry = PlaylistParser.parse(text, url)
        return when {
            PlaylistParser.isHls(text) -> ProbeResult.Success(url, titleHint)
            entry == null -> ProbeResult.Failure(ProbeFailure.EMPTY_PLAYLIST)
            depth >= MAX_PLAYLIST_DEPTH -> ProbeResult.Failure(ProbeFailure.NOT_A_STREAM)
            // C'est l'URL du flux extraite de la playlist qui est enregistrée, pas celle de la playlist.
            else -> probeUrl(entry.url, depth + 1, entry.title ?: titleHint)
        }
    }

    /**
     * Ouvre l'URL en suivant les redirections à la main, y compris de http vers https (ce que Java refuse).
     * Une redirection de https vers http n'est pas suivie (#90).
     */
    private fun open(url: String): HttpURLConnection {
        var current = url
        var redirects = 0
        while (true) {
            val connection = URL(current).openConnection() as HttpURLConnection
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("User-Agent", USER_AGENT)
            val location = connection.getHeaderField("Location")
            val next = if (connection.responseCode in 300..399 && redirects < MAX_REDIRECTS) location else null
            val target = next?.let { resolveLocation(current, it) }
            if (target == null) return connection
            connection.disconnect()
            current = target
            redirects++
        }
    }

    private fun resolveLocation(base: String, location: String): String? = try {
        URI(base).resolve(location).toString().takeIf { StreamUrl.normalize(it) != null && !StreamUrl.isDowngrade(base, it) }
    } catch (ignored: IllegalArgumentException) {
        null
    }

    private fun extensionOf(url: String): String = URI(url).path.orEmpty().substringAfterLast('/').substringAfterLast('.', "").lowercase()

    private fun readLimited(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(4096)
        while (out.size() < MAX_PLAYLIST_BYTES) {
            val read = input.read(buffer)
            if (read < 0) break
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }
}
