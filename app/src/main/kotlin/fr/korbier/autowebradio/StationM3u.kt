package fr.korbier.autowebradio

import java.net.URI

/** Station lue dans un fichier importé, avant attribution d'un identifiant (ST-09). */
data class StationDraft(
    val name: String,
    val url: String,
    val logoUrl: String?,
    /** Flux de la station quand elle en propose plusieurs (le premier est [url]) ; vide sinon. */
    val streams: List<StreamVariant> = emptyList(),
    /** Groupe de la station (`group-title` du fichier, sinon nom du fichier), vide s'il n'y en a pas. */
    val group: String = ""
)

/** Import / export de la liste au format .m3u étendu (ST-09). Logique pure, testable sans Android. */
object StationM3u {
    /** Taille maximale d'un fichier importé : au-delà, l'import est refusé (#91). */
    const val MAX_IMPORT_BYTES = 1024 * 1024

    /** Nombre maximal de stations lues dans un fichier (#91). */
    const val MAX_STATIONS = 1_000
    private const val MAX_NAME_LENGTH = 200
    private const val HEADER = "#EXTM3U"
    private const val INFO_PREFIX = "#EXTINF:"
    private val logoAttribute = Regex("""tvg-logo="([^"]*)"""")
    private val groupAttribute = Regex("""group-title="([^"]*)"""")

    fun export(stations: List<Station>): String = buildString {
        appendLine(HEADER)
        for (station in stations) {
            val logo = station.logoUrl?.let { """ tvg-logo="${it.replace("\"", "")}"""" }.orEmpty()
            val group = station.group.takeIf { it.isNotEmpty() }?.let { """ group-title="${it.replace("\"", "")}"""" }.orEmpty()
            appendLine("$INFO_PREFIX-1$logo$group,${station.name.replace(Regex("[\r\n]+"), " ")}")
            appendLine(station.url)
        }
    }

    /**
     * Les lignes qui ne sont pas des URL http(s) sont ignorées ; un nom absent est remplacé par l'hôte du flux.
     * Au plus [MAX_STATIONS] stations ; noms tronqués, URL trop longues et logos non http(s) écartés (#91, #92).
     */
    fun parse(text: String, defaultGroup: String = ""): List<StationDraft> {
        val drafts = mutableListOf<StationDraft>()
        var pendingName: String? = null
        var pendingLogo: String? = null
        var pendingGroup: String? = null
        for (raw in text.lineSequence()) {
            val line = raw.trim().removePrefix("\uFEFF")
            when {
                line.startsWith(INFO_PREFIX) -> {
                    pendingName = line.substringAfter(',', "").trim().take(MAX_NAME_LENGTH).ifEmpty { null }
                    pendingLogo = StreamUrl.logo(logoAttribute.find(line)?.groupValues?.get(1))
                    pendingGroup = groupAttribute.find(line)?.groupValues?.get(1)
                }
                line.startsWith("#") || line.isEmpty() -> Unit
                isHttpUrl(line) && line.length <= StreamUrl.MAX_URL_LENGTH -> {
                    val group = StationGroups.clean(pendingGroup.orEmpty()).ifEmpty { StationGroups.clean(defaultGroup) }
                    drafts += StationDraft(pendingName ?: hostOf(line).take(MAX_NAME_LENGTH), line, pendingLogo, group = group)
                    if (drafts.size >= MAX_STATIONS) break
                    pendingName = null
                    pendingLogo = null
                    pendingGroup = null
                }
            }
        }
        return drafts
    }

    private fun isHttpUrl(value: String): Boolean = value.startsWith("http://") || value.startsWith("https://")

    private fun hostOf(url: String): String = runCatching { URI(url).host }.getOrNull() ?: url
}
