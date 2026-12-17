package fr.korbier.autowebradio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RadioBrowserQueryTest {
    @Test
    fun `construit la recherche par nom stations en panne masquees`() {
        assertEquals(
            "/json/stations/search?name=nova&hidebroken=true&order=clickcount&reverse=true&limit=30",
            RadioBrowserQuery.search("nova")
        )
    }

    @Test
    fun `nettoie le texte et encode espaces accents et caracteres reserves`() {
        assertEquals(
            "/json/stations/search?name=radio%20%C3%A9t%C3%A9%20%26%20co&hidebroken=true&order=clickcount&reverse=true&limit=30",
            RadioBrowserQuery.search("  radio été & co ")
        )
    }

    @Test
    fun `pas de requete sous la longueur minimale`() {
        assertNull(RadioBrowserQuery.search(""))
        assertNull(RadioBrowserQuery.search("  a "))
        assertEquals("/json/stations/search?name=ab&hidebroken=true&order=clickcount&reverse=true&limit=30", RadioBrowserQuery.search("ab"))
    }

    @Test
    fun `chemin de comptage de clic`() {
        assertEquals("/json/url/96062b5c-0601-11e8-ae97-52543be04c81", RadioBrowserQuery.click("96062b5c-0601-11e8-ae97-52543be04c81"))
        assertEquals("/json/url/a%2Fb", RadioBrowserQuery.click("a/b"))
    }

    @Test
    fun `chemin de la liste des styles`() {
        assertEquals("/json/tags?order=stationcount&reverse=true&hidebroken=true&limit=300", RadioBrowserQuery.tags())
    }

    @Test
    fun `chemin des stations par styles avec filtres encodes`() {
        assertEquals(
            "/json/stations/search?tagList=jazz,drum%20and%20bass&tagExact=true&hidebroken=true&order=clickcount&reverse=true&limit=30",
            RadioBrowserQuery.byTags(listOf("jazz", "drum and bass"))
        )
        assertEquals(
            "/json/stations/search?tagList=rock&tagExact=true&country=C%C3%B4te%20d%27Ivoire&language=french" +
                "&hidebroken=true&order=clickcount&reverse=true&limit=30",
            RadioBrowserQuery.byTags(listOf("rock"), DirectoryFilters(" Côte d'Ivoire ", "french"))
        )
    }
}
