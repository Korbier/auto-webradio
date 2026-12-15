package fr.korbier.autowebradio

import java.net.URI
import java.net.URISyntaxException

/** Validation des URL saisies ou collées par l'utilisateur (ST-02). Logique pure, testable sans Android. */
object StreamUrl {
    private val SCHEMES = setOf("http", "https")

    /**
     * Retourne l'URL nettoyée (espaces retirés), ou null si ce n'est pas une URL http(s) exploitable.
     * Sans schéma (`radio.example/live`), https est supposé.
     */
    fun normalize(input: String): String? {
        val text = input.trim()
        val candidate = if (text.isNotEmpty() && !text.contains("://")) "https://$text" else text
        val uri = try {
            URI(candidate)
        } catch (ignored: URISyntaxException) {
            null
        }
        val valid = uri != null && uri.scheme?.lowercase() in SCHEMES && !uri.host.isNullOrBlank()
        return if (valid) candidate else null
    }
}
