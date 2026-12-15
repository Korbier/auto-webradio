package fr.korbier.autowebradio

import java.util.UUID

/** Stockage brut du texte des stations (abstraction pour pouvoir tester sans Android). */
interface StationStore {
    /** Retourne null tant que rien n'a jamais été enregistré (premier lancement). */
    fun read(): String?

    fun write(value: String)
}

/** Liste des stations, stockée localement uniquement (ST-01), partagée entre l'écran et le service. */
class StationRepository(private val store: StationStore) {

    /** Au premier lancement, la station de référence est pré-enregistrée (ST-08) ; elle reste supprimable. */
    @Synchronized
    fun all(): List<Station> {
        val raw = store.read() ?: return save(listOf(DEFAULT_STATION))
        return StationCodec.decode(raw).sortedBy { it.position }
    }

    fun find(id: String): Station? = all().firstOrNull { it.id == id }

    @Synchronized
    fun add(name: String, url: String, logoUrl: String? = null): Station {
        val current = all()
        val station = Station(UUID.randomUUID().toString(), name, url, logoUrl, current.size)
        save(current + station)
        return station
    }

    /** Retourne false si aucune station n'a cet identifiant. */
    @Synchronized
    fun remove(id: String): Boolean {
        val current = all()
        val remaining = current.filterNot { it.id == id }
        if (remaining.size == current.size) return false
        save(remaining)
        return true
    }

    /** Modifie nom, flux et logo en conservant l'identifiant et la position. Retourne null si la station n'existe pas. */
    @Synchronized
    fun update(id: String, name: String, url: String, logoUrl: String?): Station? {
        val current = all()
        val existing = current.firstOrNull { it.id == id } ?: return null
        val updated = existing.copy(name = name, url = url, logoUrl = logoUrl)
        save(current.map { if (it.id == id) updated else it })
        return updated
    }

    /**
     * Applique un nouvel ordre (ST-07), repris tel quel par Android Auto et le zapping.
     * Les identifiants inconnus sont ignorés, les stations omises restent à la suite dans leur ordre actuel.
     */
    @Synchronized
    fun reorder(orderedIds: List<String>) {
        val current = all()
        val byId = current.associateBy { it.id }
        val ordered = orderedIds.distinct().mapNotNull { byId[it] }
        val rest = current.filter { it.id !in ordered.map(Station::id).toSet() }
        save(ordered + rest)
    }

    /** Ajoute les stations importées (ST-09) dont le flux n'est pas déjà dans la liste ; retourne le nombre ajouté. */
    @Synchronized
    fun import(drafts: List<StationDraft>): Int {
        val current = all()
        val known = current.map { it.url }.toMutableSet()
        val added = drafts.filter { known.add(it.url) }.map { Station(UUID.randomUUID().toString(), it.name, it.url, it.logoUrl) }
        if (added.isNotEmpty()) save(current + added)
        return added.size
    }

    private fun save(stations: List<Station>): List<Station> {
        val normalized = stations.mapIndexed { index, station -> station.copy(position = index) }
        store.write(StationCodec.encode(normalized))
        return normalized
    }

    companion object {
        val DEFAULT_STATION = Station(
            id = "algorythme",
            name = "Algorythme Drum n Bass",
            url = "https://radio9.pro-fhi.net/live/Drum&Bass"
        )
    }
}
