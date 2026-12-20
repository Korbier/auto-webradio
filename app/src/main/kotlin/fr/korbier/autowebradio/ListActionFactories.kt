package fr.korbier.autowebradio

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import fr.korbier.autowebradio.ui.DirectoryActions
import fr.korbier.autowebradio.ui.EditActions
import fr.korbier.autowebradio.ui.PlaybackActions
import kotlinx.coroutines.launch

/** Actions de lecture et de modification de la liste, branchées sur le lecteur et le dépôt des stations. */
internal fun playbackActions(playback: PlaybackConnection, repository: StationRepository, refresh: () -> Unit) = PlaybackActions(
    onPlayStation = playback::play,
    onTogglePlayPause = playback::togglePlayPause,
    onNext = playback::next,
    onPrevious = playback::previous,
    onSleepTimer = playback::setSleepTimer,
    onSelectStream = { station, index ->
        repository.select(station.id, index)
        refresh()
        playback.reloadStation(station.id)
    }
)

@Composable
internal fun editActions(
    playback: PlaybackConnection,
    repository: StationRepository,
    directory: DirectoryActions,
    refresh: () -> Unit
): EditActions {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    return EditActions(
        probeStream = { input -> StreamProbe.probe(input) },
        onAddStation = { name, streams, logoUrl, tags ->
            val added = repository.add(name, streams, logoUrl, tags)
            refresh()
            // Sans tags à l'ajout, l'annuaire est interrogé tout de suite pour cette station (sans attendre le prochain lancement).
            if (!added.infoChecked) scope.launch { if (TagEnrichment.runOne(repository, added, directory.queries.tagsFor)) refresh() }
        },
        onEditStation = { station, name, streams, logoUrl, tags ->
            if (streams != station.streams) playback.stopIfPlaying(station.id)
            repository.update(station.id, name, streams, logoUrl, tags)
            refresh()
        },
        onDeleteStation = { station ->
            playback.stopIfPlaying(station.id)
            repository.remove(station.id)
            StationShortcut.disable(context, listOf(station.id))
            refresh()
        },
        onReorder = { ids ->
            repository.reorder(ids)
            refresh()
        }
    )
}
