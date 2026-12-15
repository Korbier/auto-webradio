package fr.korbier.autowebradio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AffichePaletteTest {
    private val themes = mapOf("sombre" to AffichePalettes.dark, "clair" to AffichePalettes.light)

    private fun assertReadable(theme: String, pair: String, first: Int, second: Int) {
        val ratio = Contrast.ratio(first, second)
        assertTrue("$theme, $pair : contraste $ratio", ratio >= 4.5)
    }

    @Test
    fun `le texte est lisible sur le fond dans les deux themes`() {
        themes.forEach { (name, p) ->
            assertReadable(name, "texte / fond", p.foreground, p.background)
            assertReadable(name, "texte attenue / fond", p.muted, p.background)
            assertReadable(name, "erreur / fond", p.error, p.background)
            assertReadable(name, "texte / surface", p.foreground, p.surface)
        }
    }

    @Test
    fun `le texte est lisible sur l'accent`() {
        themes.forEach { (name, p) -> assertReadable(name, "sur accent", p.onAccent, p.accent) }
    }

    @Test
    fun `le texte desactive reste lisible sur sa plaque`() {
        themes.forEach { (name, p) -> assertReadable(name, "attenue / plaque", p.muted, p.surfaceAlt) }
    }

    @Test
    fun `les filets ressortent sur le fond`() {
        themes.forEach { (name, p) ->
            assertTrue("$name : filets", Contrast.ratio(p.rule, p.background) >= 3.0)
        }
    }

    @Test
    fun `un seul accent dans les deux themes`() {
        assertEquals(AffichePalettes.dark.accent, AffichePalettes.light.accent)
    }

    @Test
    fun `le contraste noir sur blanc vaut 21`() {
        assertEquals(21.0, Contrast.ratio(0xFF000000.toInt(), 0xFFFFFFFF.toInt()), 0.001)
    }
}
