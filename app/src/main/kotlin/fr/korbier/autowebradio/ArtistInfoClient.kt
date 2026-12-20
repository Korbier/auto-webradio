package fr.korbier.autowebradio

import java.io.IOException
import java.net.URLEncoder
import java.util.Locale
import org.json.JSONException

/**
 * Fiche d'un artiste à partir de MusicBrainz (CC0, 1 requête par seconde au plus, User-Agent identifiant fourni par
 * le [TextFetcher]) puis, quand il existe, de l'article Wikipédia lié par Wikidata. Appels bloquants, déclenchés
 * uniquement à la demande de l'utilisateur ; chaque fiche trouvée est gardée en mémoire pour ne pas la redemander.
 */
class ArtistInfoClient(
    private val fetcher: TextFetcher,
    private val language: String = Locale.getDefault().language,
    /** Attente entre deux requêtes à MusicBrainz (limite : environ une par seconde). */
    private val pause: () -> Unit = { Thread.sleep(MUSICBRAINZ_PAUSE_MS) }
) {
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

    private fun find(artist: String): ArtistInfo? {
        val search = fetcher.fetch("$MUSICBRAINZ/artist/?query=artist:${encode("\"" + artist.replace("\"", "") + "\"")}&fmt=json&limit=5")
        val hit = ArtistInfoJson.parseSearch(search).firstOrNull { it.score >= MIN_SCORE && it.name.equals(artist, ignoreCase = true) }
            ?: return null
        pause()
        val record = ArtistInfoJson.parseArtist(fetcher.fetch("$MUSICBRAINZ/artist/${hit.id}?inc=url-rels&fmt=json"))
        val bio = record.wikidataId?.let { bio(it) }
        return record.info.copy(name = record.info.name.ifEmpty { hit.name }, bio = bio)
    }

    /** Extrait de l'article Wikipédia (langue de l'appareil, à défaut anglais) ; une erreur ici n'empêche pas la fiche. */
    private fun bio(entity: String): ArtistBio? = try {
        val langs = listOf(language, "en").distinct().filter { it.matches(Regex("[a-z]{2,3}")) }
        val sitelinks = fetcher.fetch(
            "$WIKIDATA?action=wbgetentities&ids=$entity&props=sitelinks&format=json&sitefilter=" + langs.joinToString("|") { "${it}wiki" }
        )
        ArtistInfoJson.parseSitelinks(sitelinks, entity, langs.map { "${it}wiki" })
            .firstNotNullOfOrNull { (wiki, title) ->
                val lang = wiki.removeSuffix("wiki")
                val summary = fetcher.fetch("https://$lang.wikipedia.org/api/rest_v1/page/summary/${encode(title.replace(' ', '_'))}")
                ArtistInfoJson.parseSummary(summary, lang)
            }
    } catch (ignored: IOException) {
        null
    } catch (ignored: JSONException) {
        null
    }

    private fun encode(text: String): String = URLEncoder.encode(text, Charsets.UTF_8.name()).replace("+", "%20")

    private companion object {
        const val MUSICBRAINZ = "https://musicbrainz.org/ws/2"
        const val WIKIDATA = "https://www.wikidata.org/w/api.php"
        const val MUSICBRAINZ_PAUSE_MS = 1_100L
        const val MIN_SCORE = 90
        const val CACHE_SIZE = 20
    }
}
