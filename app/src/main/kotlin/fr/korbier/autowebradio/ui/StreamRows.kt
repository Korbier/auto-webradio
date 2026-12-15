package fr.korbier.autowebradio.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import fr.korbier.autowebradio.R
import fr.korbier.autowebradio.StreamVariant

private const val MAX_STREAMS = 6

/** Actions sur les lignes de flux : modifier, déplacer (−1 vers le haut, +1 vers le bas), supprimer, ajouter. */
internal class StreamActions(
    val onChange: (Int, StreamVariant) -> Unit,
    val onMove: (Int, Int) -> Unit,
    val onRemove: (Int) -> Unit,
    val onAdd: () -> Unit
)

/**
 * Flux de la station. Avec un seul flux, c'est le champ d'URL d'origine ; dès qu'il y en a plusieurs, chaque flux a son
 * libellé (« Haute », « Basse »…) et ses boutons pour le monter, le descendre ou le supprimer (le premier est le défaut).
 */
@Composable
internal fun StreamRows(streams: List<StreamVariant>, editable: Boolean, actions: StreamActions) {
    val single = streams.size == 1
    streams.forEachIndexed { index, stream ->
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (!single) {
                UnderlinedField(
                    stringResource(R.string.stream_label_field, index + 1),
                    stream.label,
                    { actions.onChange(index, stream.copy(label = it)) },
                    editable,
                    KeyboardType.Text
                )
            }
            val urlLabel = if (single) R.string.add_url_label else R.string.stream_url_field
            UnderlinedField(
                stringResource(urlLabel),
                stream.url,
                { actions.onChange(index, stream.copy(url = it)) },
                editable,
                KeyboardType.Uri
            )
            if (!single) StreamRowButtons(index, streams.size, editable, actions)
        }
    }
    if (streams.size < MAX_STREAMS) {
        AfficheTextButton(
            text = stringResource(R.string.stream_add),
            onClick = actions.onAdd,
            enabled = editable,
            modifier = Modifier.fillMaxWidth().height(52.dp)
        )
    }
}

@Composable
private fun StreamRowButtons(index: Int, count: Int, editable: Boolean, actions: StreamActions) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (editable && index > 0) {
            AfficheIconButton(AfficheIcons.Up, stringResource(R.string.stream_move_up), { actions.onMove(index, -1) })
        }
        if (editable && index < count - 1) {
            AfficheIconButton(AfficheIcons.Collapse, stringResource(R.string.stream_move_down), { actions.onMove(index, 1) })
        }
        if (editable) AfficheIconButton(AfficheIcons.Delete, stringResource(R.string.stream_remove), { actions.onRemove(index) })
    }
}
