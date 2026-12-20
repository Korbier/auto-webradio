package fr.korbier.autowebradio.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import fr.korbier.autowebradio.R
import fr.korbier.autowebradio.StreamVariant

/** Actions sur les lignes de flux : modifier, déplacer (−1 vers le haut, +1 vers le bas), supprimer. */
internal class StreamActions(val onChange: (Int, StreamVariant) -> Unit, val onMove: (Int, Int) -> Unit, val onRemove: (Int) -> Unit)

/** Résultat du test d'un flux, dit en texte et en pastille (jamais par la seule couleur). */
internal enum class StreamStatus { VERIFIED, PENDING, FAILED }

/**
 * Flux de la station. Avec un seul flux, c'est le champ d'URL d'origine ; dès qu'il y en a plusieurs (résultat de
 * l'annuaire), chaque flux est un bloc au fond alterné avec son numéro, son libellé, son état et ses boutons pour le
 * monter, le descendre ou le supprimer (le premier est le défaut). On n'ajoute pas de flux à la main.
 */
@Composable
internal fun StreamRows(streams: List<StreamVariant>, statuses: List<StreamStatus>, editable: Boolean, actions: StreamActions) {
    if (streams.size == 1) {
        UnderlinedField(
            stringResource(R.string.add_url_label),
            streams[0].url,
            { actions.onChange(0, streams[0].copy(url = it)) },
            editable,
            KeyboardType.Uri
        )
        return
    }
    Column {
        streams.forEachIndexed { index, stream ->
            StreamBlock(index, stream, statuses.getOrElse(index) { StreamStatus.PENDING }, streams.size, editable, actions)
        }
        Rule(AfficheStroke.strong)
    }
}

/** Un flux : fond alterné (clair / sombre du thème), filet épais au-dessus, bande latérale accentuée pour le défaut. */
@Composable
private fun StreamBlock(index: Int, stream: StreamVariant, status: StreamStatus, count: Int, editable: Boolean, actions: StreamActions) {
    val colors = Affiche.colors
    Column {
        Rule(AfficheStroke.strong)
        Row(Modifier.height(IntrinsicSize.Min).background(if (index % 2 == 0) colors.surfaceAlt else colors.surface)) {
            Box(Modifier.width(12.dp).fillMaxHeight().background(if (index == 0) colors.accent else colors.foreground))
            Column(Modifier.weight(1f).padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 12.dp), Arrangement.spacedBy(12.dp)) {
                StreamHeader(index, status)
                UnderlinedField(
                    stringResource(R.string.stream_label_field, index + 1),
                    stream.label,
                    { actions.onChange(index, stream.copy(label = it)) },
                    editable,
                    KeyboardType.Text
                )
                UnderlinedField(
                    stringResource(R.string.stream_url_field),
                    stream.url,
                    { actions.onChange(index, stream.copy(url = it)) },
                    editable,
                    KeyboardType.Uri
                )
                if (editable) StreamRowButtons(index, count, actions)
            }
        }
    }
}

@Composable
private fun StreamHeader(index: Int, status: StreamStatus) {
    val colors = Affiche.colors
    Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Box(Modifier.size(30.dp).background(colors.foreground), contentAlignment = Alignment.Center) {
            Text((index + 1).toString(), style = AfficheText.display(18, 1f, 0f), color = colors.background)
        }
        if (index == 0) {
            Text(
                stringResource(R.string.stream_default_tag),
                style = AfficheText.mono(10),
                color = colors.onAccent,
                modifier = Modifier.background(colors.accent).padding(horizontal = 7.dp, vertical = 4.dp)
            )
        }
        Box(Modifier.weight(1f))
        val (text, tint) = when (status) {
            StreamStatus.VERIFIED -> R.string.stream_status_verified to colors.foreground
            StreamStatus.PENDING -> R.string.stream_status_pending to colors.muted
            StreamStatus.FAILED -> R.string.stream_status_failed to colors.error
        }
        Box(Modifier.size(10.dp).background(tint))
        Text(stringResource(text), style = AfficheText.mono(11), color = tint)
    }
}

@Composable
private fun StreamRowButtons(index: Int, count: Int, actions: StreamActions) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (index > 0) AfficheIconButton(AfficheIcons.Up, stringResource(R.string.stream_move_up), { actions.onMove(index, -1) })
        if (index < count - 1) {
            AfficheIconButton(AfficheIcons.Collapse, stringResource(R.string.stream_move_down), { actions.onMove(index, 1) })
        }
        AfficheIconButton(AfficheIcons.Delete, stringResource(R.string.stream_remove), { actions.onRemove(index) })
    }
}
