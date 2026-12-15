package fr.korbier.autowebradio

import java.net.InetAddress
import java.net.UnknownHostException
import kotlin.random.Random

/**
 * Serveurs miroirs de Radio Browser : découverte par le DNS `all.api.radio-browser.info` (répartition de charge
 * demandée par l'annuaire), avec une liste de secours si le DNS ne répond pas.
 */
object RadioBrowserServers {
    const val DISCOVERY_HOST = "all.api.radio-browser.info"
    const val DOMAIN_SUFFIX = ".api.radio-browser.info"

    /** Serveurs connus, essayés après ceux qui ont été découverts (ou seuls si la découverte échoue). */
    val FALLBACK = listOf("de1.api.radio-browser.info", "de2.api.radio-browser.info", "fi1.api.radio-browser.info")

    /** Découverts dans un ordre aléatoire (charge répartie), puis les serveurs de secours non déjà présents. */
    fun order(discovered: List<String>, random: Random = Random.Default): List<String> {
        val primary = discovered.map { it.trim().lowercase() }.filter { it.endsWith(DOMAIN_SUFFIX) }.distinct().shuffled(random)
        return primary + FALLBACK.filterNot { it in primary }
    }

    /** Noms des serveurs obtenus par DNS (résolution inverse des adresses de `all.api`). Appel bloquant. */
    fun discoverByDns(): List<String> = try {
        InetAddress.getAllByName(DISCOVERY_HOST).map { it.canonicalHostName.orEmpty() }.filter { it.endsWith(DOMAIN_SUFFIX) }.distinct()
    } catch (ignored: UnknownHostException) {
        emptyList()
    }
}

/** Liste ordonnée des serveurs, découverte une seule fois par lancement de l'appli quand elle a abouti. */
class ServerList(private val discover: () -> List<String>, private val random: Random = Random.Default) {
    private var cached: List<String>? = null

    @Synchronized
    fun get(): List<String> {
        cached?.let { return it }
        val discovered = discover()
        val ordered = RadioBrowserServers.order(discovered, random)
        // Un échec de découverte n'est pas mémorisé : la prochaine recherche réessaiera le DNS.
        if (discovered.isNotEmpty()) cached = ordered
        return ordered
    }
}
