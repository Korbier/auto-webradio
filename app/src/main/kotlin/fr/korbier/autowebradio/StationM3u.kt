package fr.korbier.autowebradio

import java.net.URI

/** Station lue dans un fichier importé, avant attribution d'un identifiant (ST-09). */
data class StationDraft(
    val name: String,
    val url: String,
    val logoUrl: String?,
    /** Flux de la station quand elle en propose plusieurs (le premier est [url]) ; vide sinon. */
    val streams: List<StreamVariant> = emptyList()
)

/** Import / export de la liste au format .m3u étendu (ST-09). Logique pure, testable sans Android. */
object StationM3u {
    private const val HEADER = "#EXTM3U"
    private const val INFO_PREFIX = "#EXTINF:"
    private val logoAttribute = Regex("""tvg-logo="([^"]*)"""")

    fun export(stations: List<Station>): String = buildString {
        appendLine(HEADER)
        for (station in stations) {
            val logo = station.logoUrl?.let { """ tvg-logo="${it.replace("\"", "")}"""" }.orEmpty()
            appendLine("$INFO_PREFIX-1$logo,${station.name.replace(Regex("[\r\n]+"), " ")}")
            appendLine(station.url)
        }
    }

    /** Les lignes qui ne sont pas des URL http(s) sont ignorées ; un nom absent est remplacé par l'hôte du flux. */
    fun parse(text: String): List<StationDraft> {
        val drafts = mutableListOf<StationDraft>()
        var pendingName: String? = null
        var pendingLogo: String? = null
        for (raw in text.lineSequence()) {
            val line = raw.trim().removePrefix("\uFEFF")
            when {
                line.startsWith(INFO_PREFIX) -> {
                    pendingName = line.substringAfter(',', "").trim().ifEmpty { null }
                    pendingLogo = logoAttribute.find(line)?.groupValues?.get(1)?.ifEmpty { null }
                }
                line.startsWith("#") || line.isEmpty() -> Unit
                isHttpUrl(line) -> {
                    drafts += StationDraft(pendingName ?: hostOf(line), line, pendingLogo)
                    pendingName = null
                    pendingLogo = null
                }
            }
        }
        return drafts
    }

    private fun isHttpUrl(value: String): Boolean = value.startsWith("http://") || value.startsWith("https://")

    private fun hostOf(url: String): String = runCatching { URI(url).host }.getOrNull() ?: url
}
