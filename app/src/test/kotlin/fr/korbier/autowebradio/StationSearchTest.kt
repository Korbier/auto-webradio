package fr.korbier.autowebradio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StationSearchTest {
    private val stations = listOf(
        Station("nova", "Radio Nova", "https://a.example", null, 0),
        Station("fip", "FIP", "https://b.example", null, 1),
        Station("dnb", "Algorythme Drum n Bass", "https://c.example", null, 2),
        Station("cafe", "Café Jazz", "https://d.example", null, 3)
    )

    private fun id(query: String, last: String? = null) = StationSearch.find(stations, query, last)?.id

    @Test
    fun `correspondance exacte sans tenir compte de la casse`() = assertEquals("fip", id("fip"))

    @Test
    fun `ignore accents et ponctuation`() {
        assertEquals("cafe", id("cafe jazz"))
        assertEquals("dnb", id("Algorythme drum 'n' bass"))
    }

    @Test
    fun `nom partiel`() {
        assertEquals("nova", id("nova"))
        assertEquals("dnb", id("drum"))
    }

    @Test
    fun `requete contenant le nom`() = assertEquals("nova", id("radio nova en direct"))

    @Test
    fun `mots dans le desordre`() = assertEquals("dnb", id("bass drum"))

    @Test
    fun `aucune correspondance`() = assertNull(id("rock fm"))

    @Test
    fun `requete vide donne la derniere station puis la premiere`() {
        assertEquals("dnb", id("", last = "dnb"))
        assertEquals("nova", id("  ", last = "disparue"))
        assertEquals("nova", id(""))
    }

    @Test
    fun `liste vide`() = assertNull(StationSearch.find(emptyList(), "fip"))
}
