package fr.korbier.autowebradio.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import fr.korbier.autowebradio.R
import fr.korbier.autowebradio.Station

/** Actions de l'appui long : création du raccourci d'écran d'accueil d'une station ; mise en favori ou retrait (étoile du mode Modifier). */
class ShortcutActions(val onCreateShortcut: (Station) -> Unit, val onToggleFavorite: (Station) -> Unit)

/** Ouverte par un appui long sur une ligne : propose un raccourci d'écran d'accueil ou des radios similaires. */
@Composable
internal fun ShortcutDialog(station: Station, actions: ShortcutActions, onSimilar: () -> Unit, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(station.name, style = AfficheText.display(24, 1f, -0.03f)) },
        text = {
            Column {
                TextButton(
                    onClick = {
                        actions.onCreateShortcut(station)
                        onClose()
                    }
                ) { Text(stringResource(R.string.create_shortcut), style = AfficheText.mono(14)) }
                TextButton(onClick = onSimilar) { Text(stringResource(R.string.similar_open), style = AfficheText.mono(14)) }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.cancel), style = AfficheText.mono(14)) } }
    )
}
