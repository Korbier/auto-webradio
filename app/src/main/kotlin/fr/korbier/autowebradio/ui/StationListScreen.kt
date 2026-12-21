package fr.korbier.autowebradio.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import fr.korbier.autowebradio.ListFilter
import fr.korbier.autowebradio.PlaybackUiState
import fr.korbier.autowebradio.ProbeResult
import fr.korbier.autowebradio.R
import fr.korbier.autowebradio.Station
import fr.korbier.autowebradio.StreamVariant
import fr.korbier.autowebradio.TagFilter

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
    val onAddStation: (name: String, streams: List<StreamVariant>, logoUrl: String?, tags: List<String>) -> Unit,
    val onEditStation: (Station, name: String, streams: List<StreamVariant>, logoUrl: String?, tags: List<String>) -> Unit,
    val onDeleteStation: (Station) -> Unit,
    val onReorder: (List<String>) -> Unit
)

/** Import d'un fichier .m3u (menu +) et export de la liste affichée (barre d'action). */
class FileActions(val onImport: () -> Unit, val onExport: (List<Station>) -> Unit)

/** Ouverture des écrans annexes : réglages et aide. */
class NavActions(val onOpenSettings: () -> Unit, val onOpenHelp: () -> Unit)

/** Actions de l'écran principal, regroupées pour garder des signatures lisibles. */
class StationListActions(
    val playback: PlaybackActions,
    val edit: EditActions,
    val directory: DirectoryActions,
    val shortcut: ShortcutActions,
    val files: FileActions,
    val nav: NavActions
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
fun StationListScreen(
    stations: List<Station>,
    playback: PlaybackUiState,
    actions: StationListActions,
    filter: ListFilter = ListFilter(),
    onFilterChange: (ListFilter) -> Unit = {}
) {
    var overlay by remember { mutableStateOf<ListOverlay?>(null) }
    var editMode by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val current = stations.firstOrNull { it.id == playback.stationId }
    val close = { overlay = null }
    val addAndClose = { name: String, streams: List<StreamVariant>, logoUrl: String?, tags: List<String> ->
        actions.edit.onAddStation(name, streams, logoUrl, tags)
        overlay = null
    }
    BackHandler(enabled = editMode && overlay == null) { editMode = false }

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
            onSave = { name, streams, logoUrl, tags ->
                actions.edit.onEditStation(shown.station, name, streams, logoUrl, tags)
                close()
            }
        )
        else -> {
            ListBody(
                content = ListContent(stations, playback, current, listState),
                filter = filter,
                onFilterChange = onFilterChange,
                actions = actions,
                editing = EditingState(editMode) { editMode = !editMode },
                show = { overlay = it }
            )
            (shown as? ListOverlay.Delete)?.let { DeleteStationDialog(it.station, actions.edit.onDeleteStation, close) }
            (shown as? ListOverlay.Shortcut)?.let {
                ShortcutDialog(it.station, actions.shortcut, { overlay = ListOverlay.Similar(it.station) }, close)
            }
        }
    }
}

/** Ce que la liste affiche : stations, état de lecture, station en cours et position de défilement. */
private class ListContent(val stations: List<Station>, val playback: PlaybackUiState, val current: Station?, val listState: LazyListState)

/** Mode Modifier et sa bascule. */
private class EditingState(val enabled: Boolean, val onToggle: () -> Unit)

@Composable
private fun ListBody(
    content: ListContent,
    filter: ListFilter,
    onFilterChange: (ListFilter) -> Unit,
    actions: StationListActions,
    editing: EditingState,
    show: (ListOverlay) -> Unit
) {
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
                AddMenuActions({ show(ListOverlay.Directory) }, { show(ListOverlay.Add) }, actions.files.onImport),
                actions.nav
            )
            ListHeader(header, headerActions)
            val available = remember(content.stations) { TagFilter.available(content.stations) }
            val selected = filter.effectiveTags(content.stations)
            val visible = remember(content.stations, filter) { filter.visible(content.stations) }
            TagFilterBar(
                TagFilterState(available, selected, filter.favoritesOnly),
                TagFilterActions(
                    onChange = { onFilterChange(filter.copy(tags = it)) },
                    onFavoritesOnly = { onFilterChange(filter.copy(favoritesOnly = it)) },
                    onRandom = {
                        TagFilter.random(visible, content.playback.stationId)?.let(actions.playback.onPlayStation)
                    },
                    onExport = { actions.files.onExport(visible) }
                )
            )
            val callbacks = ListCallbacks(
                actions,
                { show(ListOverlay.Edit(it)) },
                { show(ListOverlay.Delete(it)) },
                { show(ListOverlay.Shortcut(it)) }
            )
            if (content.stations.isEmpty()) {
                EmptyLibrary(headerActions.add)
            } else {
                StationList(visible, content.stations, content.playback, content.listState, editing.enabled, callbacks)
            }
        }
    }
}

