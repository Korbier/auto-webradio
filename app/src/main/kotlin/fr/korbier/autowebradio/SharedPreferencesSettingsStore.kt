package fr.korbier.autowebradio

import android.content.Context
import androidx.core.content.edit

class SharedPreferencesSettingsStore(context: Context) : SettingsStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun read(key: String): String? = prefs.getString(key, null)

    override fun write(key: String, value: String) = prefs.edit { putString(key, value) }

    private companion object {
        const val PREFS_NAME = "settings"
    }
}
