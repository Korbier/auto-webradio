package fr.korbier.autowebradio

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.MoreExecutors

/**
 * Lance la radio quand l'un des appareils Bluetooth choisis se connecte (AA-07).
 *
 * Android 12+ interdit de démarrer un service de premier plan depuis l'arrière-plan, et la connexion Bluetooth
 * ne fait pas partie des exceptions. On se contente donc de **se lier** au service (permis depuis un récepteur) via
 * un MediaController : le service tourne alors le temps de la liaison, et Media3 passe en premier plan dès que
 * la lecture démarre si le système l'autorise (notification de lecture).
 */
class BluetoothConnectReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != BluetoothDevice.ACTION_ACL_CONNECTED) return
        val app = context.applicationContext
        val settings = SettingsRepository(SharedPreferencesSettingsStore(app)).load()
        val address = connectedAddress(intent)
        val last = LastPlaybackRepository(SharedPreferencesLastPlaybackStore(app)).load()
        val stations = StationRepository(SharedPreferencesStationStore(app)).all()
        // Rien à lancer : on ne démarre ni ne lie le service pour rien.
        val stationId = BluetoothResume.stationToPlay(address, settings, stations, last)
        if (stationId == null || !hasPermission(app)) return
        val pending = goAsync()
        val future = MediaController.Builder(app, SessionToken(app, ComponentName(app, RadioService::class.java))).buildAsync()
        future.addListener({
            runCatching {
                val controller = future.get()
                startStation(controller, stationId)
                keepBound(controller)
            }
            pending.finish()
        }, MoreExecutors.directExecutor())
    }

    /** Lance la station ; si elle joue déjà (autre déclencheur), on ne touche à rien. Le service complète l'élément avec l'URL du flux. */
    private fun startStation(controller: MediaController, stationId: String) {
        if (controller.playWhenReady && controller.currentMediaItem?.mediaId == stationId) return
        if (controller.currentMediaItem?.mediaId != stationId) {
            controller.setMediaItem(MediaItem.Builder().setMediaId(stationId).build())
        }
        controller.prepare()
        controller.play()
    }

    /** La liaison garde le service en vie tant que la radio joue ; elle est libérée à la pause (ou si rien ne joue). */
    private fun keepBound(controller: MediaController) {
        bound?.release()
        if (!controller.playWhenReady) {
            controller.release()
            bound = null
            return
        }
        bound = controller
        controller.addListener(object : Player.Listener {
            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                if (playWhenReady) return
                controller.release()
                if (bound === controller) bound = null
            }
        })
    }

    private fun connectedAddress(intent: Intent): String? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)?.address
    } else {
        @Suppress("DEPRECATION")
        intent.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE)?.address
    }

    private fun hasPermission(context: Context): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    private companion object {
        /** Liaison conservée tant que la lecture lancée par Bluetooth dure (le processus vit autant que le service). */
        var bound: MediaController? = null
    }
}
