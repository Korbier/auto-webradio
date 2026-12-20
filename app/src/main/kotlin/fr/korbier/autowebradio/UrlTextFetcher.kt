package fr.korbier.autowebradio

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Requêtes HTTP vers l'annuaire et les sources d'informations. Le User-Agent identifie l'appli, sa version et une adresse
 * de contact publique (page du projet), sans aucune donnée personnelle
 * (demande de Radio Browser, MusicBrainz, Wikimedia). Pas de cookie ni d'identifiant d'appareil : seuls partent la
 * recherche ou les filtres, le nom et les styles d'une station pour les radios similaires, et l'identifiant d'une
 * station de l'annuaire écoutée
 * ou ajoutée (comptage des clics), et le nom d'un artiste quand l'utilisateur demande sa fiche. Voir
 * docs/privacy.md.
 */
class UrlTextFetcher(versionName: String) : TextFetcher {
    private val userAgent = "AutoWebradio/${versionName.ifBlank { "0" }} ( $CONTACT_URL )"

    override fun fetch(url: String): String {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.setRequestProperty("User-Agent", userAgent)
            connection.setRequestProperty("Accept", "application/json")
            val code = connection.responseCode
            if (code !in 200..299) throw HttpStatusException(code)
            return connection.inputStream.use(::readLimited)
        } finally {
            connection.disconnect()
        }
    }

    /** Lit au plus [MAX_BYTES] octets (l'API d'InputStream.readNBytes n'existe qu'à partir d'Android 13). */
    private fun readLimited(input: InputStream): String {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(BUFFER_BYTES)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            out.write(buffer, 0, read)
            if (out.size() > MAX_BYTES) throw IOException("Réponse trop volumineuse")
        }
        return out.toString(Charsets.UTF_8.name())
    }

    private companion object {
        const val CONTACT_URL = "https://github.com/Korbier/auto-webradio"
        const val BUFFER_BYTES = 8192
        const val TIMEOUT_MS = 6_000
        const val MAX_BYTES = 2 * 1024 * 1024
    }
}
