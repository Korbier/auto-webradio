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

    @Test
    fun `update modifie la station en gardant identifiant et position`() {
        val repository = StationRepository(MemoryStore())
        val b = repository.add("B", "https://b.example/s")
        val updated = repository.update(b.id, "B2", "https://b2.example/s", "https://b2.example/logo.png")
        assertEquals(b.id, updated?.id)
        assertEquals(1, updated?.position)
        assertEquals(updated, repository.find(b.id))
        assertEquals("https://b2.example/s", repository.find(b.id)?.url)
    }

    @Test
    fun `update retourne null pour une station inconnue`() {
        assertNull(StationRepository(MemoryStore()).update("inexistante", "X", "https://x.example/s", null))
    }

    @Test
    fun `reorder applique l'ordre et il survit au rechargement`() {
        val store = MemoryStore()
        val repository = StationRepository(store)
        val a = repository.add("A", "https://a.example/s")
        val b = repository.add("B", "https://b.example/s")
        repository.reorder(listOf(b.id, a.id, StationRepository.DEFAULT_STATION.id))
        val reloaded = StationRepository(store).all()
        assertEquals(listOf("B", "A", "Algorythme Drum n Bass"), reloaded.map { it.name })
        assertEquals(listOf(0, 1, 2), reloaded.map { it.position })
    }

    @Test
    fun `reorder ignore les identifiants inconnus et garde les stations omises a la suite`() {
        val repository = StationRepository(MemoryStore())
        val a = repository.add("A", "https://a.example/s")
        repository.reorder(listOf("inconnue", a.id))
        assertEquals(listOf("A", "Algorythme Drum n Bass"), repository.all().map { it.name })
    }

    @Test
    fun `import ajoute seulement les flux absents de la liste`() {
        val repository = StationRepository(MemoryStore())
        val added = repository.import(
            listOf(
                StationDraft("A", "https://a.example/s", null),
                StationDraft("Doublon de A", "https://a.example/s", null),
                StationDraft("Déjà là", StationRepository.DEFAULT_STATION.url, null)
            )
        )
        assertEquals(1, added)
        assertEquals(listOf("Algorythme Drum n Bass", "A"), repository.all().map { it.name })
    }

    private val high = StreamVariant("Haute", "https://r.example/high")
    private val low = StreamVariant("Basse", "https://r.example/low")

    @Test
    fun `le stockage d une version precedente est lu sans perte`() {
        val store = MemoryStore("a\tRadio A\thttps://a.example/s\t\t0\nb\tRadio B\thttps://b.example/s\thttps://b.example/l.png\t1")
        val stations = StationRepository(store).all()
        assertEquals(listOf("Radio A", "Radio B"), stations.map { it.name })
        assertEquals(listOf("https://a.example/s", "https://b.example/s"), stations.map { it.url })
        assertEquals("https://b.example/l.png", stations[1].logoUrl)
    }

    @Test
    fun `le flux choisi est memorise par station`() {
        val store = MemoryStore()
        val repository = StationRepository(store)
        val a = repository.add("A", listOf(high, low))
        val b = repository.add("B", listOf(high, low))
        repository.select(a.id, 1)
        val reloaded = StationRepository(store)
        assertEquals(low.url, reloaded.find(a.id)?.url)
        assertEquals(high.url, reloaded.find(b.id)?.url)
    }

    @Test
    fun `choisir un flux inexistant est ramene dans la liste et une station inconnue est ignoree`() {
        val repository = StationRepository(MemoryStore())
        val a = repository.add("A", listOf(high, low))
        assertEquals(1, repository.select(a.id, 7)?.selectedIndex)
        assertNull(repository.select("inconnue", 0))
    }

    @Test
    fun `la modification garde le flux choisi s il est toujours present`() {
        val repository = StationRepository(MemoryStore())
        val a = repository.add("A", listOf(high, low))
        repository.select(a.id, 1)
        assertEquals(low.url, repository.update(a.id, "A", listOf(low, high), null)?.url)
        assertEquals(high.url, repository.update(a.id, "A", listOf(high), null)?.url)
    }

    @Test
    fun `l import ignore un flux deja connu d une autre qualite`() {
        val repository = StationRepository(MemoryStore())
        repository.add("A", listOf(high, low))
        assertEquals(0, repository.import(listOf(StationDraft("A bis", low.url, null))))
    }

    @Test
    fun `le groupe est ajoute, modifie, conserve par une modification sans groupe et importe`() {
        val repository = StationRepository(MemoryStore())
        val a = repository.add("A", listOf(StreamVariant("", "https://a.example/s")), null, "  Jazz ")
        assertEquals("Jazz", repository.find(a.id)?.group)
        assertEquals("Jazz", repository.update(a.id, "A2", "https://a.example/s", null)?.group)
        assertEquals("Metal", repository.update(a.id, "A2", listOf(StreamVariant("", "https://a.example/s")), null, "Metal")?.group)
        repository.import(listOf(StationDraft("B", "https://b.example/s", null, group = "Techno")))
        assertEquals(listOf("Metal", "Techno"), repository.all().filter { it.name != "Algorythme Drum n Bass" }.map { it.group })
    }
}
