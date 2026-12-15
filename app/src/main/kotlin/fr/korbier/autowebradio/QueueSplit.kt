package fr.korbier.autowebradio

import androidx.media3.common.MediaItem
import androidx.media3.common.Player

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

/**
 * Aligne la file de [Player] sur [stations] sans toucher à la station courante (donc sans couper le flux) :
 * ajouts, importations, épinglage, réordonnancement et suppressions faits depuis le choix de la station (#64).
 */
fun Player.syncQueue(stations: List<Station>, toItem: (Station) -> MediaItem) {
    val currentId = currentMediaItem?.mediaId ?: return
    val queueIds = (0 until mediaItemCount).map { getMediaItemAt(it).mediaId }
    val split = QueueSplit.of(stations, queueIds, currentId) ?: return
    val current = currentMediaItemIndex
    removeMediaItems(current + 1, mediaItemCount)
    removeMediaItems(0, current)
    addMediaItems(0, split.before.map(toItem))
    addMediaItems(split.after.map(toItem))
}
