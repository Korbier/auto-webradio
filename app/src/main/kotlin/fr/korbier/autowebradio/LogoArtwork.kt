package fr.korbier.autowebradio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Rect
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors

/**
 * Logos de stations préparés pour Android Auto. La voiture ne sait pas toujours charger l'URL d'un logo elle-même
 * (redirection http vers https, format illisible, hôte injoignable) et affiche alors une tuile vide. Le service
 * télécharge donc le logo, le décode, le pose sur une plaque claire carrée et le fournit en données (PNG, gardé dans
 * le cache de l'appli). Tant qu'il n'est pas prêt, ou s'il est inutilisable, l'appelant retombe sur la pochette générée.
 */
class LogoArtwork(context: Context, private val onReady: () -> Unit, private val sizePx: Int = SIZE) {
    private val directory = File(context.cacheDir, "logos")
    private val ready = ConcurrentHashMap<String, ByteArray>()
    private val requested = ConcurrentHashMap.newKeySet<String>()
    private val executor = Executors.newSingleThreadExecutor()

    /** PNG du logo s'il est disponible ; sinon null, et son téléchargement est lancé une seule fois. */
    fun pngFor(logoUrl: String): ByteArray? {
        ready[logoUrl]?.let { return it }
        if (requested.add(logoUrl)) executor.execute { load(logoUrl) }
        return null
    }

    fun shutdown() = executor.shutdownNow()

    private fun load(logoUrl: String) {
        val file = File(directory, hash(logoUrl) + ".png")
        val png = if (file.isFile) file.readBytes() else download(logoUrl)?.also { save(file, it) }
        if (png != null) {
            ready[logoUrl] = png
            onReady()
        }
    }

    private fun save(file: File, png: ByteArray) {
        runCatching {
            directory.mkdirs()
            file.writeBytes(png)
        }
    }

    private fun download(logoUrl: String): ByteArray? = runCatching {
        val raw = fetch(logoUrl)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize(maxOf(bounds.outWidth, bounds.outHeight)) }
        BitmapFactory.decodeByteArray(raw, 0, raw.size, options)?.let(::plate)
    }.getOrNull()

    private fun sampleSize(largest: Int): Int {
        var sample = 1
        while (largest / (sample * 2) >= sizePx) sample *= 2
        return sample
    }

    private fun plate(logo: Bitmap): ByteArray {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)
        val inner = sizePx - 2 * PADDING
        val scale = minOf(inner.toFloat() / logo.width, inner.toFloat() / logo.height)
        val width = (logo.width * scale).toInt().coerceAtLeast(1)
        val height = (logo.height * scale).toInt().coerceAtLeast(1)
        val left = (sizePx - width) / 2
        val top = (sizePx - height) / 2
        canvas.drawBitmap(logo, null, Rect(left, top, left + width, top + height), null)
        val output = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.PNG, PNG_QUALITY, output)
        bitmap.recycle()
        logo.recycle()
        return output.toByteArray()
    }

    /** Télécharge au plus [MAX_BYTES] octets, en suivant les redirections même d'http vers https. */
    private fun fetch(startUrl: String): ByteArray {
        var url = startUrl
        repeat(MAX_REDIRECTS) {
            val connection = URL(url).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = TIMEOUT_MS
                connection.readTimeout = TIMEOUT_MS
                connection.instanceFollowRedirects = false
                connection.setRequestProperty("User-Agent", "AutoWebradio")
                val code = connection.responseCode
                if (code in REDIRECTS) {
                    url = URL(URL(url), connection.getHeaderField("Location")).toString()
                } else {
                    require(code in 200..299) { "HTTP $code" }
                    val bytes = connection.inputStream.use { it.readNBytesLimited(MAX_BYTES) }
                    return bytes
                }
            } finally {
                connection.disconnect()
            }
        }
        error("Trop de redirections")
    }

    private fun java.io.InputStream.readNBytesLimited(limit: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(BUFFER_BYTES)
        while (true) {
            val read = read(buffer)
            if (read < 0) break
            out.write(buffer, 0, read)
            require(out.size() <= limit) { "Logo trop volumineux" }
        }
        return out.toByteArray()
    }

    private fun hash(value: String): String =
        MessageDigest.getInstance("SHA-256").digest(value.toByteArray()).joinToString("") { "%02x".format(it) }

    private companion object {
        const val SIZE = 320
        const val PADDING = 24
        const val PNG_QUALITY = 100
        const val TIMEOUT_MS = 8_000
        const val MAX_BYTES = 4 * 1024 * 1024
        const val MAX_REDIRECTS = 5
        const val BUFFER_BYTES = 8192
        val REDIRECTS = setOf(301, 302, 303, 307, 308)
    }
}
