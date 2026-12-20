package fr.korbier.autowebradio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import fr.korbier.autowebradio.R
import fr.korbier.autowebradio.TagCount

/** Tags existants parmi les stations de la liste et ceux qui sont choisis. */
class TagFilterState(val available: List<TagCount>, val selected: List<String>, val favoritesOnly: Boolean)

/** Actions de la barre : nouvelle sélection, favoris, radio au hasard parmi celles qui restent, et export de la liste affichée. */
class TagFilterActions(
    val onChange: (List<String>) -> Unit,
    val onFavoritesOnly: (Boolean) -> Unit,
    val onRandom: () -> Unit,
    val onExport: () -> Unit
)

/** Barre d'action sous l'en-tête : filtres (tags, favoris) à gauche, radio au hasard au milieu, export à droite. */
@Composable
fun TagFilterBar(state: TagFilterState, actions: TagFilterActions) {
    var picking by remember { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        val count = state.selected.size
        val pickLabel = stringResource(R.string.tags_pick)
        Box {
            AfficheIconButton(
                icon = AfficheIcons.Tag,
                label = if (count > 0) "$pickLabel ($count)" else pickLabel,
                onClick = { picking = true },
                style = AfficheButtonStyle(filled = count > 0)
            )
            if (count > 0) CountBadge(count, Modifier.align(Alignment.BottomEnd))
        }
        AfficheIconButton(
            icon = AfficheIcons.Star,
            label = stringResource(if (state.favoritesOnly) R.string.favorites_filter_off else R.string.favorites_filter_on),
            onClick = { actions.onFavoritesOnly(!state.favoritesOnly) },
            style = AfficheButtonStyle(filled = state.favoritesOnly)
        )
        Spacer(Modifier.weight(1f))
        AfficheIconButton(AfficheIcons.Dice, stringResource(R.string.tags_random), actions.onRandom)
        Spacer(Modifier.weight(1f))
        AfficheIconButton(AfficheIcons.Export, stringResource(R.string.export_list), actions.onExport)
    }
    Rule(AfficheStroke.fine)
    if (picking) TagPickerDialog(state, actions.onChange) { picking = false }
}

/** Pastille du nombre de tags choisis, posée dans le coin du bouton de sélection. */
@Composable
private fun CountBadge(count: Int, modifier: Modifier) {
    val colors = Affiche.colors
    Text(
        text = count.toString(),
        style = AfficheText.label,
        color = colors.background,
        modifier = modifier.background(colors.foreground).padding(horizontal = 6.dp, vertical = 2.dp)
    )
}

/** Choix multiple parmi les tags existants (pas de saisie libre) ; le filtre suit les cases cochées. */
@Composable
private fun TagPickerDialog(state: TagFilterState, onChange: (List<String>) -> Unit, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.tags_pick), style = AfficheText.display(24, 1f, -0.03f)) },
        text = {
            if (state.available.isEmpty()) {
                Text(stringResource(R.string.tags_empty), style = AfficheText.body())
            } else {
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(state.available, key = { it.tag }) { item ->
                        val checked = item.tag in state.selected
                        TagRow(item, checked) { onChange(if (checked) state.selected - item.tag else state.selected + item.tag) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.tags_done), style = AfficheText.mono(14)) } },
        dismissButton = {
            TextButton(onClick = { onChange(emptyList()) }, enabled = state.selected.isNotEmpty()) {
                Text(stringResource(R.string.tags_clear), style = AfficheText.mono(14))
            }
        }
    )
}

@Composable
private fun TagRow(item: TagCount, checked: Boolean, onToggle: () -> Unit) {
    val colors = Affiche.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Checkbox, onClick = onToggle)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(24.dp)
                .background(if (checked) colors.accent else colors.background)
                .border(AfficheStroke.fine, colors.rule)
        ) {
            if (checked) Icon(AfficheIcons.Check, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(16.dp))
        }
        Text(item.tag, style = AfficheText.mono(14), modifier = Modifier.weight(1f))
        Text(item.count.toString(), style = AfficheText.label, color = colors.muted)
    }
}

/** Tags d'une station sur une ligne défilante (écran du lecteur) ; rien si elle n'en a pas. */
@Composable
fun TagsLine(tags: List<String>, modifier: Modifier = Modifier) {
    if (tags.isEmpty()) return
    val colors = Affiche.colors
    Row(modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        tags.forEach { tag ->
            Text(
                text = tag.uppercase(),
                style = AfficheText.label,
                modifier = Modifier.border(AfficheStroke.fine, colors.rule).padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}
