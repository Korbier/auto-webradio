package fr.korbier.autowebradio

import java.io.IOException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtistInfoClientTest {
    private val search = """{"artists":[{"id":"mb1","name":"Daft Punk","score":100},{"id":"mb2","name":"Daft Punk Tribute","score":80}]}"""
    private val artist = """{"name":"Daft Punk","type":"Group","area":{"name":"France"},
        "life-span":{"begin":"1993","end":"2021-02-22","ended":true},
        "relations":[{"type":"official homepage","url":{"resource":"https://x.example"}},
        {"type":"wikidata","url":{"resource":"https://www.wikidata.org/wiki/Q615"}}],
        "tags":[{"name":"electronic","count":9}],"genres":[{"name":"house","count":5}]}"""
    private val sitelinks = """{"entities":{"Q615":{"sitelinks":{"frwiki":{"title":"Daft Punk"},"enwiki":{"title":"Daft Punk"}}}}}"""
    private val summary = """{"type":"standard","extract":"Daft Punk est un duo.",
        "content_urls":{"desktop":{"page":"https://fr.wikipedia.org/wiki/Daft_Punk"}}}"""

    private class Fake(private val answers: List<Pair<String, () -> String>>) : TextFetcher {
        val calls = mutableListOf<String>()

        override fun fetch(url: String): String {
            calls += url
            return answers.first { url.contains(it.first) }.second()
        }
    }

    private fun client(fetcher: TextFetcher, language: String = "fr", pauses: MutableList<Int>? = null) =
        ArtistInfoClient(fetcher, language) { pauses?.add(1) }

    private val full = listOf<Pair<String, () -> String>>(
        "query=artist" to { search },
        "/artist/mb1" to { artist },
        "wikidata.org" to { sitelinks },
        "wikipedia.org" to { summary }
    )

    @Test
    fun `assemble la fiche MusicBrainz et l'extrait Wikipedia sans tags ni genres`() {
        val pauses = mutableListOf<Int>()
        val fetcher = Fake(full)
        val info = (client(fetcher, pauses = pauses).lookup("daft punk") as Lookup.Found).value!!
        assertEquals("Daft Punk", info.name)
        assertEquals(ArtistKind.GROUP, info.kind)
        assertEquals("France", info.area)
        assertEquals("1993", info.begin)
        assertEquals("2021-02-22", info.end)
        assertEquals(ArtistBio("Daft Punk est un duo.", "https://fr.wikipedia.org/wiki/Daft_Punk", "fr"), info.bio)
        assertEquals(1, pauses.size)
        assertTrue(fetcher.calls.none { it.contains("genres") || it.contains("tags") })
        assertTrue(fetcher.calls.any { it.startsWith("https://fr.wikipedia.org/api/rest_v1/page/summary/Daft_Punk") })
    }

    @Test
    fun `une fiche trouvee est gardee en memoire`() {
        val fetcher = Fake(full)
        val client = client(fetcher)
        client.lookup("Daft Punk")
        val calls = fetcher.calls.size
        client.lookup(" daft punk ")
        assertEquals(calls, fetcher.calls.size)
    }

    @Test
    fun `sans correspondance exacte il n'y a pas de fiche`() {
        val fetcher = Fake(listOf("query=artist" to { """{"artists":[{"id":"x","name":"Autre","score":100}]}""" }))
        assertNull((client(fetcher).lookup("Daft Punk") as Lookup.Found).value)
        assertEquals(1, fetcher.calls.size)
    }

    @Test
    fun `une erreur Wikipedia garde la fiche sans extrait`() {
        val fetcher = Fake(full.map { if (it.first == "wikipedia.org") it.first to { throw IOException("x") } else it })
        val info = (client(fetcher).lookup("Daft Punk") as Lookup.Found).value!!
        assertNull(info.bio)
        assertEquals("France", info.area)
    }

    @Test
    fun `reseau absent ou service en erreur`() {
        assertEquals(Lookup.Offline, client(Fake(listOf("musicbrainz" to { throw IOException("x") }))).lookup("A"))
        assertEquals(Lookup.Unavailable, client(Fake(listOf("musicbrainz" to { throw HttpStatusException(503) }))).lookup("A"))
        assertEquals(Lookup.Unavailable, client(Fake(listOf("musicbrainz" to { "pas du json" }))).lookup("A"))
    }

    @Test
    fun `repli sur l'anglais quand la langue n'a pas d'article`() {
        val onlyEn = """{"entities":{"Q615":{"sitelinks":{"enwiki":{"title":"Daft Punk"}}}}}"""
        val fetcher = Fake(full.map { if (it.first == "wikidata.org") it.first to { onlyEn } else it })
        val info = (client(fetcher, language = "de").lookup("Daft Punk") as Lookup.Found).value!!
        assertEquals("en", info.bio?.lang)
    }

    @Test
    fun `une page d'homonymie ou un extrait trop long`() {
        val homonyms = """{"type":"disambiguation","extract":"x","content_urls":{"desktop":{"page":"https://a"}}}"""
        assertNull(ArtistInfoJson.parseSummary(homonyms, "fr"))
        val long = "Une phrase. ".repeat(100).trim()
        assertTrue(ArtistInfoJson.shorten(long).length <= 700)
        assertTrue(ArtistInfoJson.shorten(long).endsWith("."))
    }
}
