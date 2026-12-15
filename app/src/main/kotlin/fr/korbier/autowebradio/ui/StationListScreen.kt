package fr.korbier.autowebradio.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import fr.korbier.autowebradio.PlaybackUiState
import fr.korbier.autowebradio.ProbeResult
import fr.korbier.autowebradio.R
import fr.korbier.autowebradio.Station

/** Actions de lecture. */
class PlaybackActions(
    val onPlayStation: (Station) -> Unit,
    val onTogglePlayPause: () -> Unit,
    val onNext: () -> Unit,
    val onPrevious: () -> Unit
)

/** Actions d'ajout, de modification, de suppression et de réorganisation des stations. */
class EditActions(
    val probeStream: suspend (String) -> ProbeResult,
    val onAddStation: (name: String, url: String, logoUrl: String?) -> Unit,
    val onEditStation: (Station, name: String, url: String, logoUrl: String?) -> Unit,
    val onDeleteStation: (Station) -> Unit,
    val onReorder: (List<String>) -> Unit
)

/** Actions d'import / export de la liste (proposées dans les réglages). */
class FileActions(val onImport: () -> Unit, val onExport: () -> Unit)

/** Actions de l'écran principal, regroupées pour garder des signatures lisibles. */
class StationListActions(val playback: PlaybackActions, val edit: EditActions, val onOpenSettings: () -> Unit)

/** Ce qui recouvre la liste : le lecteur, le formulaire d'ajout / de modification ou la confirmation de suppression. */
private sealed interface ListOverlay {
    data object Player : ListOverlay

    data object Add : ListOverlay

    data class Edit(val station: Station) : ListOverlay

    data class Delete(val station: Station) : ListOverlay
}

/** Écran principal : liste des stations (UI-01), mini-lecteur persistant (UI-02) et mode Modifier. */
@Composable
fun StationListScreen(stations: List<Station>, playback: PlaybackUiState, actions: StationListActions) {
    var overlay by remember { mutableStateOf<ListOverlay?>(null) }
    var editMode by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val current = stations.firstOrNull { it.id == playback.stationId }
    val close = { overlay = null }
    BackHandler(enabled = editMode && overlay == null) { editMode = false }

    when (val shown = overlay) {
        ListOverlay.Player -> if (current != null) PlayerScreen(current, playback, actions.playback, close) else close()
        ListOverlay.Add -> StationFormScreen(
            probe = actions.edit.probeStream,
            onDismiss = close,
            onSave = { name, url, logoUrl ->
                actions.edit.onAddStation(name, url, logoUrl)
                close()
            }
        )
        is ListOverlay.Edit -> StationFormScreen(
            initial = shown.station,
            probe = actions.edit.probeStream,
            onDismiss = close,
            onSave = { name, url, logoUrl ->
                actions.edit.onEditStation(shown.station, name, url, logoUrl)
                close()
            }
        )
        else -> {
            Scaffold(
                containerColor = Affiche.colors.background,
                bottomBar = { if (current != null) MiniPlayer(current, playback, actions.playback) { overlay = ListOverlay.Player } }
            ) { padding ->
                Column(Modifier.fillMaxSize().padding(padding)) {
                    val header = HeaderState(stations.size, editMode)
                    ListHeader(header, { editMode = !editMode }, { overlay = ListOverlay.Add }, actions.onOpenSettings)
                    StationList(
                        stations,
                        playback,
                        listState,
                        editMode,
                        ListCallbacks(actions, { overlay = ListOverlay.Edit(it) }, {
                            overlay =
                                ListOverlay.Delete(it)
                        })
                    )
                }
            }
            (shown as? ListOverlay.Delete)?.let { DeleteStationDialog(it.station, actions.edit.onDeleteStation, close) }
        }
    }
}

/** Compteur et mode de l'en-tête. */
private class HeaderState(val count: Int, val editMode: Boolean)

@Composable
private fun ListHeader(state: HeaderState, onToggleEdit: () -> Unit, onAdd: () -> Unit, onOpenSettings: () -> Unit) {
    val colors = Affiche.colors
    val resources = LocalResources.current
    Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = resources.getQuantityString(R.plurals.stations_count, state.count, state.count).uppercase(),
                style = AfficheText.label,
                color = colors.muted,
                modifier = Modifier.weight(1f)
            )
            AfficheIconButton(
                icon = if (state.editMode) AfficheIcons.Check else AfficheIcons.Edit,
                label = stringResource(if (state.editMode) R.string.edit_mode_done else R.string.edit_mode_enter),
                onClick = onToggleEdit,
                style = AfficheButtonStyle(filled = state.editMode)
            )
            AfficheIconButton(AfficheIcons.Add, stringResource(R.string.add_station), onAdd, style = AfficheButtonStyle(filled = true))
            AfficheIconButton(AfficheIcons.Settings, stringResource(R.string.settings_title), onOpenSettings)
        }
        Text(
            text = stringResource(R.string.stations_title),
            style = AfficheText.display(68, 0.9f, -0.05f),
            modifier = Modifier.padding(top = 10.dp, bottom = 16.dp)
        )
    }
    Rule(5.dp)
}

/** Actions de la liste : la lecture et les ouvertures du formulaire de modification et de la confirmation de suppression. */
private class ListCallbacks(val actions: StationListActions, val onEdit: (Station) -> Unit, val onDelete: (Station) -> Unit)

@Composable
private fun StationList(
    stations: List<Station>,
    playback: PlaybackUiState,
    listState: LazyListState,
    editMode: Boolean,
    callbacks: ListCallbacks
) {
    if (stations.isEmpty()) {
        Text(
            text = stringResource(R.string.stations_empty),
            style = AfficheText.body(),
            modifier = Modifier.padding(18.dp)
        )
        return
    }
    val reorder = remember(stations) { ReorderState(listState, stations) }
    LazyColumn(state = listState, modifier = Modifier.fillMaxWidth()) {
        items(reorder.items, key = { it.id }) { station ->
            val isCurrent = station.id == playback.stationId
            StationRow(
                state = StationRowState(station, reorder.items.indexOf(station) + 1, isCurrent, isCurrent && playback.isPlaying, editMode),
                actions = StationRowActions(
                    onClick = { callbacks.actions.playback.onPlayStation(station) },
                    onEdit = { callbacks.onEdit(station) },
                    onDelete = { callbacks.onDelete(station) },
                    dragHandle = reorder.handle(station.id, callbacks.actions.edit.onReorder)
                ),
                modifier = if (station.id == reorder.draggingId) {
                    Modifier.zIndex(1f).graphicsLayer { translationY = reorder.dragOffset }
                } else {
                    Modifier
                }
            )
        }
    }
}

@Composable
private fun DeleteStationDialog(station: Station, onDelete: (Station) -> Unit, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.delete_title), style = AfficheText.display(24, 1f, -0.03f)) },
        text = { Text(stringResource(R.string.delete_message, station.name), style = AfficheText.body()) },
        confirmButton = {
            TextButton(
                onClick = {
                    onDelete(station)
                    onClose()
                }
            ) { Text(stringResource(R.string.delete_confirm), style = AfficheText.mono(14)) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.cancel), style = AfficheText.mono(14)) } }
    )
}
