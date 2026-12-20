package fr.korbier.autowebradio.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

private val MinTarget = 48.dp
private const val BAR_COUNT = 4
private const val BAR_REST = 0.2f

/** Style d'un bouton carré : plein (accent) ou cerné d'un filet épais. */
class AfficheButtonStyle(
    val filled: Boolean = false,
    val bordered: Boolean = true,
    val size: Dp = MinTarget,
    val iconSize: Dp = size / 2,
    val container: Color? = null,
    val content: Color? = null
)

/** Bouton-icône carré de l'identité « Affiche » ; [label] est lu par les lecteurs d'écran (cible ≥ 44 dp). */
@Composable
fun AfficheIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: AfficheButtonStyle = AfficheButtonStyle()
) {
    val colors = Affiche.colors
    val content = style.content ?: if (style.filled) colors.onAccent else colors.foreground
    val container = style.container ?: if (style.filled) colors.accent else Color.Transparent
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(style.size)
            .background(container)
            .then(if (style.bordered) Modifier.border(AfficheStroke.rule, colors.rule) else Modifier)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = content, modifier = Modifier.size(style.iconSize))
    }
}

/** Bouton texte rectangulaire, plein ou cerné. */
@Composable
fun AfficheTextButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, filled: Boolean = false, enabled: Boolean = true) {
    val colors = Affiche.colors
    val background = when {
        !enabled -> colors.surfaceAlt
        filled -> colors.accent
        else -> Color.Transparent
    }
    val content = when {
        !enabled -> colors.muted
        filled -> colors.onAccent
        else -> colors.foreground
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .background(background)
            .border(AfficheStroke.rule, colors.rule)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
    ) {
        Text(text = text, style = AfficheText.display(20, 1f, -0.02f), color = content)
    }
}

/** Filet épais pleine largeur. */
@Composable
fun Rule(thickness: Dp, modifier: Modifier = Modifier, color: Color = Affiche.colors.rule) {
    Box(modifier.fillMaxWidth().height(thickness).background(color))
}

/** Petit libellé de section en capitales de chasse fixe. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier, color: Color = Affiche.colors.foreground) {
    Text(text = text.uppercase(), style = AfficheText.label, color = color, modifier = modifier.semantics { heading() })
}

/** Barres d'égaliseur : animées quand la radio joue, au repos sinon (l'état est aussi dit en texte à côté). */
@Composable
fun EqualizerBars(active: Boolean, color: Color, modifier: Modifier = Modifier, barWidth: Dp = 6.dp) {
    val transition = rememberInfiniteTransition(label = "equalizer")
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom, modifier = modifier) {
        repeat(BAR_COUNT) { index ->
            val level = transition.animateFloat(
                initialValue = BAR_REST,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(durationMillis = 600 + index * 130, easing = LinearEasing), RepeatMode.Reverse),
                label = "bar$index"
            )
            Box(Modifier.width(barWidth).fillMaxHeight(if (active) level.value else BAR_REST).background(color))
        }
    }
}

/** Fait défiler en boucle un texte d'une seule ligne trop long pour sa place (nom de la station en lecture) ; sans effet s'il tient. */
internal fun Modifier.marqueeWhen(enabled: Boolean): Modifier = if (enabled) basicMarquee(iterations = Int.MAX_VALUE) else this
