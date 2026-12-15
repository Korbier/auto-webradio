package fr.korbier.autowebradio

/** Ce que la minuterie attend du service : régler le volume, arrêter la lecture et publier l'échéance. */
interface SleepTimerHost {
    fun setVolume(volume: Float)

    /** Arrête la lecture (le service peut alors se terminer). */
    fun stopPlayback()

    /** Échéance en millisecondes de l'horloge de [SleepTimer], ou null quand aucune minuterie n'est active. */
    fun publish(endAtMs: Long?)
}

/**
 * Minuterie d'endormissement : à l'échéance, le volume baisse en quelques secondes puis la lecture s'arrête.
 * Une nouvelle durée remplace la minuterie en cours ; [cancel] l'annule et rétablit le volume.
 */
class SleepTimer(private val clock: () -> Long, private val scheduler: RetryScheduler, private val host: SleepTimerHost) {
    /** Échéance de la minuterie en cours, ou null. */
    var endAtMs: Long? = null
        private set

    fun start(minutes: Int) {
        cancel()
        if (minutes <= 0) return
        val end = clock() + minutes * MS_PER_MINUTE
        endAtMs = end
        host.publish(end)
        scheduler.schedule(minutes * MS_PER_MINUTE - FADE_MS) { fade(1) }
    }

    fun cancel() {
        scheduler.cancel()
        if (endAtMs == null) return
        endAtMs = null
        host.setVolume(FULL_VOLUME)
        host.publish(null)
    }

    private fun fade(step: Int) {
        if (step > FADE_STEPS) {
            host.stopPlayback()
            host.setVolume(FULL_VOLUME)
            endAtMs = null
            host.publish(null)
            return
        }
        host.setVolume(FULL_VOLUME * (FADE_STEPS - step) / FADE_STEPS)
        scheduler.schedule(FADE_MS / FADE_STEPS) { fade(step + 1) }
    }

    companion object {
        /** Durées proposées dans le lecteur, en minutes. */
        val DURATIONS_MIN = listOf(15, 30, 60)

        const val FADE_MS = 5_000L
        private const val FADE_STEPS = 10
        private const val FULL_VOLUME = 1f
        private const val MS_PER_MINUTE = 60_000L
    }
}

/** Temps restant au format « mm:ss » (arrondi à la seconde supérieure, jamais négatif). */
fun formatCountdown(remainingMs: Long): String {
    val seconds = (remainingMs.coerceAtLeast(0) + 999) / 1000
    return "%02d:%02d".format(seconds / 60, seconds % 60)
}
