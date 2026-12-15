package fr.korbier.autowebradio

import java.text.Normalizer
import java.util.Locale

/** Recherche d'une station par son nom, pour la commande vocale « Mets [nom de la station] » (AA-05). */
object StationSearch {

    /**
     * Station à lancer pour [query] : correspondance exacte, puis nom commençant par la requête, puis nom
     * contenant la requête, puis nom contenu dans la requête (« mets radio nova »), puis tous les mots de la
     * requête présents dans le nom. Une requête vide (« mets de la musique ») donne la dernière station
     * écoutée ([lastStationId]) ou, à défaut, la première. Retourne null si rien ne correspond.
     */
    fun find(stations: List<Station>, query: String, lastStationId: String? = null): Station? {
        val wanted = normalize(query)
        if (wanted.isEmpty()) return stations.firstOrNull { it.id == lastStationId } ?: stations.firstOrNull()
        val named = stations.map { it to normalize(it.name) }.filter { it.second.isNotEmpty() }
        val words = wanted.split(' ')
        val matchers: List<(String) -> Boolean> = listOf(
            { name -> name == wanted },
            { name -> name.startsWith(wanted) },
            { name -> name.contains(wanted) },
            { name -> wanted.contains(name) },
            { name -> words.all(name::contains) }
        )
        return matchers.firstNotNullOfOrNull { matches -> named.firstOrNull { matches(it.second) }?.first }
    }

    /** Minuscules, sans accents ni ponctuation, espaces simples. */
    internal fun normalize(text: String): String = Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"), "")
        .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
        .trim()
}
