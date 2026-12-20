package fr.korbier.autowebradio

import java.io.IOException
import java.net.URLEncoder
import java.util.Locale
import org.json.JSONException

/**
 * Fiche d'un artiste à partir de l'API REST de Wikipédia (résumé d'article, texte CC BY-SA, User-Agent identifiant
 * fourni par le [TextFetcher]). On essaie le nom de l'artiste puis des titres désambiguïsés (« … (groupe de musique) »),
 * dans la langue de l'appareil puis en anglais, et on ne retient qu'un article qui parle de musique. Appels
 * bloquants, déclenchés uniquement à la demande de l'utilisateur ; chaque réponse est gardée en mémoire.
 */
class ArtistInfoClient(private val fetcher: TextFetcher, private val language: String = Locale.getDefault().language) {
    private val cache = object : LinkedHashMap<String, ArtistInfo?>(CACHE_SIZE, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, ArtistInfo?>?) = size > CACHE_SIZE
    }

    fun lookup(artist: String): Lookup<ArtistInfo?> {
        val name = artist.trim()
        val key = name.lowercase()
        val cached: Lookup<ArtistInfo?>? = synchronized(cache) { if (cache.containsKey(key)) Lookup.Found(cache[key]) else null }
        return when {
            key.isEmpty() -> Lookup.Found(null)
            cached != null -> cached
            else -> request(name, key)
        }
    }

    private fun request(name: String, key: String): Lookup<ArtistInfo?> = try {
        val info = find(name)
        synchronized(cache) { cache[key] = info }
        Lookup.Found(info)
    } catch (ignored: HttpStatusException) {
        Lookup.Unavailable
    } catch (ignored: JSONException) {
        Lookup.Unavailable
    } catch (ignored: IOException) {
        Lookup.Offline
    }

    private fun find(name: String): ArtistInfo? = languages().firstNotNullOfOrNull { lang ->
        titles(lang, name).firstNotNullOfOrNull { title -> summary(lang, title) }
    }

    private fun languages(): List<String> = listOf(language, "en").distinct().filter { it.matches(LANGUAGE) }

    private fun titles(lang: String, name: String): List<String> = listOf(name) + SUFFIXES[lang].orEmpty().map { "$name ($it)" }

    /** Résumé de l'article [title] ; null s'il n'existe pas (404) ou ne décrit pas un artiste. */
    private fun summary(lang: String, title: String): ArtistInfo? = try {
        val text = fetcher.fetch("https://$lang.wikipedia.org/api/rest_v1/page/summary/${encode(title.replace(' ', '_'))}")
        ArtistInfoJson.parseSummary(text, lang)
    } catch (ignored: HttpStatusException) {
        if (ignored.code == NOT_FOUND) null else throw ignored
    }

    private fun encode(text: String): String = URLEncoder.encode(text, Charsets.UTF_8.name()).replace("+", "%20")

    private companion object {
        val LANGUAGE = Regex("[a-z]{2,3}")
        val SUFFIXES = mapOf(
            "fr" to listOf("groupe de musique", "musicien", "chanteur"),
            "en" to listOf("band", "musician", "singer")
        )
        const val NOT_FOUND = 404
        const val CACHE_SIZE = 20
    }
}
