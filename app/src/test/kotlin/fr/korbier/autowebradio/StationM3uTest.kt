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
}
