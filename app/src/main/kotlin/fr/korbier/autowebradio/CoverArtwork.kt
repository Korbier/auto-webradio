package fr.korbier.autowebradio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import androidx.core.content.res.ResourcesCompat
import java.io.ByteArrayOutputStream
import java.util.concurrent.ConcurrentHashMap

/**
 * Pochette générée au format PNG, exposée comme visuel de la station à Android Auto et à la notification
 * quand elle n'a pas de logo : c'est le seul levier visuel côté voiture. Le résultat est mis en cache.
 */
class CoverArtwork(private val context: Context, private val sizePx: Int = DEFAULT_SIZE) {
    private val cache = ConcurrentHashMap<String, ByteArray>()

    fun pngFor(stationName: String): ByteArray {
        val key = StationCover.initial(stationName) + StationCover.hue(stationName)
        return cache.getOrPut(key) { render(stationName) }
    }

    private fun render(stationName: String): ByteArray {
        val colors = StationCover.colors(stationName)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(colors.background)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = colors.foreground
            textSize = sizePx * StationCover.TEXT_SIZE_RATIO
            letterSpacing = LETTER_SPACING
            typeface = ResourcesCompat.getFont(context, R.font.bricolage_grotesque_variable) ?: Typeface.DEFAULT_BOLD
            fontVariationSettings = "'wght' $WEIGHT"
        }
        canvas.drawText(StationCover.initial(stationName), sizePx * StationCover.LEFT_RATIO, sizePx * StationCover.BASELINE_RATIO, paint)
        val output = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, output)
        bitmap.recycle()
        return output.toByteArray()
    }

    private companion object {
        const val DEFAULT_SIZE = 320
        const val LETTER_SPACING = -0.06f
        const val PNG_QUALITY = 100
        const val WEIGHT = 700
    }
}
