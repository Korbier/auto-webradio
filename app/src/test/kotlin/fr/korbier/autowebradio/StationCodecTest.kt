package fr.korbier.autowebradio

import org.junit.Assert.assertEquals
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
        val multi = "b\tB\thttps://b.example/h\t\t1\tHaute\u001Fhttps://b.example/h\u001EBasse\u001Fhttps://b.example/l\t1\t1"
        val decoded = StationCodec.decode("a\tA\thttps://a.example/s\t\t0\t1\n$multi")
        assertEquals(2, decoded.size)
        assertEquals(listOf("", ""), decoded.map { it.group })
        assertEquals(1, decoded[1].selected)
    }
}
