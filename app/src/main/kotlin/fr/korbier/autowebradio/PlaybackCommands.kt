package fr.korbier.autowebradio

import android.os.Bundle
import androidx.media3.session.SessionCommand

/** Démarre la minuterie d'endormissement ([minutes] > 0, remplace la précédente) ou l'annule (0). */
fun PlaybackConnection.setSleepTimer(minutes: Int) {
    val args = Bundle().apply { putInt(RadioService.EXTRA_SLEEP_MINUTES, minutes) }
    controller?.sendCustomCommand(SessionCommand(RadioService.ACTION_SLEEP_TIMER, Bundle.EMPTY), args)
}

/** Le flux choisi de la station a changé : le service recharge son élément média sans interrompre la lecture. */
fun PlaybackConnection.reloadStation(stationId: String) {
    val args = Bundle().apply { putString(RadioService.EXTRA_STATION_ID, stationId) }
    controller?.sendCustomCommand(SessionCommand(RadioService.ACTION_RELOAD_STATION, Bundle.EMPTY), args)
}
