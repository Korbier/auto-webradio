package fr.korbier.autowebradio

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Un résultat de l'annuaire Radio Browser (ST-10) : tout ce qu'il faut pour l'afficher, l'écouter et l'ajouter. */
data class DirectoryStation(
    val uuid: String,
    val name: String,
    /** URL du flux déjà résolue par l'annuaire (`url_resolved`, à défaut `url`). */
    val streamUrl: String,
    val logoUrl: String?,
    val country: String,
    val codec: String,
    /** Débit en kbit/s ; 0 quand il est inconnu. */
    val bitrate: Int,
    /** Styles (tags) de la station, en minuscules et sans doublon. */
    val tags: List<String> = emptyList(),
    /** Popularité (nombre de clics) ; 0 quand elle est inconnue. */
    val clickCount: Int = 0,
    val homepage: String? = null,
    val language: String = ""
) {
    /** Ce que la station apporte à une station déjà connue (site, langue, pays, codec, débit, popularité). */
    fun info() = StationInfo(homepage, language, country, codec, bitrate, clickCount)
}

/** Un style (tag) de l'annuaire et le nombre de stations qui le portent. */
data class DirectoryTag(val name: String, val stationCount: Int)

/** Ce que l'annuaire sait d'une station déjà connue : ses styles et, s'il y en a un, le lien de son logo. */
data class DirectoryInfo(val tags: List<String>, val logoUrl: String? = null, val details: StationInfo = StationInfo())

/** Filtres facultatifs d'une exploration : pays et langue (texte libre, comparé par inclusion côté annuaire). */
data class DirectoryFilters(val country: String = "", val language: String = "")

/** Analyse des réponses JSON de Radio Browser. Logique pure : les entrées inexploitables sont ignorées. */
object RadioBrowserJson {
    /** Liste de stations ; lève [JSONException] si le texte n'est pas un tableau JSON. */
    fun parseStations(text: String): List<DirectoryStation> {
        val array = JSONArray(text)
        return (0 until array.length())
            .mapNotNull { array.optJSONObject(it)?.let(::station) }
            .distinctBy { it.streamUrl }
    }

    /** Liste de styles ; lève [JSONException] si le texte n'est pas un tableau JSON. Écarte les styles trop rares ou illisibles. */
    fun parseTags(text: String): List<DirectoryTag> {
        val array = JSONArray(text)
        return (0 until array.length())
            .mapNotNull { array.optJSONObject(it) }
            .map { DirectoryTag(field(it, "name").lowercase(), it.optInt("stationcount", 0)) }
            .filter { it.name.length >= MIN_TAG_LENGTH && it.stationCount >= MIN_TAG_STATIONS && ',' !in it.name }
            .distinctBy { it.name }
    }

    private const val MIN_TAG_LENGTH = 2
    private const val MIN_TAG_STATIONS = 3

    /** Réponse de `/json/url/{stationuuid}` : l'URL du flux, ou null si l'annuaire n'a pas pu la fournir. */
    fun parseClickUrl(text: String): String? {
        val json = JSONObject(text)
        return if (json.optBoolean("ok", false)) absoluteUrl(json, "url") else null
    }

    private fun station(json: JSONObject): DirectoryStation? {
        val uuid = field(json, "stationuuid")
        val name = field(json, "name")
        val stream = absoluteUrl(json, "url_resolved") ?: absoluteUrl(json, "url")
        return if (uuid.isEmpty() || name.isEmpty() || stream == null) {
            null
        } else {
            DirectoryStation(
                uuid = uuid,
                name = name,
                streamUrl = stream,
                logoUrl = absoluteUrl(json, "favicon"),
                country = field(json, "country"),
                codec = field(json, "codec").uppercase(),
                bitrate = json.optInt("bitrate", 0).coerceAtLeast(0),
                tags = field(json, "tags").split(',').map { it.trim().lowercase() }.filter { it.isNotEmpty() }.distinct(),
                clickCount = json.optInt("clickcount", 0).coerceAtLeast(0),
                homepage = absoluteUrl(json, "homepage"),
                language = field(json, "language").split(',').first().trim().lowercase()
            )
        }
    }

    private fun field(json: JSONObject, key: String): String = if (json.isNull(key)) "" else json.optString(key).trim()

