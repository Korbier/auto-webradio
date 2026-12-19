package fr.korbier.autowebradio

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaConstants
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionError
import androidx.media3.session.SessionResult
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

class RadioService : MediaLibraryService() {

    private lateinit var player: ExoPlayer
    private lateinit var repository: StationRepository
    private lateinit var lastPlayback: LastPlaybackRepository
    private var librarySession: MediaLibrarySession? = null
    private lateinit var networkWatcher: NetworkWatcher
    private lateinit var recovery: PlaybackRecovery
    private lateinit var focusController: AudioFocusController
    private lateinit var focusRequester: AudioFocusRequester
    private lateinit var covers: CoverArtwork
    private lateinit var logos: LogoArtwork
    private lateinit var sleepTimer: SleepTimer
    private var networkStatus = NetworkStatus.OK
    private var sleepEndAtMs: Long? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val notifyLogos = Runnable { librarySession?.notifyChildrenChanged(ROOT_ID, repository.all().size, null) }

    @UnstableApi
    override fun onCreate() {
        super.onCreate()
        repository = StationRepository(SharedPreferencesStationStore(this))
        covers = CoverArtwork(this)
        // Un logo prêt (téléchargé en arrière-plan) remplace la pochette générée dans la navigation de la voiture.
        // Les logos prêts sont regroupés : une seule mise à jour de la liste par demi-seconde, pas une par logo.
        logos = LogoArtwork(this, onReady = {
            mainHandler.post {
                mainHandler.removeCallbacks(notifyLogos)
                mainHandler.postDelayed(notifyLogos, LOGO_NOTIFY_DELAY_MS)
            }
        })
        lastPlayback = LastPlaybackRepository(SharedPreferencesLastPlaybackStore(this))
        player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                // Focus audio géré par AudioFocusController (GPS, appels) : volume réduit ou vraie pause.
                false
            )
            // Casque débranché ou sortie audio perdue : pause (IN-03).
            .setHandleAudioBecomingNoisy(true)
            .setLoadControl(bufferLoadControl())
            .build()
        // Suivante / précédente bouclent d'une station à l'autre, y compris depuis le volant (AA-03).
        player.repeatMode = Player.REPEAT_MODE_ALL
        restoreLastStation()
        setUpAudioFocus()
        player.addListener(LastPlaybackSaver())
        val zapping = ZappingPlayer(player) { player.syncQueue(repository.all()) { it.item() } }
        librarySession = MediaLibrarySession.Builder(this, zapping, LibraryCallback()).build()
        // Pictogramme monochrome de la barre d'état et de la notification média (le cadran).
        val notificationProvider = DefaultMediaNotificationProvider.Builder(this).build()
        notificationProvider.setSmallIcon(R.drawable.ic_notification)
        setMediaNotificationProvider(notificationProvider)
        sleepTimer = SleepTimer(SystemClock::elapsedRealtime, HandlerScheduler(mainHandler), SleepTimerHostImpl())
        publishStatus(NetworkStatus.OK)
        setUpRecovery()
    }

    private inner class SleepTimerHostImpl : SleepTimerHost {
        override fun setVolume(volume: Float) {
            player.volume = volume
        }

        override fun stopPlayback() {
            player.pause()
            player.stop()
        }

        override fun publish(endAtMs: Long?) {
            sleepEndAtMs = endAtMs
            publishStatus()
        }
    }

    /** Tampon de mobilité (RE-04) : les durées sont dans [PlaybackBuffer], à ajuster après des essais sur route. */
    @UnstableApi
    private fun bufferLoadControl(): DefaultLoadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(
            PlaybackBuffer.MIN_BUFFER_MS,
            PlaybackBuffer.MAX_BUFFER_MS,
            PlaybackBuffer.START_PLAYBACK_MS,
            PlaybackBuffer.RESTART_AFTER_STALL_MS
        )
        .build()

    /** Guidage GPS, appels et débranchement audio (IN-01 à IN-03). */
    private fun setUpAudioFocus() {
        focusController = AudioFocusController(FocusHostImpl())
        focusRequester = AudioFocusRequester(this, mainHandler, focusController::onFocusChange)
        player.addListener(FocusListener())
    }

    private inner class FocusHostImpl : FocusHost {
        override val isPlaying: Boolean get() = player.playWhenReady

        override fun setVolume(volume: Float) {
            player.volume = volume
        }

        override fun pauseAndDisconnect() {
            player.pause()
            player.stop()
        }

        override fun resumeLive() {
            player.seekToDefaultPosition()
            player.prepare()
            player.play()
        }
    }

    private inner class FocusListener : Player.Listener {
        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (playWhenReady) {
                focusController.onPlayRequested()
                focusController.onRequestResult(focusRequester.request())
                return
            }
            if (!focusController.waitingForGain) focusRequester.abandon()
            // Sortie audio perdue : on coupe aussi la connexion, la reprise se fera au direct.
            if (reason == Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY) player.stop()
        }
    }

    /** Reconnexion automatique et silencieuse après une coupure réseau (RE-01 à RE-06). */
    private fun setUpRecovery() {
        recovery = PlaybackRecovery(SystemClock::elapsedRealtime, HandlerScheduler(mainHandler), RecoveryHostImpl())
        networkWatcher = NetworkWatcher(this) { mainHandler.post { recovery.onNetworkAvailable() } }
        networkWatcher.start()
        player.addListener(RecoveryListener())
    }

    private class HandlerScheduler(private val handler: Handler) : RetryScheduler {
        private var pending: Runnable? = null

        override fun schedule(delayMs: Long, action: () -> Unit) {
            cancel()
            val task = Runnable {
                pending = null
                action()
            }
            pending = task
            handler.postDelayed(task, delayMs)
        }

        override fun cancel() {
            pending?.let(handler::removeCallbacks)
            pending = null
        }
    }

    private inner class RecoveryHostImpl : RecoveryHost {
        override fun retry() {
            if (player.currentMediaItem != null && player.playWhenReady) player.prepare()
        }

        override fun publish(status: NetworkStatus) = publishStatus(status)
    }

    private inner class RecoveryListener : Player.Listener {
        override fun onPlayerError(error: PlaybackException) {
            if (!player.playWhenReady) return
            val httpStatus = (error.cause as? HttpDataSource.InvalidResponseCodeException)?.responseCode
            recovery.onError(ReconnectPolicy.classify(error.errorCode, httpStatus), networkWatcher.isAvailable)
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_READY -> recovery.onPlaying()
                Player.STATE_BUFFERING -> recovery.onBuffering()
            }
        }

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
            if (!playWhenReady) recovery.reset()
        }

        // « Suivante » depuis un flux en échec : le lecteur est resté à l'arrêt, on relance la nouvelle station.
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            recovery.reset()
            if (player.playWhenReady && player.playbackState == Player.STATE_IDLE) player.prepare()
        }
    }

    private fun publishStatus(status: NetworkStatus = networkStatus) {
        networkStatus = status
        librarySession?.setSessionExtras(
            Bundle().apply {
                putString(EXTRA_NETWORK_STATUS, networkStatus.name)
                putLong(EXTRA_SLEEP_END, sleepEndAtMs ?: NO_SLEEP_TIMER)
            }
        )
    }

    /**
     * Une station est un flux sans fin : « précédente » ne doit jamais revenir au début de la station
     * courante, mais toujours passer à la station précédente (AA-03).
     */
    @UnstableApi
    private class ZappingPlayer(player: Player, private val syncQueue: () -> Unit) : ForwardingPlayer(player) {
        // La file est resynchronisée avec la liste avant chaque saut : les stations ajoutées ou réordonnées depuis y figurent (#64).
        override fun seekToPrevious() {
            syncQueue()
            seekToPreviousMediaItem()
        }

        // Une coupure réseau ne doit jamais afficher d'erreur dans la voiture : la reprise est silencieuse (RE-05, RE-06).
        override fun getPlayerError(): PlaybackException? = null

        override fun seekToNext() {
            syncQueue()
            seekToNextMediaItem()
        }

        // Titre ICY « Artiste - Titre » publié en deux champs, pour la notification, Android Auto et l'écran (le nom de la station
        // reste visible : artiste de repli, album et station).
        override fun getMediaMetadata(): MediaMetadata {
            val base = super.getMediaMetadata()
            val stationName = currentMediaItem?.mediaMetadata?.title?.toString()
            val track = stationName?.let { parseTrack(it, base.title?.toString()) }
            if (stationName == null || track == null) return base
            return base.buildUpon()
                .setTitle(track.title)
                .setArtist(track.artist ?: stationName)
                .setAlbumTitle(stationName)
                .setStation(stationName)
                .build()
        }

        // Après une pause qui a coupé la connexion, on repart toujours au direct (IN-02, IN-03).
        override fun play() {
            if (playbackState == Player.STATE_IDLE && currentMediaItem != null) {
                seekToDefaultPosition()
                prepare()
            }
            super.play()
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = librarySession

    /** Élément média de la station ; sans logo, sa pochette générée sert de visuel à Android Auto. */
    private fun Station.item(): MediaItem = toMediaItem((logoUrl?.let(logos::pngFor)) ?: covers.pngFor(name))

    /** Recharge la dernière station, en pause et sans connexion au flux, pour que l'écran l'affiche (LE-04). */
    private fun restoreLastStation() {
        val stations = repository.all()
        val last = lastPlayback.loadExisting(stations) ?: return
        val queue = StationQueue.of(stations, last.stationId) ?: return
        player.setMediaItems(queue.stations.map { it.item() }, queue.startIndex, C.TIME_UNSET)
    }

    /** Mémorise la station courante et son état à chaque changement. */
    private inner class LastPlaybackSaver : Player.Listener {
        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = save()

        override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) = save()

        private fun save() {
            // Une pause imposée par un appel n'est pas un choix : la reprise d'Android Auto ne doit pas l'oublier.
            if (focusController.waitingForGain) return
            val id = player.currentMediaItem?.mediaId ?: return
            lastPlayback.save(LastPlayback(id, player.playWhenReady))
        }
    }

    override fun onDestroy() {
        sleepTimer.cancel()
        focusRequester.abandon()
        networkWatcher.stop()
        mainHandler.removeCallbacksAndMessages(null)
        logos.shutdown()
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

        // Minuterie d'endormissement et rechargement de station : réservés aux contrôleurs de l'application.
        // Les autres (Android Auto, notification, Bluetooth, Assistant…) gardent les commandes standard.
        @UnstableApi
        override fun onConnect(session: MediaSession, controller: MediaSession.ControllerInfo): MediaSession.ConnectionResult {
            val builder = MediaSession.ConnectionResult.AcceptedResultBuilder(session)
            if (controller.isFrom(packageName)) {
                builder.setAvailableSessionCommands(
                    MediaSession.ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS.buildUpon()
                        .add(SessionCommand(ACTION_SLEEP_TIMER, Bundle.EMPTY))
                        .add(SessionCommand(ACTION_RELOAD_STATION, Bundle.EMPTY))
                        .build()
                )
            }
            return builder.build()
        }

        @UnstableApi
        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle
        ): ListenableFuture<SessionResult> {
            val code = when {
                !controller.isFrom(packageName) -> SessionError.ERROR_PERMISSION_DENIED
                customCommand.customAction == ACTION_SLEEP_TIMER -> {
                    sleepTimer.start(args.getInt(EXTRA_SLEEP_MINUTES).coerceIn(0, MAX_SLEEP_MINUTES))
                    SessionResult.RESULT_SUCCESS
                }
                customCommand.customAction == ACTION_RELOAD_STATION -> {
                    args.getString(EXTRA_STATION_ID)?.let(::reloadStation)
                    SessionResult.RESULT_SUCCESS
                }
                else -> SessionError.ERROR_NOT_SUPPORTED
            }
            return Futures.immediateFuture(SessionResult(code))
        }

        /**
         * Le flux choisi de [stationId] a changé : son élément est remplacé dans la file (la lecture reprend au direct sur le
         * nouveau flux) et la reprise réseau repart de zéro, y compris depuis un flux abandonné.
         */
        private fun reloadStation(stationId: String) {
            val station = repository.find(stationId) ?: return
            val index = (0 until player.mediaItemCount).firstOrNull { player.getMediaItemAt(it).mediaId == stationId } ?: return
            player.replaceMediaItem(index, station.item())
            if (index == player.currentMediaItemIndex) {
                recovery.reset()
                if (player.playWhenReady && player.playbackState == Player.STATE_IDLE) player.prepare()
            }
        }

        @UnstableApi
        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<MediaItem>> = Futures.immediateFuture(LibraryResult.ofItem(root, listParams()))

        // Les stations s'affichent en liste (petite pochette + nom), proche de l'écran du téléphone, dans Android Auto (AA-01).
        @UnstableApi
        private fun listParams(): LibraryParams {
            val extras = Bundle().apply {
                putInt(MediaConstants.EXTRAS_KEY_CONTENT_STYLE_PLAYABLE, MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM)
                putInt(MediaConstants.EXTRAS_KEY_CONTENT_STYLE_BROWSABLE, MediaConstants.EXTRAS_VALUE_CONTENT_STYLE_LIST_ITEM)
            }
            return LibraryParams.Builder().setExtras(extras).build()
        }

        // Android Auto se connecte : si la radio jouait à la coupure précédente, elle reprend (AA-04).
        @UnstableApi
        override fun onPostConnect(session: MediaSession, controller: MediaSession.ControllerInfo) {
            val resume = AutoResume.shouldResume(
                controllerPackage = controller.packageName,
                last = lastPlayback.loadExisting(repository.all()),
                alreadyPlaying = player.playWhenReady,
                enabled = SettingsRepository(SharedPreferencesSettingsStore(this@RadioService)).load().autoResume
            )
            if (resume && player.currentMediaItem != null) {
                player.prepare()
                player.play()
            }
        }

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: LibraryParams?
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = Futures.immediateFuture(
            LibraryResult.ofItemList(ImmutableList.copyOf(repository.all().map { it.item() }), params)
        )

        @UnstableApi
        override fun onGetItem(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            mediaId: String
        ): ListenableFuture<LibraryResult<MediaItem>> {
            val item = if (mediaId == ROOT_ID) root else repository.find(mediaId)?.item()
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
            // Un élément inconnu n'est jamais transmis tel quel au lecteur (#88).
            val resolved = mediaItems.mapNotNull { repository.find(it.mediaId)?.item() }.toMutableList()
            return if (resolved.isEmpty()) {
                Futures.immediateFailedFuture(IllegalArgumentException("Station inconnue"))
            } else {
                Futures.immediateFuture(resolved)
            }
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
            val stations = repository.all()
            val item = mediaItems.singleOrNull()
            val searchQuery = item?.requestMetadata?.searchQuery
            if (searchQuery != null) return resolveVoiceSearch(stations, searchQuery)
            val queue = item?.let { StationQueue.of(stations, it.mediaId) }
            // Un élément inconnu n'est jamais transmis tel quel au lecteur (#88).
            val resolved = mediaItems.mapNotNull { repository.find(it.mediaId)?.item() }
            return when {
                queue != null -> Futures.immediateFuture(
                    MediaSession.MediaItemsWithStartPosition(queue.stations.map { it.item() }, queue.startIndex, C.TIME_UNSET)
                )
                resolved.isEmpty() -> Futures.immediateFailedFuture(IllegalArgumentException("Station inconnue"))
                else -> Futures.immediateFuture(
                    MediaSession.MediaItemsWithStartPosition(
                        resolved,
                        if (resolved.size == mediaItems.size) startIndex else 0,
                        startPositionMs
                    )
                )
            }
        }
    }

    // Commande vocale « Mets [station] » : l'élément porte la requête et aucun identifiant (AA-05).
    @UnstableApi
    private fun resolveVoiceSearch(stations: List<Station>, query: String): ListenableFuture<MediaSession.MediaItemsWithStartPosition> {
        val last = lastPlayback.load()?.stationId
        val queue = StationSearch.find(stations, query, last)?.let { StationQueue.of(stations, it.id) }
            ?: return Futures.immediateFailedFuture(IllegalArgumentException("Aucune station ne correspond à « $query »"))
        return Futures.immediateFuture(
            MediaSession.MediaItemsWithStartPosition(queue.stations.map { it.item() }, queue.startIndex, C.TIME_UNSET)
        )
    }

    companion object {
        private const val ROOT_ID = "root"
        private const val LOGO_NOTIFY_DELAY_MS = 500L

        /** Clé des extras de session portant le [NetworkStatus] vers l'écran du téléphone. */
        const val EXTRA_NETWORK_STATUS = "fr.korbier.autowebradio.NETWORK_STATUS"

        /** Extras de session : échéance de la minuterie (horloge `elapsedRealtime`), [NO_SLEEP_TIMER] si aucune. */
        const val EXTRA_SLEEP_END = "fr.korbier.autowebradio.SLEEP_END"
        const val NO_SLEEP_TIMER = -1L

        /** Commande personnalisée : démarre (durée en minutes) ou annule (0) la minuterie d'endormissement. */
        const val ACTION_SLEEP_TIMER = "fr.korbier.autowebradio.SLEEP_TIMER"
        const val EXTRA_SLEEP_MINUTES = "minutes"
        private const val MAX_SLEEP_MINUTES = 24 * 60
        const val ACTION_RELOAD_STATION = "fr.korbier.autowebradio.RELOAD_STATION"
        const val EXTRA_STATION_ID = "station_id"
    }
}

/** Seuls les contrôleurs de l'application elle-même ont droit aux commandes personnalisées (#86). */
private fun MediaSession.ControllerInfo.isFrom(appPackage: String): Boolean = packageName == appPackage
