package fr.korbier.autowebradio

/**
 * Durées de tampon du lecteur (RE-04). La cible est de 10 à 20 s pour absorber un tunnel ;
 * à ajuster après des essais sur route (la spec écarte 3 à 5 s, trop court).
 */
object PlaybackBuffer {
    /** Tampon que le lecteur cherche à garder plein. */
    const val MIN_BUFFER_MS = 15_000

    /** Tampon maximal (plafond de la mémoire utilisée). */
    const val MAX_BUFFER_MS = 20_000

    /** Tampon nécessaire pour démarrer : court, pour que la station sonne vite (le tampon se remplit ensuite). */
    const val START_PLAYBACK_MS = 2_500

    /** Tampon nécessaire pour repartir après une coupure de lecture. */
    const val RESTART_AFTER_STALL_MS = 5_000
}
