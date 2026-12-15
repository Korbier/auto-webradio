package fr.korbier.autowebradio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackUiStateTest {
    @Test
    fun `le titre ICY est affiche quand il differe du nom de la station`() {
        assertEquals("Artiste - Titre", trackTitle("Ma radio", " Artiste - Titre "))
    }

    @Test
    fun `pas de titre quand le lecteur republie le nom de la station`() {
        assertNull(trackTitle("Ma radio", "Ma radio"))
    }

    @Test
    fun `pas de titre quand il est absent ou vide`() {
        assertNull(trackTitle("Ma radio", null))
        assertNull(trackTitle("Ma radio", "   "))
    }

    @Test
    fun `le titre ICY est separe en artiste et titre`() {
        assertEquals("Nina Simone" to "Feeling Good", splitTrackTitle("Nina Simone — Feeling Good"))
        assertEquals("Bonobo" to "Kerala", splitTrackTitle("Bonobo - Kerala"))
        assertEquals("A" to "B - C", splitTrackTitle("A - B - C"))
    }

    @Test
    fun `sans separateur exploitable tout est le titre`() {
        assertEquals(null to "Kerala", splitTrackTitle("Kerala"))
        assertEquals(null to "- Kerala", splitTrackTitle("- Kerala"))
        assertEquals(null to "Bonobo - ", splitTrackTitle("Bonobo - "))
    }
}
