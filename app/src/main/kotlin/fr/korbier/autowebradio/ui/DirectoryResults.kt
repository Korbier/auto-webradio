package fr.korbier.autowebradio.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import fr.korbier.autowebradio.DirectoryStation
import kotlinx.coroutines.launch

/**
 * Actions des lignes de résultats de l'annuaire, communes à tous les écrans qui en affichent : l'écoute d'essai (qui met la
 * radio en pause) et l'ajout ([onAdd], après arrêt de l'essai). Chaque station n'est comptabilisée qu'une fois auprès de
 * l'annuaire. L'essai est arrêté quand l'écran disparaît.
 */
@Composable
internal fun rememberDirectoryResultActions(
    directory: DirectoryActions,
    onAdd: (DirectoryStation) -> Unit
): (DirectoryStation) -> DirectoryResultActions {
    val counted = remember { mutableSetOf<String>() }
    val scope = rememberCoroutineScope()
    DisposableEffect(Unit) { onDispose { directory.preview.stop() } }
    return { station ->
        val countClick = {
            if (counted.add(station.uuid)) scope.launch { directory.countClick(station.uuid) }
            Unit
        }
        DirectoryResultActions(
            onTogglePreview = {
                if (directory.preview.state?.uuid == station.uuid) {
                    directory.preview.stop()
                } else {
                    directory.onPausePlayback()
                    directory.preview.start(station.uuid, station.streamUrl)
                    countClick()
                }
            },
            onAdd = {
                directory.preview.stop()
                countClick()
                onAdd(station)
            }
        )
    }
}
