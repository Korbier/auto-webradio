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

    /** Liste affichée, jouée et exposée à Android Auto : la station épinglée en tête, les autres dans l'ordre manuel. */
    @Synchronized
    fun all(): List<Station> = stored.sortedByDescending { it.pinned }

    /** Ordre manuel, sans l'épinglage : une station désépinglée retrouve sa place. */
    private val stored: List<Station>
        get() {
            // Au premier lancement, la station de référence est pré-enregistrée (ST-08) ; elle reste supprimable.
            val raw = store.read() ?: return save(listOf(DEFAULT_STATION))
            return StationCodec.decode(raw).sortedBy { it.position }
        }

    /**
     * Épingle ou désépingle une station ; une seule est épinglée, en épingler une autre désépingle la précédente.
     * Retourne null si la station n'existe pas.
     */
    @Synchronized
    fun setPinned(id: String, pinned: Boolean): Station? {
        val current = stored
        if (current.none { it.id == id }) return null
        val updated = current.map { it.copy(pinned = pinned && it.id == id) }
        save(updated)
        return updated.first { it.id == id }
    }

    fun find(id: String): Station? = all().firstOrNull { it.id == id }

    /** Ajoute une station avec ses flux (le premier est le flux par défaut). */
    @Synchronized
    fun add(name: String, streams: List<StreamVariant>, logoUrl: String? = null): Station {
        val current = stored
        val station = Station(UUID.randomUUID().toString(), name, streams, logoUrl, current.size)
        save(current + station)
        return station
    }

    /** Retourne false si aucune station n'a cet identifiant. */
    @Synchronized
    fun remove(id: String): Boolean {
        val current = stored
        val remaining = current.filterNot { it.id == id }
        if (remaining.size == current.size) return false
        save(remaining)
        return true
    }

    /**
     * Modifie nom, flux et logo en conservant l'identifiant et la position. Le flux choisi est conservé s'il est
     * toujours dans la liste, sinon le premier est choisi. Retourne null si la station n'existe pas.
     */
    @Synchronized
    fun update(id: String, name: String, streams: List<StreamVariant>, logoUrl: String?): Station? {
        val current = stored
        val existing = current.firstOrNull { it.id == id } ?: return null
        val selected = streams.indexOfFirst { it.url == existing.url }.coerceAtLeast(0)
        val updated = existing.copy(name = name, streams = streams, logoUrl = logoUrl, selected = selected)
        save(current.map { if (it.id == id) updated else it })
        return updated
    }

    /** Mémorise le flux choisi pour la station. Retourne null si la station n'existe pas. */
    @Synchronized
    fun select(id: String, index: Int): Station? {
        val current = stored
        val existing = current.firstOrNull { it.id == id } ?: return null
        val updated = existing.copy(selected = index.coerceIn(existing.streams.indices))
        save(current.map { if (it.id == id) updated else it })
        return updated
    }

    /**
     * Applique un nouvel ordre (ST-07), repris tel quel par Android Auto et le zapping.
     * Les identifiants inconnus sont ignorés, les stations omises restent à la suite dans leur ordre actuel.
     * La station épinglée n'est pas déplacée.
     */
    @Synchronized
    fun reorder(orderedIds: List<String>) {
        val current = stored
        val byId = current.associateBy { it.id }
        val ordered = orderedIds.distinct().mapNotNull { byId[it] }.filterNot { it.pinned }
        val rest = current.filter { !it.pinned && it.id !in ordered.map(Station::id).toSet() }
        // La station épinglée garde sa place dans l'ordre manuel : le glisser-déposer ne la concerne pas.
        val result = (ordered + rest).toMutableList()
        current.forEachIndexed { index, station -> if (station.pinned) result.add(index.coerceAtMost(result.size), station) }
        save(result)
    }

    /** Ajoute les stations importées (ST-09) dont le flux n'est pas déjà dans la liste ; retourne le nombre ajouté. */
    @Synchronized
    fun import(drafts: List<StationDraft>): Int {
        val current = stored
        val known = current.flatMap { station -> station.streams.map { it.url } }.toMutableSet()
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

/** Ajoute une station à flux unique. */
fun StationRepository.add(name: String, url: String, logoUrl: String? = null): Station = add(name, listOf(StreamVariant("", url)), logoUrl)

/** Modifie une station en lui donnant un flux unique. */
fun StationRepository.update(id: String, name: String, url: String, logoUrl: String?): Station? =
    update(id, name, listOf(StreamVariant("", url)), logoUrl)
