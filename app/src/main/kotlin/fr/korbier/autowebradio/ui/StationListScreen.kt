package fr.korbier.autowebradio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil3.compose.AsyncImage
import fr.korbier.autowebradio.NetworkStatus
import fr.korbier.autowebradio.PlaybackUiState
import fr.korbier.autowebradio.ProbeResult
import fr.korbier.autowebradio.R
import fr.korbier.autowebradio.Station
import fr.korbier.autowebradio.moveItem
import fr.korbier.autowebradio.trackTitle

private val RowHeight = 72.dp
private val LogoSize = 56.dp
private val PlayButtonSize = 56.dp
private val ActionSize = 48.dp

/** Actions de lecture. */
class PlaybackActions(val onPlayStation: (Station) -> Unit, val onTogglePlayPause: () -> Unit, val onNext: () -> Unit)

/** Actions d'ajout, de modification, de suppression et de réorganisation des stations. */
class EditActions(
    val probeStream: suspend (String) -> ProbeResult,
    val onAddStation: (name: String, url: String, logoUrl: String?) -> Unit,
    val onEditStation: (Station, name: String, url: String, logoUrl: String?) -> Unit,
    val onDeleteStation: (Station) -> Unit,
    val onReorder: (List<String>) -> Unit
)

/** Actions d'import / export de la liste. */
class FileActions(val onImport: () -> Unit, val onExport: () -> Unit)

/** Actions de l'écran principal, regroupées pour garder des signatures lisibles. */
class StationListActions(val playback: PlaybackActions, val edit: EditActions, val files: FileActions, val onOpenSettings: () -> Unit)

/** Boîte de dialogue ouverte au-dessus de la liste. */
private sealed interface StationDialog {
    data object Add : StationDialog

    data class Edit(val station: Station) : StationDialog

    data class Delete(val station: Station) : StationDialog
}

/** Écran principal : liste des stations (UI-01) et mini-lecteur persistant en bas (UI-02). */
@Composable
fun StationListScreen(stations: List<Station>, playback: PlaybackUiState, actions: StationListActions) {
    var dialog by remember { mutableStateOf<StationDialog?>(null) }
    val current = stations.firstOrNull { it.id == playback.stationId }

    Scaffold(
        floatingActionButton = {
            val addLabel = stringResource(R.string.add_station)
            FloatingActionButton(
                onClick = { dialog = StationDialog.Add },
                modifier = Modifier.semantics { contentDescription = addLabel }
            ) {
                Text(text = "+", style = MaterialTheme.typography.headlineMedium)
            }
        },
        bottomBar = {
            if (current != null) MiniPlayer(current, playback, actions.playback)
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            ListHeader(actions.files, actions.onOpenSettings)
            StationList(
                stations = stations,
                playback = playback,
                actions = actions,
                onEdit = { dialog = StationDialog.Edit(it) },
                onDelete = { dialog = StationDialog.Delete(it) }
            )
        }
    }
    StationDialogs(dialog, actions.edit) { dialog = null }
}

