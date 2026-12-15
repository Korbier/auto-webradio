package fr.korbier.autowebradio.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import fr.korbier.autowebradio.R
import fr.korbier.autowebradio.Station

/** Épinglage d'une station (en tête de liste) et création de son raccourci d'accueil. */
class PinActions(val onSetPinned: (Station, Boolean) -> Unit, val onCreateShortcut: (Station) -> Unit)

/** Ouverte par un appui long sur une ligne : épingler / désépingler, et raccourci d'accueil pour la station épinglée. */
@Composable
internal fun PinDialog(station: Station, actions: PinActions, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(station.name, style = AfficheText.display(24, 1f, -0.03f)) },
        text = {
            Column {
                TextButton(
                    onClick = {
                        actions.onSetPinned(station, !station.pinned)
                        onClose()
                    }
                ) {
                    val label = if (station.pinned) R.string.unpin_station else R.string.pin_station
                    Text(stringResource(label), style = AfficheText.mono(14))
                }
                if (station.pinned) {
                    TextButton(
                        onClick = {
                            actions.onCreateShortcut(station)
                            onClose()
                        }
                    ) { Text(stringResource(R.string.pin_shortcut), style = AfficheText.mono(14)) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.cancel), style = AfficheText.mono(14)) } }
    )
}
