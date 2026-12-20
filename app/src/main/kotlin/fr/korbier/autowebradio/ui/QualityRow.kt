package fr.korbier.autowebradio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import fr.korbier.autowebradio.R
import fr.korbier.autowebradio.Station

/**
 * Choix de la qualité, seulement pour une station à plusieurs flux : une puce par flux, le flux lu en accent.
 * Quand le flux choisi est abandonné, le libellé propose de se replier sur un autre.
 */
@Composable
internal fun QualityRow(station: Station, unreachable: Boolean, onSelect: (Station, Int) -> Unit, height: Dp, modifier: Modifier) {
    val colors = Affiche.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val title = if (unreachable) R.string.quality_fallback else R.string.quality
        Text(text = stringResource(title).uppercase(), style = AfficheText.mono(12).copy(letterSpacing = 0.08f.em))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().height(height)) {
            station.streams.forEachIndexed { index, stream ->
                val chosen = index == station.selectedIndex
                val label = stream.label.ifBlank { stringResource(R.string.stream_default_label, index + 1) }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(if (chosen) colors.accent else Color.Transparent)
                        .border(AfficheStroke.rule, colors.rule)
                        .selectable(selected = chosen, role = Role.RadioButton, onClick = { onSelect(station, index) })
                        .padding(horizontal = 6.dp)
                ) {
                    Text(
                        text = label,
                        style = AfficheText.mono(14),
                        color = if (chosen) colors.onAccent else colors.foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
