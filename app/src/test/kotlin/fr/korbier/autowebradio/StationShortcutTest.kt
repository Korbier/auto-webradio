package fr.korbier.autowebradio

import org.junit.Assert.assertEquals
import org.junit.Test

class StationShortcutTest {
    @Test
    fun `le raccourci lance la station d'origine`() {
        val stations = listOf(Station("a", "A", "https://a.example/a"), Station("b", "B", "https://b.example/b"))
        assertEquals(ShortcutLaunch.Play(stations[1]), StationShortcut.resolve(stations, "b"))
    }

    @Test
    fun `le raccourci est inoperant si la station n'existe plus`() {
        val stations = listOf(Station("a", "A", "https://a.example/a"))
        assertEquals(ShortcutLaunch.Unavailable, StationShortcut.resolve(stations, "supprimee"))
        assertEquals(ShortcutLaunch.Unavailable, StationShortcut.resolve(stations, null))
    }

    @Test
    fun `l'ancien champ d'epingle est ignore a la lecture`() {
        val streams = "Haute\u001Fhttps://a.example/h\u001EBasse\u001Fhttps://a.example/b"
        val single = "a\tA\thttps://a.example/a\t\t0\t1"
        val multi = "b\tB\thttps://a.example/h\t\t1\t$streams\t1\t1"
        val decoded = StationCodec.decode("$single\n$multi")
        assertEquals(listOf("A", "B"), decoded.map { it.name })
        assertEquals(1, decoded[1].selected)
        assertEquals(2, decoded[1].streams.size)
        assertEquals(single.substringBeforeLast('\t'), StationCodec.encode(decoded.take(1)))
    }

    @Test
    fun `le raccourci d'une station supprimee devient inoperant`() {
        val store = object : StationStore {
            var value: String? = null

            override fun read(): String? = value

            override fun write(value: String) {
                this.value = value
            }
        }
        val repository = StationRepository(store)
        val added = repository.add("A", "https://a.example/a")
        assertEquals(ShortcutLaunch.Play(added), StationShortcut.resolve(repository.all(), added.id))
        repository.remove(added.id)
        assertEquals(ShortcutLaunch.Unavailable, StationShortcut.resolve(repository.all(), added.id))
    }
}
