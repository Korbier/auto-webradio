package fr.korbier.autowebradio

import android.content.Context
import androidx.core.content.edit

class SharedPreferencesLastPlaybackStore(context: Context) : LastPlaybackStore {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun read(): String? = prefs.getString(KEY_LAST, null)

    override fun write(value: String) = prefs.edit { putString(KEY_LAST, value) }

    override fun clear() = prefs.edit { remove(KEY_LAST) }

    private companion object {
        const val PREFS_NAME = "last_playback"
        const val KEY_LAST = "last_v1"
    }
}
