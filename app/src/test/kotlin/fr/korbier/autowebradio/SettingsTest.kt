package fr.korbier.autowebradio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsTest {
    private class MemoryStore(val values: MutableMap<String, String> = mutableMapOf()) : SettingsStore {
        override fun read(key: String): String? = values[key]

        override fun write(key: String, value: String) {
            values[key] = value
        }
    }

    @Test
    fun `valeurs par defaut au premier lancement`() {
        val settings = SettingsRepository(MemoryStore()).load()
        assertTrue(settings.autoResume)
        assertEquals(ThemeMode.SYSTEM, settings.theme)
    }

    @Test
    fun `les reglages enregistres sont relus`() {
        val store = MemoryStore()
        SettingsRepository(store).save(AppSettings(autoResume = false, theme = ThemeMode.DARK))
        assertEquals(AppSettings(false, ThemeMode.DARK), SettingsRepository(store).load())
    }

    @Test
    fun `valeurs illisibles retombent sur les defauts`() {
        val store = MemoryStore(mutableMapOf("auto_resume" to "peut-etre", "theme" to "VIOLET"))
        assertEquals(AppSettings(), SettingsRepository(store).load())
    }

    @Test
    fun `l ancienne cle bluetooth est ignoree`() {
        val store = MemoryStore(mutableMapOf("bluetooth_play" to "true"))
        assertEquals(AppSettings(), SettingsRepository(store).load())
    }

    @Test
    fun `le theme suit le systeme sauf choix explicite`() {
        assertTrue(ThemeMode.SYSTEM.isDark(systemDark = true))
        assertFalse(ThemeMode.SYSTEM.isDark(systemDark = false))
        assertFalse(ThemeMode.LIGHT.isDark(systemDark = true))
        assertTrue(ThemeMode.DARK.isDark(systemDark = false))
    }

    @Test
    fun `reprise automatique desactivee ne relance pas la radio`() {
        val last = LastPlayback("a", wasPlaying = true)
        assertFalse(AutoResume.shouldResume(AutoResume.ANDROID_AUTO_PACKAGE, last, alreadyPlaying = false, enabled = false))
        assertTrue(AutoResume.shouldResume(AutoResume.ANDROID_AUTO_PACKAGE, last, alreadyPlaying = false, enabled = true))
    }

    @Test
    fun `le reglage bluetooth est desactive par defaut`() {
        val settings = SettingsRepository(MemoryStore()).load()
        assertFalse(settings.bluetoothPlay)
        assertEquals(null, settings.bluetoothDevice)
    }

    @Test
    fun `le reglage bluetooth et la voiture choisie sont relus`() {
        val store = MemoryStore()
        val car = PairedDevice("Ma voiture", "AA:BB:CC:DD:EE:FF")
        SettingsRepository(store).save(AppSettings(bluetoothPlay = true, bluetoothDevice = car))
        val loaded = SettingsRepository(store).load()
        assertTrue(loaded.bluetoothPlay)
        assertEquals(car, loaded.bluetoothDevice)
    }
}
