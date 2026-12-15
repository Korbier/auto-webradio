package fr.korbier.autowebradio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StationCoverTest {
    @Test
    fun `l'initiale est la premiere lettre en majuscule`() {
        assertEquals("F", StationCover.initial("fip"))
        assertEquals("R", StationCover.initial("  Radio Nova"))
    }

    @Test
    fun `l'initiale garde les accents et saute la ponctuation`() {
        assertEquals("É", StationCover.initial("école FM"))
        assertEquals("N", StationCover.initial("« Nova »"))
        assertEquals("1", StationCover.initial("10 FM"))
    }

    @Test
    fun `un nom sans lettre donne un diese`() {
        assertEquals("#", StationCover.initial(""))
        assertEquals("#", StationCover.initial("  !!! "))
    }

    @Test
    fun `la teinte est stable et ignore casse et espaces`() {
        assertEquals(StationCover.hue("Jazz Radio"), StationCover.hue("  jazz radio "))
        assertEquals(StationCover.hue("FIP"), StationCover.hue("FIP"))
    }

    @Test
    fun `la teinte vient de la palette retenue`() {
        listOf("FIP", "Radio Nova", "Jazz Radio", "RTL2", "Radio Paradise", "SomaFM Groove Salad", "Rinse France", "").forEach {
            assertTrue(StationCover.hue(it) in StationCover.hues.toList())
        }
    }

    @Test
    fun `des stations differentes ont des teintes variees`() {
        val names = listOf("FIP", "Radio Nova", "Jazz Radio", "RTL2", "Radio Paradise", "SomaFM Groove Salad", "Rinse France")
        assertTrue(names.map(StationCover::hue).toSet().size >= 4)
    }

    @Test
    fun `hsl vers argb donne les couleurs de base`() {
        assertEquals(0xFFFF0000.toInt(), StationCover.hslToArgb(0, 1f, 0.5f))
        assertEquals(0xFF00FF00.toInt(), StationCover.hslToArgb(120, 1f, 0.5f))
        assertEquals(0xFF0000FF.toInt(), StationCover.hslToArgb(240, 1f, 0.5f))
        assertEquals(0xFFFFFFFF.toInt(), StationCover.hslToArgb(0, 0f, 1f))
    }

    @Test
    fun `le texte de la pochette est lisible sur toutes les teintes`() {
        StationCover.hues.forEach { hue ->
            val background = StationCover.hslToArgb(hue, 0.9f, 0.62f)
            val ratio = Contrast.ratio(background, 0xFF0C0C0C.toInt())
            assertTrue("teinte $hue : contraste $ratio", ratio >= 4.5)
        }
    }
}
