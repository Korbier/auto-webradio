package fr.korbier.autowebradio.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import fr.korbier.autowebradio.DirectoryFilters
import fr.korbier.autowebradio.DirectoryPreview
import fr.korbier.autowebradio.DirectoryStation
import fr.korbier.autowebradio.DirectoryTag
import fr.korbier.autowebradio.DirectoryVariants
import fr.korbier.autowebradio.Lookup
import fr.korbier.autowebradio.ProbeResult
import fr.korbier.autowebradio.R
import fr.korbier.autowebradio.SearchOutcome
import fr.korbier.autowebradio.StreamVariant
import kotlinx.coroutines.delay

/** Nombre maximal de styles combinés : au-delà, il ne reste presque aucune station. */
private const val MAX_SELECTED = 3

/** Nombre de styles proposés à la fois sous le champ de saisie. */
private const val VISIBLE_TAGS = 30

/** Attente après un changement de choix ou de filtre avant d'interroger l'annuaire. */
private const val EXPLORE_DEBOUNCE_MS = 400L

/** Ce que l'utilisateur a choisi : styles retenus (ceux qui sont cochés), texte du champ de style et filtres. */
private class ExploreChoice(val selected: List<String>, val tagText: String, val filters: DirectoryFilters)

/**
 * Exploration de l'annuaire par style : liste des styles par popularité, choix d'un à [MAX_SELECTED] styles, filtres
 * facultatifs de pays et de langue, puis stations qui portent tous les styles choisis, avec écoute d'essai et ajout.
 * L'ajout ouvre le formulaire habituel, pré-rempli ; il est affiché ici pour que le choix survive à un retour arrière.
 */
@Composable
fun DirectoryExploreScreen(
    directory: DirectoryActions,
    probe: suspend (String) -> ProbeResult,
    onSave: (name: String, streams: List<StreamVariant>, logoUrl: String?, tags: List<String>) -> Unit,
    onTab: (DirectoryTab) -> Unit,
    onDismiss: () -> Unit
) {
    var selected by rememberSaveable { mutableStateOf(listOf<String>()) }
    var tagText by rememberSaveable { mutableStateOf("") }
    var country by rememberSaveable { mutableStateOf("") }
    var language by rememberSaveable { mutableStateOf("") }
    var attempt by remember { mutableIntStateOf(0) }
    var tags by remember { mutableStateOf<Lookup<List<DirectoryTag>>?>(null) }
    var ui by remember { mutableStateOf<SearchUi>(SearchUi.Idle) }
    var pending by remember { mutableStateOf<DirectoryStation?>(null) }
    val resultActions = rememberDirectoryResultActions(directory) { station -> pending = station }
    val filters = DirectoryFilters(country, language)

    LaunchedEffect(attempt) {
        tags = null
        tags = directory.queries.tags()
    }
    LaunchedEffect(selected, filters, attempt) {
        if (selected.isEmpty()) {
            ui = SearchUi.Idle
        } else {
            delay(EXPLORE_DEBOUNCE_MS)
            ui = SearchUi.Loading
            ui = SearchUi.Done(directory.queries.searchByTags(selected, filters))
        }
    }
    BackHandler { if (pending != null) pending = null else onDismiss() }

    val chosen = pending
    if (chosen != null) {
        val found = ((ui as? SearchUi.Done)?.outcome as? SearchOutcome.Found)?.stations.orEmpty()
        StationFormScreen(
            probe = probe,
            onDismiss = { pending = null },
            onSave = onSave,
            prefill = DirectoryVariants.draftFor(chosen, found)
        )
    } else {
        ExploreContent(
            choice = ExploreChoice(selected, tagText, filters),
            tags = tags,
            ui = ui,
            actions = ExploreActions(
                onBack = onDismiss,
                onRetry = { attempt++ },
                onTagText = { tagText = it },
                onToggleTag = { tag -> selected = toggled(selected, tag) },
                onFilters = {
                    country = it.country
                    language = it.language
                },
                result = resultActions
            ),
            preview = directory.preview,
            onTab = onTab
        )
    }
}

/** Ajoute [tag] aux styles choisis (dans la limite permise) ou l'en retire. */
private fun toggled(selected: List<String>, tag: String): List<String> = when {
    tag in selected -> selected - tag
    selected.size < MAX_SELECTED -> selected + tag
    else -> selected
}

private class ExploreActions(
    val onBack: () -> Unit,
    val onRetry: () -> Unit,
    val onTagText: (String) -> Unit,
    val onToggleTag: (String) -> Unit,
    val onFilters: (DirectoryFilters) -> Unit,
    val result: (DirectoryStation) -> DirectoryResultActions
)

