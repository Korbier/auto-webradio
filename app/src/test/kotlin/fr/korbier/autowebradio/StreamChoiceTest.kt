package fr.korbier.autowebradio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StreamChoiceTest {
    private fun directory(uuid: String, name: String, url: String, bitrate: Int, codec: String = "MP3") =
        DirectoryStation(uuid, name, url, null, "France", codec, bitrate)

    @Test
    fun `un seul flux n offre pas de choix`() {
        assertFalse(Station("a", "A", "https://a.example/s").hasChoice)
    }

    @Test
    fun `plusieurs flux offrent un choix et le premier est le defaut`() {
        val station = Station("a", "A", listOf(StreamVariant("Haute", "h"), StreamVariant("Basse", "b")))
        assertTrue(station.hasChoice)
        assertEquals("h", station.url)
        assertEquals("b", station.copy(selected = 1).url)
    }

    @Test
    fun `un indice invalide retombe sur un flux existant`() {
        val station = Station("a", "A", listOf(StreamVariant("Haute", "h"), StreamVariant("Basse", "b")), selected = 5)
        assertEquals("b", station.url)
        assertEquals("h", station.copy(selected = -2).url)
    }

    @Test
    fun `moved deplace un element et ignore les bornes`() {
        assertEquals(listOf(2, 1, 3), listOf(1, 2, 3).moved(1, -1))
        assertEquals(listOf(1, 3, 2), listOf(1, 2, 3).moved(1, 1))
        assertEquals(listOf(1, 2, 3), listOf(1, 2, 3).moved(0, -1))
        assertEquals(listOf(1, 2, 3), listOf(1, 2, 3).moved(2, 1))
    }

    @Test
    fun `l annuaire propose les variantes du meme nom triees par debit`() {
        val chosen = directory("1", "Radio Test", "https://r.example/64", 64, "AAC")
        val results = listOf(
            chosen,
            directory("2", "radio  TEST", "https://r.example/128", 128),
            directory("3", "Autre radio", "https://autre.example/s", 256),
            directory("4", "Radio Test", "https://r.example/32", 32)
        )
        val draft = DirectoryVariants.draftFor(chosen, results)
        assertEquals("https://r.example/64", draft.url)
        assertEquals(
            listOf(
                StreamVariant("64 kbit/s AAC", "https://r.example/64"),
                StreamVariant("128 kbit/s MP3", "https://r.example/128"),
                StreamVariant("32 kbit/s MP3", "https://r.example/32")
            ),
            draft.streams
        )
    }

    @Test
    fun `sans variante le brouillon n a qu un flux`() {
        val chosen = directory("1", "Radio Test", "https://r.example/64", 64)
        assertTrue(DirectoryVariants.draftFor(chosen, listOf(chosen)).streams.isEmpty())
    }

    @Test
    fun `le libelle d une variante se contente de ce qui est connu`() {
        assertEquals("MP3", DirectoryVariants.label(directory("1", "A", "u", 0)))
        assertEquals("", DirectoryVariants.label(directory("1", "A", "u", 0, "")))
    }

    @Test
    fun `le nombre de variantes est limite`() {
        val chosen = directory("0", "R", "https://r.example/0", 10)
        val results = listOf(chosen) + (1..8).map { directory("$it", "R", "https://r.example/$it", it * 20) }
        assertEquals(DirectoryVariants.MAX_STREAMS, DirectoryVariants.draftFor(chosen, results).streams.size)
    }
}
