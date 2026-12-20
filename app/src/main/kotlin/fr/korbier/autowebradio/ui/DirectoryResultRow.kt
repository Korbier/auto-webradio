package fr.korbier.autowebradio.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.korbier.autowebradio.DirectoryStation
import fr.korbier.autowebradio.PreviewPhase
import fr.korbier.autowebradio.R

private val RowMinHeight = 82.dp
private val ButtonSize = 48.dp

/** Actions d'un résultat : écoute d'essai et ajout. */
internal class DirectoryResultActions(val onTogglePreview: () -> Unit, val onAdd: () -> Unit)

/**
 * Résultat de recherche : pochette (logo, ou pochette générée), nom, puis pays · codec · débit sur la ligne du dessous.
 * Pendant l'écoute d'essai, cette ligne dit l'état en texte. À droite, écouter / arrêter, et ajouter.
 */
@Composable
internal fun DirectoryResultRow(station: DirectoryStation, phase: PreviewPhase?, actions: DirectoryResultActions) {
    val colors = Affiche.colors
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().heightIn(min = RowMinHeight).padding(start = 18.dp, end = 8.dp, top = 6.dp, bottom = 6.dp)
        ) {
            StationCoverView(CoverLook(station.name), station.logoUrl, Modifier.size(56.dp))
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = station.name,
                    style = AfficheText.display(22, 1f, -0.03f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = previewLabel(phase) ?: details(station),
                    style = AfficheText.mono(12),
                    color = if (phase == PreviewPhase.FAILED) colors.error else colors.muted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val previewing = phase != null
            AfficheIconButton(
                icon = if (previewing) AfficheIcons.Pause else AfficheIcons.Play,
                label = stringResource(if (previewing) R.string.directory_stop_named else R.string.directory_preview_named, station.name),
                onClick = actions.onTogglePreview,
                style = AfficheButtonStyle(bordered = false, size = ButtonSize, iconSize = 22.dp)
            )
            AfficheIconButton(
                icon = AfficheIcons.Add,
                label = stringResource(R.string.directory_add_named, station.name),
                onClick = actions.onAdd,
                style = AfficheButtonStyle(filled = true, size = ButtonSize)
            )
        }
        Rule(AfficheStroke.rule)
    }
}

@Composable
private fun previewLabel(phase: PreviewPhase?): String? = when (phase) {
    PreviewPhase.LOADING -> stringResource(R.string.directory_preview_loading)
    PreviewPhase.PLAYING -> stringResource(R.string.directory_preview_playing)
    PreviewPhase.FAILED -> stringResource(R.string.directory_preview_failed)
    null -> null
}

/** « France · MP3 · 128 kbit/s » : seuls les éléments connus sont affichés. */
@Composable
private fun details(station: DirectoryStation): String {
    val bitrate = if (station.bitrate > 0) stringResource(R.string.directory_bitrate, station.bitrate) else ""
    return listOf(station.country, station.codec, bitrate).filter { it.isNotEmpty() }.joinToString(" · ")
}
