package fr.korbier.autowebradio

/** Stations proches d'une station de référence : ses styles et les stations qui les partagent, les plus proches d'abord. */
data class SimilarResult(val tags: List<String>, val stations: List<DirectoryStation>)

/** Choix de la référence et classement des radios similaires (logique pure). */
object SimilarStations {
    /** Nombre de styles de la référence utilisés pour chercher des candidats. */
    const val MAX_TAGS = 3

    /** Nombre maximal de stations proposées. */
    const val MAX_RESULTS = 30

    /**
     * La station de l'annuaire qui correspond à une station locale : celle qui sert un de ses flux, à défaut celle de
     * même nom (casse, accents et ponctuation ignorés). Null si [results] ne la contient pas.
     */
    fun reference(station: Station, results: List<DirectoryStation>): DirectoryStation? {
        val urls = station.streams.map { it.url }.toSet()
        val name = StationSearch.normalize(station.name)
        return results.firstOrNull { it.streamUrl in urls } ?: results.firstOrNull { StationSearch.normalize(it.name) == name }
    }

    /**
     * Classe [candidates] par nombre de styles communs avec [reference], puis par popularité. La référence elle-même
     * (même identifiant, même flux ou même nom) est écartée, ainsi que les doublons de nom ; sans style commun, une
     * station n'est pas retenue.
     */
    fun rank(reference: DirectoryStation, candidates: List<DirectoryStation>): List<DirectoryStation> {
        val wanted = reference.tags.toSet()
        val refName = StationSearch.normalize(reference.name)
        return candidates
            .filter { it.uuid != reference.uuid && it.streamUrl != reference.streamUrl && StationSearch.normalize(it.name) != refName }
            .map { it to it.tags.count(wanted::contains) }
            .filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<DirectoryStation, Int>> { it.second }.thenByDescending { it.first.clickCount })
            .map { it.first }
            .distinctBy { StationSearch.normalize(it.name) }
            .take(MAX_RESULTS)
    }
}
