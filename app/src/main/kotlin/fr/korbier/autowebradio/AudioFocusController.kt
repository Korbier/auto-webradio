package fr.korbier.autowebradio

import android.media.AudioManager

/** Ce que la gestion du focus audio attend du lecteur. */
interface FocusHost {
    /** Vrai si la lecture est demandée (en cours ou en cours de chargement). */
    val isPlaying: Boolean

    fun setVolume(volume: Float)

    /** Met en pause et coupe la connexion au flux : l'appel ne consomme plus de données. */
    fun pauseAndDisconnect()

    /** Repart au direct, sans rattraper le différé. */
    fun resumeLive()
}

/**
 * Réagit aux changements de focus audio du système.
 * - Guidage GPS (focus « peut baisser ») : volume réduit à [DUCK_VOLUME], flux non coupé (IN-01).
 * - Appel (perte transitoire) : vraie pause puis reconnexion fraîche au direct à la fin (IN-02).
 * - Autre appli qui prend l'audio durablement : pause définitive, sans reprise automatique.
 */
class AudioFocusController(private val host: FocusHost) {
    /** Vrai tant qu'une reprise automatique est attendue : le focus ne doit pas être abandonné. */
    var waitingForGain = false
        private set

    fun onFocusChange(change: Int) {
        when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> onGain()
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> host.setVolume(DUCK_VOLUME)
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> onTransientLoss()
            AudioManager.AUDIOFOCUS_LOSS -> onLoss()
        }
    }

    /** Résultat de la demande de focus faite quand la lecture démarre. */
    fun onRequestResult(result: Int) {
        when (result) {
            AudioManager.AUDIOFOCUS_REQUEST_DELAYED -> onTransientLoss()
            AudioManager.AUDIOFOCUS_REQUEST_FAILED -> if (host.isPlaying) host.pauseAndDisconnect()
        }
    }

    /** L'utilisateur (ou le système) relance la lecture : plus de reprise automatique en attente. */
    fun onPlayRequested() {
        waitingForGain = false
    }

    private fun onGain() {
        host.setVolume(FULL_VOLUME)
        if (!waitingForGain) return
        waitingForGain = false
        host.resumeLive()
    }

    private fun onTransientLoss() {
        if (!host.isPlaying) return
        waitingForGain = true
        host.setVolume(FULL_VOLUME)
        host.pauseAndDisconnect()
    }

    private fun onLoss() {
        waitingForGain = false
        host.setVolume(FULL_VOLUME)
        if (host.isPlaying) host.pauseAndDisconnect()
    }

    companion object {
        /** Volume pendant un guidage vocal : environ 20 % (IN-01). */
        const val DUCK_VOLUME = 0.2f
        const val FULL_VOLUME = 1f
    }
}
