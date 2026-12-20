package fr.korbier.autowebradio

import kotlin.random.Random

/** Un élément de l'arbre de médias présenté à Android Auto. */
sealed interface AutoEntry {
    /** Entrée « Au hasard » en tête du dossier [folderId] : la choisir lance une station tirée dans ce dossier. */
    data class RandomStation(val folderId: String) : AutoEntry

    /** Dossier (favoris ou toutes les radios) contenant [count] stations. */
    data class Folder(val id: String, val count: Int) : AutoEntry

    data class Item(val station: Station) : AutoEntry
}

/**
 * Arbre de médias d'Android Auto : deux listes, « Favoris » et « Toutes les radios », chacune commençant par « Au hasard ».
 * Android Auto n'accepte pas d'écran libre : les favoris passent par un dossier. Logique pure.
 */
object AutoLibrary {
    const val ROOT_ID = "root"
    const val FAVORITES_ID = "favorites"
    const val ALL_ID = "all"
    private const val RANDOM_PREFIX = "random:"

    fun randomId(folderId: String): String = RANDOM_PREFIX + folderId

    /** Dossier d'une entrée « Au hasard » d'identifiant [id], ou null si [id] n'en est pas une. */
    fun randomFolder(id: String): String? = id.takeIf { it.startsWith(RANDOM_PREFIX) }?.removePrefix(RANDOM_PREFIX)?.takeIf(::isFolder)

    private fun isFolder(id: String) = id == FAVORITES_ID || id == ALL_ID

    private fun inFolder(id: String, stations: List<Station>) = if (id == FAVORITES_ID) stations.filter { it.favorite } else stations

    /** Contenu du dossier [parentId], ou null s'il n'existe pas. */
    fun children(parentId: String, stations: List<Station>): List<AutoEntry>? = when (parentId) {
        ROOT_ID -> if (stations.isEmpty()) emptyList() else listOf(folder(FAVORITES_ID, stations), folder(ALL_ID, stations))
        FAVORITES_ID, ALL_ID -> inFolder(parentId, stations).let { list ->
            if (list.isEmpty()) emptyList() else listOf<AutoEntry>(AutoEntry.RandomStation(parentId)) + list.map(AutoEntry::Item)
        }
        else -> null
    }

    private fun folder(id: String, stations: List<Station>): AutoEntry.Folder {
        return AutoEntry.Folder(id, inFolder(id, stations).size)
    }

    /** Le dossier [id], ou null pour tout autre identifiant. */
    fun entry(id: String, stations: List<Station>): AutoEntry? =
        randomFolder(id)?.let { AutoEntry.RandomStation(it) } ?: if (isFolder(id)) folder(id, stations) else null

    /** File de lecture d'une station tirée au sort dans le dossier [folderId] (la file est ce dossier), en évitant [currentId]. */
    fun randomQueueIn(folderId: String, stations: List<Station>, currentId: String?, random: Random = Random): StationQueue? {
        val scope = inFolder(folderId, stations)
        val picked = TagFilter.random(scope, currentId, random) ?: return null
        return StationQueue.of(scope, picked.id)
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
