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

    @Test
    fun `seul le passage de https a http est une retrogradation`() {
        assertEquals(true, StreamUrl.isDowngrade("https://radio.example/live", "http://radio.example/live"))
        assertEquals(true, StreamUrl.isDowngrade("HTTPS://radio.example/live", "HTTP://radio.example/live"))
        assertEquals(false, StreamUrl.isDowngrade("http://radio.example/live", "https://radio.example/live"))
        assertEquals(false, StreamUrl.isDowngrade("http://radio.example/live", "http://autre.example/live"))
        assertEquals(false, StreamUrl.isDowngrade("https://radio.example/live", "https://autre.example/live"))
    }
}
