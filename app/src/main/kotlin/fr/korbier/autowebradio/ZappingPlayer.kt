package fr.korbier.autowebradio

import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Metadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Proxy

/**
 * Une station est un flux sans fin : « précédente » ne doit jamais revenir au début de la station
 * courante, mais toujours passer à la station précédente (AA-03).
 */
@UnstableApi
internal class ZappingPlayer(player: Player, private val syncQueue: () -> Unit) : ForwardingPlayer(player) {
    // Dernier titre ICY reçu pour la station courante (ExoPlayer ne le publie pas : le nom de la station a priorité).
    private var icyTitle: String? = null
    private val trackListeners = HashMap<Player.Listener, Player.Listener>()

    init {
        // Enregistré avant tout écouteur de la session : le titre est à jour quand ceux-ci sont prévenus.
        player.addListener(
            object : Player.Listener {
                override fun onMetadata(metadata: Metadata) {
                    metadata.icyTitle()?.let { icyTitle = it }
                }

                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    icyTitle = null
                }
            }
        )
    }

    // La file est resynchronisée avec la liste avant chaque saut : les stations ajoutées ou réordonnées depuis y figurent (#64).
    override fun seekToPrevious() = seekToPreviousMediaItem()

    override fun seekToPreviousMediaItem() {
        syncQueue()
        super.seekToPreviousMediaItem()
    }

    // Une coupure réseau ne doit jamais afficher d'erreur dans la voiture : la reprise est silencieuse (RE-05, RE-06).
    override fun getPlayerError(): PlaybackException? = null

    override fun seekToNext() = seekToNextMediaItem()

    override fun seekToNextMediaItem() {
        syncQueue()
        super.seekToNextMediaItem()
    }

    // Titre ICY « Artiste - Titre » publié en deux champs, pour la notification, Android Auto et l'écran (le nom de la station
    // reste visible : artiste de repli, album et station).
    override fun getMediaMetadata(): MediaMetadata =
        super.getMediaMetadata().withTrack(currentMediaItem?.mediaMetadata?.title?.toString(), icyTitle)

    // La session transmet aux contrôleurs les métadonnées reçues du lecteur sous-jacent : elles sont remplacées par les nôtres.
    override fun addListener(listener: Player.Listener) {
        val wrapper = trackListener(listener)
        trackListeners[listener] = wrapper
        super.addListener(wrapper)
    }

    override fun removeListener(listener: Player.Listener) {
        trackListeners.remove(listener)?.let { super.removeListener(it) }
    }

    // Après une pause qui a coupé la connexion, on repart toujours au direct (IN-02, IN-03).
    override fun play() {
        if (playbackState == Player.STATE_IDLE && currentMediaItem != null) {
            seekToDefaultPosition()
            prepare()
        }
        super.play()
    }

    /**
     * Mandataire d'un écouteur : tous les événements lui sont transmis tels quels (les méthodes par défaut de
     * [Player.Listener] ne sont pas reprises par la délégation Kotlin), sauf les métadonnées, qui sont remplacées par les nôtres
     * et republiées à chaque nouveau titre ICY.
     */
    @Suppress("SpreadOperator") // Transmission générique des arguments d'un événement.
    private fun trackListener(target: Player.Listener): Player.Listener =
        Proxy.newProxyInstance(Player.Listener::class.java.classLoader, arrayOf(Player.Listener::class.java)) { _, method, args ->
            val arguments = args ?: emptyArray()
            when (method.name) {
                "onMediaMetadataChanged" -> target.onMediaMetadataChanged(mediaMetadata)
                "onMetadata" -> {
                    target.onMetadata(arguments[0] as Metadata)
                    if ((arguments[0] as Metadata).icyTitle() != null) target.onMediaMetadataChanged(mediaMetadata)
                }
                else -> try {
                    method.invoke(target, *arguments)
                } catch (e: InvocationTargetException) {
                    throw e.targetException
                }
            }
        } as Player.Listener
}
