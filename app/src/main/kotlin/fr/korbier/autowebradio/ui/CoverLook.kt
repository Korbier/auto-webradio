package fr.korbier.autowebradio.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import coil3.compose.AsyncImage
import fr.korbier.autowebradio.StationCover

/** Couleurs de la pochette : celles de la station, ou inversées (noir et accent) sur l'aplat accent du mini-lecteur. */
class CoverLook(val name: String, val inverted: Boolean = false)

/**
 * Pochette d'une station : son logo sur plaque claire quand il se charge, sinon la pochette générée
 * (initiale géante rognée sur un aplat). Décorative : le nom de la station est toujours écrit à côté.
 */
@Composable
fun StationCoverView(look: CoverLook, logoUrl: String?, modifier: Modifier = Modifier) {
    val colors = Affiche.colors
    val cover = StationCover.colors(look.name)
    val background = if (look.inverted) colors.onAccent else Color(cover.background)
    val foreground = if (look.inverted) colors.accent else Color(cover.foreground)
    val measurer = rememberTextMeasurer()
    val initial = StationCover.initial(look.name)
    Box(modifier.clipToBounds().background(background).clearAndSetSemantics { }) {
        Canvas(Modifier.fillMaxSize()) {
            val style = AfficheText.display(1).copy(
                fontSize = (size.height * StationCover.TEXT_SIZE_RATIO).toSp(),
                letterSpacing = (-0.06f).em
            )
            val layout = measurer.measure(initial, style)
            drawText(
                layout,
                color = foreground,
                topLeft = Offset(size.height * StationCover.LEFT_RATIO, size.height * StationCover.BASELINE_RATIO - layout.firstBaseline)
            )
        }
        if (!logoUrl.isNullOrBlank()) LogoPlate(logoUrl)
    }
}

/** Le logo n'est posé (sur une plaque claire) qu'une fois chargé : tant qu'il manque ou échoue, la pochette reste visible. */
@Composable
private fun LogoPlate(logoUrl: String) {
    var loaded by remember(logoUrl) { mutableStateOf(false) }
    AsyncImage(
        model = logoUrl,
        contentDescription = null,
        contentScale = ContentScale.Fit,
        onSuccess = { loaded = true },
        onError = { loaded = false },
        modifier = Modifier
            .fillMaxSize()
            .then(if (loaded) Modifier.background(Color.White) else Modifier)
            .padding(if (loaded) 6.dp else 0.dp)
    )
}
