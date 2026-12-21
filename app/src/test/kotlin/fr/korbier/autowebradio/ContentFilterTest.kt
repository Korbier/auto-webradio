package fr.korbier.autowebradio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentFilterTest {
    private fun station(name: String, vararg tags: String) =
        DirectoryStation("u-$name", name, "https://$name.example/s", null, "France", "MP3", 128, tags.toList())

    @Test
    fun `un style reserve aux adultes ecarte la station`() {
        assertTrue(ContentFilter.isBlocked(station("A", "jazz", "Adult")))
        assertTrue(ContentFilter.isBlocked(station("B", "xxx")))
        assertTrue(ContentFilter.isBlocked(station("C", "18+")))
        assertTrue(ContentFilter.isBlocked(station("D", "sexy-lounge")))
    }

    @Test
    fun `un mot du nom suffit a ecarter la station`() {
        assertTrue(ContentFilter.isBlocked(station("Radio Porn Night", "talk")))
    }

    @Test
    fun `les stations ordinaires et les mots voisins sont conserves`() {
        assertFalse(ContentFilter.isBlocked(station("Jazz Radio", "jazz", "swing")))
        assertFalse(ContentFilter.isBlocked(station("Essex FM", "pop")))
        assertFalse(ContentFilter.isBlocked(station("Sussex Radio", "news", "adult contemporary", "adult-standards")))
    }

    @Test
    fun `apply retire seulement les stations ecartees`() {
        val kept = ContentFilter.apply(listOf(station("A", "jazz"), station("B", "nsfw"), station("C", "rock")))
        assertEquals(listOf("A", "C"), kept.map { it.name })
    }

    @Test
    fun `les styles ecartes ne sont pas proposes`() {
        val json = """[{"name":"jazz","stationcount":50},{"name":"adult","stationcount":40},{"name":"erotica","stationcount":9}]"""
        assertEquals(listOf("jazz"), ContentFilter.tags(json).map { it.name })
    }
}
