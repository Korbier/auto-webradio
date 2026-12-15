package fr.korbier.autowebradio

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import fr.korbier.autowebradio.ui.PinActions

/**
 * Lancement par une commande vocale « Mets [station] » (AA-05) ou par un raccourci d'accueil (lecture directe de la
 * station épinglée, message clair si le raccourci n'a plus de sens).
 */
internal fun handleLaunchIntent(context: Context, intent: Intent, repository: StationRepository, playback: PlaybackConnection) {
    voiceSearchQuery(intent)?.let { playback.playFromSearch(it) }
    if (intent.action != PinnedShortcut.ACTION_PLAY_STATION) return
    when (val launch = PinnedShortcut.resolve(repository.all(), PinnedShortcut.stationId(intent))) {
        is ShortcutLaunch.Play -> playback.play(launch.station)
        ShortcutLaunch.Unavailable -> Toast.makeText(context, R.string.shortcut_unavailable, Toast.LENGTH_LONG).show()
    }
}

/** Épingler / désépingler une station et créer son raccourci ; désépingler désactive le raccourci de l'ancienne station. */
@Composable
internal fun rememberPinActions(repository: StationRepository, refresh: () -> Unit): PinActions {
    val context = LocalContext.current
    return remember(repository) {
        PinActions(
            onSetPinned = { station, pinned ->
                val previous = repository.all().firstOrNull { it.pinned }
                repository.setPinned(station.id, pinned)
                if (pinned) PinnedShortcut.enable(context, station.id)
                if (previous != null && (!pinned || previous.id != station.id)) PinnedShortcut.disable(context, listOf(previous.id))
                refresh()
            },
            onCreateShortcut = { station ->
                if (!PinnedShortcut.isSupported(context) || !PinnedShortcut.request(context, station)) {
                    Toast.makeText(context, R.string.shortcut_unsupported, Toast.LENGTH_LONG).show()
                }
            }
        )
    }
}
