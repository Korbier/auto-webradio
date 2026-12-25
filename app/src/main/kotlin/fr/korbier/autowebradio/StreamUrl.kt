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

    /**
     * URL d'image (logo) acceptée : http(s) explicite uniquement, jamais `file:`, `content:` ou `data:` (#92) ;
     * null sinon.
     */
    fun logo(input: String?): String? {
        val text = input?.trim().orEmpty()
        val explicit = text.startsWith("http://", ignoreCase = true) || text.startsWith("https://", ignoreCase = true)
        return if (explicit && text.length <= MAX_URL_LENGTH) normalize(text) else null
    }

    /**
     * Vrai si l'adresse d'un flux peut être envoyée à l'annuaire public. Ne partent jamais : une adresse avec identifiants
     * (`user:mot-de-passe@`) ou paramètres (`?token=…`), ni celle d'un serveur du réseau local.
     */
    fun isShareable(url: String): Boolean {
        val uri = try {
            URI(url)
        } catch (ignored: URISyntaxException) {
            null
        }
        val host = uri?.host?.lowercase()?.trimEnd('.')
        return host != null && uri.rawUserInfo == null && uri.rawQuery == null && !isLocalHost(host)
    }

    private fun isLocalHost(host: String): Boolean =
        '.' !in host || LOCAL_SUFFIXES.any(host::endsWith) || LOCAL_IPV4.containsMatchIn(host) || host.startsWith("[")

    private val LOCAL_SUFFIXES = listOf(".local", ".lan", ".home", ".internal", ".localdomain", ".home.arpa")
    private val LOCAL_IPV4 = Regex("""^(10|127|192\.168|169\.254|172\.(1[6-9]|2\d|3[01])|100\.(6[4-9]|[7-9]\d|1[01]\d|12[0-7]))\.[\d.]+$""")

    /** Longueur maximale d'une URL importée ou saisie (#91). */
    const val MAX_URL_LENGTH = 2_048

    /**
     * Vrai si suivre [target] depuis [source] ferait passer de https à http (redirection, entrée de playlist) :
     * un flux chiffré ne doit pas basculer en clair à l'insu de l'utilisateur (#90).
     */
    fun isDowngrade(source: String, target: String): Boolean =
        source.trim().startsWith("https://", ignoreCase = true) && target.trim().startsWith("http://", ignoreCase = true)
}