@Composable
private fun ListHeader(files: FileActions, onOpenSettings: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 8.dp)
    ) {
        Text(
            text = stringResource(R.string.stations_title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = files.onImport) { Text(stringResource(R.string.import_list)) }
        TextButton(onClick = files.onExport) { Text(stringResource(R.string.export_list)) }
        val settingsLabel = stringResource(R.string.settings_title)
        IconButton(onClick = onOpenSettings, modifier = Modifier.semantics { contentDescription = settingsLabel }) {
            Text(text = "⚙", style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun StationDialogs(dialog: StationDialog?, actions: EditActions, onClose: () -> Unit) {
    when (dialog) {
        null -> Unit
        StationDialog.Add -> AddStationDialog(
            probe = actions.probeStream,
            onDismiss = onClose,
            onSave = { name, url, logoUrl ->
                actions.onAddStation(name, url, logoUrl)
                onClose()
            }
        )
        is StationDialog.Edit -> AddStationDialog(
            initial = dialog.station,
            probe = actions.probeStream,
            onDismiss = onClose,
            onSave = { name, url, logoUrl ->
                actions.onEditStation(dialog.station, name, url, logoUrl)
                onClose()
            }
        )
        is StationDialog.Delete -> DeleteStationDialog(
            station = dialog.station,
            onConfirm = {
                actions.onDeleteStation(dialog.station)
                onClose()
            },
            onDismiss = onClose
        )
    }
}

/** État du glisser-déposer : ordre affiché pendant le geste, enregistré seulement au relâchement (ST-07). */
private class ReorderState(private val listState: LazyListState, private val original: List<Station>) {
    var items by mutableStateOf(original)
        private set
    var draggingId by mutableStateOf<String?>(null)
        private set
    var dragOffset by mutableFloatStateOf(0f)
        private set

    fun start(id: String) {
        draggingId = id
        dragOffset = 0f
    }

    fun drag(id: String, deltaY: Float) {
        dragOffset += deltaY
        val visible = listState.layoutInfo.visibleItemsInfo
        val dragged = visible.firstOrNull { it.key == id } ?: return
        val center = dragged.offset + dragged.size / 2f + dragOffset
        val target = visible.firstOrNull { it.key != id && center >= it.offset && center < it.offset + it.size } ?: return
        val from = items.indexOfFirst { it.id == id }
        val to = items.indexOfFirst { it.id == target.key }
        if (from >= 0 && to >= 0) {
            items = moveItem(items, from, to)
            dragOffset -= (target.offset - dragged.offset).toFloat()
        }
    }

    fun end(onReorder: (List<String>) -> Unit) {
        draggingId = null
        dragOffset = 0f
        val ids = items.map { it.id }
        if (ids != original.map { it.id }) onReorder(ids)
    }

    /** Poignée de la ligne [id] : le glissement démarre au toucher, sans appui long. */
    fun handle(id: String, onReorder: (List<String>) -> Unit): Modifier = Modifier.pointerInput(id, this) {
        detectDragGestures(
            onDragStart = { start(id) },
            onDrag = { change, amount ->
                change.consume()
                drag(id, amount.y)
            },
            onDragEnd = { end(onReorder) },
            onDragCancel = { end(onReorder) }
        )
    }
}

@Composable
private fun StationList(
    stations: List<Station>,
    playback: PlaybackUiState,
    actions: StationListActions,
    onEdit: (Station) -> Unit,
    onDelete: (Station) -> Unit
) {
    if (stations.isEmpty()) {
        Text(
            text = stringResource(R.string.stations_empty),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(16.dp)
        )
        return
    }
    val listState = rememberLazyListState()
    val reorder = remember(stations) { ReorderState(listState, stations) }
    LazyColumn(
        state = listState,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        items(reorder.items, key = { it.id }) { station ->
            StationRow(
                station = station,
                isCurrent = station.id == playback.stationId,
                isPlaying = station.id == playback.stationId && playback.isPlaying,
                actions = StationRowActions(
                    onClick = { actions.playback.onPlayStation(station) },
                    onEdit = { onEdit(station) },
                    onDelete = { onDelete(station) },
                    dragHandle = reorder.handle(station.id, actions.edit.onReorder)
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
private fun DeleteStationDialog(station: Station, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.delete_title)) },
        text = { Text(stringResource(R.string.delete_message, station.name)) },
        confirmButton = { TextButton(onClick = onConfirm) { Text(stringResource(R.string.delete_confirm)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

/** Actions d'une ligne : toucher, modifier, supprimer et poignée de glisser-déposer. */
private class StationRowActions(val onClick: () -> Unit, val onEdit: () -> Unit, val onDelete: () -> Unit, val dragHandle: Modifier)

@Composable
private fun StationRow(
    station: Station,
    isCurrent: Boolean,
    isPlaying: Boolean,
    actions: StationRowActions,
    modifier: Modifier = Modifier
) {
    val background = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = RowHeight)
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .clickable(onClick = actions.onClick)
            .padding(8.dp)
    ) {
        StationLogo(station, LogoSize)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(
                text = station.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (isCurrent) {
                Text(
                    text = stringResource(if (isPlaying) R.string.now_playing else R.string.paused),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        RowAction("✎", stringResource(R.string.edit_station), actions.onEdit)
        RowAction("✕", stringResource(R.string.delete_station), actions.onDelete)
        val moveLabel = stringResource(R.string.move_station)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(ActionSize)
                .semantics { contentDescription = moveLabel }
                .then(actions.dragHandle)
        ) {
            Text(text = "≡", style = MaterialTheme.typography.headlineSmall)
        }
    }
}

@Composable
private fun RowAction(symbol: String, label: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(ActionSize).semantics { contentDescription = label }) {
        Text(text = symbol, style = MaterialTheme.typography.titleLarge)
    }
}

/** Logo saisi à la main ; sans logo (ou si le chargement échoue), l'initiale du nom sert de repli. */
@Composable
private fun StationLogo(station: Station, size: Dp) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer)
    ) {
        Text(
            text = station.name.trim().take(1).uppercase(),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSecondaryContainer
        )
        station.logoUrl?.let { url ->
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size)
            )
        }
    }
}

@Composable
private fun MiniPlayer(station: Station, playback: PlaybackUiState, actions: PlaybackActions) {
    val unreachable = playback.network == NetworkStatus.UNREACHABLE
    val subtitle = when {
        unreachable -> stringResource(R.string.stream_unreachable)
        playback.network == NetworkStatus.RECONNECTING -> stringResource(R.string.reconnecting)
        playback.isBuffering -> stringResource(R.string.connecting)
        else -> trackTitle(station.name, playback.mediaTitle) ?: stringResource(R.string.live)
    }
    val actionLabel = stringResource(if (playback.isPlaying) R.string.pause else R.string.play)
    Surface(tonalElevation = 6.dp, color = MaterialTheme.colorScheme.secondaryContainer) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(12.dp)
        ) {
            StationLogo(station, 48.dp)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(
                    text = station.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (unreachable) {
                TextButton(onClick = actions.onNext) { Text(stringResource(R.string.next_station)) }
            }
            FilledIconButton(
                onClick = actions.onTogglePlayPause,
                modifier = Modifier.size(PlayButtonSize).semantics { contentDescription = actionLabel }
            ) {
                Text(text = if (playback.isPlaying) "❚❚" else "▶", style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}
