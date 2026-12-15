package fr.korbier.autowebradio

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata

data class Station(val id: String, val name: String, val url: String)

object Stations {
    // Pour ajouter une radio : une ligne Station(id, nom affiché, URL du flux).
    val all = listOf(
        Station("algorythme", "Algorythme Drum n Bass", "https://radio9.pro-fhi.net/live/Drum&Bass")
    )

    fun toItem(s: Station): MediaItem = MediaItem.Builder()
        .setMediaId(s.id)
        .setUri(s.url)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(s.name)
                .setIsPlayable(true)
                .setIsBrowsable(false)
                .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
                .build()
        )
        .build()

    /** Recherche d'une station par identifiant (logique pure, testable sans Android). */
    fun find(id: String): Station? = all.firstOrNull { it.id == id }

    fun byId(id: String): MediaItem? = find(id)?.let(::toItem)

    val items: List<MediaItem> get() = all.map(::toItem)
}
