package fr.korbier.autowebradio.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import fr.korbier.autowebradio.DirectoryPreview
import fr.korbier.autowebradio.DirectoryStation
import fr.korbier.autowebradio.DirectoryVariants
import fr.korbier.autowebradio.Lookup
import fr.korbier.autowebradio.ProbeResult
import fr.korbier.autowebradio.R
import fr.korbier.autowebradio.SimilarResult
import fr.korbier.autowebradio.Station
import fr.korbier.autowebradio.StreamVariant

/**
 * Radios similaires à une station de la liste : ses styles dans l'annuaire, puis les stations qui en partagent le plus,
 * avec écoute d'essai et ajout (formulaire habituel, pré-rempli). Aucun lien avec les métadonnées ICY du flux.
 */
@Composable
fun DirectorySimilarScreen(
    station: Station,
    directory: DirectoryActions,
    probe: suspend (String) -> ProbeResult,
    onSave: (name: String, streams: List<StreamVariant>, logoUrl: String?, tags: List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var attempt by remember { mutableIntStateOf(0) }
    var reply by remember { mutableStateOf<Lookup<SimilarResult>?>(null) }
    var pending by remember { mutableStateOf<DirectoryStation?>(null) }
    val resultActions = rememberDirectoryResultActions(directory) { chosen -> pending = chosen }

    LaunchedEffect(station.id, attempt) {
        reply = null
        reply = directory.queries.similar(station)
    }
    BackHandler { if (pending != null) pending = null else onDismiss() }

    val chosen = pending
    if (chosen != null) {
        val found = (reply as? Lookup.Found)?.value?.stations.orEmpty()
        StationFormScreen(
            probe = probe,
            onDismiss = { pending = null },
            onSave = onSave,
            prefill = DirectoryVariants.draftFor(chosen, found)
        )
    } else {
        SimilarContent(station, reply, SimilarActions(onDismiss, { attempt++ }, resultActions), directory.preview)
    }
}

private class SimilarActions(val onBack: () -> Unit, val onRetry: () -> Unit, val result: (DirectoryStation) -> DirectoryResultActions)

@Composable
private fun SimilarContent(station: Station, reply: Lookup<SimilarResult>?, actions: SimilarActions, preview: DirectoryPreview) {
    LazyColumn(Modifier.fillMaxSize().background(Affiche.colors.background)) {
        item {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                AfficheIconButton(AfficheIcons.Back, stringResource(R.string.back), actions.onBack)
                Text(
                    text = stringResource(R.string.similar_title),
                    style = AfficheText.display(48, 0.92f, -0.045f),
                    modifier = Modifier.padding(top = 18.dp, bottom = 8.dp)
                )
                Text(text = station.name, style = AfficheText.display(24, 1f, -0.03f))
                val tags = (reply as? Lookup.Found)?.value?.tags.orEmpty()
                if (tags.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.similar_styles, tags.joinToString(" · ")),
                        style = AfficheText.mono(13),
                        color = Affiche.colors.muted,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
            Rule(AfficheStroke.strong)
        }
        similarItems(station, reply, actions, preview)
        item {
            SectionLabel(
                text = stringResource(R.string.directory_source),
                color = Affiche.colors.muted,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
            )
        }
    }
}

private fun LazyListScope.similarItems(
    station: Station,
    reply: Lookup<SimilarResult>?,
    actions: SimilarActions,
    preview: DirectoryPreview
) {
    when (reply) {
        null -> item { Loading() }
        Lookup.Offline -> item { Failure(R.string.directory_offline, actions.onRetry) }
        Lookup.Unavailable -> item { Failure(R.string.directory_unavailable, actions.onRetry) }
        is Lookup.Found -> when {
            reply.value.tags.isEmpty() -> item { Notice(R.string.similar_no_styles, station.name) }
            reply.value.stations.isEmpty() -> item { Notice(R.string.similar_empty, station.name) }
            else -> items(reply.value.stations, key = { it.uuid }) { similar ->
                val phase = preview.state?.takeIf { it.uuid == similar.uuid }?.phase
                DirectoryResultRow(similar, phase, actions.result(similar))
            }
        }
    }
}
