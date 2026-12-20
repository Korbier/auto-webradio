package fr.korbier.autowebradio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import fr.korbier.autowebradio.R

/** Nom affiché d'une page : « Autres » pour les stations sans groupe. */
@Composable
internal fun groupLabel(group: String): String = group.ifEmpty { stringResource(R.string.group_none) }

/** Bandeau des groupes (le balayage de la liste change de groupe, un toucher aussi) et bouton « au hasard ». */
@Composable
internal fun GroupStrip(pages: List<String>, selected: Int, onSelect: (Int) -> Unit, onRandom: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 18.dp, end = 8.dp, top = 10.dp, bottom = 10.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState())
        ) {
            pages.forEachIndexed { index, group -> GroupChip(groupLabel(group), index == selected) { onSelect(index) } }
        }
        AfficheIconButton(AfficheIcons.Random, stringResource(R.string.group_random), onRandom)
    }
    Rule(3.dp)
}

@Composable
internal fun GroupChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = Affiche.colors
    Text(
        text = label.uppercase(),
        style = AfficheText.label,
        color = if (selected) colors.onAccent else colors.foreground,
        modifier = Modifier
            .background(if (selected) colors.accent else androidx.compose.ui.graphics.Color.Transparent)
            .border(2.dp, colors.rule)
            .clickable(role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(horizontal = 12.dp, vertical = 10.dp)
    )
}

/** Groupes déjà utilisés, à toucher pour remplir le champ ; celui qui est saisi n'est pas reproposé. */
@Composable
internal fun GroupSuggestions(known: List<String>, typed: String, onPick: (String) -> Unit) {
    val others = known.filter { it != typed }
    if (others.isEmpty()) return
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
        others.forEach { GroupChip(it, false) { onPick(it) } }
    }
}
