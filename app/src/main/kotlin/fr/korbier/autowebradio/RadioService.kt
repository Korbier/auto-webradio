package fr.korbier.autowebradio

import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionError
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

class RadioService : MediaLibraryService() {

    private lateinit var player: ExoPlayer
    private lateinit var repository: StationRepository
    private lateinit var lastPlayback: LastPlaybackRepository
    private var librarySession: MediaLibrarySession? = null

    override fun onCreate() {
        super.onCreate()
        repository = StationRepository(SharedPreferencesStationStore(this))
        lastPlayback = LastPlaybackRepository(SharedPreferencesLastPlaybackStore(this))
        player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
        restoreLastStation()
        player.addListener(LastPlaybackSaver())
        librarySession = MediaLibrarySession.Builder(this, player, LibraryCallback()).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = librarySession

    /** Recharge la dernière station, en pause et sans connexion au flux, pour que l'écran l'affiche (LE-04). */
    private fun restoreLastStation() {
        val stations = repository.all()
        val last = lastPlayback.loadExisting(stations) ?: return
        val queue = StationQueue.of(stations, last.stationId) ?: return
        player.setMediaItems(queue.stations.map(Station::toMediaItem), queue.startIndex, C.TIME_UNSET)
    }

    /** Mémorise la station courante et son état à chaque changement. */
    private inner class LastPlaybackSaver : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = save()

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) = save()

        private fun save() {
            val id = player.currentMediaItem?.mediaId ?: return
            lastPlayback.save(LastPlayback(id, player.playWhenReady))
        }
    }

    override fun onDestroy() {
        librarySession?.release()
        player.release()
        librarySession = null
        super.onDestroy()
    }

    private inner class LibraryCallback : MediaLibrarySession.Callback {

        private val root: MediaItem = MediaItem.Builder()
            .setMediaId(ROOT_ID)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle("Radios")
                    .setIsBrowsable(true)
                    .setIsPlayable(false)
                    .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                    .build()
            )
            .build()

        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<MediaItem>> = Futures.immediateFuture(LibraryResult.ofItem(root, params))

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = Futures.immediateFuture(
            LibraryResult.ofItemList(ImmutableList.copyOf(repository.all().map(Station::toMediaItem)), params)
        )

        @UnstableApi
        override fun onGetItem(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            mediaId: String
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val item = if (mediaId == ROOT_ID) root else repository.find(mediaId)?.toMediaItem()
            return Futures.immediateFuture(
                if (item != null) {
                    LibraryResult.ofItem(item, null)
                } else {
                    LibraryResult.ofError(SessionError.ERROR_BAD_VALUE)
                }
            )
        }

        // Android Auto envoie des items avec seulement l'id : on les complète avec l'URL du flux.
        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>
        ): ListenableFuture<MutableList<MediaItem>> {
            val resolved = mediaItems.map { repository.find(it.mediaId)?.toMediaItem() ?: it }.toMutableList()
            return Futures.immediateFuture(resolved)
        }

        // Choisir une station charge toute la liste : « suivante » et « précédente » changent de station (LE-02).
        @UnstableApi
        override fun onSetMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
            startIndex: Int,
            startPositionMs: Long
        ): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
            val queue = mediaItems.singleOrNull()?.let { StationQueue.of(repository.all(), it.mediaId) }
            val result = if (queue != null) {
                MediaSession.MediaItemsWithStartPosition(queue.stations.map(Station::toMediaItem), queue.startIndex, C.TIME_UNSET)
            } else {
                val resolved = mediaItems.map { repository.find(it.mediaId)?.toMediaItem() ?: it }
                MediaSession.MediaItemsWithStartPosition(resolved, startIndex, startPositionMs)
            }
            return Futures.immediateFuture(result)
        }
    }

    companion object {
        private const val ROOT_ID = "root"
    }
}
