package fr.korbier.autowebradio

import java.io.IOException
import org.json.JSONException

/** Récupère le texte d'une URL (abstraction pour tester le client sans réseau). Lève [IOException] en cas d'échec. */
fun interface TextFetcher {
    fun fetch(url: String): String
}

/** Le serveur a répondu avec un code d'erreur HTTP. */
class HttpStatusException(val code: Int) : IOException("HTTP $code")

/** Issue d'une recherche dans l'annuaire. */
sealed interface SearchOutcome {
    /** Réponse valide, éventuellement vide. */
    data class Found(val stations: List<DirectoryStation>) : SearchOutcome

    /** Aucun serveur n'a répondu : pas de connexion, ou annuaire injoignable. */
    data object Offline : SearchOutcome

    /** Des serveurs ont répondu mais avec une erreur ou un contenu illisible. */
    data object Unavailable : SearchOutcome
}

/** Issue d'une requête de l'annuaire qui ne renvoie pas une liste de stations. */
sealed interface Lookup<out T> {
    data class Found<T>(val value: T) : Lookup<T>

    /** Aucun serveur n'a répondu. */
    data object Offline : Lookup<Nothing>

    /** Des serveurs ont répondu mais avec une erreur ou un contenu illisible. */
    data object Unavailable : Lookup<Nothing>
}

/**
 * Client de l'API Radio Browser : essaie les serveurs dans l'ordre fourni et passe au suivant en cas d'échec
 * (ST-10). Appels bloquants, à lancer hors du thread principal.
 */
class RadioBrowserClient(private val servers: () -> List<String>, private val fetcher: TextFetcher) {

    fun search(name: String): SearchOutcome {
        val path = RadioBrowserQuery.search(name) ?: return SearchOutcome.Found(emptyList())
        return when (val reply = request(path, ContentFilter::stations)) {
            is Reply.Ok -> SearchOutcome.Found(reply.value)
            Reply.NoAnswer -> SearchOutcome.Offline
            Reply.BadAnswer -> SearchOutcome.Unavailable
        }
    }

    /** Les styles de l'annuaire, du plus fourni au plus rare. */
    fun tags(): Lookup<List<DirectoryTag>> = lookup(RadioBrowserQuery.tags(), ContentFilter::tags)

    /** Les stations qui portent tous les [tags] (et respectent les [filters]), les plus écoutées d'abord. */
    fun searchByTags(tags: List<String>, filters: DirectoryFilters = DirectoryFilters()): SearchOutcome {
        if (tags.isEmpty()) return SearchOutcome.Found(emptyList())
        return when (val reply = request(RadioBrowserQuery.byTags(tags, filters), ContentFilter::stations)) {
            is Reply.Ok -> SearchOutcome.Found(reply.value)
            Reply.NoAnswer -> SearchOutcome.Offline
            Reply.BadAnswer -> SearchOutcome.Unavailable
        }
    }

    /**
     * Styles et logo de l'annuaire pour le flux de [station] (une seule requête, le logo est dans la même réponse) ;
     * rien si l'annuaire ne la connaît pas. Une adresse privée ([StreamUrl.isShareable]) n'est jamais envoyée.
     */
    fun tagsFor(station: Station): Lookup<DirectoryInfo> {
        val url = station.streams.first().url
        if (!StreamUrl.isShareable(url)) return Lookup.Found(DirectoryInfo(emptyList()))
        return lookup(RadioBrowserQuery.byUrl(url)) { text ->
            val found = RadioBrowserJson.parseStations(text)
            val main = found.firstOrNull { it.tags.isNotEmpty() } ?: found.firstOrNull()
            DirectoryInfo(main?.tags.orEmpty(), found.firstNotNullOfOrNull { it.logoUrl }, main?.info() ?: StationInfo())
        }
    }

    /**
     * Radios proches de [station] : on la retrouve dans l'annuaire (par flux, à défaut par nom), on reprend ses
     * styles, puis on classe les stations qui en partagent par nombre de styles communs et popularité. Résultat vide
     * (sans styles) quand la station n'est pas dans l'annuaire ou n'y a aucun style.
     */
    fun similar(station: Station): Lookup<SimilarResult> {
        val none = Lookup.Found(SimilarResult(emptyList(), emptyList()))
        val path = RadioBrowserQuery.search(station.name) ?: return none
        val reply = request(path, ContentFilter::stations)
        val reference = (reply as? Reply.Ok)?.let { SimilarStations.reference(station, it.value) }
        return when {
            reply is Reply.NoAnswer -> Lookup.Offline
            reply is Reply.BadAnswer -> Lookup.Unavailable
            reference == null || reference.tags.isEmpty() -> none
            else -> candidates(reference).let { pool ->
                if (pool == null) Lookup.Unavailable else Lookup.Found(SimilarResult(reference.tags, SimilarStations.rank(reference, pool)))
            }
        }
    }

    /** Stations qui portent chacun des premiers styles de [reference] ; null si aucune requête n'a abouti. */
    private fun candidates(reference: DirectoryStation): List<DirectoryStation>? {
        val replies = reference.tags.take(SimilarStations.MAX_TAGS).map {
            request(RadioBrowserQuery.byTags(listOf(it), limit = RadioBrowserQuery.SIMILAR_POOL), ContentFilter::stations)
        }
        val ok = replies.filterIsInstance<Reply.Ok<List<DirectoryStation>>>()
        return if (ok.isEmpty()) null else ok.flatMap { it.value }
    }

    private fun <T : Any> lookup(path: String, parse: (String) -> T?): Lookup<T> = when (val reply = request(path, parse)) {
        is Reply.Ok -> Lookup.Found(reply.value)
        Reply.NoAnswer -> Lookup.Offline
        Reply.BadAnswer -> Lookup.Unavailable
    }

    /**
     * Comptabilise un clic sur la station (écoute ou ajout, bonne pratique de l'annuaire) et retourne l'URL du flux,
     * ou null si l'annuaire n'a pas répondu : l'appelant garde alors l'URL déjà connue.
     */
    fun resolve(uuid: String): String? = (request(RadioBrowserQuery.click(uuid), RadioBrowserJson::parseClickUrl) as? Reply.Ok)?.value

    private sealed interface Reply<out T> {
        data class Ok<T>(val value: T) : Reply<T>

        data object NoAnswer : Reply<Nothing>

        data object BadAnswer : Reply<Nothing>
    }

    private fun <T : Any> request(path: String, parse: (String) -> T?): Reply<T> {
        var answered = false
        for (host in servers().take(MAX_ATTEMPTS)) {
            try {
                val value = parse(fetcher.fetch("https://$host$path"))
                if (value != null) return Reply.Ok(value)
                answered = true
            } catch (ignored: HttpStatusException) {
                answered = true
            } catch (ignored: JSONException) {
                answered = true
            } catch (ignored: IOException) {
                // Serveur injoignable : on essaie le suivant.
            }
        }
        return if (answered) Reply.BadAnswer else Reply.NoAnswer
    }

    private companion object {
        /** Au plus trois serveurs par requête, pour borner l'attente quand le réseau est mauvais. */
        const val MAX_ATTEMPTS = 3
    }
}
