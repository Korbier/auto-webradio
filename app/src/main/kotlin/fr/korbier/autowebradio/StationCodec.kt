package fr.korbier.autowebradio

/**
 * Sérialisation texte des stations : une ligne par station, champs séparés par une tabulation
 * (`\t`, `\n`, `\r` et `\` sont échappés). Logique pure, testable sans Android.
 */
object StationCodec {
    private const val FIELD_SEPARATOR = '\t'
    private const val FIELD_COUNT = 5

    fun encode(stations: List<Station>): String = stations.joinToString("\n") { station ->
        listOf(station.id, station.name, station.url, station.logoUrl.orEmpty(), station.position.toString())
            .joinToString(FIELD_SEPARATOR.toString()) { escape(it) }
    }

    /** Les lignes invalides sont ignorées plutôt que de bloquer l'application. */
    fun decode(text: String): List<Station> = text.lines().filter { it.isNotBlank() }.mapNotNull(::decodeLine)

    private fun decodeLine(line: String): Station? {
        val fields = line.split(FIELD_SEPARATOR)
        if (fields.size != FIELD_COUNT) return null
        val position = fields[4].toIntOrNull() ?: return null
        val id = unescape(fields[0])
        val url = unescape(fields[2])
        if (id.isEmpty() || url.isEmpty()) return null
        return Station(
            id = id,
            name = unescape(fields[1]),
            url = url,
            logoUrl = unescape(fields[3]).ifEmpty { null },
            position = position
        )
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
