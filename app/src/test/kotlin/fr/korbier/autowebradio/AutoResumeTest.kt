package fr.korbier.autowebradio

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoResumeTest {
    private val aa = AutoResume.ANDROID_AUTO_PACKAGE

    @Test
    fun `reprend si la radio jouait a la coupure`() {
        assertTrue(AutoResume.shouldResume(aa, LastPlayback("a", wasPlaying = true), alreadyPlaying = false))
    }

    @Test
    fun `reste en pause si elle etait en pause`() {
        assertFalse(AutoResume.shouldResume(aa, LastPlayback("a", wasPlaying = false), alreadyPlaying = false))
    }

    @Test
    fun `ne fait rien sans derniere lecture`() {
        assertFalse(AutoResume.shouldResume(aa, null, alreadyPlaying = false))
    }

    @Test
    fun `ne relance pas une lecture deja en cours`() {
        assertFalse(AutoResume.shouldResume(aa, LastPlayback("a", wasPlaying = true), alreadyPlaying = true))
    }

    @Test
    fun `ignore les autres controleurs que Android Auto`() {
        val last = LastPlayback("a", wasPlaying = true)
        assertFalse(AutoResume.shouldResume("com.android.systemui", last, alreadyPlaying = false))
        assertFalse(AutoResume.shouldResume("fr.korbier.autowebradio", last, alreadyPlaying = false))
    }

    @Test
    fun `respecte l'option desactivee`() {
        assertFalse(AutoResume.shouldResume(aa, LastPlayback("a", wasPlaying = true), alreadyPlaying = false, enabled = false))
    }
}
