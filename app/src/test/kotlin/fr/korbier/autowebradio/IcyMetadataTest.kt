package fr.korbier.autowebradio

import androidx.media3.common.MediaMetadata
import androidx.media3.common.Metadata
import androidx.media3.extractor.metadata.icy.IcyInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@androidx.media3.common.util.UnstableApi
class IcyMetadataTest {
    private fun icy(title: String?) = Metadata(IcyInfo(ByteArray(0), title, null))

    private val station = MediaMetadata.Builder().setTitle("Radio Paradise").build()

    @Test
    fun `le titre ICY est lu dans les metadonnees du flux`() {
        assertEquals("Nina Simone - Feeling Good", icy("Nina Simone - Feeling Good").icyTitle())
    }

    @Test
    fun `pas de titre ICY quand il est absent ou vide`() {
        assertNull(icy(null).icyTitle())
        assertNull(icy("  ").icyTitle())
        assertNull(Metadata().icyTitle())
    }

    @Test
    fun `le titre ICY remplace le nom de la station en titre et artiste`() {
        val result = station.withTrack("Radio Paradise", "Nina Simone - Feeling Good")
        assertEquals("Feeling Good", result.title.toString())
        assertEquals("Nina Simone", result.artist.toString())
        assertEquals("Radio Paradise", result.albumTitle.toString())
        assertEquals("Radio Paradise", result.station.toString())
    }

    @Test
    fun `sans separateur le nom de la station sert d'artiste`() {
        val result = station.withTrack("Radio Paradise", "Feeling Good")
        assertEquals("Feeling Good", result.title.toString())
        assertEquals("Radio Paradise", result.artist.toString())
    }

    @Test
    fun `sans titre ICY les metadonnees sont inchangees`() {
        assertEquals(station, station.withTrack("Radio Paradise", null))
        assertEquals(station, station.withTrack("Radio Paradise", "Radio Paradise"))
        assertEquals(station, station.withTrack(null, "A - B"))
    }
}
