package fr.korbier.autowebradio

/** Stations à placer avant et après la station courante pour que la file reflète la liste (#64). */
data class QueueSplit(val before: List<Station>, val after: List<Station>) {
    companion object {
        /**
         * Retourne null si la file [queueIds] est déjà à jour, ou si la station courante n'est plus dans la liste
         * (la file n'est alors pas réparable autour d'elle).
         */
        fun of(stations: List<Station>, queueIds: List<String>, currentId: String): QueueSplit? {
            val index = stations.indexOfFirst { it.id == currentId }
            if (index < 0 || stations.map { it.id } == queueIds) return null
            return QueueSplit(stations.subList(0, index), stations.subList(index + 1, stations.size))
        }
    }
}
