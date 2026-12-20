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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import fr.korbier.autowebradio.StationGroups
import fr.korbier.autowebradio.StreamVariant
import kotlinx.coroutines.launch

/** Actions de lecture. */
class PlaybackActions(
    val onPlayStation: (Station) -> Unit,
    val onTogglePlayPause: () -> Unit,
    val onNext: () -> Unit,
    val onPrevious: () -> Unit,
    /** Minuterie d'endormissement : durée en minutes, 0 pour l'annuler. */
    val onSleepTimer: (Int) -> Unit,
    /** Choisit le flux (qualité) de la station : indice dans [Station.streams]. */
    val onSelectStream: (Station, Int) -> Unit
)

/** Actions d'ajout, de modification, de suppression et de réorganisation des stations. */
class EditActions(
    val probeStream: suspend (String) -> ProbeResult,
    val onAddStation: (name: String, streams: List<StreamVariant>, logoUrl: String?, group: String) -> Unit,
    val onEditStation: (Station, name: String, streams: List<StreamVariant>, logoUrl: String?, group: String) -> Unit,
    val onDeleteStation: (Station) -> Unit,
    val onReorder: (List<String>) -> Unit
)

/** Actions d'import / export de la liste (proposées dans les réglages). */
class FileActions(val onImport: () -> Unit, val onExport: () -> Unit)

/** Groupe affiché à l'ouverture (le dernier vu) et mémorisation du groupe affiché. */
class GroupActions(val last: String, val onViewed: (String) -> Unit)

/** Actions de l'écran principal, regroupées pour garder des signatures lisibles. */
class StationListActions(
    val playback: PlaybackActions,
    val edit: EditActions,
    val directory: DirectoryActions,
    val shortcut: ShortcutActions,
    val groups: GroupActions,
    val onOpenSettings: () -> Unit
)

/** Ce qui recouvre la liste : le lecteur, le formulaire d'ajout / de modification ou la confirmation de suppression. */
private sealed interface ListOverlay {
    data object Player : ListOverlay

    data object Add : ListOverlay

    data object Directory : ListOverlay

    data class Similar(val station: Station) : ListOverlay

    data class Edit(val station: Station) : ListOverlay

    data class Delete(val station: Station) : ListOverlay

    data class Shortcut(val station: Station) : ListOverlay
}

/** Écran principal : liste des stations (UI-01), mini-lecteur persistant (UI-02) et mode Modifier. */
@Composable
fun StationListScreen(stations: List<Station>, playback: PlaybackUiState, actions: StationListActions) {
    var overlay by remember { mutableStateOf<ListOverlay?>(null) }
    var editMode by remember { mutableStateOf(false) }
    val current = stations.firstOrNull { it.id == playback.stationId }
    val navigation = rememberGroupNavigation(stations, actions.groups)
    val close = { overlay = null }
    val addAndClose = { name: String, streams: List<StreamVariant>, logoUrl: String?, group: String ->
        actions.edit.onAddStation(name, streams, logoUrl, group)
        overlay = null
    }
    BackHandler(enabled = editMode && overlay == null) { editMode = false }

    CompositionLocalProvider(LocalGroupChoices provides navigation.choices) {
        when (val shown = overlay) {
            ListOverlay.Player -> if (current != null) PlayerScreen(current, playback, actions.playback, close) else close()
            ListOverlay.Add -> StationFormScreen(probe = actions.edit.probeStream, onDismiss = close, onSave = addAndClose)
            ListOverlay.Directory -> DirectoryScreen(
                directory = actions.directory,
                probe = actions.edit.probeStream,
                onSave = addAndClose,
                onDismiss = close
            )
            is ListOverlay.Similar -> DirectorySimilarScreen(
                station = shown.station,
                directory = actions.directory,
                probe = actions.edit.probeStream,
                onSave = addAndClose,
                onDismiss = close
            )
            is ListOverlay.Edit -> StationFormScreen(
                initial = shown.station,
                probe = actions.edit.probeStream,
                onDismiss = close,
                onSave = { name, streams, logoUrl, group ->
                    actions.edit.onEditStation(shown.station, name, streams, logoUrl, group)
                    close()
                }
            )
            else -> ListWithDialogs(
                content = ListContent(stations, playback, current, navigation),
                actions = actions,
                editing = EditingState(editMode) { editMode = !editMode },
                overlay = OverlayState(shown) { overlay = it }
            )
        }
    }
}

/** Ce qui recouvre la liste, et comment le changer. */
private class OverlayState(val shown: ListOverlay?, val set: (ListOverlay?) -> Unit)

