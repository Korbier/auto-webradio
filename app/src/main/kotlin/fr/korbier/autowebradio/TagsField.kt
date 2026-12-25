package fr.korbier.autowebradio

/**
 * Champ des tags et des favoris dans une ligne du [StationCodec] : un marqueur, un chiffre d'indicateurs (1 = annuaire
 * déjà interrogé, 2 = favori), puis les tags séparés par des virgules. Les anciennes lignes n'ont pas ce champ.
 */
internal object TagsField {
    const val MARKER = '\u001D'
    private const val SEPARATOR = ','
    private const val PREFIX_LENGTH = 2
    private const val CHECKED = 1
    private const val FAVORITE = 2
    private const val INFO_CHECKED = 4

    /** Vide quand la station n'a rien à y mettre (ligne identique à celle des anciennes versions). */
    fun encode(station: Station): List<String> {
        val checked = station.tagsChecked || station.tags.isNotEmpty()
        if (!checked && !station.favorite && !station.infoChecked) return emptyList()
        val info = if (station.info.isEmpty) "" else "${StationInfo.SEPARATOR}${station.info.encode()}"
        val flags = (if (checked) CHECKED else 0) + (if (station.favorite) FAVORITE else 0) + (if (station.infoChecked) INFO_CHECKED else 0)
        val tags = station.tags.joinToString(SEPARATOR.toString()) { clean(it) }
        return listOf("$MARKER$flags$tags$info")
    }

    /** Les tags viennent d'un fichier ou de l'annuaire : un séparateur glissé dedans falsifierait les champs suivants. */
    private fun clean(tag: String): String = tag.map { if (it == SEPARATOR || it.isISOControl()) ' ' else it }.joinToString("").trim()

    fun decode(station: Station, field: String?): Station {
        if (field == null) return station
        val flags = field.getOrNull(1)?.digitToIntOrNull() ?: 0
        val body = field.drop(PREFIX_LENGTH)
        val info = body.substringAfter(StationInfo.SEPARATOR, "").let { if (it.isEmpty()) StationInfo() else StationInfo.decode(it) }
        val tags = body.substringBefore(StationInfo.SEPARATOR).split(SEPARATOR).map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        return station.copy(
            tags = tags,
            tagsChecked = flags and CHECKED != 0 || tags.isNotEmpty(),
            favorite = flags and FAVORITE != 0,
            info = info,
            infoChecked = flags and INFO_CHECKED != 0
        )
    }
}