@Composable
private fun ExploreContent(
    choice: ExploreChoice,
    tags: Lookup<List<DirectoryTag>>?,
    ui: SearchUi,
    actions: ExploreActions,
    preview: DirectoryPreview,
    onTab: (DirectoryTab) -> Unit
) {
    LazyColumn(Modifier.fillMaxSize().background(Affiche.colors.background)) {
        item {
            Column(Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
                AfficheIconButton(AfficheIcons.Back, stringResource(R.string.back), actions.onBack)
                Text(
                    text = stringResource(R.string.directory_title),
                    style = AfficheText.display(54, 0.92f, -0.045f),
                    modifier = Modifier.padding(top = 18.dp, bottom = 12.dp)
                )
                DirectoryTabs(DirectoryTab.Style, onTab, Modifier.padding(bottom = 14.dp))
                TagPicker(choice, tags, actions)
                FiltersFields(choice.filters, actions)
            }
            Rule(AfficheStroke.strong)
        }
        resultItems(ui, choice, actions, preview)
        item {
            SectionLabel(
                text = stringResource(R.string.directory_source),
                color = Affiche.colors.muted,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
            )
        }
    }
}

private fun LazyListScope.resultItems(ui: SearchUi, choice: ExploreChoice, actions: ExploreActions, preview: DirectoryPreview) {
    when (ui) {
        SearchUi.Idle -> item { Notice(R.string.explore_hint) }
        SearchUi.Loading -> item { Loading() }
        is SearchUi.Done -> when (val outcome = ui.outcome) {
            is SearchOutcome.Found -> if (outcome.stations.isEmpty()) {
                item { Notice(R.string.explore_empty, choice.selected.joinToString(" + ")) }
            } else {
                items(outcome.stations, key = { it.uuid }) { station ->
                    val phase = preview.state?.takeIf { it.uuid == station.uuid }?.phase
                    DirectoryResultRow(station, phase, actions.result(station))
                }
            }
            SearchOutcome.Offline -> item { Failure(R.string.directory_offline, actions.onRetry) }
            SearchOutcome.Unavailable -> item { Failure(R.string.directory_unavailable, actions.onRetry) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TagPicker(choice: ExploreChoice, tags: Lookup<List<DirectoryTag>>?, actions: ExploreActions) {
    UnderlinedField(
        label = stringResource(R.string.explore_tag_label),
        value = choice.tagText,
        onChange = { actions.onTagText(it.replace(",", "")) },
        enabled = true,
        keyboardType = KeyboardType.Text
    )
    when (tags) {
        null -> Loading()
        Lookup.Offline -> Failure(R.string.directory_offline, actions.onRetry)
        Lookup.Unavailable -> Failure(R.string.directory_unavailable, actions.onRetry)
        is Lookup.Found -> {
            val shown = visibleTags(tags.value, choice)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 14.dp)
            ) {
                shown.forEach { tag -> TagChip(tag, tag in choice.selected) { actions.onToggleTag(tag) } }
            }
            if (choice.selected.size >= MAX_SELECTED) {
                Notice(R.string.explore_max_tags, MAX_SELECTED)
            }
        }
    }
}

/**
 * Styles affichés : d'abord ceux qui sont choisis, puis le style tapé tel quel s'il n'est pas dans la liste, puis les
 * plus populaires qui contiennent le texte du champ.
 */
private fun visibleTags(all: List<DirectoryTag>, choice: ExploreChoice): List<String> {
    val text = choice.tagText.trim().lowercase()
    val matching = all.map { it.name }.filter { text.isEmpty() || text in it }
    val typed = text.takeIf { it.length >= 2 && matching.none { name -> name == it } }
    return (choice.selected + listOfNotNull(typed) + matching).distinct().take(VISIBLE_TAGS + choice.selected.size)
}

@Composable
private fun TagChip(text: String, checked: Boolean, onToggle: () -> Unit) {
    val colors = Affiche.colors
    Text(
        text = text.uppercase(),
        style = AfficheText.mono(13),
        color = if (checked) colors.onAccent else colors.foreground,
        modifier = Modifier
            .heightIn(min = 40.dp)
            .background(if (checked) colors.accent else colors.background)
            .border(AfficheStroke.rule, colors.rule)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(horizontal = 12.dp, vertical = 8.dp)
    )
}

@Composable
private fun FiltersFields(filters: DirectoryFilters, actions: ExploreActions) {
    Column(Modifier.fillMaxWidth().padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        UnderlinedField(
            label = stringResource(R.string.explore_country_label),
            value = filters.country,
            onChange = { actions.onFilters(filters.copy(country = it)) },
            enabled = true,
            keyboardType = KeyboardType.Text
        )
        UnderlinedField(
            label = stringResource(R.string.explore_language_label),
            value = filters.language,
            onChange = { actions.onFilters(filters.copy(language = it)) },
            enabled = true,
            keyboardType = KeyboardType.Text
        )
    }
}
