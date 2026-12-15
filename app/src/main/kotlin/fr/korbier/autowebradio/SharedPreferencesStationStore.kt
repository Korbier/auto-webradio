package fr.korbier.autowebradio

import android.content.Context
import androidx.core.content.edit

class SharedPreferencesStationStore(context: Context) : StationStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun read(): String? = prefs.getString(KEY_STATIONS, null)

    override fun write(value: String) = prefs.edit { putString(KEY_STATIONS, value) }

    private companion object {
        const val PREFS_NAME = "stations"
        const val KEY_STATIONS = "stations_v1"
    }
}
