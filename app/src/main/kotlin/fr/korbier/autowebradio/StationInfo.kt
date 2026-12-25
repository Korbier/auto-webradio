package fr.korbier.autowebradio

/** Ce que Radio Browser sait d'une station, mémorisé avec elle et affiché sur le lecteur ; champs vides = inconnu. */
data class StationInfo(
    val website: String? = null,
    val language: String = "",
    val country: String = "",
    val codec: String = "",
    /** Débit en kbit/s ; 0 quand il est inconnu. */
    val bitrate: Int = 0,
    /** Popularité (nombre de clics) ; 0 quand elle est inconnue. */
    val clicks: Int = 0
) {
    val isEmpty: Boolean get() = this == StationInfo()

    /** Complète les champs vides de [this] avec ceux de [other] : une donnée déjà connue n'est jamais écrasée. */
    fun filledWith(other: StationInfo) = StationInfo(
        website ?: other.website,
        language.ifEmpty { other.language },
        country.ifEmpty { other.country },
        codec.ifEmpty { other.codec },
        if (bitrate > 0) bitrate else other.bitrate,
        if (clicks > 0) clicks else other.clicks
    )

    internal fun encode(): String = listOf(website.orEmpty(), language, country, codec, bitrate.toString(), clicks.toString())
        .joinToString(SEPARATOR.toString()) { clean(it) }

    companion object {
        internal const val SEPARATOR = '\u001C'
        private const val SIZE = 6

        private fun clean(value: String) = value.filterNot { it == SEPARATOR || it == ',' || it == '\u001D' }

        internal fun decode(text: String): StationInfo {
            val p = text.split(SEPARATOR)
            return if (p.size < SIZE) {
                StationInfo()
            } else {
                // Le site s'ouvre au toucher : seule une adresse http(s) est gardée.
                StationInfo(StreamUrl.logo(p[0]), p[1], p[2], p[3], p[4].toIntOrNull() ?: 0, p[5].toIntOrNull() ?: 0)
            }
        }
    }
}
