package fr.korbier.autowebradio

/** Dernière station écoutée et son état au moment de l'arrêt (LE-04). */
data class LastPlayback(val stationId: String, val wasPlaying: Boolean)

/** Stockage brut de la dernière lecture (abstraction pour pouvoir tester sans Android). */
interface LastPlaybackStore {
    fun read(): String?

    fun write(value: String)

    fun clear()
}

/** Mémorise la dernière station et son état, localement uniquement. */
class LastPlaybackRepository(private val store: LastPlaybackStore) {

    fun load(): LastPlayback? {
        val raw = store.read() ?: return null
        val separator = raw.lastIndexOf(SEPARATOR)
        if (separator <= 0) return null
        val state = raw.substring(separator + 1)
        if (state != PLAYING && state != PAUSED) return null
        return LastPlayback(raw.substring(0, separator), state == PLAYING)
    }

    fun save(playback: LastPlayback) {
        store.write("${playback.stationId}$SEPARATOR${if (playback.wasPlaying) PLAYING else PAUSED}")
    }

    fun clear() = store.clear()

    /** Dernière lecture, uniquement si sa station existe toujours. */
    fun loadExisting(stations: List<Station>): LastPlayback? = load()?.takeIf { last -> stations.any { it.id == last.stationId } }

    private companion object {
        const val SEPARATOR = '|'
        const val PLAYING = "playing"
        const val PAUSED = "paused"
    }
}

/**
 * File de lecture : toutes les stations, dans l'ordre de la liste, pour que « suivante » et
 * « précédente » de la notification et d'Android Auto passent d'une station à l'autre (LE-02).
 */
data class StationQueue(val stations: List<Station>, val startIndex: Int) {
    companion object {
        /** Retourne null si [selectedId] ne correspond à aucune station. */
        fun of(stations: List<Station>, selectedId: String): StationQueue? {
            val index = stations.indexOfFirst { it.id == selectedId }
            return if (index < 0) null else StationQueue(stations, index)
        }
    }
}
