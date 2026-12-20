package fr.korbier.autowebradio

import kotlin.random.Random

/** Un élément de l'arbre de médias présenté à Android Auto. */
sealed interface AutoEntry {
    /** Dossier (favoris ou toutes les radios) contenant [count] stations. */
    data class Folder(val id: String, val count: Int) : AutoEntry

    data class Item(val station: Station) : AutoEntry
}

/**
 * Arbre de médias d'Android Auto : deux listes, « Favoris » et « Toutes les radios ». Android Auto n'accepte pas d'écran
 * libre : les favoris passent par un dossier. Logique pure.
 */
object AutoLibrary {
    const val ROOT_ID = "root"
    const val FAVORITES_ID = "favorites"
    const val ALL_ID = "all"

    /** Contenu du dossier [parentId], ou null s'il n'existe pas. */
    fun children(parentId: String, stations: List<Station>): List<AutoEntry>? = when (parentId) {
        ROOT_ID -> if (stations.isEmpty()) emptyList() else listOf(folder(FAVORITES_ID, stations), folder(ALL_ID, stations))
        FAVORITES_ID -> stations.filter { it.favorite }.map(AutoEntry::Item)
        ALL_ID -> stations.map(AutoEntry::Item)
        else -> null
    }

    private fun folder(id: String, stations: List<Station>): AutoEntry.Folder {
        val count = if (id == FAVORITES_ID) stations.count { it.favorite } else stations.size
        return AutoEntry.Folder(id, count)
    }

    /** Le dossier [id], ou null pour tout autre identifiant. */
    fun entry(id: String, stations: List<Station>): AutoEntry? {
        return if (id == FAVORITES_ID || id == ALL_ID) folder(id, stations) else null
    }

    /**
     * File de lecture d'une station tirée au sort parmi celles qui passent le [filter] du téléphone (toutes si le filtre ne
     * laisse rien), en évitant [currentId]. Null s'il n'y a aucune station.
     */
    fun randomQueue(stations: List<Station>, filter: ListFilter, currentId: String?, random: Random = Random): StationQueue? {
        val candidates = filter.visible(stations).ifEmpty { stations }
        val picked = TagFilter.random(candidates, currentId, random) ?: return null
        return StationQueue.of(filter.visible(stations, picked.id), picked.id)
    }
}
