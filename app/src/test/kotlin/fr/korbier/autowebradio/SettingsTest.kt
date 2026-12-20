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
    fun `les notifications de tags sont activees par defaut et memorisees`() {
        val store = MemoryStore()
        assertTrue(SettingsRepository(store).load().tagNotifications)
        SettingsRepository(store).save(AppSettings(tagNotifications = false))
        assertFalse(SettingsRepository(store).load().tagNotifications)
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
        assertEquals(emptyList<BluetoothTrigger>(), settings.bluetoothDevices)
    }

    @Test
    fun `les appareils bluetooth et leur radio sont relus`() {
        val store = MemoryStore()
        val devices = listOf(
            BluetoothTrigger("Ma voiture", "AA:BB:CC:DD:EE:FF", "radio-1"),
            BluetoothTrigger("Enceinte", "11:22:33:44:55:66")
        )
        SettingsRepository(store).save(AppSettings(bluetoothPlay = true, bluetoothDevices = devices))
        val loaded = SettingsRepository(store).load()
        assertTrue(loaded.bluetoothPlay)
        assertEquals(devices, loaded.bluetoothDevices)
    }

    @Test
    fun `l ancien reglage a un seul appareil est repris`() {
        val store = MemoryStore(mutableMapOf("bluetooth_device_address" to "AA:BB", "bluetooth_device_name" to "Voiture"))
        assertEquals(listOf(BluetoothTrigger("Voiture", "AA:BB")), SettingsRepository(store).load().bluetoothDevices)
    }
}
