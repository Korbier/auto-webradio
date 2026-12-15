package fr.korbier.autowebradio

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BluetoothResumeTest {
    private val car = PairedDevice("Voiture", "AA:BB:CC:DD:EE:FF")
    private val enabled = AppSettings(bluetoothPlay = true, bluetoothDevice = car)
    private val playing = LastPlayback("station", wasPlaying = true)

    private fun resume(
        address: String? = car.address,
        settings: AppSettings = enabled,
        last: LastPlayback? = playing,
        alreadyPlaying: Boolean = false
    ) = BluetoothResume.shouldResume(address, settings, last, alreadyPlaying)

    @Test
    fun `la voiture choisie relance la radio qui jouait`() = assertTrue(resume())

    @Test
    fun `l adresse est comparee sans tenir compte de la casse`() = assertTrue(resume(address = car.address.lowercase()))

    @Test
    fun `une radio en pause le reste`() = assertFalse(resume(last = playing.copy(wasPlaying = false)))

    @Test
    fun `sans derniere lecture rien ne demarre`() = assertFalse(resume(last = null))

    @Test
    fun `un autre appareil ne relance rien`() = assertFalse(resume(address = "11:22:33:44:55:66"))

    @Test
    fun `adresse inconnue ne relance rien`() = assertFalse(resume(address = null))

    @Test
    fun `option desactivee ne relance rien`() = assertFalse(resume(settings = enabled.copy(bluetoothPlay = false)))

    @Test
    fun `sans voiture choisie rien ne demarre`() = assertFalse(resume(settings = enabled.copy(bluetoothDevice = null)))

    @Test
    fun `une radio deja en lecture n est pas relancee`() = assertFalse(resume(alreadyPlaying = true))
}
