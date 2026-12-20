package fr.korbier.autowebradio

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import fr.korbier.autowebradio.ui.ShortcutActions

/**
 * Lancement par une commande vocale « Mets [station] » (AA-05) ou par un raccourci d'accueil (lecture directe de la
 * station d'origine, message clair si le raccourci n'a plus de sens).
 */
internal fun handleLaunchIntent(context: Context, intent: Intent, repository: StationRepository, playback: PlaybackConnection) {
    voiceSearchQuery(intent)?.let { playback.playFromSearch(it) }
    if (intent.action != StationShortcut.ACTION_PLAY_STATION) return
    when (val launch = StationShortcut.resolve(repository.all(), StationShortcut.stationId(intent))) {
        is ShortcutLaunch.Play -> playback.play(launch.station)
        ShortcutLaunch.Unavailable -> Toast.makeText(context, R.string.shortcut_unavailable, Toast.LENGTH_LONG).show()
    }
}

/** Création du raccourci d'accueil d'une station (confirmée par l'utilisateur dans le lanceur). */
@Composable
internal fun rememberShortcutActions(repository: StationRepository, onChanged: () -> Unit): ShortcutActions {
    val context = LocalContext.current
    return remember {
        ShortcutActions({ station ->
            if (!StationShortcut.isSupported(context) || !StationShortcut.request(context, station)) {
                Toast.makeText(context, R.string.shortcut_unsupported, Toast.LENGTH_LONG).show()
            }
        }, { station ->
            repository.setFavorite(station.id, !station.favorite)
            onChanged()
        })
    }
}
