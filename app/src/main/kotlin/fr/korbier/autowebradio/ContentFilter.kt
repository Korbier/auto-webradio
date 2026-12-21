package fr.korbier.autowebradio

/**
 * Filtre des contenus sensibles de l'annuaire Radio Browser (base communautaire, non modérée) : les stations dont un
 * style ou le nom contient un terme réservé aux adultes sont masquées de la recherche, de l'exploration par style et
 * des radios similaires, et ces styles ne sont pas proposés. Les stations ajoutées à la main ou par fichier .m3u ne
 * sont pas concernées : ce sont celles de l'utilisateur. Le filtre repose sur les styles déclarés : une station sans
 * style ni terme dans son nom ne peut pas être reconnue.
 */
object ContentFilter {
    /** Termes écartés (minuscules). */
    val BLOCKED_TERMS = setOf(
        "adult", "adults", "adulte", "adultes", "18+", "nsfw", "xxx", "porn", "porno", "pornography",
        "sex", "sexe", "sexy", "erotic", "erotica", "erotik", "hentai", "fetish", "escort"
    )

    private val separators = Regex("[^\\p{L}\\p{N}+]+")

    /** Genres musicaux légitimes qui contiennent un terme écarté (« adult contemporary » est un format de radio). */
    private val musicGenres = listOf("adult contemporary", "adult standards", "adult alternative", "adult album alternative")

    private fun terms(text: String): List<String> {
        val plain = musicGenres.fold(text.lowercase().replace('-', ' ').replace('_', ' ')) { acc, genre -> acc.replace(genre, " ") }
        return plain.split(separators).filter { it.isNotEmpty() }
    }

    /** Vrai quand ce style est écarté. */
    fun isBlockedTag(tag: String): Boolean = terms(tag).any { it in BLOCKED_TERMS }

    /** Vrai quand la station est écartée : un style ou un mot de son nom fait partie des termes écartés. */
    fun isBlocked(station: DirectoryStation): Boolean = station.tags.any(::isBlockedTag) || terms(station.name).any { it in BLOCKED_TERMS }

    fun apply(stations: List<DirectoryStation>): List<DirectoryStation> = stations.filterNot(::isBlocked)

    /** Stations d'une réponse de l'annuaire, sans celles qui sont écartées ; lève [org.json.JSONException] si illisible. */
    fun stations(text: String): List<DirectoryStation> = apply(RadioBrowserJson.parseStations(text))

    /** Styles d'une réponse de l'annuaire, sans ceux qui sont écartés. */
    fun tags(text: String): List<DirectoryTag> = RadioBrowserJson.parseTags(text).filterNot { isBlockedTag(it.name) }
}
