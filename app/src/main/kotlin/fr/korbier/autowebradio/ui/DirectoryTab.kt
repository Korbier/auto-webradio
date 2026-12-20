package fr.korbier.autowebradio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import fr.korbier.autowebradio.ProbeResult
import fr.korbier.autowebradio.R
import fr.korbier.autowebradio.StreamVariant

/** Les deux modes de la recherche d'annuaire. */
enum class DirectoryTab { Name, Style }

/**
 * Recherche d'annuaire à deux onglets (Nom / Style). L'état de chaque onglet (requête, styles, filtres) est conservé
 * quand on bascule de l'un à l'autre.
 */
@Composable
fun DirectoryScreen(
    directory: DirectoryActions,
    probe: suspend (String) -> ProbeResult,
    onSave: (name: String, streams: List<StreamVariant>, logoUrl: String?, tags: List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var tab by rememberSaveable { mutableStateOf(DirectoryTab.Name) }
    val holder = rememberSaveableStateHolder()
    holder.SaveableStateProvider(tab) {
        when (tab) {
            DirectoryTab.Name -> DirectorySearchScreen(directory, probe, onSave, { tab = it }, onDismiss)
            DirectoryTab.Style -> DirectoryExploreScreen(directory, probe, onSave, { tab = it }, onDismiss)
        }
    }
}

/** Onglets Nom / Style affichés en haut des deux modes. */
@Composable
internal fun DirectoryTabs(current: DirectoryTab, onSelect: (DirectoryTab) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth()) {
        TabCell(stringResource(R.string.directory_tab_name), current == DirectoryTab.Name, Modifier.weight(1f)) {
            onSelect(DirectoryTab.Name)
        }
        TabCell(stringResource(R.string.directory_tab_style), current == DirectoryTab.Style, Modifier.weight(1f)) {
            onSelect(DirectoryTab.Style)
        }
    }
}

@Composable
private fun TabCell(text: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = Affiche.colors
    Text(
        text = text.uppercase(),
        style = AfficheText.mono(14),
        color = if (selected) colors.onAccent else colors.foreground,
        modifier = modifier
            .heightIn(min = 52.dp)
            .background(if (selected) colors.accent else colors.background)
            .border(AfficheStroke.rule, colors.rule)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        textAlign = TextAlign.Center
    )
}
