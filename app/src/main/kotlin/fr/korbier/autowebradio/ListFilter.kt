package fr.korbier.autowebradio

/**
 * Filtre de la liste : tags choisis (tous requis) et favoris seulement. Il est mémorisé pour que le service de lecture
 * (notification, Android Auto, volant) passe d'une station à l'autre en le respectant.
 */
data class ListFilter(val tags: List<String> = emptyList(), val favoritesOnly: Boolean = false) {
    /** Tags choisis qui existent encore dans [stations] (un tag disparu de la liste ne filtre plus rien). */
    fun effectiveTags(stations: List<Station>): List<String> {
        val available = TagFilter.available(stations).map { it.tag }.toSet()
        return tags.filter { it in available }
    }

    /**
     * Stations qui passent le filtre. [keepId] (la station en cours) reste toujours dans la liste, même si le filtre
     * l'exclut, pour que la file de lecture reste cohérente autour d'elle.
     */
    fun visible(stations: List<Station>, keepId: String? = null): List<Station> {
        val kept = TagFilter.apply(stations, effectiveTags(stations), favoritesOnly)
        return if (keepId == null) kept else stations.filter { it.id == keepId || it in kept }
    }
}

/** Mémorise le [ListFilter] dans le stockage des réglages. */
class ListFilterRepository(private val store: SettingsStore) {
    fun load(): ListFilter = ListFilter(
        tags = store.read(KEY_TAGS).orEmpty().split(SEPARATOR).filter(String::isNotEmpty),
        favoritesOnly = store.read(KEY_FAVORITES)?.toBooleanStrictOrNull() ?: false
    )

    fun save(filter: ListFilter) {
        store.write(KEY_TAGS, filter.tags.joinToString(SEPARATOR))
        store.write(KEY_FAVORITES, filter.favoritesOnly.toString())
    }

    private companion object {
        const val KEY_TAGS = "filter_tags"
        const val KEY_FAVORITES = "filter_favorites"
        const val SEPARATOR = "\u001F"
    }
}
