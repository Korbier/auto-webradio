package fr.korbier.autowebradio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StationM3uTest {
    @Test
    fun `export puis parse redonne noms, flux et logos dans l'ordre`() {
        val stations = listOf(
            Station("1", "Radio, A", "https://a.example/s", "https://a.example/logo.png", 0),
            Station("2", "Radio B", "https://b.example/s", null, 1)
        )
        val drafts = StationM3u.parse(StationM3u.export(stations))
        assertEquals(
            listOf(
                StationDraft("Radio, A", "https://a.example/s", "https://a.example/logo.png"),
                StationDraft("Radio B", "https://b.example/s", null)
            ),
            drafts
        )
    }

    @Test
    fun `un nom absent est remplace par l'hote du flux`() {
        assertEquals(listOf(StationDraft("a.example", "http://a.example/s", null)), StationM3u.parse("http://a.example/s"))
    }

    @Test
    fun `les lignes qui ne sont pas des URL http sont ignorees`() {
        val text = "\uFEFF#EXTM3U\n#EXTINF:-1,Locale\nfile:///sdcard/a.mp3\n\n#EXTINF:-1,Bonne\nhttps://b.example/s\n"
        assertEquals(listOf(StationDraft("Bonne", "https://b.example/s", null)), StationM3u.parse(text))
    }

    @Test
    fun `un fichier vide ou sans flux donne une liste vide`() {
        assertTrue(StationM3u.parse("").isEmpty())
        assertTrue(StationM3u.parse("#EXTM3U\n").isEmpty())
    }

    @Test
    fun `seuls les logos http et https sont conserves`() {
        val text = listOf("file:///data/x.png", "content://a/b", "data:image/png;base64,AAAA", "javascript:alert(1)")
            .joinToString("") { "#EXTINF:-1 tvg-logo=\"$it\",R\nhttps://r.example/s\n" } +
            "#EXTINF:-1 tvg-logo=\"https://r.example/logo.png\",Ok\nhttps://ok.example/s\n"
        val logos = StationM3u.parse(text).map { it.logoUrl }
        assertEquals(listOf(null, null, null, null, "https://r.example/logo.png"), logos)
    }

    @Test
    fun `l'import est borne en nombre de stations et en longueur`() {
        val many = (1..StationM3u.MAX_STATIONS + 50).joinToString("\n") { "https://r$it.example/s" }
        assertEquals(StationM3u.MAX_STATIONS, StationM3u.parse(many).size)

        val longName = "#EXTINF:-1,${"x".repeat(5_000)}\nhttps://a.example/s\n"
        assertEquals(200, StationM3u.parse(longName).single().name.length)

        val longUrl = "https://a.example/${"x".repeat(StreamUrl.MAX_URL_LENGTH)}"
        assertTrue(StationM3u.parse(longUrl).isEmpty())
    }

    @Test
    fun `le groupe vient de group-title, sinon du groupe par defaut`() {
        val text = """
            #EXTM3U
            #EXTINF:-1 group-title="Jazz",A
            https://a.example/s
            #EXTINF:-1,B
            https://b.example/s
        """.trimIndent()
        assertEquals(listOf("Jazz", "Fichier"), StationM3u.parse(text, "Fichier").map { it.group })
        assertEquals(listOf("Jazz", ""), StationM3u.parse(text).map { it.group })
    }

    @Test
    fun `le groupe est exporte puis relu`() {
        val stations = listOf(Station("a", "Radio A", "https://a.example/s", null, 0, group = "Drum and bass"))
        assertEquals(listOf("Drum and bass"), StationM3u.parse(StationM3u.export(stations)).map { it.group })
    }
}