/** Compteur et mode de l'en-tête. */
private class HeaderState(val count: Int, val editMode: Boolean)

/** Boutons de l'en-tête. */
private class HeaderActions(val onToggleEdit: () -> Unit, val add: AddMenuActions, val nav: NavActions)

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
            AddMenuButton(actions.add)
            AfficheIconButton(AfficheIcons.Settings, stringResource(R.string.settings_title), actions.nav.onOpenSettings)
            Spacer(Modifier.width(12.dp))
            AfficheIconButton(AfficheIcons.Help, stringResource(R.string.help_open), actions.nav.onOpenHelp)
        }
    }
    Rule(AfficheStroke.strong)
}

/** Actions de la liste : la lecture et les ouvertures du formulaire de modification et de la confirmation de suppression. */
private class ListCallbacks(
    val actions: StationListActions,
    val onEdit: (Station) -> Unit,
    val onDelete: (Station) -> Unit,
    val onShortcut: (Station) -> Unit
)

/** Liste vide (aucune station n'est fournie avec l'appli) : la recherche dans l'annuaire est mise en avant. */
@Composable
private fun EmptyLibrary(add: AddMenuActions) {
    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(text = stringResource(R.string.empty_title), style = AfficheText.display(32), color = Affiche.colors.foreground)
        Text(text = stringResource(R.string.empty_body), style = AfficheText.body(), color = Affiche.colors.foreground)
        AfficheTextButton(stringResource(R.string.empty_search), add.onSearch, Modifier.fillMaxWidth(), filled = true)
        AfficheTextButton(stringResource(R.string.empty_manual), add.onManual, Modifier.fillMaxWidth())
    }
}

@Composable
private fun StationList(
    stations: List<Station>,
    allStations: List<Station>,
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
                    onClick = {
                        // Un second appui sur la radio en cours d'écoute la met en pause.
                        val playbackActions = callbacks.actions.playback
                        if (isCurrent && playback.isPlaying) playbackActions.onTogglePlayPause() else playbackActions.onPlayStation(station)
                    },
                    onLongClick = { callbacks.onShortcut(station) },
                    onEdit = { callbacks.onEdit(station) },
                    onToggleFavorite = { callbacks.actions.shortcut.onToggleFavorite(station) },
                    onDelete = { callbacks.onDelete(station) },
                    dragHandle = reorder.handle(station.id) { visibleOrder ->
                        callbacks.actions.edit.onReorder(TagFilter.mergeOrder(allStations.map(Station::id), visibleOrder))
                    }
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

/** Les accès à l'ajout d'une radio : recherche dans l'annuaire, saisie manuelle et importation d'un fichier .m3u. */
private class AddMenuActions(val onSearch: () -> Unit, val onManual: () -> Unit, val onImport: () -> Unit)

/** Bouton + : un sous-menu réunit les différentes façons d'ajouter une radio. */
@Composable
private fun AddMenuButton(actions: AddMenuActions) {
    var open by remember { mutableStateOf(false) }
    Box {
        val style = AfficheButtonStyle(filled = true)
        AfficheIconButton(AfficheIcons.Add, stringResource(R.string.add_station), { open = true }, style = style)
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            val choose = { action: () -> Unit ->
                open = false
                action()
            }
            DropdownMenuItem(text = { Text(stringResource(R.string.add_menu_search)) }, onClick = { choose(actions.onSearch) })
            DropdownMenuItem(text = { Text(stringResource(R.string.add_menu_manual)) }, onClick = { choose(actions.onManual) })
            DropdownMenuItem(text = { Text(stringResource(R.string.add_menu_import)) }, onClick = { choose(actions.onImport) })
        }
    }
}
