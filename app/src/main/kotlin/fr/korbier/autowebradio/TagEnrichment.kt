package fr.korbier.autowebradio

import kotlinx.coroutines.delay

/**
 * Complète les tags des stations qui n'en ont pas (import .m3u, saisie) en interrogeant Radio Browser avec parcimonie :
 * une requête à la fois, espacées, quelques stations par lancement de l'appli, un seul essai par station (le résultat,
 * même vide, est mémorisé). Un échec réseau arrête la passe sans rien mémoriser : la station sera retentée plus tard.
 */
object TagEnrichment {
    /** Nombre maximal de stations interrogées par lancement. */
    const val MAX_PER_RUN = 12

    /** Pause entre deux requêtes. */
    const val PAUSE_MS = 3_000L

    /** Retourne le nombre de stations dont les tags ont été mémorisés. */
    suspend fun run(
        repository: StationRepository,
        lookup: suspend (Station) -> Lookup<List<String>>,
        pause: suspend () -> Unit = { delay(PAUSE_MS) }
    ): Int {
        var done = 0
        for (station in repository.untagged(MAX_PER_RUN)) {
            if (done > 0) pause()
            val result = lookup(station) as? Lookup.Found ?: return done
            repository.setTags(station.id, result.value)
            done++
        }
        return done
    }
}
