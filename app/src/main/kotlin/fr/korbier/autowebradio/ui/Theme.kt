package fr.korbier.autowebradio.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import fr.korbier.autowebradio.AffichePalettes
import fr.korbier.autowebradio.R
import fr.korbier.autowebradio.ThemeMode
import fr.korbier.autowebradio.ThemePalette

/** Couleurs de l'identité « Affiche » (voir [AffichePalettes]) ; un seul accent, des angles droits, des filets fins. */
@Immutable
data class AfficheColors(
    val background: Color,
    val surface: Color,
    val surfaceAlt: Color,
    val rule: Color,
    val foreground: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val error: Color
)

private fun ThemePalette.toColors() = AfficheColors(
    background = Color(background),
    surface = Color(surface),
    surfaceAlt = Color(surfaceAlt),
    rule = Color(rule),
    foreground = Color(foreground),
    muted = Color(muted),
    accent = Color(accent),
    onAccent = Color(onAccent),
    error = Color(error)
)

private val LocalAfficheColors = staticCompositionLocalOf { AffichePalettes.dark.toColors() }

/** Épaisseurs des filets : légères, pour une affiche plus fine sur écran de téléphone. */
object AfficheStroke {
    val fine = 1.dp
    val rule = 1.5.dp
    val strong = 2.dp
}

/** Accès aux couleurs du thème courant. */
object Affiche {
    val colors: AfficheColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAfficheColors.current
}

/** Titres : Bricolage Grotesque, très serrée. */
private val DisplayFont = FontFamily(
    displayFont(FontWeight.Medium),
    displayFont(FontWeight.Bold)
)

/** Une graisse de la police variable Bricolage Grotesque (Android 8+, soit le minSdk). */
@OptIn(ExperimentalTextApi::class)
private fun displayFont(weight: FontWeight) = Font(
    R.font.bricolage_grotesque_variable,
    weight,
    variationSettings = FontVariation.Settings(weight, FontStyle.Normal)
)

/** Données (titres ICY, libellés, compteurs) : JetBrains Mono. */
private val MonoFont = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_bold, FontWeight.Bold)
)

/** Styles de texte de l'identité. */
object AfficheText {
    /** Titre en capitales de poster : gras, interlignage et approche très serrés. */
    fun display(sizeSp: Int, lineHeightRatio: Float = 0.92f, tracking: Float = -0.045f): TextStyle = TextStyle(
        fontFamily = DisplayFont,
        fontWeight = FontWeight.Bold,
        fontSize = sizeSp.sp,
        lineHeight = (sizeSp * lineHeightRatio).sp,
        letterSpacing = tracking.em
    )

    /** Texte courant. */
    fun body(sizeSp: Int = 16): TextStyle = TextStyle(
        fontFamily = DisplayFont,
        fontWeight = FontWeight.Medium,
        fontSize = sizeSp.sp,
        lineHeight = (sizeSp * 1.4f).sp
    )

    /** Donnée en chasse fixe. */
    fun mono(sizeSp: Int, bold: Boolean = true): TextStyle = TextStyle(
        fontFamily = MonoFont,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        fontSize = sizeSp.sp,
        lineHeight = (sizeSp * 1.4f).sp
    )

    /** Petit libellé de section, à écrire en majuscules. */
    val label: TextStyle = mono(12).copy(letterSpacing = 0.06.em)
}

private fun afficheTypography(): Typography {
    val base = Typography()
    val display = AfficheText.display(28, 1f, -0.02f)
    val body = AfficheText.body()
    return base.copy(
        headlineMedium = display,
        headlineSmall = display.copy(fontSize = 22.sp),
        titleLarge = display.copy(fontSize = 22.sp),
        titleMedium = display.copy(fontSize = 18.sp),
        bodyLarge = body,
        bodyMedium = body.copy(fontSize = 14.sp),
        bodySmall = body.copy(fontSize = 12.sp),
        labelLarge = AfficheText.mono(14)
    )
}

private val SquareShapes = Shapes(
    extraSmall = RoundedCornerShape(0.dp),
    small = RoundedCornerShape(0.dp),
    medium = RoundedCornerShape(0.dp),
    large = RoundedCornerShape(0.dp),
    extraLarge = RoundedCornerShape(0.dp)
)

/** Thème clair ou sombre selon le réglage ; les couleurs dynamiques d'Android ne sont plus utilisées. */
@Composable
fun AutoWebradioTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = mode.isDark(isSystemInDarkTheme())
    val colors = (if (dark) AffichePalettes.dark else AffichePalettes.light).toColors()
    val scheme = if (dark) {
        darkColorScheme(
            primary = colors.foreground,
            onPrimary = colors.background,
            background = colors.background,
            onBackground = colors.foreground,
            surface = colors.background,
            onSurface = colors.foreground,
            surfaceContainerHigh = colors.surface,
            error = colors.error,
            outline = colors.rule
        )
    } else {
        lightColorScheme(
            primary = colors.foreground,
            onPrimary = colors.background,
            background = colors.background,
            onBackground = colors.foreground,
            surface = colors.background,
            onSurface = colors.foreground,
            surfaceContainerHigh = colors.surface,
            error = colors.error,
            outline = colors.rule
        )
    }
    CompositionLocalProvider(LocalAfficheColors provides colors) {
        MaterialTheme(colorScheme = scheme, typography = afficheTypography(), shapes = SquareShapes) {
            // Affichage bord à bord (targetSdk 36) : le fond couvre les barres système, le contenu reste dans la zone sûre.
            Surface(color = colors.background, contentColor = colors.foreground) {
                Box(Modifier.fillMaxSize().safeDrawingPadding()) { content() }
            }
        }
    }
}
