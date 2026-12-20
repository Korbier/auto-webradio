package fr.korbier.autowebradio

/**
 * Sérialisation texte des stations : une ligne par station, champs séparés par une tabulation
 * (`\t`, `\n`, `\r` et `\` sont échappés). Logique pure, testable sans Android.
 */
object StationCodec {
    private const val FIELD_SEPARATOR = '\t'
    private const val BASE_FIELD_COUNT = 5
    private const val FULL_FIELD_COUNT = 7
    private const val MAX_FIELD_COUNT = 9
    private const val POSITION_INDEX = 4
    private const val STREAMS_INDEX = 5
    private const val SELECTED_INDEX = 6
    private const val GROUP_INDEX = 8
    private const val STREAM_SEPARATOR = '\u001E'
    private const val LABEL_SEPARATOR = '\u001F'

    /**
     * Les stations à flux unique gardent le format d'origine (5 champs, lisible par les versions précédentes) ;
     * à plusieurs flux, deux champs s'ajoutent : la liste des flux et l'indice du flux choisi.
     * Le champ « URL » reste le premier flux. Un ancien champ « 1 » (station épinglée, fonction retirée, indice 7) est ignoré.
     * Le groupe est le champ d'indice 8 ; il n'est écrit que s'il n'est pas vide, ce qui garde le format d'avant pour les
     * stations sans groupe. Une station à flux unique avec groupe écrit alors un champ de flux vide (repli sur l'URL).
     */
    fun encode(stations: List<Station>): String = stations.joinToString("\n") { station ->
        val base = listOf(station.id, station.name, station.streams.first().url, station.logoUrl.orEmpty(), station.position.toString())
        val streams = if (station.hasChoice) encodeStreams(station.streams) else ""
        val fields = when {
            station.group.isNotEmpty() -> base + streams + station.selectedIndex.toString() + "" + station.group
            station.hasChoice -> base + streams + station.selectedIndex.toString()
            else -> base
        }
        fields.joinToString(FIELD_SEPARATOR.toString()) { escape(it) }
    }

    private fun encodeStreams(streams: List<StreamVariant>): String =
        streams.joinToString(STREAM_SEPARATOR.toString()) { "${clean(it.label)}$LABEL_SEPARATOR${clean(it.url)}" }

    private fun clean(value: String): String = value.filterNot { it == STREAM_SEPARATOR || it == LABEL_SEPARATOR }

    private fun decodeStreams(text: String): List<StreamVariant> = text.split(STREAM_SEPARATOR).mapNotNull { part ->
        val label = part.substringBefore(LABEL_SEPARATOR)
        val url = part.substringAfter(LABEL_SEPARATOR, "")
        if (url.isEmpty()) null else StreamVariant(label, url)
    }

    /** Les lignes invalides sont ignorées plutôt que de bloquer l'application. */
    fun decode(text: String): List<Station> = text.lines().filter { it.isNotBlank() }.mapNotNull(::decodeLine)

    private fun decodeLine(line: String): Station? {
        val fields = line.split(FIELD_SEPARATOR)
        val position = fields.getOrNull(POSITION_INDEX)?.toIntOrNull()
        val id = fields.getOrNull(0)?.let(::unescape).orEmpty()
        val url = fields.getOrNull(2)?.let(::unescape).orEmpty()
        val usable = fields.size in BASE_FIELD_COUNT..MAX_FIELD_COUNT && id.isNotEmpty() && url.isNotEmpty()
        return if (usable && position != null) {
            station(fields, id, url, position)
        } else {
            null
        }
    }

    private fun station(fields: List<String>, id: String, url: String, position: Int): Station {
        val full = fields.size >= FULL_FIELD_COUNT
        val streams = if (full) decodeStreams(unescape(fields[STREAMS_INDEX])) else emptyList()
        val selected = if (full) fields[SELECTED_INDEX].toIntOrNull() ?: 0 else 0
        val station = Station(
            id,
            unescape(fields[1]),
            streams.ifEmpty { listOf(StreamVariant("", url)) },
            unescape(fields[3]).ifEmpty { null },
            position,
            selected,
            fields.getOrNull(GROUP_INDEX)?.let(::unescape).orEmpty()
        )
        return station.copy(selected = station.selectedIndex)
    }

    private fun escape(value: String): String = buildString {
        for (c in value) {
            when (c) {
                '\\' -> append("\\\\")
                '\t' -> append("\\t")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                else -> append(c)
            }
        }
    }

    private fun unescape(value: String): String = buildString {
        var escaped = false
        for (c in value) {
            if (escaped) {
                append(
                    when (c) {
                        't' -> '\t'
                        'n' -> '\n'
                        'r' -> '\r'
                        else -> c
                    }
                )
                escaped = false
            } else if (c == '\\') {
                escaped = true
            } else {
                append(c)
            }
        }
    }
}
