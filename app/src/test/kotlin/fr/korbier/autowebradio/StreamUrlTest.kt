package fr.korbier.autowebradio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StreamUrlTest {
    @Test
    fun `une url http ou https valide est acceptee et nettoyee`() {
        assertEquals("http://radio.example:8000/live", StreamUrl.normalize("  http://radio.example:8000/live \n"))
        assertEquals("https://radio.example/live.mp3?x=1", StreamUrl.normalize("https://radio.example/live.mp3?x=1"))
    }

    @Test
    fun `sans schema https est suppose`() {
        assertEquals("https://radio.example/live", StreamUrl.normalize("radio.example/live"))
    }

    @Test
    fun `les entrees invalides sont refusees`() {
        val invalid = listOf(
            "",
            "   ",
            "ftp://radio.example/live",
            "file:///sdcard/a.mp3",
            "http://",
            "https://exemple avec espaces/live",
            "javascript:alert(1)"
        )
        invalid.forEach { assertNull("« $it » devrait être refusée", StreamUrl.normalize(it)) }
    }
}
