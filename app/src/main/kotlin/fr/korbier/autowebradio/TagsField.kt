package fr.korbier.autowebradio

/**
 * Champ des tags dans une ligne du [StationCodec] : un marqueur, « 1 » si l'annuaire a déjà été interrogé (« 0 » sinon),
 * puis les tags séparés par des virgules. Les anciennes lignes n'ont pas ce champ.
 */
internal object TagsField {
    const val MARKER = '\u001D'
    private const val SEPARATOR = ','
    private const val PREFIX_LENGTH = 2

    /** Vide quand la station n'a ni tags ni interrogation de l'annuaire (ligne identique aux anciennes versions). */
    fun encode(station: Station): List<String> {
        val checked = station.tagsChecked || station.tags.isNotEmpty()
        if (!checked) return emptyList()
        val tags = station.tags.joinToString(SEPARATOR.toString()) { it.replace(SEPARATOR, ' ') }
        return listOf("${MARKER}1$tags")
    }

    fun decode(station: Station, field: String?): Station {
        if (field == null) return station
        val tags = field.drop(PREFIX_LENGTH).split(SEPARATOR).map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        return station.copy(tags = tags, tagsChecked = field.getOrNull(1) == '1' || tags.isNotEmpty())
    }
}
