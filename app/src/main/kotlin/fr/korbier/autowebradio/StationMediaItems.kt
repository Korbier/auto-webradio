package fr.korbier.autowebradio

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata

/**
 * Élément média de la station. Avec un logo, son URL sert de visuel ; sans logo, [coverArt] (pochette générée,
 * voir [CoverArtwork]) est fournie en données pour que la voiture n'affiche pas une tuile vide.
 */
fun Station.toMediaItem(coverArt: ByteArray? = null): MediaItem {
    val metadata = MediaMetadata.Builder()
        .setTitle(name)
        .setIsPlayable(true)
        .setIsBrowsable(false)
        .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
    if (logoUrl != null) {
        metadata.setArtworkUri(Uri.parse(logoUrl))
    } else if (coverArt != null) {
        metadata.setArtworkData(coverArt, MediaMetadata.PICTURE_TYPE_FRONT_COVER)
    }
    return MediaItem.Builder().setMediaId(id).setUri(url).setMediaMetadata(metadata.build()).build()
}
