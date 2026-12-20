package fr.korbier.autowebradio

/** Un flux d'une station : son URL et un libellé court (« Haute », « 64 kbit/s »…), vide tant que la station n'a qu'un flux. */
data class StreamVariant(val label: String, val url: String)

/**
 * Une station : nom, flux (au moins un ; le premier est le flux par défaut), logo optionnel (URL saisie à la main)
 * et position dans la liste (ST-01). [selected] est l'indice du flux choisi, mémorisé avec la station.
 * [group] est un attribut propre à la station, modifiable, sans lien avec le fichier ou la recherche d'où elle vient.
 */
data class Station(
    val id: String,
    val name: String,
    val streams: List<StreamVariant>,
    val logoUrl: String? = null,
    val position: Int = 0,
    val selected: Int = 0,
    /** Groupe (genre, ambiance…) servant à naviguer dans la liste ; vide quand la station n'en a pas. */
    val group: String = ""
) {
    init {
        require(streams.isNotEmpty()) { "Une station a au moins un flux" }
    }

    /** Station à flux unique. */
    constructor(id: String, name: String, url: String, logoUrl: String? = null, position: Int = 0, group: String = "") :
        this(id, name, listOf(StreamVariant("", url)), logoUrl, position, group = group)

    /** Indice du flux choisi, ramené dans les bornes si la liste des flux a changé. */
    val selectedIndex: Int get() = selected.coerceIn(streams.indices)

    /** Le flux à lire. */
    val stream: StreamVariant get() = streams[selectedIndex]

    /** URL du flux à lire. */
    val url: String get() = stream.url

    /** Le choix de qualité n'a de sens que s'il y a plusieurs flux. */
    val hasChoice: Boolean get() = streams.size > 1
}

/** Déplace l'élément d'indice [index] de [delta] places (−1 vers le début) ; sans effet hors des bornes. */
fun <T> List<T>.moved(index: Int, delta: Int): List<T> {
    val target = index + delta
    if (index !in indices || target !in indices) return this
    return toMutableList().apply { add(target, removeAt(index)) }
}
