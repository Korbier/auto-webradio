package fr.korbier.autowebradio

import kotlin.random.Random

/** Groupes de stations pour naviguer dans une longue liste. Logique pure, testable sans Android. */
object StationGroups {
    /** Longueur maximale du nom d'un groupe. */
    const val MAX_LENGTH = 30

    /** Nom de groupe nettoyé : espaces superflus retirés, longueur bornée. Vide = pas de groupe. */
    fun clean(name: String): String = name.trim().replace(Regex("\\s+"), " ").take(MAX_LENGTH).trim()

    /** Groupe proposé pour une station de l'annuaire : son premier style, avec une majuscule. */
    fun fromTags(tags: List<String>): String = clean(tags.firstOrNull().orEmpty()).replaceFirstChar { it.uppercase() }

    /** Groupe proposé pour un fichier importé : son nom sans l'extension ni le numéro de rang (« 01-drum-and-bass.m3u »). */
    fun fromFileName(fileName: String): String {
        val base = fileName.substringAfterLast('/').substringBeforeLast('.')
        val words = base.replace(Regex("^\\d+[-_. ]+"), "").replace(Regex("[-_]+"), " ")
        return clean(words).replaceFirstChar { it.uppercase() }
    }

    /**
     * Pages de la liste : les groupes nommés dans l'ordre où la liste les rencontre, puis « sans groupe » (chaîne vide)
     * s'il reste des stations sans groupe. Une seule page, ou aucune, signifie qu'il n'y a rien à balayer.
     */
    fun pages(stations: List<Station>): List<String> {
        val named = stations.map { it.group }.filter { it.isNotEmpty() }.distinct()
        return if (named.isEmpty()) emptyList() else named + listOfNotNull("".takeIf { stations.any { it.group.isEmpty() } })
    }

    /** Stations du groupe [group], dans l'ordre de la liste. */
    fun inGroup(stations: List<Station>, group: String): List<Station> = stations.filter { it.group == group }

    /**
     * Nouvel ordre complet de [all] quand les stations d'un groupe sont réordonnées en [groupIds] : les places occupées
     * par le groupe se redistribuent dans le nouvel ordre, les autres stations ne bougent pas.
     */
    fun reorderedIds(all: List<Station>, groupIds: List<String>): List<String> {
        val inGroup = groupIds.toSet()
        val queue = groupIds.iterator()
        return all.map { if (it.id in inGroup && queue.hasNext()) queue.next() else it.id }
    }

    /** Une station au hasard dans [stations], de préférence autre que [currentId] ; null si la liste est vide. */
    fun random(stations: List<Station>, currentId: String?, random: Random = Random): Station? {
        val others = stations.filter { it.id != currentId }
        return (others.ifEmpty { stations }).randomOrNull(random)
    }
}
