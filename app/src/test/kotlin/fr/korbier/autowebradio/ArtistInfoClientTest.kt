package fr.korbier.autowebradio

import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtistInfoClientTest {
    private fun page(title: String, description: String, extract: String, lang: String = "fr") =
        """{"type":"standard","title":"$title","description":"$description","extract":"$extract",
        "content_urls":{"desktop":{"page":"https://$lang.wikipedia.org/wiki/$title"}}}"""

    private class Fake(private val answers: Map<String, () -> String>) : TextFetcher {
        val calls = mutableListOf<String>()

        override fun fetch(url: String): String {
            calls += url
            val key = url.removePrefix("https://").replace(".wikipedia.org/api/rest_v1/page/summary/", "/")
            return (answers[key] ?: { throw HttpStatusException(404) })()
        }
    }

    private val daftPunk = "fr.wikipedia.org" to page("Daft Punk", "groupe de musique électronique français", "Daft Punk est un duo.")

    private fun fake(vararg answers: Pair<String, () -> String>) = Fake(mapOf(*answers))

    @Test
    fun `renvoie la fiche de l'article trouve avec sa description`() {
        val fetcher = fake("fr/Daft_Punk" to { daftPunk.second })
        val info = (ArtistInfoClient(fetcher, "fr").lookup("Daft Punk") as Lookup.Found).value!!
        assertEquals("Daft Punk", info.name)
        assertEquals("groupe de musique électronique français", info.description)
        assertEquals(ArtistBio("Daft Punk est un duo.", "https://fr.wikipedia.org/wiki/Daft Punk", "fr"), info.bio)
        assertEquals(listOf("https://fr.wikipedia.org/api/rest_v1/page/summary/Daft_Punk"), fetcher.calls)
    }

    @Test
    fun `un article sans rapport avec la musique est ecarte et le titre desambiguise essaye`() {
        val fetcher = fake(
            "fr/Air" to { page("Air", "mélange gazeux", "L'air est le mélange de gaz de l'atmosphère terrestre.") },
            "fr/Air_%28groupe_de_musique%29" to { page("Air (groupe de musique)", "groupe français", "Air est un groupe de musique.") }
        )
        val info = (ArtistInfoClient(fetcher, "fr").lookup("Air") as Lookup.Found).value!!
        assertEquals("Air (groupe de musique)", info.name)
        assertEquals(2, fetcher.calls.size)
    }

    @Test
    fun `repli sur l'anglais puis aucune fiche`() {
        val fetcher = fake("en/Zed_Band" to { page("Zed Band", "English band", "Zed Band is a rock band.", "en") })
        val info = (ArtistInfoClient(fetcher, "de").lookup("Zed Band") as Lookup.Found).value!!
        assertEquals("en", info.bio.lang)
        assertNull((ArtistInfoClient(fake(), "fr").lookup("Inconnu") as Lookup.Found).value)
    }

    @Test
    fun `une fiche est gardee en memoire`() {
        val fetcher = fake("fr/Daft_Punk" to { daftPunk.second })
        val client = ArtistInfoClient(fetcher, "fr")
        client.lookup("Daft Punk")
        client.lookup(" daft punk ")
        assertEquals(1, fetcher.calls.size)
    }

    @Test
    fun `reseau absent ou service en erreur`() {
        assertEquals(Lookup.Offline, ArtistInfoClient(fake("fr/A" to { throw IOException("x") }), "fr").lookup("A"))
        assertEquals(Lookup.Unavailable, ArtistInfoClient(fake("fr/A" to { throw HttpStatusException(429) }), "fr").lookup("A"))
        assertEquals(Lookup.Unavailable, ArtistInfoClient(fake("fr/A" to { "pas du json" }), "fr").lookup("A"))
    }

    @Test
    fun `homonymie et extrait trop long`() {
        val homonyms = """{"type":"disambiguation","title":"X","extract":"musique","content_urls":{"desktop":{"page":"https://a"}}}"""
        assertNull(ArtistInfoJson.parseSummary(homonyms, "fr"))
        val long = "Une phrase. ".repeat(100).trim()
        assertTrue(ArtistInfoJson.shorten(long).length <= 700)
        assertTrue(ArtistInfoJson.shorten(long).endsWith("."))
    }
}
