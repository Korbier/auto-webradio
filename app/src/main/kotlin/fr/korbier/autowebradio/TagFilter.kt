package fr.korbier.autowebradio

import java.text.Collator
import java.util.Locale
import kotlin.random.Random

/** Un tag présent dans la liste et le nombre de stations qui le portent. */
data class TagCount(val tag: String, val count: Int)

/** Filtre de la liste par tags choisis. Logique pure, testable sans Android. */
object TagFilter {
    /** Tags de la liste par ordre alphabétique (accents et casse ignorés), avec leur nombre de stations. */
    fun available(stations: List<Station>): List<TagCount> = stations.flatMap { it.tags }
        .groupingBy { it }.eachCount()
        .map { TagCount(it.key, it.value) }
        .sortedWith(compareBy(Collator.getInstance(Locale.FRENCH)) { it.tag })

    /** Stations qui portent tous les [selected] (et, avec [favoritesOnly], qui sont des favoris) ; toute la liste sans filtre. */
    fun apply(stations: List<Station>, selected: List<String>, favoritesOnly: Boolean = false): List<Station> =
        stations.filter { station -> (!favoritesOnly || station.favorite) && selected.all { it in station.tags } }

    /** Station au hasard parmi [candidates], en évitant [currentId] quand il y a le choix. */
    fun random(candidates: List<Station>, currentId: String?, random: Random = Random): Station? {
        val others = candidates.filter { it.id != currentId }
        return (others.ifEmpty { candidates }).randomOrNull(random)
    }

    /**
     * Nouvel ordre complet quand seule une partie filtrée de la liste ([visibleOrder]) a été réordonnée : les places
     * occupées par ces stations sont réattribuées dans le nouvel ordre, les autres stations ne bougent pas.
     */
    fun mergeOrder(fullOrder: List<String>, visibleOrder: List<String>): List<String> {
        val visible = visibleOrder.toSet()
        val queue = visibleOrder.iterator()
        return fullOrder.map { if (it in visible && queue.hasNext()) queue.next() else it }
    }
}
