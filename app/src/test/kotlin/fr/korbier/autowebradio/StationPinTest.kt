package fr.korbier.autowebradio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StationPinTest {
    private class MemoryStore(var value: String? = null) : StationStore {
        override fun read(): String? = value

        override fun write(value: String) {
            this.value = value
        }
    }

    private fun repositoryWith(vararg names: String): StationRepository {
        val repository = StationRepository(MemoryStore())
        repository.remove(StationRepository.DEFAULT_STATION.id)
        names.forEach { repository.add(it, "https://radio.example/$it") }
        return repository
    }

    private fun StationRepository.idOf(name: String): String = all().first { it.name == name }.id

    private fun StationRepository.names(): List<String> = all().map { it.name }

    @Test
    fun `la station epinglee passe en tete de liste`() {
        val repository = repositoryWith("A", "B", "C")
        repository.setPinned(repository.idOf("C"), true)
        assertEquals(listOf("C", "A", "B"), repository.names())
    }

    @Test
    fun `desepingler rend la station a sa place dans l'ordre manuel`() {
        val repository = repositoryWith("A", "B", "C")
        val id = repository.idOf("B")
        repository.setPinned(id, true)
        repository.setPinned(id, false)
        assertEquals(listOf("A", "B", "C"), repository.names())
        assertFalse(repository.find(id)!!.pinned)
    }

    @Test
    fun `une seule station est epinglee a la fois`() {
        val repository = repositoryWith("A", "B")
        repository.setPinned(repository.idOf("A"), true)
        repository.setPinned(repository.idOf("B"), true)
        assertEquals(listOf("B"), repository.all().filter { it.pinned }.map { it.name })
        assertEquals(listOf("B", "A"), repository.names())
    }

    @Test
    fun `epingler une station inconnue ne change rien`() {
        val repository = repositoryWith("A")
        assertNull(repository.setPinned("inconnue", true))
        assertTrue(repository.all().none { it.pinned })
    }

    @Test
    fun `l'epinglage est conserve entre deux instances`() {
        val store = MemoryStore()
        val repository = StationRepository(store)
        val added = repository.add("A", "https://radio.example/a")
        repository.setPinned(added.id, true)
        assertTrue(StationRepository(store).find(added.id)!!.pinned)
    }

    @Test
    fun `reordonner n'enleve pas l'epingle et garde l'ordre manuel des autres`() {
        val repository = repositoryWith("A", "B", "C")
        repository.setPinned(repository.idOf("B"), true)
        // Vue : B, A, C. L'utilisateur fait glisser C devant A : B reste épinglée en tête.
        repository.reorder(listOf(repository.idOf("B"), repository.idOf("C"), repository.idOf("A")))
        assertEquals(listOf("B", "C", "A"), repository.names())
        repository.setPinned(repository.idOf("B"), false)
        assertEquals(listOf("C", "B", "A"), repository.names())
    }

    @Test
    fun `supprimer la station epinglee retire l'epingle`() {
        val repository = repositoryWith("A", "B")
        val id = repository.idOf("A")
        repository.setPinned(id, true)
        repository.remove(id)
        assertTrue(repository.all().none { it.pinned })
    }

    @Test
    fun `modifier une station epinglee conserve l'epingle`() {
        val repository = repositoryWith("A", "B")
        val id = repository.idOf("B")
        repository.setPinned(id, true)
        repository.update(id, "B2", "https://radio.example/b2", null)
        assertTrue(repository.find(id)!!.pinned)
    }

    @Test
    fun `le codec conserve l'epingle avec un ou plusieurs flux`() {
        val streams = listOf(StreamVariant("Haute", "https://a.example/h"), StreamVariant("Basse", "https://a.example/b"))
        val stations = listOf(
            Station("a", "A", "https://a.example/a", null, 0).copy(pinned = true),
            Station("b", "B", streams, null, 1, 1, true),
            Station("c", "C", streams, null, 2, 1),
            Station("d", "D", "https://d.example/d", null, 3)
        )
        assertEquals(stations, StationCodec.decode(StationCodec.encode(stations)))
    }

    @Test
    fun `le raccourci lance la station epinglee`() {
        val stations = listOf(Station("a", "A", "https://a.example/a").copy(pinned = true), Station("b", "B", "https://b.example/b"))
        assertEquals(ShortcutLaunch.Play(stations[0]), PinnedShortcut.resolve(stations, "a"))
    }

    @Test
    fun `le raccourci est inoperant si la station n'est plus epinglee ou n'existe plus`() {
        val stations = listOf(Station("a", "A", "https://a.example/a"))
        assertEquals(ShortcutLaunch.Unavailable, PinnedShortcut.resolve(stations, "a"))
        assertEquals(ShortcutLaunch.Unavailable, PinnedShortcut.resolve(stations, "supprimee"))
        assertEquals(ShortcutLaunch.Unavailable, PinnedShortcut.resolve(stations, null))
    }
}
