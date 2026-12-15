package fr.korbier.autowebradio

/** Couleurs d'une pochette générée (ARGB). */
data class CoverColors(val background: Int, val foreground: Int)

/**
 * Pochette générée d'une station sans logo : l'initiale du nom, géante et rognée, sur un aplat de couleur.
 * La teinte ne dépend que du nom, donc reste la même d'un lancement à l'autre et sur tous les écrans.
 */
object StationCover {
    /** Teintes retenues : assez espacées pour distinguer les stations, toutes lisibles avec du texte noir. */
    val hues = intArrayOf(12, 55, 95, 165, 190, 330, 350)

    private const val FALLBACK_INITIAL = "#"
    private const val SATURATION = 0.9f
    private const val LIGHTNESS = 0.62f
    private const val INK = 0xFF0C0C0C.toInt()

    /** Taille du texte, abscisse et ligne de base de l'initiale, en proportion de la hauteur de la pochette. */
    const val TEXT_SIZE_RATIO = 1.5f
    const val LEFT_RATIO = 0.09f
    const val BASELINE_RATIO = 1.1f

    /** Première lettre ou chiffre du nom, en majuscule ; « # » si le nom n'en contient pas. */
    fun initial(name: String): String {
        val codePoint = name.trim().codePoints().filter { Character.isLetterOrDigit(it) }.findFirst()
        return if (codePoint.isPresent) String(Character.toChars(codePoint.asInt)).uppercase() else FALLBACK_INITIAL
    }

    /** Teinte stable de la station, indépendante de la casse et des espaces autour du nom. */
    fun hue(name: String): Int {
        val sum = name.trim().lowercase().sumOf { it.code }
        return hues[sum % hues.size]
    }

    /** Aplat saturé de la teinte du nom, avec une initiale noire. */
    fun colors(name: String): CoverColors = CoverColors(hslToArgb(hue(name), SATURATION, LIGHTNESS), INK)

    /** Convertit une couleur HSL (teinte en degrés, saturation et luminosité de 0 à 1) en ARGB opaque. */
    fun hslToArgb(hue: Int, saturation: Float, lightness: Float): Int {
        val chroma = (1f - kotlin.math.abs(2f * lightness - 1f)) * saturation
        val h = (hue % 360) / 60f
        val x = chroma * (1f - kotlin.math.abs(h % 2f - 1f))
        val (r, g, b) = when (h.toInt()) {
            0 -> Triple(chroma, x, 0f)
            1 -> Triple(x, chroma, 0f)
            2 -> Triple(0f, chroma, x)
            3 -> Triple(0f, x, chroma)
            4 -> Triple(x, 0f, chroma)
            else -> Triple(chroma, 0f, x)
        }
        val m = lightness - chroma / 2f
        return (0xFF shl 24) or (to255(r + m) shl 16) or (to255(g + m) shl 8) or to255(b + m)
    }

    private fun to255(value: Float): Int = (value * 255f + 0.5f).toInt().coerceIn(0, 255)
}
