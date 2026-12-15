package fr.korbier.autowebradio

import android.media.AudioManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioFocusControllerTest {
    private class FakeHost(override var isPlaying: Boolean) : FocusHost {
        var currentVolume = 1f
        val events = mutableListOf<String>()

        override fun setVolume(volume: Float) {
            currentVolume = volume
        }

        override fun pauseAndDisconnect() {
            events += "pause"
            isPlaying = false
        }

        override fun resumeLive() {
            events += "resume"
            isPlaying = true
        }
    }

    @Test
    fun `guidage GPS baisse le volume a 20 pour cent sans couper le flux`() {
        val host = FakeHost(isPlaying = true)
        val controller = AudioFocusController(host)
        controller.onFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK)
        assertEquals(0.2f, host.currentVolume, 0f)
        assertTrue(host.events.isEmpty())
        controller.onFocusChange(AudioManager.AUDIOFOCUS_GAIN)
        assertEquals(1f, host.currentVolume, 0f)
        assertTrue(host.events.isEmpty())
    }

    @Test
    fun `appel met en pause puis repart au direct a la fin`() {
        val host = FakeHost(isPlaying = true)
        val controller = AudioFocusController(host)
        controller.onFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        assertEquals(listOf("pause"), host.events)
        assertTrue(controller.waitingForGain)
        controller.onFocusChange(AudioManager.AUDIOFOCUS_GAIN)
        assertEquals(listOf("pause", "resume"), host.events)
        assertFalse(controller.waitingForGain)
    }

    @Test
    fun `appel pendant une pause de l'utilisateur ne relance pas la radio`() {
        val host = FakeHost(isPlaying = false)
        val controller = AudioFocusController(host)
        controller.onFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        controller.onFocusChange(AudioManager.AUDIOFOCUS_GAIN)
        assertTrue(host.events.isEmpty())
    }

    @Test
    fun `lecture relancee par l'utilisateur pendant l'appel annule la reprise automatique`() {
        val host = FakeHost(isPlaying = true)
        val controller = AudioFocusController(host)
        controller.onFocusChange(AudioManager.AUDIOFOCUS_LOSS_TRANSIENT)
        controller.onPlayRequested()
        controller.onFocusChange(AudioManager.AUDIOFOCUS_GAIN)
        assertEquals(listOf("pause"), host.events)
    }

    @Test
    fun `perte durable de focus met en pause sans reprise automatique`() {
        val host = FakeHost(isPlaying = true)
        val controller = AudioFocusController(host)
        controller.onFocusChange(AudioManager.AUDIOFOCUS_LOSS)
        assertFalse(controller.waitingForGain)
        controller.onFocusChange(AudioManager.AUDIOFOCUS_GAIN)
        assertEquals(listOf("pause"), host.events)
    }

    @Test
    fun `focus differe attend le gain avant de jouer`() {
        val host = FakeHost(isPlaying = true)
        val controller = AudioFocusController(host)
        controller.onRequestResult(AudioManager.AUDIOFOCUS_REQUEST_DELAYED)
        assertTrue(controller.waitingForGain)
        controller.onFocusChange(AudioManager.AUDIOFOCUS_GAIN)
        assertEquals(listOf("pause", "resume"), host.events)
    }

    @Test
    fun `focus refuse met en pause sans attente`() {
        val host = FakeHost(isPlaying = true)
        val controller = AudioFocusController(host)
        controller.onRequestResult(AudioManager.AUDIOFOCUS_REQUEST_FAILED)
        assertEquals(listOf("pause"), host.events)
        assertFalse(controller.waitingForGain)
    }

    @Test
    fun `focus accorde ne change rien`() {
        val host = FakeHost(isPlaying = true)
        AudioFocusController(host).onRequestResult(AudioManager.AUDIOFOCUS_REQUEST_GRANTED)
        assertTrue(host.events.isEmpty())
    }
}
