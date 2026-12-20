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

/** Appareil Bluetooth appairé proposé au choix (voiture, enceinte, casque…). */
data class PairedDevice(val name: String, val address: String)

/**
 * Appareil Bluetooth dont la connexion lance la radio (AA-07). [stationId] est la radio à lancer ;
 * sans radio associée (null), c'est la dernière radio écoutée qui repart.
 */
data class BluetoothTrigger(val name: String, val address: String, val stationId: String? = null)

/**
 * Réglages de l'application (UI-04), stockés localement.
 * Les notifications d'importation des tags sont activées par défaut.
 * La lecture au branchement Bluetooth (AA-07) est désactivée par défaut et ne vaut que si au moins un appareil est choisi.
 * L'ancienne clé `bluetooth_play` (réglage retiré avant la 1.0.0) n'est plus lue : une valeur restante est ignorée.
 */
data class AppSettings(
    val autoResume: Boolean = true,
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val bluetoothPlay: Boolean = false,
    val bluetoothDevices: List<BluetoothTrigger> = emptyList(),
    val tagNotifications: Boolean = true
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
            bluetoothDevices = loadDevices(),
            tagNotifications = store.read(KEY_TAG_NOTIFICATIONS)?.toBooleanStrictOrNull() ?: defaults.tagNotifications
        )
    }

    fun save(settings: AppSettings) {
        store.write(KEY_AUTO_RESUME, settings.autoResume.toString())
        store.write(KEY_THEME, settings.theme.name)
        store.write(KEY_BLUETOOTH, settings.bluetoothPlay.toString())
        store.write(KEY_TAG_NOTIFICATIONS, settings.tagNotifications.toString())
        store.write(KEY_DEVICES, settings.bluetoothDevices.joinToString(RECORD_SEPARATOR.toString()) { it.encode() })
    }

    /** Appareils choisis ; à défaut, l'ancien réglage à un seul appareil (sans radio associée) est repris. */
    private fun loadDevices(): List<BluetoothTrigger> {
        val raw = store.read(KEY_DEVICES)
        if (raw != null) return raw.split(RECORD_SEPARATOR).mapNotNull(::decodeTrigger)
        val address = store.read(KEY_DEVICE_ADDRESS).orEmpty()
        val name = store.read(KEY_DEVICE_NAME).orEmpty().ifEmpty { address }
        return if (address.isEmpty()) emptyList() else listOf(BluetoothTrigger(name, address))
    }

    private fun BluetoothTrigger.encode(): String = listOf(address, name, stationId.orEmpty()).joinToString(FIELD_SEPARATOR.toString()) {
        it.replace(RECORD_SEPARATOR, ' ').replace(FIELD_SEPARATOR, ' ')
    }

    private fun decodeTrigger(record: String): BluetoothTrigger? {
        val fields = record.split(FIELD_SEPARATOR)
        val address = fields.getOrNull(0).orEmpty()
        val name = fields.getOrNull(1).orEmpty().ifEmpty { address }
        val stationId = fields.getOrNull(2)?.ifEmpty { null }
        return if (address.isEmpty()) null else BluetoothTrigger(name, address, stationId)
    }

    private companion object {
        const val KEY_AUTO_RESUME = "auto_resume"
        const val KEY_THEME = "theme"
        const val KEY_BLUETOOTH = "bluetooth_resume"
        const val KEY_TAG_NOTIFICATIONS = "tag_notifications"
        const val KEY_DEVICES = "bluetooth_devices"
        const val RECORD_SEPARATOR = '\n'
        const val FIELD_SEPARATOR = '\t'
        const val KEY_DEVICE_ADDRESS = "bluetooth_device_address"
        const val KEY_DEVICE_NAME = "bluetooth_device_name"
    }
}
