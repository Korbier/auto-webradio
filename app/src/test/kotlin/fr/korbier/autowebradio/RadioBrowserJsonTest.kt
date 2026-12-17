package fr.korbier.autowebradio

import org.json.JSONException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RadioBrowserJsonTest {
    private val full = """
        [{"stationuuid":"u1","name":" Algorythme DnB ","url":"http://a.example/live.pls","url_resolved":"https://a.example/live",
          "favicon":"https://a.example/logo.png","country":"France","countrycode":"FR","codec":"mp3","bitrate":128}]
    """.trimIndent()

    @Test
    fun `lit tous les champs et prefere l URL resolue`() {
        val station = RadioBrowserJson.parseStations(full).single()
        assertEquals("u1", station.uuid)
        assertEquals("Algorythme DnB", station.name)
        assertEquals("https://a.example/live", station.streamUrl)
        assertEquals("https://a.example/logo.png", station.logoUrl)
        assertEquals("France", station.country)
        assertEquals("MP3", station.codec)
        assertEquals(128, station.bitrate)
    }

    @Test
    fun `retombe sur url quand url_resolved est vide`() {
        val json = """[{"stationuuid":"u","name":"N","url":"http://a.example/s","url_resolved":""}]"""
        assertEquals("http://a.example/s", RadioBrowserJson.parseStations(json).single().streamUrl)
    }

    @Test
    fun `logo absent ou invalide donne null champs manquants toleres`() {
        val json = """
            [{"stationuuid":"u","name":"N","url_resolved":"https://a.example/s","favicon":"pas une url","bitrate":null,"country":null}]
        """.trimIndent()
        val station = RadioBrowserJson.parseStations(json).single()
        assertNull(station.logoUrl)
        assertEquals("", station.country)
        assertEquals("", station.codec)
        assertEquals(0, station.bitrate)
    }

    @Test
    fun `ignore les entrees sans identifiant sans nom ou sans flux exploitable`() {
        val json = """
            [{"stationuuid":"","name":"A","url_resolved":"https://a.example/s"},
             {"stationuuid":"b","name":"  ","url_resolved":"https://a.example/s"},
             {"stationuuid":"c","name":"C","url_resolved":"ftp://a.example/s","url":""},
             {"stationuuid":"d","name":"D","url_resolved":"https://a.example/ok"}]
        """.trimIndent()
        assertEquals(listOf("d"), RadioBrowserJson.parseStations(json).map { it.uuid })
    }

    @Test
    fun `dedoublonne les stations qui partagent le meme flux`() {
        val json = """
            [{"stationuuid":"a","name":"A","url_resolved":"https://a.example/s"},
             {"stationuuid":"b","name":"B","url_resolved":"https://a.example/s"}]
        """.trimIndent()
        assertEquals(listOf("a"), RadioBrowserJson.parseStations(json).map { it.uuid })
    }

    @Test
    fun `tableau vide ou texte invalide`() {
        assertTrue(RadioBrowserJson.parseStations("[]").isEmpty())
        assertThrowsJson { RadioBrowserJson.parseStations("<html>erreur</html>") }
    }

    @Test
    fun `reponse de comptage de clic`() {
        assertEquals(
            "https://a.example/s",
            RadioBrowserJson.parseClickUrl("""{"ok":true,"message":"retrieved","url":"https://a.example/s"}""")
        )
        assertEquals("https://a.example/s", RadioBrowserJson.parseClickUrl("""{"ok":"true","url":"https://a.example/s"}"""))
        assertNull(RadioBrowserJson.parseClickUrl("""{"ok":false,"message":"station not found"}"""))
    }

    private fun assertThrowsJson(block: () -> Unit) {
        try {
            block()
            throw AssertionError("JSONException attendue")
        } catch (expected: JSONException) {
            // attendu
        }
    }

    @Test
    fun `lit les styles et la popularite d une station`() {
        val text = """[{"stationuuid":"u","name":"N","url":"https://a.example/s","tags":" Jazz,smooth jazz,,jazz ","clickcount":42}]"""
        val station = RadioBrowserJson.parseStations(text).single()
        assertEquals(listOf("jazz", "smooth jazz"), station.tags)
        assertEquals(42, station.clickCount)
        val bare = RadioBrowserJson.parseStations("""[{"stationuuid":"u","name":"N","url":"https://a.example/s"}]""").single()
        assertEquals(emptyList<String>(), bare.tags)
    }

    @Test
    fun `lit les styles en ecartant les trop rares et les illisibles`() {
        val text = """[{"name":"Rock","stationcount":900},{"name":"x","stationcount":50},{"name":"rare","stationcount":1},
            {"name":"a,b","stationcount":50},{"name":"rock","stationcount":5},{"stationcount":9}]"""
        assertEquals(listOf(DirectoryTag("rock", 900)), RadioBrowserJson.parseTags(text))
    }
}
