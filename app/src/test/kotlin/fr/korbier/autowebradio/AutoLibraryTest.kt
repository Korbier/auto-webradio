package fr.korbier.autowebradio

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AutoLibraryTest {
    private fun station(id: String, favorite: Boolean = false, vararg tags: String) =
        Station(id, id, "https://$id.example/s").copy(tags = tags.toList(), favorite = favorite)

    private val stations = listOf(station("a", true, "jazz", "rock"), station("b", false, "jazz"), station("c"))

    @Test
    fun `root lists only favorites and all stations`() {
        val root = AutoLibrary.children(AutoLibrary.ROOT_ID, stations)!!
        assertEquals(listOf(AutoEntry.Folder(AutoLibrary.FAVORITES_ID, 1), AutoEntry.Folder(AutoLibrary.ALL_ID, 3)), root)
    }

    @Test
    fun `empty list shows nothing`() {
        assertEquals(emptyList<AutoEntry>(), AutoLibrary.children(AutoLibrary.ROOT_ID, emptyList()))
    }

    @Test
    fun `folders hold the matching stations`() {
        fun ids(parent: String) = AutoLibrary.children(parent, stations)!!.filterIsInstance<AutoEntry.Item>().map { it.station.id }
        assertEquals(listOf("a"), ids(AutoLibrary.FAVORITES_ID))
        assertEquals(listOf("a", "b", "c"), ids(AutoLibrary.ALL_ID))
    }

    @Test
    fun `each folder starts with a random entry`() {
        for (id in listOf(AutoLibrary.FAVORITES_ID, AutoLibrary.ALL_ID)) {
            assertEquals(AutoEntry.RandomStation(id), AutoLibrary.children(id, stations)!!.first())
            assertEquals(id, AutoLibrary.randomFolder(AutoLibrary.randomId(id)))
        }
        assertNull(AutoLibrary.randomFolder("random:nope"))
        assertNull(AutoLibrary.randomFolder("a"))
        assertEquals(AutoEntry.RandomStation("all"), AutoLibrary.entry("random:all", stations))
    }

    @Test
    fun `random in a folder picks inside that folder`() {
        val fav = AutoLibrary.randomQueueIn(AutoLibrary.FAVORITES_ID, stations, null, Random(1))!!
        assertEquals(listOf("a"), fav.stations.map { it.id })
        val all = AutoLibrary.randomQueueIn(AutoLibrary.ALL_ID, stations, "a", Random(1))!!
        assertEquals(listOf("a", "b", "c"), all.stations.map { it.id })
        assertEquals(true, all.stations[all.startIndex].id != "a")
        assertNull(AutoLibrary.randomQueueIn(AutoLibrary.FAVORITES_ID, listOf(station("x")), null))
    }

    @Test
    fun `unknown parent has no children`() {
        assertNull(AutoLibrary.children("nope", stations))
        assertNull(AutoLibrary.children("tag:jazz", stations))
        assertNull(AutoLibrary.entry("nope", stations))
        assertEquals(AutoEntry.Folder("all", 3), AutoLibrary.entry("all", stations))
    }

    @Test
    fun `random queue respects the phone filter and keeps the station`() {
        val queue = AutoLibrary.randomQueue(stations, ListFilter(tags = listOf("rock")), null, Random(1))!!
        assertEquals(listOf("a"), queue.stations.map { it.id })
        val all = AutoLibrary.randomQueue(stations, ListFilter(tags = listOf("metal")), "a", Random(1))!!
        assertEquals(stations.map { it.id }.sorted(), all.stations.map { it.id }.sorted())
        assertNull(AutoLibrary.randomQueue(emptyList(), ListFilter(), null))
    }
}
