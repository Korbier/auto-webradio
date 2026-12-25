package fr.korbier.autowebradio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StationCodecTest {
    @Test
    fun `encode puis decode redonne les memes stations`() {
        val stations = listOf(
            Station("a", "Radio A", "https://a.example/stream", "https://a.example/logo.png", 0),
            Station("b", "Radio B", "https://b.example/stream", null, 1)
        )
        assertEquals(stations, StationCodec.decode(StationCodec.encode(stations)))
    }

    @Test
    fun `les caracteres speciaux sont echappes`() {
        val station = Station("a", "Nom\tavec\ntabulation \\ et retour", "https://a.example/s", null, 0)
        assertEquals(listOf(station), StationCodec.decode(StationCodec.encode(listOf(station))))
    }

    @Test
    fun `une liste vide reste vide`() {
        assertTrue(StationCodec.decode(StationCodec.encode(emptyList())).isEmpty())
    }

    @Test
    fun `les lignes invalides sont ignorees`() {
        val valid = StationCodec.encode(listOf(Station("a", "A", "https://a.example/s", null, 0)))
        val decoded = StationCodec.decode("n'importe quoi\n$valid\na\tb\tc\td\tpas-un-nombre")
        assertEquals(listOf("a"), decoded.map { it.id })
    }

    @Test
    fun `un logo vide est decode en null`() {
        val decoded = StationCodec.decode("a\tA\thttps://a.example/s\t\t0")
        assertNull(decoded.single().logoUrl)
    }

    private val high = StreamVariant("Haute", "https://a.example/high")
    private val low = StreamVariant("Basse", "https://a.example/low")

    @Test
    fun `plusieurs flux et le flux choisi sont conserves`() {
        val station = Station("a", "Radio A", listOf(high, low), null, 0, selected = 1)
        val decoded = StationCodec.decode(StationCodec.encode(listOf(station))).single()
        assertEquals(station, decoded)
        assertEquals("https://a.example/low", decoded.url)
    }

    @Test
    fun `un libelle avec caracteres speciaux est conserve`() {
        val station = Station("a", "A", listOf(StreamVariant("Haute\tqualite \\ \n", "https://a.example/h"), low), null, 0)
        assertEquals(station, StationCodec.decode(StationCodec.encode(listOf(station))).single())
    }

    @Test
    fun `une station a flux unique garde le format d origine`() {
        val encoded = StationCodec.encode(listOf(Station("a", "A", "https://a.example/s", null, 0)))
        assertEquals(5, encoded.split("\t").size)
    }

    @Test
    fun `une ancienne ligne a cinq champs devient une station a un seul flux`() {
        val station = StationCodec.decode("a\tA\thttps://a.example/s\t\t3").single()
        assertEquals(listOf(StreamVariant("", "https://a.example/s")), station.streams)
        assertEquals(0, station.selectedIndex)
        assertEquals(3, station.position)
    }

    @Test
    fun `un indice de flux hors bornes est ramene dans la liste`() {
        val streams = "Haute\u001Fhttps://a.example/high\u001EBasse\u001Fhttps://a.example/low"
        val decoded = StationCodec.decode("a\tA\thttps://a.example/high\t\t0\t$streams\t9").single()
        assertEquals(1, decoded.selectedIndex)
        assertEquals("https://a.example/low", decoded.url)
    }

    @Test
    fun `un tag piege ne peut pas falsifier le site de la station`() {
        val tag = "rock\u001Ctel:0899000000\u001Cfr\u001Cfr\u001Cmp3\u001C0\u001C0"
        val station = Station("a", "A", "https://a.example/s").copy(tags = listOf(tag), tagsChecked = true)
        val decoded = StationCodec.decode(StationCodec.encode(listOf(station))).single()
        assertEquals(StationInfo(), decoded.info)
        assertEquals(1, decoded.tags.size)
    }

    @Test
    fun `seul un site http est conserve`() {
        val station = Station("a", "A", "https://a.example/s")
        val sites = listOf("tel:0899000000", "https://a.example").map { site ->
            val withSite = station.copy(info = StationInfo(site, "fr"), infoChecked = true)
            StationCodec.decode(StationCodec.encode(listOf(withSite))).single().info.website
        }
        assertEquals(listOf(null, "https://a.example"), sites)
    }
}
