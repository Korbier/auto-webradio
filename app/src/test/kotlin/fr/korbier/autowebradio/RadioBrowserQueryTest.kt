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
}
