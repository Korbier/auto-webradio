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
        fun ids(parent: String) = AutoLibrary.children(parent, stations)!!.map { (it as AutoEntry.Item).station.id }
        assertEquals(listOf("a"), ids(AutoLibrary.FAVORITES_ID))
        assertEquals(listOf("a", "b", "c"), ids(AutoLibrary.ALL_ID))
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
