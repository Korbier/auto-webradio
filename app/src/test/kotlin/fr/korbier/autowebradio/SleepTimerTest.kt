package fr.korbier.autowebradio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepTimerTest {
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

    private class FakeHost : SleepTimerHost {
        val volumes = mutableListOf<Float>()
        var stopped = false
        val published = mutableListOf<Long?>()

        override fun setVolume(volume: Float) {
            volumes += volume
        }

        override fun stopPlayback() {
            stopped = true
        }

        override fun publish(endAtMs: Long?) {
            published += endAtMs
        }
    }

    private val scheduler = FakeScheduler()
    private val host = FakeHost()
    private val timer = SleepTimer({ 1_000L }, scheduler, host)

    @Test
    fun `demarre une minuterie et publie l'echeance`() {
        timer.start(15)
        assertEquals(1_000L + 15 * 60_000L, timer.endAtMs)
        assertEquals(listOf<Long?>(1_000L + 15 * 60_000L), host.published)
        assertEquals(15 * 60_000L - SleepTimer.FADE_MS, scheduler.pendingDelay)
    }

    @Test
    fun `une nouvelle duree remplace la minuterie en cours`() {
        timer.start(15)
        timer.start(60)
        assertEquals(1_000L + 60 * 60_000L, timer.endAtMs)
        assertEquals(60 * 60_000L - SleepTimer.FADE_MS, scheduler.pendingDelay)
        assertFalse(host.stopped)
    }

    @Test
    fun `annuler retablit le volume et efface l'echeance`() {
        timer.start(30)
        timer.cancel()
        assertNull(timer.endAtMs)
        assertNull(scheduler.pendingDelay)
        assertEquals(1f, host.volumes.last(), 0f)
        assertNull(host.published.last())
        assertFalse(host.stopped)
    }

    @Test
    fun `annuler sans minuterie ne fait rien`() {
        timer.cancel()
        assertTrue(host.published.isEmpty())
        assertTrue(host.volumes.isEmpty())
    }

    @Test
    fun `a l'echeance le volume baisse puis la lecture s'arrete`() {
        timer.start(15)
        repeat(11) { scheduler.fire() }
        assertTrue(host.stopped)
        assertNull(timer.endAtMs)
        assertNull(scheduler.pendingDelay)
        val fade = host.volumes.dropLast(1)
        assertEquals(fade.sortedDescending(), fade)
        assertEquals(0f, fade.last(), 0f)
        assertEquals(1f, host.volumes.last(), 0f)
        assertNull(host.published.last())
    }

    @Test
    fun `une duree nulle annule seulement`() {
        timer.start(15)
        timer.start(0)
        assertNull(timer.endAtMs)
        assertNull(scheduler.pendingDelay)
    }

    @Test
    fun `formate le compte a rebours`() {
        assertEquals("15:00", formatCountdown(15 * 60_000L))
        assertEquals("00:01", formatCountdown(1))
        assertEquals("00:59", formatCountdown(59_000))
        assertEquals("00:00", formatCountdown(-5))
    }
}
