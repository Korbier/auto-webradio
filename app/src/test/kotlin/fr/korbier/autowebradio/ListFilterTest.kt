package fr.korbier.autowebradio

import org.junit.Assert.assertEquals
import org.junit.Test

class ListFilterTest {
    private class MemoryStore(val values: MutableMap<String, String> = mutableMapOf()) : SettingsStore {
        override fun read(key: String): String? = values[key]

        override fun write(key: String, value: String) {
            values[key] = value
        }
    }

    private fun station(id: String, favorite: Boolean = false, vararg tags: String) =
        Station(id, id, "https://$id.example/s").copy(tags = tags.toList(), favorite = favorite)

    private val stations = listOf(
        station("a", true, "jazz"),
        station("b", false, "jazz"),
        station("c", true, "rock"),
        station("d", false, "rock")
    )

    @Test
    fun `no filter keeps the whole list`() {
        assertEquals(stations, ListFilter().visible(stations))
    }

    @Test
    fun `tags and favorites combine`() {
        assertEquals(listOf("a", "b"), ListFilter(listOf("jazz")).visible(stations).map { it.id })
        assertEquals(listOf("a", "c"), ListFilter(favoritesOnly = true).visible(stations).map { it.id })
        assertEquals(listOf("a"), ListFilter(listOf("jazz"), true).visible(stations).map { it.id })
    }

    @Test
    fun `a vanished tag no longer filters`() {
        assertEquals(stations, ListFilter(listOf("metal")).visible(stations))
        assertEquals(emptyList<String>(), ListFilter(listOf("metal")).effectiveTags(stations))
    }

    @Test
    fun `the current station stays in the queue even when filtered out`() {
        assertEquals(listOf("a", "b", "c"), ListFilter(listOf("jazz")).visible(stations, "c").map { it.id })
    }

    @Test
    fun `the filter is saved and read back`() {
        val store = MemoryStore()
        ListFilterRepository(store).save(ListFilter(listOf("jazz", "rock"), true))
        assertEquals(ListFilter(listOf("jazz", "rock"), true), ListFilterRepository(store).load())
        assertEquals(ListFilter(), ListFilterRepository(MemoryStore()).load())
    }

    @Test
    fun `import notification lists the first stations`() {
        assertEquals("a, b", TagEnrichment.namesSummary(stations.take(2)))
        assertEquals("a, b, c…", TagEnrichment.namesSummary(stations))
    }
}
