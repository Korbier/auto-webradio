package fr.korbier.autowebradio

import android.content.Context
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.CommandButton
import androidx.media3.session.SessionCommand

/** Élément média d'une entrée de l'arbre d'Android Auto ; [stationItem] fournit celui d'une station (avec sa pochette). */
fun AutoEntry.toMediaItem(context: Context, stationItem: (Station) -> MediaItem): MediaItem = when (this) {
    is AutoEntry.Item -> stationItem(station)
    AutoEntry.RandomStation -> MediaItem.Builder()
        .setMediaId(AutoLibrary.RANDOM_ID)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(context.getString(R.string.auto_random))
                .setIsPlayable(true)
                .setIsBrowsable(false)
                .setMediaType(MediaMetadata.MEDIA_TYPE_RADIO_STATION)
                .build()
        )
        .build()
    is AutoEntry.Folder -> MediaItem.Builder()
        .setMediaId(id)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(
                    when (id) {
                        AutoLibrary.FAVORITES_ID -> context.getString(R.string.auto_favorites)
                        AutoLibrary.TAGS_ID -> context.getString(R.string.auto_tags)
                        else -> tag.orEmpty()
                    }
                )
                .setSubtitle(count.toString())
                .setIsPlayable(false)
                .setIsBrowsable(true)
                .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_RADIO_STATIONS)
                .build()
        )
        .build()
}

/** Lance une station au hasard (bouton d'Android Auto) ; faux s'il n'y a aucune station. */
fun Player.playRandom(stations: List<Station>, filter: ListFilter, stationItem: (Station) -> MediaItem): Boolean {
    val queue = AutoLibrary.randomQueue(stations, filter, currentMediaItem?.mediaId) ?: return false
    setMediaItems(queue.stations.map(stationItem), queue.startIndex, C.TIME_UNSET)
    prepare()
    play()
    return true
}

/** Bouton « Au hasard » de l'écran de lecture d'Android Auto et de la notification. */
fun randomButton(context: Context, command: SessionCommand): CommandButton = CommandButton.Builder(CommandButton.ICON_SHUFFLE_ON)
    .setDisplayName(context.getString(R.string.auto_random))
    .setSessionCommand(command)
    .build()
