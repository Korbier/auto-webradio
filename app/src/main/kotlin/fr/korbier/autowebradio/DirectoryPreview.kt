package fr.korbier.autowebradio

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

/** Où en est l'écoute d'essai d'un résultat. */
enum class PreviewPhase { LOADING, PLAYING, FAILED }

/** Écoute d'essai en cours : quel résultat (par son identifiant d'annuaire) et dans quelle phase. */
data class PreviewState(val uuid: String, val phase: PreviewPhase)

/**
 * Écoute d'essai d'un résultat de recherche, avec un lecteur à part de celui du service : rien n'est enregistré
 * et la liste des stations n'est pas touchée. Un seul essai à la fois ; à utiliser depuis le thread principal.
 */
class DirectoryPreview(context: Context) {
    var state by mutableStateOf<PreviewState?>(null)
        private set

    private val player = ExoPlayer.Builder(context.applicationContext).build().apply {
        setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true)
        setHandleAudioBecomingNoisy(true)
        addListener(
            object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    if (isPlaying) update(PreviewPhase.PLAYING)
                }

                override fun onPlayerError(error: PlaybackException) = update(PreviewPhase.FAILED)
            }
        )
    }

    /** Lance l'essai de [uuid] sur [streamUrl], en remplaçant l'essai précédent. */
    fun start(uuid: String, streamUrl: String) {
        player.setMediaItem(MediaItem.fromUri(streamUrl))
        player.prepare()
        player.play()
        state = PreviewState(uuid, PreviewPhase.LOADING)
    }

    fun stop() {
        player.stop()
        player.clearMediaItems()
        state = null
    }

    fun release() {
        player.release()
        state = null
    }

    private fun update(phase: PreviewPhase) {
        state = state?.copy(phase = phase)
    }
}
