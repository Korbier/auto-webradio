package fr.korbier.autowebradio

/** Une station : nom, URL du flux, logo optionnel (URL saisie à la main) et position dans la liste (ST-01). */
data class Station(
    val id: String,
    val name: String,
    val url: String,
    val logoUrl: String? = null,
    val position: Int = 0
)
