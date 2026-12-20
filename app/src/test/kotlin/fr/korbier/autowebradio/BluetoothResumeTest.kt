package fr.korbier.autowebradio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BluetoothResumeTest {
    private val stations = listOf("a", "b", "c").map { Station(it, it, listOf(StreamVariant("", "https://x/$it"))) }
    private val car = BluetoothTrigger("Voiture", "AA:BB:CC:DD:EE:FF", "b")
    private val speaker = BluetoothTrigger("Enceinte", "11:22:33:44:55:66")
    private val enabled = AppSettings(bluetoothPlay = true, bluetoothDevices = listOf(car, speaker))
    private val last = LastPlayback("c", wasPlaying = false)

    private fun target(
        address: String? = car.address,
        settings: AppSettings = enabled,
        known: List<Station> = stations,
        lastPlayed: LastPlayback? = last
    ) = BluetoothResume.stationToPlay(address, settings, known, lastPlayed)

    @Test
    fun `l appareil lance sa radio associee`() = assertEquals("b", target())

    @Test
    fun `sans radio associee la derniere ecoutee repart`() = assertEquals("c", target(address = speaker.address))

    @Test
    fun `la derniere radio repart meme si elle etait en pause`() =
        assertEquals("c", target(address = speaker.address, lastPlayed = last.copy(wasPlaying = false)))

    @Test
    fun `l adresse est comparee sans tenir compte de la casse`() = assertEquals("b", target(address = car.address.lowercase()))

    @Test
    fun `une radio associee supprimee retombe sur la derniere`() = assertEquals("c", target(known = stations.filter { it.id != "b" }))

    @Test
    fun `sans radio utilisable rien ne demarre`() = assertNull(target(address = speaker.address, lastPlayed = null))

    @Test
    fun `un autre appareil ne lance rien`() = assertNull(target(address = "99:99:99:99:99:99"))

    @Test
    fun `adresse inconnue ne lance rien`() = assertNull(target(address = null))

    @Test
    fun `option desactivee ne lance rien`() = assertNull(target(settings = enabled.copy(bluetoothPlay = false)))

    @Test
    fun `sans appareil choisi rien ne demarre`() = assertNull(target(settings = enabled.copy(bluetoothDevices = emptyList())))

    private fun withStation(id: String?) = enabled.copy(bluetoothDevices = listOf(speaker.copy(stationId = id)))

    @Test
    fun `le hasard evite la derniere radio`() {
        repeat(20) { assertNotEquals("c", target(address = speaker.address, settings = withStation(BluetoothResume.RANDOM))) }
    }

    @Test
    fun `le hasard parmi les favoris ne tire que des favoris`() {
        val favs = stations.map { if (it.id == "a") it.copy(favorite = true) else it }
        repeat(20) {
            assertEquals("a", target(address = speaker.address, settings = withStation(BluetoothResume.RANDOM_FAVORITE), known = favs))
        }
    }

    @Test
    fun `sans favori le hasard parmi les favoris tire dans toute la liste`() {
        val id = target(address = speaker.address, settings = withStation(BluetoothResume.RANDOM_FAVORITE))
        assert(id in listOf("a", "b"))
    }

    @Test
    fun `sans radio le hasard ne demarre rien`() {
        val settings = withStation(BluetoothResume.RANDOM)
        assertNull(target(address = speaker.address, settings = settings, known = emptyList(), lastPlayed = null))
    }
}
