package fr.korbier.autowebradio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StationRepositoryTest {
    private class MemoryStore(var value: String? = null) : StationStore {
        override fun read(): String? = value

        override fun write(value: String) {
            this.value = value
        }
    }

    @Test
    fun `au premier lancement la station de reference est pre-enregistree`() {
        val repository = StationRepository(MemoryStore())
        assertEquals(listOf("Algorythme Drum n Bass"), repository.all().map { it.name })
    }

    @Test
    fun `la station de reference est supprimable et ne revient pas`() {
        val store = MemoryStore()
        val repository = StationRepository(store)
        assertTrue(repository.remove(StationRepository.DEFAULT_STATION.id))
        assertTrue(repository.all().isEmpty())
        assertTrue(StationRepository(store).all().isEmpty())
    }

    @Test
    fun `les stations sont conservees entre deux instances`() {
        val store = MemoryStore()
        val added = StationRepository(store).add("Ma radio", "https://radio.example/live", "https://radio.example/logo.png")
        val reloaded = StationRepository(store).find(added.id)
        assertNotNull(reloaded)
        assertEquals("Ma radio", reloaded?.name)
        assertEquals("https://radio.example/logo.png", reloaded?.logoUrl)
    }

    @Test
    fun `les positions suivent l'ordre de la liste apres ajout et suppression`() {
        val repository = StationRepository(MemoryStore())
        val a = repository.add("A", "https://a.example/s")
        repository.add("B", "https://b.example/s")
        repository.remove(a.id)
        val stations = repository.all()
        assertEquals(listOf("Algorythme Drum n Bass", "B"), stations.map { it.name })
        assertEquals(listOf(0, 1), stations.map { it.position })
    }

    @Test
    fun `remove retourne false pour un identifiant inconnu`() {
        val repository = StationRepository(MemoryStore())
        assertFalse(repository.remove("inexistante"))
        assertNull(repository.find("inexistante"))
    }

    @Test
    fun `les identifiants et les flux sont valides`() {
        val repository = StationRepository(MemoryStore())
        repository.add("A", "https://a.example/s")
        val stations = repository.all()
        assertEquals(stations.size, stations.map { it.id }.toSet().size)
        assertTrue(stations.all { it.url.startsWith("https://") })
    }
}
