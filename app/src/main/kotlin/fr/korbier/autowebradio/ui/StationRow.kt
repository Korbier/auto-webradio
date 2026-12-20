package fr.korbier.autowebradio.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.korbier.autowebradio.R
import fr.korbier.autowebradio.Station

private val RowHeight = 82.dp
private val CoverSize = 56.dp
private val ActionSize = 48.dp

/** Ce que la ligne affiche : la station, son rang, son état de lecture et le mode Modifier. */
internal class StationRowState(val station: Station, val number: Int, val isCurrent: Boolean, val isPlaying: Boolean, val editMode: Boolean)

/** Actions d'une ligne : toucher, appui long (raccourci d'accueil), favori, modifier, supprimer et poignée de glisser-déposer. */
internal class StationRowActions(
    val onClick: () -> Unit,
    val onLongClick: () -> Unit,
    val onEdit: () -> Unit,
    val onToggleFavorite: () -> Unit,
    val onDelete: () -> Unit,
    val dragHandle: Modifier
)

/**
 * Ligne de la liste : pochette, nom en gros, état de la station en cours (texte + égaliseur, jamais la seule couleur),
 * rang à droite ; en mode Modifier, les boutons modifier / supprimer et la poignée de réorganisation remplacent le rang.
 */
@Composable
internal fun StationRow(state: StationRowState, actions: StationRowActions, modifier: Modifier = Modifier) {
    val colors = Affiche.colors
    val background = if (state.isCurrent) colors.accent else Color.Transparent
    val content = if (state.isCurrent) colors.onAccent else colors.foreground
    Column(modifier) {
        Column(Modifier.fillMaxWidth().background(background)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().heightIn(min = RowHeight).padding(start = 18.dp, end = 8.dp)
            ) {
                RowIdentity(state, content, actions, Modifier.weight(1f))
                if (!state.editMode) RowTrailing(state, content)
            }
            // Mode Modifier : les actions ont leur propre ligne sous le nom, qui garde ainsi toute la largeur.
            if (state.editMode) {
                Row(
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(end = 8.dp, bottom = 6.dp)
                ) { RowEditActions(state.station, actions) }
            }
        }
        Rule(AfficheStroke.rule)
    }
}

@Composable
private fun RowTrailing(state: StationRowState, content: Color) {
    if (state.isCurrent && state.isPlaying) {
        EqualizerBars(active = true, color = content, modifier = Modifier.padding(horizontal = 8.dp).height(24.dp))
    }
    if (state.station.favorite) {
        Icon(AfficheIcons.Star, stringResource(R.string.favorite_label), Modifier.size(18.dp), tint = content)
    }
    Text(
        text = state.number.toString().padStart(2, '0'),
        style = AfficheText.mono(14),
        color = content,
        modifier = Modifier.width(36.dp).padding(start = 4.dp)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RowIdentity(state: StationRowState, content: Color, actions: StationRowActions, modifier: Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .heightIn(min = RowHeight)
            .combinedClickable(
                role = Role.Button,
                onLongClickLabel = if (state.editMode) null else stringResource(R.string.shortcut_actions_label),
                onLongClick = if (state.editMode) null else actions.onLongClick,
                onClick = actions.onClick
            )
            .semantics { selected = state.isCurrent }
    ) {
        StationCoverView(
            look = CoverLook(state.station.name, inverted = state.isCurrent),
            logoUrl = state.station.logoUrl,
            modifier = Modifier.size(CoverSize)
        )
        Spacer(Modifier.width(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = state.station.name,
                style = AfficheText.display(30, 1f, -0.035f),
                color = content,
                maxLines = if (state.editMode) 2 else 1,
                overflow = if (state.isPlaying && !state.editMode) TextOverflow.Clip else TextOverflow.Ellipsis,
                modifier = Modifier.marqueeWhen(state.isPlaying && !state.editMode)
            )
            if (state.isCurrent) {
                Text(
                    text = stringResource(if (state.isPlaying) R.string.now_playing else R.string.paused),
                    style = AfficheText.mono(12),
                    color = content
                )
            }
        }
    }
}

@Composable
private fun RowEditActions(station: Station, actions: StationRowActions) {
    val stationName = station.name
    val style = AfficheButtonStyle(bordered = false, size = ActionSize)
    val favoriteLabel = if (station.favorite) R.string.favorite_remove_named else R.string.favorite_add_named
    AfficheIconButton(
        AfficheIcons.Star,
        stringResource(favoriteLabel, stationName),
        actions.onToggleFavorite,
        style = AfficheButtonStyle(filled = station.favorite, bordered = false, size = ActionSize)
    )
    AfficheIconButton(AfficheIcons.Edit, stringResource(R.string.edit_station_named, stationName), actions.onEdit, style = style)
    AfficheIconButton(AfficheIcons.Delete, stringResource(R.string.delete_station_named, stationName), actions.onDelete, style = style)
    val moveLabel = stringResource(R.string.move_station)
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(ActionSize).semantics {
            contentDescription = moveLabel
        }.then(actions.dragHandle)
    ) {
        Icon(AfficheIcons.Handle, contentDescription = null, modifier = Modifier.size(22.dp))
    }
}
