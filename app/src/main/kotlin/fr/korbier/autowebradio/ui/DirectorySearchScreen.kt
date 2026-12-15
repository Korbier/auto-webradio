package fr.korbier.autowebradio.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import fr.korbier.autowebradio.DirectoryPreview
import fr.korbier.autowebradio.DirectoryStation
import fr.korbier.autowebradio.DirectoryVariants
import fr.korbier.autowebradio.ProbeResult
import fr.korbier.autowebradio.R
import fr.korbier.autowebradio.SearchOutcome
import fr.korbier.autowebradio.StreamVariant
import fr.korbier.autowebradio.searchQueries
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/** État de la recherche affiché sous le champ. */
private sealed interface SearchUi {
    data object Idle : SearchUi

    data object Loading : SearchUi

    data class Done(val outcome: SearchOutcome) : SearchUi
}

/**
 * Recherche d'une station par son nom dans l'annuaire Radio Browser (ST-10). « Ajouter » ouvre le formulaire
 * habituel, pré-rempli, dont le test de lecture est relancé : rien n'est enregistré sans flux vérifié.
 * Le formulaire est affiché par cet écran pour que la recherche (texte, résultats) survive à un retour arrière.
 */
@Composable
fun DirectorySearchScreen(
    directory: DirectoryActions,
    probe: suspend (String) -> ProbeResult,
    onSave: (name: String, streams: List<StreamVariant>, logoUrl: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    var attempt by remember { mutableIntStateOf(0) }
    var ui by remember { mutableStateOf<SearchUi>(SearchUi.Idle) }
    var pending by remember { mutableStateOf<DirectoryStation?>(null) }
    val counted = remember { mutableSetOf<String>() }
    val scope = rememberCoroutineScope()
    val countClick = { station: DirectoryStation ->
        if (counted.add(station.uuid)) scope.launch { directory.countClick(station.uuid) }
        Unit
    }

    LaunchedEffect(attempt) {
        snapshotFlow { query }.searchQueries().collectLatest { text ->
            if (text.isEmpty()) {
                ui = SearchUi.Idle
            } else {
                ui = SearchUi.Loading
                ui = SearchUi.Done(directory.search(text))
            }
        }
    }
    DisposableEffect(Unit) { onDispose { directory.preview.stop() } }
    BackHandler { if (pending != null) pending = null else onDismiss() }

    val chosen = pending
    val found = ((ui as? SearchUi.Done)?.outcome as? SearchOutcome.Found)?.stations.orEmpty()
    if (chosen != null) {
        StationFormScreen(
            probe = probe,
            onDismiss = { pending = null },
            onSave = onSave,
            prefill = DirectoryVariants.draftFor(chosen, found)
        )
    } else {
        SearchContent(
            query = query,
            onQueryChange = { query = it },
            ui = ui,
            actions = SearchContentActions(
                onBack = onDismiss,
                onRetry = { attempt++ },
                result = { station ->
                    DirectoryResultActions(
                        onTogglePreview = { togglePreview(directory, station, countClick) },
                        onAdd = {
                            directory.preview.stop()
                            countClick(station)
                            pending = station
                        }
                    )
                }
            ),
            preview = directory.preview
        )
    }
}

private fun togglePreview(directory: DirectoryActions, station: DirectoryStation, countClick: (DirectoryStation) -> Unit) {
    if (directory.preview.state?.uuid == station.uuid) {
        directory.preview.stop()
    } else {
        directory.onPausePlayback()
        directory.preview.start(station.uuid, station.streamUrl)
        countClick(station)
    }
}

private class SearchContentActions(
    val onBack: () -> Unit,
    val onRetry: () -> Unit,
    val result: (DirectoryStation) -> DirectoryResultActions
)

@Composable
private fun SearchContent(
    query: String,
    onQueryChange: (String) -> Unit,
    ui: SearchUi,
    actions: SearchContentActions,
    preview: DirectoryPreview
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Column(Modifier.fillMaxSize().background(Affiche.colors.background)) {
        Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AfficheIconButton(AfficheIcons.Back, stringResource(R.string.back), actions.onBack)
            }
            Text(
                text = stringResource(R.string.directory_title),
                style = AfficheText.display(54, 0.92f, -0.045f),
                modifier = Modifier.padding(top = 18.dp, bottom = 12.dp)
            )
            UnderlinedField(
                label = stringResource(R.string.directory_query_label),
                value = query,
                onChange = onQueryChange,
                enabled = true,
                keyboardType = KeyboardType.Text,
                modifier = Modifier.focusRequester(focus)
            )
        }
        Column(Modifier.weight(1f)) {
            when (ui) {
                SearchUi.Idle -> Notice(R.string.directory_hint)
                SearchUi.Loading -> Loading()
                is SearchUi.Done -> Outcome(ui.outcome, query.trim(), actions, preview)
            }
        }
        SectionLabel(
            text = stringResource(R.string.directory_source),
            color = Affiche.colors.muted,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
        )
    }
}

@Composable
private fun Outcome(outcome: SearchOutcome, query: String, actions: SearchContentActions, preview: DirectoryPreview) {
    when (outcome) {
        is SearchOutcome.Found -> if (outcome.stations.isEmpty()) {
            Notice(R.string.directory_empty, query)
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                items(outcome.stations, key = { it.uuid }) { station ->
                    val phase = preview.state?.takeIf { it.uuid == station.uuid }?.phase
                    DirectoryResultRow(station, phase, actions.result(station))
                }
            }
        }
        SearchOutcome.Offline -> Failure(R.string.directory_offline, actions.onRetry)
        SearchOutcome.Unavailable -> Failure(R.string.directory_unavailable, actions.onRetry)
    }
}

@Composable
private fun Notice(messageRes: Int, vararg args: Any) {
    Text(
        text = stringResource(messageRes, *args),
        style = AfficheText.mono(13),
        color = Affiche.colors.muted,
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
    )
}

@Composable
private fun Loading() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        EqualizerBars(active = true, color = Affiche.colors.foreground, modifier = Modifier.height(22.dp))
        Text(stringResource(R.string.directory_loading), style = AfficheText.mono(13), modifier = Modifier.padding(start = 12.dp))
    }
}

@Composable
private fun Failure(messageRes: Int, onRetry: () -> Unit) {
    val colors = Affiche.colors
    Column(Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            StatusBadge(AfficheIcons.Warning, colors.error, colors.background)
            Text(
                text = stringResource(messageRes),
                style = AfficheText.mono(13),
                color = colors.error,
                modifier = Modifier.padding(start = 12.dp)
            )
        }
        AfficheTextButton(
            text = stringResource(R.string.directory_retry),
            onClick = onRetry,
            modifier = Modifier.padding(top = 16.dp).fillMaxWidth().height(56.dp)
        )
    }
}
