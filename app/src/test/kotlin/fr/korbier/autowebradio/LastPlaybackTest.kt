package fr.korbier.autowebradio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LastPlaybackTest {
    private class MemoryStore(var value: String? = null) : LastPlaybackStore {
        override fun read(): String? = value

        override fun write(value: String) {
            this.value = value
        }

        override fun clear() {
            value = null
        }
    }

    private val stations = listOf(
        Station("a", "A", "https://a.example/live", null, 0),
        Station("b", "B", "https://b.example/live", null, 1),
        Station("c", "C", "https://c.example/live", null, 2)
    )

    @Test
    fun `rien n'est memorise au premier lancement`() {
        assertNull(LastPlaybackRepository(MemoryStore()).load())
    }

    @Test
    fun `la station et son etat sont conserves entre deux instances`() {
        val store = MemoryStore()
        LastPlaybackRepository(store).save(LastPlayback("b", wasPlaying = true))
        assertEquals(LastPlayback("b", true), LastPlaybackRepository(store).load())
        LastPlaybackRepository(store).save(LastPlayback("b", wasPlaying = false))
        assertEquals(LastPlayback("b", false), LastPlaybackRepository(store).load())
    }

    @Test
    fun `un identifiant contenant le separateur est relu correctement`() {
        val repository = LastPlaybackRepository(MemoryStore())
        repository.save(LastPlayback("a|b", wasPlaying = true))
        assertEquals(LastPlayback("a|b", true), repository.load())
    }

    @Test
    fun `une valeur corrompue est ignoree`() {
        assertNull(LastPlaybackRepository(MemoryStore("n'importe quoi")).load())
        assertNull(LastPlaybackRepository(MemoryStore("|playing")).load())
        assertNull(LastPlaybackRepository(MemoryStore("a|inconnu")).load())
    }

    @Test
    fun `une station supprimee n'est pas restauree`() {
        val repository = LastPlaybackRepository(MemoryStore())
        repository.save(LastPlayback("z", wasPlaying = true))
        assertNull(repository.loadExisting(stations))
        repository.save(LastPlayback("c", wasPlaying = false))
        assertEquals(LastPlayback("c", false), repository.loadExisting(stations))
    }

    @Test
    fun `clear oublie la derniere lecture`() {
        val repository = LastPlaybackRepository(MemoryStore())
        repository.save(LastPlayback("a", wasPlaying = true))
        repository.clear()
        assertNull(repository.load())
    }

    @Test
    fun `la file contient toutes les stations et demarre sur la selection`() {
        val queue = StationQueue.of(stations, "b")
        assertEquals(stations, queue?.stations)
        assertEquals(1, queue?.startIndex)
    }

    @Test
    fun `la file est absente si la station est inconnue`() {
        assertNull(StationQueue.of(stations, "z"))
    }
}
