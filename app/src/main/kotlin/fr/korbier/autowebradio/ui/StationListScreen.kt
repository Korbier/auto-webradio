package fr.korbier.autowebradio.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import fr.korbier.autowebradio.PlaybackUiState
import fr.korbier.autowebradio.ProbeResult
import fr.korbier.autowebradio.R
import fr.korbier.autowebradio.Station
import fr.korbier.autowebradio.trackTitle

private val RowHeight = 72.dp
private val LogoSize = 56.dp
private val PlayButtonSize = 56.dp

/** Écran principal : liste des stations (UI-01) et mini-lecteur persistant en bas (UI-02). */
@Composable
fun StationListScreen(
    stations: List<Station>,
    playback: PlaybackUiState,
    onPlayStation: (Station) -> Unit,
    onTogglePlayPause: () -> Unit,
    onDeleteStation: (Station) -> Unit,
    probeStream: suspend (String) -> ProbeResult,
    onAddStation: (name: String, url: String, logoUrl: String?) -> Unit
) {
    var stationToDelete by remember { mutableStateOf<Station?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    val current = stations.firstOrNull { it.id == playback.stationId }

    Scaffold(
        floatingActionButton = {
            val addLabel = stringResource(R.string.add_station)
            FloatingActionButton(
                onClick = { showAddDialog = true },
                modifier = Modifier.semantics { contentDescription = addLabel }
            ) {
                Text(text = "+", style = MaterialTheme.typography.headlineMedium)
            }
        },
        bottomBar = {
            if (current != null) MiniPlayer(current, playback, onTogglePlayPause)
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Text(
                text = stringResource(R.string.stations_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
            )
            StationList(stations, playback, onPlayStation, onLongClick = { stationToDelete = it })
        }
    }

    if (showAddDialog) {
        AddStationDialog(
            probe = probeStream,
            onDismiss = { showAddDialog = false },
            onSave = { name, url, logoUrl ->
                onAddStation(name, url, logoUrl)
                showAddDialog = false
            }
        )
    }

    stationToDelete?.let { station ->
        DeleteStationDialog(
            station = station,
            onConfirm = {
                onDeleteStation(station)
                stationToDelete = null
            },
            onDismiss = { stationToDelete = null }
        )
    }
}

@Composable
private fun StationList(
    stations: List<Station>,
    playback: PlaybackUiState,
    onPlayStation: (Station) -> Unit,
    onLongClick: (Station) -> Unit
) {
    if (stations.isEmpty()) {
        Text(
            text = stringResource(R.string.stations_empty),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(16.dp)
        )
    } else {
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            items(stations, key = { it.id }) { station ->
                StationRow(
                    station = station,
                    isCurrent = station.id == playback.stationId,
                    isPlaying = station.id == playback.stationId && playback.isPlaying,
                    onClick = { onPlayStation(station) },
                    onLongClick = { onLongClick(station) }
                )
            }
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun StationRow(station: Station, isCurrent: Boolean, isPlaying: Boolean, onClick: () -> Unit, onLongClick: () -> Unit) {
    val background = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = RowHeight)
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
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
private fun MiniPlayer(station: Station, playback: PlaybackUiState, onTogglePlayPause: () -> Unit) {
    val subtitle = when {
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
            FilledIconButton(
                onClick = onTogglePlayPause,
                modifier = Modifier.size(PlayButtonSize).semantics { contentDescription = actionLabel }
            ) {
                Text(text = if (playback.isPlaying) "❚❚" else "▶", style = MaterialTheme.typography.titleLarge)
            }
        }
    }
}
