package fr.korbier.autowebradio

/** Programme une action différée sur le fil du lecteur ; une nouvelle programmation remplace la précédente. */
interface RetryScheduler {
    fun schedule(delayMs: Long, action: () -> Unit)

    fun cancel()
}

/** Ce que la reprise attend du service : relancer le flux et publier le statut réseau. */
interface RecoveryHost {
    fun retry()

    fun publish(status: NetworkStatus)
}

/**
 * Orchestre la reprise après une coupure : tentatives silencieuses puis espacées (RE-01, RE-02),
 * relance immédiate au retour du réseau (RE-03), abandon explicite quand le flux est injoignable (RE-06).
 */
class PlaybackRecovery(private val clock: () -> Long, private val scheduler: RetryScheduler, private val host: RecoveryHost) {
    private var outageStart: Long? = null
    private var slowAttempts = 0
    private var failuresWithNetwork = 0
    private var status = NetworkStatus.OK
    private var autoRetryPending = false

    /** Le lecteur a échoué ; [networkAvailable] indique si le système juge la connexion valide. */
    fun onError(kind: ErrorKind, networkAvailable: Boolean) {
        val start = outageStart ?: clock().also { outageStart = it }
        if (kind == ErrorKind.PERMANENT) return giveUp()
        if (networkAvailable) failuresWithNetwork++
        if (failuresWithNetwork >= ReconnectPolicy.MAX_FAILURES_WITH_NETWORK) return giveUp()
        val outage = clock() - start
        val delay = ReconnectPolicy.retryDelayMs(outage, slowAttempts)
        if (outage >= ReconnectPolicy.SILENT_WINDOW_MS) slowAttempts++
        update(ReconnectPolicy.statusFor(outage))
        scheduler.schedule(delay, ::retryNow)
    }

    /** Le système signale une connexion valide : on relance sans attendre le prochain délai (RE-03). */
    fun onNetworkAvailable() {
        if (outageStart == null || status == NetworkStatus.UNREACHABLE) return
        scheduler.cancel()
        retryNow()
    }

    /** Le son est revenu. */
    fun onPlaying() = reset()

    /** L'utilisateur a changé de station, mis en pause ou relancé lui-même : on repart de zéro. */
    fun reset() {
        scheduler.cancel()
        outageStart = null
        slowAttempts = 0
        failuresWithNetwork = 0
        autoRetryPending = false
        update(NetworkStatus.OK)
    }

    /** Le lecteur repasse en chargement : une relance qui n'est pas la nôtre est une action de l'utilisateur. */
    fun onBuffering() {
        if (autoRetryPending) {
            autoRetryPending = false
        } else if (outageStart != null) {
            reset()
        }
    }

    private fun retryNow() {
        autoRetryPending = true
        host.retry()
    }

    private fun giveUp() {
        scheduler.cancel()
        update(NetworkStatus.UNREACHABLE)
    }

    private fun update(new: NetworkStatus) {
        if (new == status) return
        status = new
        host.publish(new)
    }
}
