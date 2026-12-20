package fr.korbier.autowebradio

import kotlin.random.Random

/** Un élément de l'arbre de médias présenté à Android Auto. */
sealed interface AutoEntry {
    /** Élément « Au hasard » : le choisir lance une station tirée au sort. */
    data object RandomStation : AutoEntry

    /** Dossier (favoris, liste des styles ou un style) contenant [count] éléments ; [tag] pour un dossier de style. */
    data class Folder(val id: String, val count: Int, val tag: String? = null) : AutoEntry

    data class Item(val station: Station) : AutoEntry
}

/**
 * Arbre de médias d'Android Auto : « Au hasard », dossier Favoris, dossier Styles (un sous-dossier par tag), puis toutes
 * les stations. Android Auto n'accepte pas d'écran libre : les favoris et les tags passent par ces dossiers. Logique pure.
 */
object AutoLibrary {
    const val ROOT_ID = "root"
    const val RANDOM_ID = "random"
    const val FAVORITES_ID = "favorites"
    const val TAGS_ID = "tags"
    private const val TAG_PREFIX = "tag:"

    fun tagFolderId(tag: String): String = TAG_PREFIX + tag

    /** Contenu du dossier [parentId], ou null s'il n'existe pas. */
    fun children(parentId: String, stations: List<Station>): List<AutoEntry>? = when {
        parentId == ROOT_ID -> root(stations)
        parentId == FAVORITES_ID -> stations.filter { it.favorite }.map(AutoEntry::Item)
        parentId == TAGS_ID -> TagFilter.available(stations).map { AutoEntry.Folder(tagFolderId(it.tag), it.count, it.tag) }
        parentId.startsWith(TAG_PREFIX) -> stations.filter { parentId.removePrefix(TAG_PREFIX) in it.tags }.map(AutoEntry::Item)
        else -> null
    }

    private fun root(stations: List<Station>): List<AutoEntry> {
        if (stations.isEmpty()) return emptyList()
        val favorites = stations.count { it.favorite }
        val tags = TagFilter.available(stations).size
        return buildList {
            add(AutoEntry.RandomStation)
            if (favorites > 0) add(AutoEntry.Folder(FAVORITES_ID, favorites))
            if (tags > 0) add(AutoEntry.Folder(TAGS_ID, tags))
            addAll(stations.map(AutoEntry::Item))
        }
    }

    /** L'élément [id] (« Au hasard » ou dossier), ou null pour tout autre identifiant. */
    fun entry(id: String, stations: List<Station>): AutoEntry? {
        if (id == RANDOM_ID) return AutoEntry.RandomStation
        val children = if (id == ROOT_ID) null else children(id, stations)
        return children?.let { AutoEntry.Folder(id, it.size, id.takeIf { _ -> id.startsWith(TAG_PREFIX) }?.removePrefix(TAG_PREFIX)) }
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
