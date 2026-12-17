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
        return when (val reply = request(path, RadioBrowserJson::parseStations)) {
            is Reply.Ok -> SearchOutcome.Found(reply.value)
            Reply.NoAnswer -> SearchOutcome.Offline
            Reply.BadAnswer -> SearchOutcome.Unavailable
        }
    }

    /** Les styles de l'annuaire, du plus fourni au plus rare. */
    fun tags(): Lookup<List<DirectoryTag>> = lookup(RadioBrowserQuery.tags(), RadioBrowserJson::parseTags)

    /** Les stations qui portent tous les [tags] (et respectent les [filters]), les plus écoutées d'abord. */
    fun searchByTags(tags: List<String>, filters: DirectoryFilters = DirectoryFilters()): SearchOutcome {
        if (tags.isEmpty()) return SearchOutcome.Found(emptyList())
        return when (val reply = request(RadioBrowserQuery.byTags(tags, filters), RadioBrowserJson::parseStations)) {
            is Reply.Ok -> SearchOutcome.Found(reply.value)
            Reply.NoAnswer -> SearchOutcome.Offline
            Reply.BadAnswer -> SearchOutcome.Unavailable
        }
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
