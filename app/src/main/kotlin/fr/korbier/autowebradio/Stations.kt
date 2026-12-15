package fr.korbier.autowebradio

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata

data class Station(val id: String, val name: String, val url: String)

object Stations {
    // Pour ajouter une radio : une ligne Station(id, nom affiché, URL du flux).
    val all = listOf(
        Station("algorythme", "Algorythme Drum n Bass", "https://radio9.pro-fhi.net/live/Drum&Bass"),
    )

    fun toItem(s: Station): MediaItem =
        MediaItem.Builder()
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

    fun byId(id: String): MediaItem? = all.firstOrNull { it.id == id }?.let(::toItem)

    val items: List<MediaItem> get() = all.map(::toItem)
}
