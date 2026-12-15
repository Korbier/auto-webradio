package fr.korbier.autowebradio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackRecoveryTest {
    private class FakeScheduler : RetryScheduler {
        var pendingDelay: Long? = null
        private var action: (() -> Unit)? = null

        override fun schedule(delayMs: Long, action: () -> Unit) {
            pendingDelay = delayMs
            this.action = action
        }

        override fun cancel() {
            pendingDelay = null
            action = null
        }

        fun fire() {
            val run = action
            cancel()
            run?.invoke()
        }
    }

    private class FakeHost : RecoveryHost {
        var retries = 0
        val statuses = mutableListOf<NetworkStatus>()

        override fun retry() {
            retries++
        }

        override fun publish(status: NetworkStatus) {
            statuses += status
        }
    }

    private var now = 0L
    private val scheduler = FakeScheduler()
    private val host = FakeHost()
    private val recovery = PlaybackRecovery({ now }, scheduler, host)

    private fun fail(kind: ErrorKind = ErrorKind.RETRYABLE, network: Boolean = false) = recovery.onError(kind, network)

    @Test
    fun `la premiere coupure est silencieuse avec une relance a 2 s`() {
        fail()
        assertEquals(2_000L, scheduler.pendingDelay)
        assertEquals(emptyList<NetworkStatus>(), host.statuses)
        scheduler.fire()
        assertEquals(1, host.retries)
    }

    @Test
    fun `apres 10 s le statut reconnexion est publie et les tentatives s'espacent`() {
        fail()
        now = 10_000
        fail()
        assertEquals(listOf(NetworkStatus.RECONNECTING), host.statuses)
        assertEquals(5_000L, scheduler.pendingDelay)
        now = 15_000
        fail()
        assertEquals(6_000L, scheduler.pendingDelay)
        assertEquals(listOf(NetworkStatus.RECONNECTING), host.statuses)
    }

    @Test
    fun `le retour du reseau relance tout de suite`() {
        fail()
        recovery.onNetworkAvailable()
        assertEquals(1, host.retries)
        assertNull(scheduler.pendingDelay)
    }

    @Test
    fun `le retour du reseau sans coupure ne fait rien`() {
        recovery.onNetworkAvailable()
        assertEquals(0, host.retries)
    }

    @Test
    fun `une reprise du son remet le statut normal`() {
        fail()
        now = 12_000
        fail()
        recovery.onPlaying()
        assertEquals(listOf(NetworkStatus.RECONNECTING, NetworkStatus.OK), host.statuses)
        assertNull(scheduler.pendingDelay)
        fail()
        assertEquals(2_000L, scheduler.pendingDelay)
    }

    @Test
    fun `une erreur definitive abandonne tout de suite`() {
        fail(ErrorKind.PERMANENT)
        assertEquals(listOf(NetworkStatus.UNREACHABLE), host.statuses)
        assertNull(scheduler.pendingDelay)
    }

    @Test
    fun `des echecs repetes avec un reseau valide rendent le flux injoignable`() {
        repeat(ReconnectPolicy.MAX_FAILURES_WITH_NETWORK - 1) { fail(network = true) }
        assertEquals(emptyList<NetworkStatus>(), host.statuses)
        fail(network = true)
        assertEquals(NetworkStatus.UNREACHABLE, host.statuses.last())
        assertNull(scheduler.pendingDelay)
    }

    @Test
    fun `sans reseau on ne renonce jamais`() {
        repeat(50) {
            now += 10_000
            fail(network = false)
        }
        assertEquals(listOf(NetworkStatus.RECONNECTING), host.statuses)
    }

    @Test
    fun `le retour du reseau ne relance pas un flux injoignable`() {
        fail(ErrorKind.PERMANENT)
        recovery.onNetworkAvailable()
        assertEquals(0, host.retries)
    }

    @Test
    fun `une relance de l'utilisateur apres abandon repart de zero`() {
        fail(ErrorKind.PERMANENT)
        recovery.onBuffering()
        assertEquals(listOf(NetworkStatus.UNREACHABLE, NetworkStatus.OK), host.statuses)
    }

    @Test
    fun `notre propre relance ne remet pas le compteur a zero`() {
        fail()
        scheduler.fire()
        recovery.onBuffering()
        now = 11_000
        fail()
        assertEquals(listOf(NetworkStatus.RECONNECTING), host.statuses)
    }
}
