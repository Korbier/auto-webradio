package fr.korbier.autowebradio

import androidx.media3.common.MediaMetadata
import androidx.media3.common.Metadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.metadata.icy.IcyInfo

/** Titre « StreamTitle » diffusé par un flux ICY (Shoutcast / Icecast), s'il y en a un dans ces métadonnées. */
@UnstableApi
fun Metadata.icyTitle(): String? = (0 until length()).asSequence()
    .map { get(it) }
    .filterIsInstance<IcyInfo>()
    .firstNotNullOfOrNull { it.title?.takeIf(String::isNotBlank) }

/**
 * Métadonnées publiées par le service : ExoPlayer donne priorité à celles de l'élément média (le nom de la station) sur
 * le titre ICY, qui n'apparaîtrait donc jamais. Le titre ICY est ici séparé en titre et artiste (artiste de repli,
 * album et station : le nom de la station) ; sans titre exploitable, les métadonnées sont inchangées.
 */
fun MediaMetadata.withTrack(stationName: String?, icyTitle: String?): MediaMetadata {
    val track = stationName?.let { parseTrack(it, icyTitle) } ?: return this
    return buildUpon()
        .setTitle(track.title)
        .setArtist(track.artist ?: stationName)
        .setAlbumTitle(stationName)
        .setStation(stationName)
        .build()
}
