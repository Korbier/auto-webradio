package fr.korbier.autowebradio

import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.FutureCallback
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

/** Pilote le lecteur du [RadioService] depuis l'écran via un MediaController, et expose son état à Compose. */
class PlaybackConnection(context: Context) {

    var state by mutableStateOf(PlaybackUiState())
        private set

    private var controller: MediaController? = null
    private var pendingSearch: String? = null
    private val controllerFuture: ListenableFuture<MediaController>

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) = refresh(player)
    }

    private val controllerListener = object : MediaController.Listener {
        override fun onExtrasChanged(controller: MediaController, extras: Bundle) = refresh(controller)
    }

    init {
        val token = SessionToken(context, ComponentName(context, RadioService::class.java))
        controllerFuture = MediaController.Builder(context, token).setListener(controllerListener).buildAsync()
        val mainHandler = Handler(Looper.getMainLooper())
        Futures.addCallback(
            controllerFuture,
            object : FutureCallback<MediaController> {
                override fun onSuccess(result: MediaController) {
                    controller = result
                    result.addListener(listener)
                    refresh(result)
                    pendingSearch?.let { query ->
                        pendingSearch = null
                        playFromSearch(query)
                    }
                }

                override fun onFailure(t: Throwable) {
                    Log.w(TAG, "Connexion au lecteur impossible", t)
                }
            },
            mainHandler::post
        )
    }

    /** Lance la station en direct ; le service complète l'élément avec l'URL du flux (LE-01). */
    fun play(station: Station) {
        val player = controller ?: return
        if (player.currentMediaItem?.mediaId != station.id) {
            player.setMediaItem(MediaItem.Builder().setMediaId(station.id).build())
        }
        if (player.playbackState == Player.STATE_IDLE) player.prepare()
        player.play()
    }

    /** Commande vocale : le service retrouve la station dont le nom correspond à [query] (AA-05). */
    fun playFromSearch(query: String) {
        val player = controller
        if (player == null) {
            pendingSearch = query
            return
        }
        val item = MediaItem.Builder()
            .setRequestMetadata(MediaItem.RequestMetadata.Builder().setSearchQuery(query).build())
            .build()
        player.setMediaItem(item)
        player.prepare()
        player.play()
    }

    /** Met la radio en pause, par exemple avant une écoute d'essai de l'annuaire. */
    fun pause() {
        controller?.pause()
    }

    fun togglePlayPause() {
        val player = controller ?: return
        if (state.network == NetworkStatus.UNREACHABLE) {
            // Flux abandonné : un appui relance la connexion au lieu de mettre en pause.
            player.prepare()
            player.play()
        } else if (player.isPlaying || player.playWhenReady) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_IDLE) player.prepare()
            player.play()
        }
    }

    /** Passe à la station suivante, notamment quand le flux courant est injoignable (RE-06). */
    fun next() {
        controller?.seekToNextMediaItem()
    }

    /** Revient à la station précédente de la liste (boucle sur la dernière). */
    fun previous() {
        controller?.seekToPreviousMediaItem()
    }

    /** Démarre la minuterie d'endormissement ([minutes] > 0, remplace la précédente) ou l'annule (0). */
    fun setSleepTimer(minutes: Int) {
        val args = Bundle().apply { putInt(RadioService.EXTRA_SLEEP_MINUTES, minutes) }
        controller?.sendCustomCommand(SessionCommand(RadioService.ACTION_SLEEP_TIMER, Bundle.EMPTY), args)
    }

    /** Arrête la lecture si [stationId] est la station en cours (ex. station supprimée). */
    fun stopIfPlaying(stationId: String) {
        val player = controller ?: return
        if (player.currentMediaItem?.mediaId == stationId) {
            player.stop()
            player.clearMediaItems()
        }
    }

    fun release() {
        controller?.removeListener(listener)
        controller = null
        MediaController.releaseFuture(controllerFuture)
    }

    private fun refresh(player: Player) {
        val item = player.currentMediaItem
        state = PlaybackUiState(
            stationId = item?.mediaId,
            mediaTitle = player.mediaMetadata.title?.toString(),
            mediaArtist = player.mediaMetadata.artist?.toString(),
            isPlaying = player.isPlaying,
            isBuffering = player.playWhenReady && player.playbackState == Player.STATE_BUFFERING,
            network = controller?.networkStatus() ?: NetworkStatus.OK,
            sleepEndsAtMs = controller?.sessionExtras?.getLong(RadioService.EXTRA_SLEEP_END, RadioService.NO_SLEEP_TIMER)
                ?.takeIf { it != RadioService.NO_SLEEP_TIMER }
        )
    }

    private companion object {
        const val TAG = "PlaybackConnection"
    }
}

private fun MediaController.networkStatus(): NetworkStatus {
    val name = sessionExtras.getString(RadioService.EXTRA_NETWORK_STATUS)
    return NetworkStatus.entries.firstOrNull { it.name == name } ?: NetworkStatus.OK
}
