package fr.korbier.autowebradio

import java.io.IOException
import java.net.UnknownHostException
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioBrowserClientTest {
    private val ok = """[{"stationuuid":"u","name":"N","url_resolved":"https://a.example/s"}]"""

    private class FakeFetcher(private val answers: Map<String, () -> String>) : TextFetcher {
        val calls = mutableListOf<String>()

        override fun fetch(url: String): String {
            calls += url
            val host = url.removePrefix("https://").substringBefore('/')
            return (answers[host] ?: { throw UnknownHostException(host) })()
        }
    }

    private fun client(fetcher: TextFetcher, hosts: List<String> = listOf("s1.test", "s2.test", "s3.test", "s4.test")) =
        RadioBrowserClient({ hosts }, fetcher)

    @Test
    fun `interroge le premier serveur et renvoie les stations`() {
        val fetcher = FakeFetcher(mapOf("s1.test" to { ok }))
        val outcome = client(fetcher).search("nova") as SearchOutcome.Found
        assertEquals(listOf("u"), outcome.stations.map { it.uuid })
        assertEquals(
            listOf("https://s1.test/json/stations/search?name=nova&hidebroken=true&order=clickcount&reverse=true&limit=30"),
            fetcher.calls
        )
    }

    @Test
    fun `passe au serveur suivant quand le premier est injoignable en erreur HTTP ou renvoie du JSON invalide`() {
        val fetcher = FakeFetcher(
            mapOf(
                "s1.test" to { throw IOException("reset") },
                "s2.test" to { throw HttpStatusException(503) },
                "s3.test" to { ok }
            )
        )
        assertTrue(client(fetcher).search("nova") is SearchOutcome.Found)
        assertEquals(3, fetcher.calls.size)
        val garbage = FakeFetcher(mapOf("s1.test" to { "<html>" }, "s2.test" to { ok }))
        assertTrue(client(garbage).search("nova") is SearchOutcome.Found)
    }

    @Test
    fun `hors connexion quand aucun serveur ne repond et pas plus de trois essais`() {
        val fetcher = FakeFetcher(emptyMap())
        assertEquals(SearchOutcome.Offline, client(fetcher).search("nova"))
        assertEquals(3, fetcher.calls.size)
    }

    @Test
    fun `annuaire indisponible quand les serveurs repondent par des erreurs`() {
        val fetcher = FakeFetcher(mapOf("s1.test" to { throw HttpStatusException(500) }))
        assertEquals(SearchOutcome.Unavailable, client(fetcher).search("nova"))
    }

    @Test
    fun `recherche trop courte sans aucune requete`() {
        val fetcher = FakeFetcher(emptyMap())
        assertEquals(SearchOutcome.Found(emptyList()), client(fetcher).search("a"))
        assertTrue(fetcher.calls.isEmpty())
    }

    @Test
    fun `comptage de clic retourne l URL du flux ou null sans reponse`() {
        val fetcher = FakeFetcher(mapOf("s1.test" to { """{"ok":true,"url":"https://a.example/s"}""" }))
        assertEquals("https://a.example/s", client(fetcher).resolve("u1"))
        assertEquals(listOf("https://s1.test/json/url/u1"), fetcher.calls)
        assertNull(client(FakeFetcher(emptyMap())).resolve("u1"))
    }

    @Test
    fun `ordre des serveurs decouverts melanges puis secours sans doublon`() {
        val discovered = listOf("b.api.radio-browser.info", "de1.api.radio-browser.info", "x.example.com", "B.api.radio-browser.info")
        val ordered = RadioBrowserServers.order(discovered, Random(1))
        assertEquals(setOf("b.api.radio-browser.info", "de1.api.radio-browser.info"), ordered.take(2).toSet())
        assertEquals(listOf("de2.api.radio-browser.info", "fi1.api.radio-browser.info"), ordered.drop(2))
        assertEquals(RadioBrowserServers.FALLBACK, RadioBrowserServers.order(emptyList()))
    }

    @Test
    fun `la liste de serveurs n est memorisee que si la decouverte a reussi`() {
        var calls = 0
        var found = emptyList<String>()
        val list = ServerList({
            calls++
            found
        })
        assertEquals(RadioBrowserServers.FALLBACK, list.get())
        found = listOf("nl1.api.radio-browser.info")
        assertEquals("nl1.api.radio-browser.info", list.get().first())
        list.get()
        assertEquals(2, calls)
    }

    @Test
    fun `liste des styles et echec reseau`() {
        val fetcher = FakeFetcher(mapOf("s1.test" to { """[{"name":"Jazz","stationcount":120}]""" }))
        val found = client(fetcher).tags() as Lookup.Found
        assertEquals(listOf(DirectoryTag("jazz", 120)), found.value)
        assertEquals(listOf("https://s1.test/json/tags?order=stationcount&reverse=true&hidebroken=true&limit=300"), fetcher.calls)
        assertEquals(Lookup.Offline, client(FakeFetcher(emptyMap())).tags())
        assertEquals(Lookup.Unavailable, client(FakeFetcher(mapOf("s1.test" to { throw HttpStatusException(500) }))).tags())
    }

    @Test
    fun `recherche par styles sans style aucune requete`() {
        val fetcher = FakeFetcher(emptyMap())
        assertEquals(SearchOutcome.Found(emptyList()), client(fetcher).searchByTags(emptyList()))
        assertTrue(fetcher.calls.isEmpty())
        val ok = FakeFetcher(mapOf("s1.test" to { ok }))
        assertTrue(client(ok).searchByTags(listOf("jazz")) is SearchOutcome.Found)
        assertEquals(1, ok.calls.size)
    }

    @Test
    fun `radios similaires reprennent les styles de la station retrouvee`() {
        val reference = """[{"stationuuid":"r","name":"Jazz FM","url":"https://r.example/s","tags":"jazz,soul"}]"""
        val pool = """[{"stationuuid":"a","name":"A","url":"https://a.example/s","tags":"jazz,soul","clickcount":1},
            {"stationuuid":"b","name":"B","url":"https://b.example/s","tags":"jazz","clickcount":50},
            {"stationuuid":"r","name":"Jazz FM","url":"https://r.example/s","tags":"jazz,soul"}]"""
        var calls = 0
        val fetcher = FakeFetcher(mapOf("s1.test" to { if (calls++ == 0) reference else pool }))
        val found = client(fetcher).similar(Station("1", "Jazz FM", "https://r.example/s")) as Lookup.Found
        assertEquals(listOf("jazz", "soul"), found.value.tags)
        assertEquals(listOf("a", "b"), found.value.stations.map { it.uuid })
        assertEquals(3, fetcher.calls.size)
    }

    @Test
    fun `radios similaires sans resultat quand la station est inconnue ou hors connexion`() {
        val unknown = FakeFetcher(mapOf("s1.test" to { "[]" }))
        val station = Station("1", "Inconnue", "https://x.example/s")
        assertEquals(Lookup.Found(SimilarResult(emptyList(), emptyList())), client(unknown).similar(station))
        assertEquals(1, unknown.calls.size)
        assertEquals(Lookup.Offline, client(FakeFetcher(emptyMap())).similar(station))
    }
}
