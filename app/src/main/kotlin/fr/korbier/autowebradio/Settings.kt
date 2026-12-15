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

/**
 * Réglages de l'application (UI-04), stockés localement.
 * [bluetoothPlay] est mémorisé pour AA-07 (issue #36), pas encore appliqué.
 */
data class AppSettings(val autoResume: Boolean = true, val bluetoothPlay: Boolean = false, val theme: ThemeMode = ThemeMode.SYSTEM)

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
            bluetoothPlay = store.read(KEY_BLUETOOTH_PLAY)?.toBooleanStrictOrNull() ?: defaults.bluetoothPlay,
            theme = ThemeMode.entries.firstOrNull { it.name == store.read(KEY_THEME) } ?: defaults.theme
        )
    }

    fun save(settings: AppSettings) {
        store.write(KEY_AUTO_RESUME, settings.autoResume.toString())
        store.write(KEY_BLUETOOTH_PLAY, settings.bluetoothPlay.toString())
        store.write(KEY_THEME, settings.theme.name)
    }

    private companion object {
        const val KEY_AUTO_RESUME = "auto_resume"
        const val KEY_BLUETOOTH_PLAY = "bluetooth_play"
        const val KEY_THEME = "theme"
    }
}
