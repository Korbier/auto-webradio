package fr.korbier.autowebradio

import org.json.JSONObject

/** Candidat d'une recherche d'artiste MusicBrainz. */
data class ArtistHit(val id: String, val name: String, val score: Int)

/** Champs utiles d'une fiche d'artiste MusicBrainz (données de base, CC0). */
data class ArtistRecord(val info: ArtistInfo, val wikidataId: String?)

/** Analyse des réponses de MusicBrainz, Wikidata et Wikipédia. Logique pure ; lève `JSONException` sur un JSON invalide. */
object ArtistInfoJson {
    private const val MAX_BIO_CHARS = 700

    fun parseSearch(text: String): List<ArtistHit> {
        val array = JSONObject(text).optJSONArray("artists") ?: return emptyList()
        return (0 until array.length()).mapNotNull { index ->
            val json = array.optJSONObject(index) ?: return@mapNotNull null
            val id = json.optString("id")
            val name = json.optString("name")
            if (id.isEmpty() || name.isEmpty()) null else ArtistHit(id, name, json.optInt("score", 0))
        }
    }

    fun parseArtist(text: String): ArtistRecord {
        val json = JSONObject(text)
        val span = json.optJSONObject("life-span")
        val ended = span?.optBoolean("ended", false) ?: false
        val info = ArtistInfo(
            name = json.optString("name"),
            kind = when (json.optString("type")) {
                "Person" -> ArtistKind.PERSON
                "Group", "Orchestra", "Choir" -> ArtistKind.GROUP
                "" -> null
                else -> ArtistKind.OTHER
            },
            area = json.optJSONObject("area")?.optString("name")?.takeIf { it.isNotEmpty() },
            begin = span?.optString("begin")?.takeIf { it.isNotEmpty() },
            end = span?.optString("end")?.takeIf { ended && it.isNotEmpty() },
            bio = null
        )
        return ArtistRecord(info, wikidataId(json))
    }

    /** Identifiant Wikidata (« Q… ») de la relation d'URL de l'artiste, s'il y en a une. */
    private fun wikidataId(json: JSONObject): String? {
        val relations = json.optJSONArray("relations") ?: return null
        for (index in 0 until relations.length()) {
            val relation = relations.optJSONObject(index) ?: continue
            if (relation.optString("type") != "wikidata") continue
            val id = relation.optJSONObject("url")?.optString("resource").orEmpty().substringAfterLast('/')
            if (id.matches(Regex("Q\\d+"))) return id
        }
        return null
    }

    /** Titre de l'article de [entity] pour chaque projet de [wikis] (ex. « frwiki »), dans l'ordre de [wikis]. */
    fun parseSitelinks(text: String, entity: String, wikis: List<String>): List<Pair<String, String>> {
        val links = JSONObject(text).optJSONObject("entities")?.optJSONObject(entity)?.optJSONObject("sitelinks") ?: return emptyList()
        return wikis.mapNotNull { wiki ->
            links.optJSONObject(wiki)?.optString("title")?.takeIf { it.isNotEmpty() }?.let { wiki to it }
        }
    }

    /** Extrait d'un résumé Wikipédia ; null pour une page d'homonymie ou un extrait vide. */
    fun parseSummary(text: String, lang: String): ArtistBio? {
        val json = JSONObject(text)
        if (json.optString("type") == "disambiguation") return null
        val extract = json.optString("extract").trim()
        val url = json.optJSONObject("content_urls")?.optJSONObject("desktop")?.optString("page").orEmpty()
        return if (extract.isEmpty() || !url.startsWith("https://")) null else ArtistBio(shorten(extract), url, lang)
    }

    /** Coupe à une fin de phrase (sinon à un mot) en dessous de [MAX_BIO_CHARS] caractères. */
    internal fun shorten(text: String): String {
        if (text.length <= MAX_BIO_CHARS) return text
        val head = text.take(MAX_BIO_CHARS)
        val sentence = head.lastIndexOf(". ")
        return if (sentence > MAX_BIO_CHARS / 2) head.take(sentence + 1) else head.substringBeforeLast(' ') + "…"
    }
}
