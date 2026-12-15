package fr.korbier.autowebradio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Handler

/** Demande et rend le focus audio au système ; les changements sont transmis à [onChange]. */
class AudioFocusRequester(context: Context, handler: Handler, onChange: (Int) -> Unit) {
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                .build()
        )
        // Le guidage GPS baisse le volume au lieu de couper la radio (IN-01).
        .setWillPauseWhenDucked(false)
        .setAcceptsDelayedFocusGain(true)
        .setOnAudioFocusChangeListener(onChange, handler)
        .build()

    fun request(): Int = audioManager.requestAudioFocus(request)

    fun abandon() {
        audioManager.abandonAudioFocusRequest(request)
    }
}
