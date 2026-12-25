package fr.korbier.autowebradio

import java.net.URI
import java.net.URISyntaxException

/** Flux extrait d'une playlist : URL du flux et titre éventuel. */
data class PlaylistEntry(val url: String, val title: String?)

/** Lecture des playlists .m3u et .pls (ST-04). Logique pure, testable sans Android. */
object PlaylistParser {
    private val BOM = Char(0xFEFF)
    private val PLS_FILE = Regex("^file(\\d+)\\s*=\\s*(.*)$", RegexOption.IGNORE_CASE)
    private val PLS_TITLE = Regex("^title(\\d+)\\s*=\\s*(.*)$", RegexOption.IGNORE_CASE)

    /** Une playlist HLS (.m3u8) est elle-même le flux : ExoPlayer la lit directement, il n'y a rien à extraire. */
    fun isHls(text: String): Boolean = text.lineSequence().any { it.trim().startsWith("#EXT-X-") }

    /** Retourne la première entrée valide, avec les URL relatives résolues par rapport à [baseUrl], ou null. */
    fun parse(text: String, baseUrl: String): PlaylistEntry? {
        val lines = text.trimStart(BOM).lines().map { it.trim() }
        val entry = if (lines.any { it.equals("[playlist]", ignoreCase = true) }) parsePls(lines) else parseM3u(lines)
        val resolved = entry?.let { resolve(baseUrl, it.url) }
        return resolved?.let { PlaylistEntry(it, entry.title) }
    }

    private fun parsePls(lines: List<String>): PlaylistEntry? {
        // Un numéro démesuré vient d'un serveur mal intentionné ou cassé : la ligne est ignorée, sans exception.
        val files = lines.mapNotNull { PLS_FILE.matchEntire(it) }
            .mapNotNull { match -> match.groupValues[1].toIntOrNull()?.let { it to match.groupValues[2].trim() } }
            .filter { it.second.isNotEmpty() }
        val titles = lines.mapNotNull { PLS_TITLE.matchEntire(it) }
            .associate { it.groupValues[1].toIntOrNull() to it.groupValues[2].trim() }
        val first = files.minByOrNull { it.first }
        return first?.let { PlaylistEntry(it.second, titles[it.first]?.ifEmpty { null }) }
    }

    private fun parseM3u(lines: List<String>): PlaylistEntry? {
        var title: String? = null
        for (line in lines) {
            when {
                line.startsWith("#EXTINF", ignoreCase = true) -> title = line.substringAfter(',', "").trim().ifEmpty { null }
                line.isNotEmpty() && !line.startsWith("#") -> return PlaylistEntry(line, title)
            }
        }
        return null
    }

    private fun resolve(baseUrl: String, reference: String): String? {
        val resolved = try {
            URI(baseUrl).resolve(URI(reference)).toString()
        } catch (ignored: URISyntaxException) {
            null
        }
        // Une playlist servie en https ne peut pas renvoyer vers un flux en clair (#90).
        return resolved?.let(StreamUrl::normalize)?.takeUnless { StreamUrl.isDowngrade(baseUrl, it) }
    }
}
