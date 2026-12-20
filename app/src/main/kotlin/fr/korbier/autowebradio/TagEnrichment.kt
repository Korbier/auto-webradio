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

    /** Nombre de noms de stations cités dans la notification. */
    private const val NAMES_SHOWN = 3

    /** Suivi d'une passe : stations interrogées au départ, puis nombre de stations dont les tags ont été mémorisés. */
    interface Progress {
        fun onStart(stations: List<Station>)

        fun onFinish(done: Int)
    }

    /** « x, y, z… » : les premiers noms, suivis de « … » s'il y en a d'autres. */
    fun namesSummary(stations: List<Station>): String {
        val names = stations.take(NAMES_SHOWN).joinToString(", ") { it.name }
        return if (stations.size > NAMES_SHOWN) "$names…" else names
    }

    /** Interroge l'annuaire pour la seule [station] qui vient d'être ajoutée sans tags ; vrai si le résultat a été mémorisé. */
    suspend fun runOne(repository: StationRepository, station: Station, lookup: suspend (Station) -> Lookup<List<String>>): Boolean {
        if (station.tagsChecked) return false
        val result = lookup(station) as? Lookup.Found ?: return false
        return repository.setTags(station.id, result.value) != null
    }

    /** Retourne le nombre de stations dont les tags ont été mémorisés. */
    suspend fun run(
        repository: StationRepository,
        lookup: suspend (Station) -> Lookup<List<String>>,
        pause: suspend () -> Unit = { delay(PAUSE_MS) },
        progress: Progress? = null
    ): Int {
        val pending = repository.untagged(MAX_PER_RUN)
        if (pending.isEmpty()) return 0
        progress?.onStart(pending)
        var done = 0
        try {
            for (station in pending) {
                if (done > 0) pause()
                val result = lookup(station) as? Lookup.Found ?: break
                repository.setTags(station.id, result.value)
                done++
            }
        } finally {
            progress?.onFinish(done)
        }
        return done
    }
}
