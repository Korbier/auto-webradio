package fr.korbier.autowebradio

/** Thème de l'interface (UI-05) : suit le système par défaut. */
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    /** Vrai si le thème sombre doit s'appliquer, [systemDark] étant le réglage du système. */
    fun isDark(systemDark: Boolean): Boolean = when (this) {
        SYSTEM -> systemDark
        LIGHT -> false
        DARK -> true
    }
}

/** Appareil Bluetooth appairé (le véhicule) dont la connexion relance la radio (AA-07). */
data class PairedDevice(val name: String, val address: String)

/**
 * Réglages de l'application (UI-04), stockés localement.
 * La lecture au branchement Bluetooth (AA-07) est désactivée par défaut et ne vaut que si un appareil est choisi.
 * L'ancienne clé `bluetooth_play` (réglage retiré avant la 1.0.0) n'est plus lue : une valeur restante est ignorée.
 */
data class AppSettings(
    val autoResume: Boolean = true,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val bluetoothPlay: Boolean = false,
    val bluetoothDevice: PairedDevice? = null
)

/** Stockage brut clé / valeur des réglages (abstraction pour tester sans Android). */
interface SettingsStore {
    fun read(key: String): String?

    fun write(key: String, value: String)
}

/** Lit et écrit les réglages ; une valeur absente ou illisible retombe sur la valeur par défaut. */
class SettingsRepository(private val store: SettingsStore) {
    fun load(): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            autoResume = store.read(KEY_AUTO_RESUME)?.toBooleanStrictOrNull() ?: defaults.autoResume,
            theme = ThemeMode.entries.firstOrNull { it.name == store.read(KEY_THEME) } ?: defaults.theme,
            bluetoothPlay = store.read(KEY_BLUETOOTH)?.toBooleanStrictOrNull() ?: defaults.bluetoothPlay,
            bluetoothDevice = loadDevice()
        )
    }

    fun save(settings: AppSettings) {
        store.write(KEY_AUTO_RESUME, settings.autoResume.toString())
        store.write(KEY_THEME, settings.theme.name)
        store.write(KEY_BLUETOOTH, settings.bluetoothPlay.toString())
        store.write(KEY_DEVICE_ADDRESS, settings.bluetoothDevice?.address.orEmpty())
        store.write(KEY_DEVICE_NAME, settings.bluetoothDevice?.name.orEmpty())
    }

    private fun loadDevice(): PairedDevice? {
        val address = store.read(KEY_DEVICE_ADDRESS).orEmpty()
        return if (address.isEmpty()) null else PairedDevice(store.read(KEY_DEVICE_NAME).orEmpty().ifEmpty { address }, address)
    }

    private companion object {
        const val KEY_AUTO_RESUME = "auto_resume"
        const val KEY_THEME = "theme"
        const val KEY_BLUETOOTH = "bluetooth_resume"
        const val KEY_DEVICE_ADDRESS = "bluetooth_device_address"
        const val KEY_DEVICE_NAME = "bluetooth_device_name"
    }
}
