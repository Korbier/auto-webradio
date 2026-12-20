package fr.korbier.autowebradio

import org.json.JSONObject

/** Analyse des résumés d'articles Wikipédia. Logique pure ; lève `JSONException` sur un JSON invalide. */
object ArtistInfoJson {
    private const val MAX_BIO_CHARS = 700
    private const val CHECKED_EXTRACT_CHARS = 250
    private val MUSIC_WORDS = Regex(
        "\\b(music|musici|chanteu|singer|band|groupe|group|rapper|rappeu|dj|compositeur|composer|producer|producteur|duo|trio|" +
            "songwriter|guitar|pianist|orchestr|rock|pop|\u00e9lectro|electro)"
    )

    /**
     * Fiche tirée d'un résumé d'article ; null pour une page d'homonymie, un extrait vide ou un article qui ne parle
     * pas de musique (un homonyme de l'artiste, par exemple).
     */
    fun parseSummary(text: String, lang: String): ArtistInfo? {
        val json = JSONObject(text)
        if (json.optString("type") == "disambiguation") return null
        val extract = json.optString("extract").trim()
        val description = json.optString("description").trim().takeIf { it.isNotEmpty() }
        val url = json.optJSONObject("content_urls")?.optJSONObject("desktop")?.optString("page").orEmpty()
        val title = json.optString("title").trim()
        val about = (description.orEmpty() + " " + extract.take(CHECKED_EXTRACT_CHARS)).lowercase()
        val valid = extract.isNotEmpty() && title.isNotEmpty() && url.startsWith("https://") && MUSIC_WORDS.containsMatchIn(about)
        return if (valid) ArtistInfo(title, description, ArtistBio(shorten(extract), url, lang)) else null
    }

    /** Coupe à une fin de phrase (sinon à un mot) en dessous de [MAX_BIO_CHARS] caractères. */
    internal fun shorten(text: String): String {
        if (text.length <= MAX_BIO_CHARS) return text
        val head = text.take(MAX_BIO_CHARS)
        val sentence = head.lastIndexOf(". ")
        return if (sentence > MAX_BIO_CHARS / 2) head.take(sentence + 1) else head.substringBeforeLast(' ') + "…"
    }
}