    /** URL http(s) complète : l'annuaire contient aussi des adresses sans schéma ou invalides, qu'on écarte. */
    private fun absoluteUrl(json: JSONObject, key: String): String? {
        val value = field(json, key)
        return if ("://" in value) StreamUrl.normalize(value) else null
    }
}

/** Construction des chemins de requête de l'API Radio Browser. */
object RadioBrowserQuery {
    /** Longueur minimale de la recherche : en dessous, aucune requête n'est envoyée. */
    const val MIN_LENGTH = 2
    const val LIMIT = 30

    /** Chemin de la recherche par nom, ou null si le texte est trop court. Les stations en panne sont masquées. */
    fun search(name: String): String? {
        val text = name.trim()
        return if (text.length < MIN_LENGTH) {
            null
        } else {
            "/json/stations/search?name=${encode(text)}&hidebroken=true&order=clickcount&reverse=true&limit=$LIMIT"
        }
    }

    /** Nombre de styles proposés à l'exploration. */
    const val TAG_LIMIT = 300

    /** Nombre de stations demandées par style pour chercher des radios similaires. */
    const val SIMILAR_POOL = 60

    /** Chemin de la liste des styles, du plus fourni au plus rare. */
    fun tags(): String = "/json/tags?order=stationcount&reverse=true&hidebroken=true&limit=$TAG_LIMIT"

    /** Chemin des stations qui portent tous les [tags] (et, si renseignés, le pays et la langue), les plus écoutées d'abord. */
    fun byTags(tags: List<String>, filters: DirectoryFilters = DirectoryFilters(), limit: Int = LIMIT): String {
        val list = tags.joinToString(",") { encode(it) }
        val country = filters.country.trim().takeIf { it.isNotEmpty() }?.let { "&country=${encode(it)}" }.orEmpty()
        val language = filters.language.trim().takeIf { it.isNotEmpty() }?.let { "&language=${encode(it)}" }.orEmpty()
        val rest = "&hidebroken=true&order=clickcount&reverse=true&limit=$limit"
        return "/json/stations/search?tagList=$list&tagExact=true$country$language$rest"
    }

    /** Chemin des stations de l'annuaire qui ont exactement ce flux (pour retrouver les styles d'une station saisie). */
    fun byUrl(url: String): String = "/json/stations/byurl?url=${encode(url)}&hidebroken=true"

    /** Chemin qui comptabilise un clic et renvoie l'URL du flux (bonne pratique demandée par l'annuaire). */
    fun click(uuid: String): String = "/json/url/${encode(uuid)}"

    // La variante avec Charset n'existe qu'à partir de l'API 33 : on passe le nom du jeu de caractères.
    private fun encode(value: String): String = java.net.URLEncoder.encode(value, "UTF-8").replace("+", "%20")
}

/** Variantes de qualité d'une station de l'annuaire : les résultats qui portent le même nom avec un autre flux. */
object DirectoryVariants {
    /** Nombre maximal de flux proposés à l'ajout. */
    const val MAX_STREAMS = 4

    /**
     * Brouillon de station pour [chosen] : le flux choisi d'abord, puis les autres flux de [results] au même nom
     * (casse et espaces ignorés), du plus gros débit au plus petit, chacun libellé par son débit et son codec.
     */
    fun draftFor(chosen: DirectoryStation, results: List<DirectoryStation>): StationDraft {
        val key = normalize(chosen.name)
        val others = results
            .filter { it.streamUrl != chosen.streamUrl && normalize(it.name) == key }
            .distinctBy { it.streamUrl }
            .sortedByDescending { it.bitrate }
            .take(MAX_STREAMS - 1)
        val streams = if (others.isEmpty()) emptyList() else (listOf(chosen) + others).map { StreamVariant(label(it), it.streamUrl) }
        return StationDraft(chosen.name, chosen.streamUrl, chosen.logoUrl, streams, chosen.tags)
    }

    /** « 128 kbit/s MP3 », « MP3 » sans débit connu, vide sans rien. */
    fun label(station: DirectoryStation): String =
        listOfNotNull(station.bitrate.takeIf { it > 0 }?.let { "$it kbit/s" }, station.codec.ifEmpty { null }).joinToString(" ")

    private fun normalize(name: String): String = name.trim().lowercase().replace(Regex("\\s+"), " ")
}
