package fr.korbier.autowebradio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistParserTest {
    private val base = "http://radio.example/list/radio.m3u"

    @Test
    fun `m3u simple retourne la premiere url`() {
        val entry = PlaylistParser.parse("#EXTM3U\n\nhttp://a.example/live\nhttp://b.example/live\n", base)
        assertEquals(PlaylistEntry("http://a.example/live", null), entry)
    }

    @Test
    fun `m3u etendu fournit le titre`() {
        val entry = PlaylistParser.parse("#EXTM3U\r\n#EXTINF:-1,Ma Radio, la meilleure\r\nhttp://a.example/live\r\n", base)
        assertEquals(PlaylistEntry("http://a.example/live", "Ma Radio, la meilleure"), entry)
    }

    @Test
    fun `m3u avec BOM et url relative`() {
        val entry = PlaylistParser.parse("${Char(0xFEFF)}live/stream.mp3\n", base)
        assertEquals("http://radio.example/list/live/stream.mp3", entry?.url)
    }

    @Test
    fun `pls retourne le File de plus petit numero avec son titre`() {
        val pls = """
            [playlist]
            NumberOfEntries=2
            File2=http://b.example/live
            Title2=Miroir
            File1=http://a.example/live
            Title1=Principal
            Version=2
        """.trimIndent()
        assertEquals(PlaylistEntry("http://a.example/live", "Principal"), PlaylistParser.parse(pls, "http://radio.example/radio.pls"))
    }

    @Test
    fun `pls insensible a la casse`() {
        val entry = PlaylistParser.parse("[PlayList]\nfile1=http://a.example/live\n", "http://radio.example/radio.pls")
        assertEquals("http://a.example/live", entry?.url)
    }

    @Test
    fun `playlists vides ou sans url exploitable donnent null`() {
        assertNull(PlaylistParser.parse("", base))
        assertNull(PlaylistParser.parse("#EXTM3U\n# commentaire\n", base))
        assertNull(PlaylistParser.parse("[playlist]\nNumberOfEntries=0\n", base))
        assertNull(PlaylistParser.parse("ftp://a.example/live\n", base))
    }

    @Test
    fun `detection HLS`() {
        assertTrue(PlaylistParser.isHls("#EXTM3U\n#EXT-X-VERSION:3\n#EXTINF:10,\nseg1.ts\n"))
        assertFalse(PlaylistParser.isHls("#EXTM3U\n#EXTINF:-1,Radio\nhttp://a.example/live\n"))
    }

    @Test
    fun `une playlist https ne peut pas renvoyer vers un flux en clair`() {
        assertNull(PlaylistParser.parse("http://a.example/live\n", "https://radio.example/radio.m3u"))
        assertEquals(
            PlaylistEntry("https://a.example/live", null),
            PlaylistParser.parse("https://a.example/live\n", "https://radio.example/radio.m3u")
        )
    }

    @Test
    fun `un numero d entree demesure est ignore sans exception`() {
        assertNull(PlaylistParser.parse("[playlist]\nFile99999999999=https://a.example/live\n", base))
        assertEquals(
            PlaylistEntry("https://a.example/live", null),
            PlaylistParser.parse("[playlist]\nTitle99999999999=x\nFile1=https://a.example/live\n", base)
        )
    }
}