/** La liste, et par-dessus les boîtes de dialogue (suppression, raccourci). */
@Composable
private fun ListWithDialogs(content: ListContent, actions: StationListActions, editing: EditingState, overlay: OverlayState) {
    val close = { overlay.set(null) }
    ListBody(content, actions, editing) { overlay.set(it) }
    (overlay.shown as? ListOverlay.Delete)?.let { DeleteStationDialog(it.station, actions.edit.onDeleteStation, close) }
    (overlay.shown as? ListOverlay.Shortcut)?.let {
        ShortcutDialog(it.station, actions.shortcut, { overlay.set(ListOverlay.Similar(it.station)) }, close)
    }
}

/** Ce que la liste affiche : stations, état de lecture, station en cours et navigation entre les groupes. */
private class ListContent(
    val stations: List<Station>,
    val playback: PlaybackUiState,
    val current: Station?,
    val navigation: GroupNavigation
)

/** Mode Modifier et sa bascule. */
private class EditingState(val enabled: Boolean, val onToggle: () -> Unit)

@Composable
private fun ListBody(content: ListContent, actions: StationListActions, editing: EditingState, show: (ListOverlay) -> Unit) {
    Scaffold(
        containerColor = Affiche.colors.background,
        bottomBar = {
            if (content.current != null) MiniPlayer(content.current, content.playback, actions.playback) { show(ListOverlay.Player) }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            val header = HeaderState(content.stations.size, editing.enabled)
            val headerActions = HeaderActions(
                editing.onToggle,
                { show(ListOverlay.Add) },
                { show(ListOverlay.Directory) },
                actions.onOpenSettings
            )
            ListHeader(header, headerActions)
            val callbacks = ListCallbacks(
                actions,
                { show(ListOverlay.Edit(it)) },
                { show(ListOverlay.Delete(it)) },
                { show(ListOverlay.Shortcut(it)) }
            )
            StationPages(content, editing.enabled, callbacks)
        }
    }
}

/** Une page par groupe, qu'on balaie de gauche à droite ; sans groupe, la liste seule. */
@Composable
private fun StationPages(content: ListContent, editMode: Boolean, callbacks: ListCallbacks) {
    val navigation = content.navigation
    val reorder = { ids: List<String> -> callbacks.actions.edit.onReorder(StationGroups.reorderedIds(content.stations, ids)) }
    if (!navigation.grouped) {
        StationList(content.stations, content.playback, navigation.listState(""), editMode, callbacks, reorder)
        return
    }
    val scope = rememberCoroutineScope()
    val random = {
        val inGroup = StationGroups.inGroup(content.stations, navigation.currentGroup)
        StationGroups.random(inGroup, content.playback.stationId)?.let(callbacks.actions.playback.onPlayStation)
        Unit
    }
    GroupStrip(navigation.pages, navigation.pager.currentPage, { scope.launch { navigation.pager.animateScrollToPage(it) } }, random)
    HorizontalPager(state = navigation.pager, key = { navigation.pages.getOrElse(it) { "" } }, modifier = Modifier.fillMaxSize()) { page ->
        val group = navigation.pages.getOrElse(page) { "" }
        val stations = StationGroups.inGroup(content.stations, group)
        StationList(stations, content.playback, navigation.listState(group), editMode, callbacks, reorder)
    }
}

/** Compteur et mode de l'en-tête. */
private class HeaderState(val count: Int, val editMode: Boolean)

/** Boutons de l'en-tête. */
private class HeaderActions(val onToggleEdit: () -> Unit, val onAdd: () -> Unit, val onSearch: () -> Unit, val onOpenSettings: () -> Unit)

@Composable
private fun ListHeader(state: HeaderState, actions: HeaderActions) {
    val colors = Affiche.colors
    val resources = LocalResources.current
    Column(Modifier.padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 14.dp)) {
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
                onClick = actions.onToggleEdit,
                style = AfficheButtonStyle(filled = state.editMode)
            )
            AfficheIconButton(AfficheIcons.Search, stringResource(R.string.directory_open), actions.onSearch)
            val addStyle = AfficheButtonStyle(filled = true)
            AfficheIconButton(AfficheIcons.Add, stringResource(R.string.add_station), actions.onAdd, style = addStyle)
            AfficheIconButton(AfficheIcons.Settings, stringResource(R.string.settings_title), actions.onOpenSettings)
        }
    }
    Rule(5.dp)
}

/** Actions de la liste : la lecture et les ouvertures du formulaire de modification et de la confirmation de suppression. */
private class ListCallbacks(
    val actions: StationListActions,
    val onEdit: (Station) -> Unit,
    val onDelete: (Station) -> Unit,
    val onShortcut: (Station) -> Unit
)

@Composable
private fun StationList(
    stations: List<Station>,
    playback: PlaybackUiState,
    listState: LazyListState,
    editMode: Boolean,
    callbacks: ListCallbacks,
    onReorder: (List<String>) -> Unit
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
                    onLongClick = { callbacks.onShortcut(station) },
                    onEdit = { callbacks.onEdit(station) },
                    onDelete = { callbacks.onDelete(station) },
                    dragHandle = reorder.handle(station.id, onReorder)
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
