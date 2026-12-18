package fr.korbier.autowebradio

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata

/**
 * Élément média de la station. [artwork] (logo préparé par [LogoArtwork] ou pochette générée par [CoverArtwork]) est
 * fourni en données pour que la voiture n'affiche jamais une tuile vide ; à défaut, l'URL du logo sert de visuel.
 */
fun Station.toMediaItem(artwork: ByteArray? = null): MediaItem {
    val metadata = MediaMetadata.Builder()
        .setTitle(name)
        .setIsPlayable(true)
        .setIsBrowsable(false)
        .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
    if (artwork != null) {
        metadata.setArtworkData(artwork, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
    } else if (logoUrl != null) {
        metadata.setArtworkUri(Uri.parse(logoUrl))
    }
    return MediaItem.Builder().setMediaId(id).setUri(url).setMediaMetadata(metadata.build()).build()
}
