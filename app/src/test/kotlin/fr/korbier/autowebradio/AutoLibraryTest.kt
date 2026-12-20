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
    fun `root lists random then folders then stations`() {
        val root = AutoLibrary.children(AutoLibrary.ROOT_ID, stations)!!
        assertEquals(AutoEntry.RandomStation, root[0])
        assertEquals(AutoEntry.Folder(AutoLibrary.FAVORITES_ID, 1), root[1])
        assertEquals(AutoEntry.Folder(AutoLibrary.TAGS_ID, 2), root[2])
        assertEquals(listOf("a", "b", "c"), root.drop(3).map { (it as AutoEntry.Item).station.id })
    }

    @Test
    fun `empty folders and empty list are not shown`() {
        val plain = listOf(station("x"))
        assertEquals(listOf(AutoEntry.RandomStation, AutoEntry.Item(plain[0])), AutoLibrary.children(AutoLibrary.ROOT_ID, plain))
        assertEquals(emptyList<AutoEntry>(), AutoLibrary.children(AutoLibrary.ROOT_ID, emptyList()))
    }

    @Test
    fun `favorites and tag folders hold the matching stations`() {
        fun ids(parent: String) = AutoLibrary.children(parent, stations)!!.map { (it as AutoEntry.Item).station.id }
        assertEquals(listOf("a"), ids(AutoLibrary.FAVORITES_ID))
        assertEquals(listOf("a", "b"), ids(AutoLibrary.tagFolderId("jazz")))
        val tags = AutoLibrary.children(AutoLibrary.TAGS_ID, stations)!!
        assertEquals(listOf(AutoEntry.Folder("tag:jazz", 2, "jazz"), AutoEntry.Folder("tag:rock", 1, "rock")), tags)
    }

    @Test
    fun `unknown parent has no children`() {
        assertNull(AutoLibrary.children("nope", stations))
        assertNull(AutoLibrary.entry("nope", stations))
        assertEquals(AutoEntry.Folder("tag:jazz", 2, "jazz"), AutoLibrary.entry("tag:jazz", stations))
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
