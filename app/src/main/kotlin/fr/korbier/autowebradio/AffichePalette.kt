package fr.korbier.autowebradio

import kotlin.math.pow

/** Couleurs ARGB d'un thème de l'identité « Affiche » ; Kotlin pur pour pouvoir tester les contrastes. */
data class ThemePalette(
    val background: Int,
    val surface: Int,
    val surfaceAlt: Int,
    val rule: Int,
    val foreground: Int,
    val muted: Int,
    val accent: Int,
    val onAccent: Int,
    val error: Int
)

/** Palettes sombre et claire : un seul accent jaune-vert fluo, des filets de la couleur du texte. */
object AffichePalettes {
    private const val ACCENT = 0xFFD4FF3A.toInt()
    private const val INK = 0xFF0C0C0C.toInt()

    val dark = ThemePalette(
        background = INK,
        surface = 0xFF181818.toInt(),
        surfaceAlt = 0xFF262626.toInt(),
        rule = 0xFFF2EFE6.toInt(),
        foreground = 0xFFF2EFE6.toInt(),
        muted = 0xFFADAAA0.toInt(),
        accent = ACCENT,
        onAccent = INK,
        error = 0xFFFF9B8F.toInt()
    )

    val light = ThemePalette(
        background = 0xFFE8E6DF.toInt(),
        surface = 0xFFF5F3EC.toInt(),
        surfaceAlt = 0xFFD9D6CC.toInt(),
        rule = INK,
        foreground = INK,
        muted = 0xFF4D4B44.toInt(),
        accent = ACCENT,
        onAccent = INK,
        error = 0xFFA6200F.toInt()
    )
}

/** Rapport de contraste WCAG entre deux couleurs opaques (de 1 à 21). */
object Contrast {
    fun ratio(first: Int, second: Int): Double {
        val a = luminance(first)
        val b = luminance(second)
        return (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
    }

    private fun luminance(argb: Int): Double {
        val red = channel((argb shr 16) and 0xFF)
        val green = channel((argb shr 8) and 0xFF)
        val blue = channel(argb and 0xFF)
        return 0.2126 * red + 0.7152 * green + 0.0722 * blue
    }

    private fun channel(value: Int): Double {
        val c = value / 255.0
        return if (c <= 0.03928) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
    }
}
