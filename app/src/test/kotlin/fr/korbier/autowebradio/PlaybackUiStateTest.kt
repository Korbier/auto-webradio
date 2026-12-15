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

    @Test
    fun `les titres sans lettre ni chiffre sont ignores`() {
        assertNull(trackTitle("Ma radio", "-"))
        assertNull(trackTitle("Ma radio", " ... "))
        assertNull(parseTrack("Ma radio", " - "))
    }

    @Test
    fun `l'analyse garde les accents et coupe au premier separateur`() {
        assertEquals(TrackInfo("Beyonc\u00e9", "Halo - Live"), parseTrack("Ma radio", "Beyonc\u00e9 - Halo - Live"))
        assertEquals(TrackInfo("\u00c9dith Piaf", "La vie en rose"), parseTrack("Ma radio", "\u00c9dith Piaf \u2014 La vie en rose"))
    }

    @Test
    fun `un titre non analysable devient le titre sans artiste`() {
        assertEquals(TrackInfo(null, "Flash info"), parseTrack("Ma radio", "Flash info"))
        assertNull(parseTrack("Ma radio", ""))
    }

    @Test
    fun `l'ecran utilise l'artiste publie par le service`() {
        val state = PlaybackUiState(mediaTitle = "B - C", mediaArtist = "A")
        assertEquals(TrackInfo("A", "B - C"), state.track("Ma radio"))
        assertEquals("A \u2014 B - C", state.track("Ma radio")?.oneLine())
    }

    @Test
    fun `le nom de la station publie comme artiste de repli est ignore`() {
        val state = PlaybackUiState(mediaTitle = "Flash info", mediaArtist = "Ma radio")
        assertEquals(TrackInfo(null, "Flash info"), state.track("Ma radio"))
        assertNull(PlaybackUiState(mediaTitle = "Ma radio").track("Ma radio"))
    }
}
