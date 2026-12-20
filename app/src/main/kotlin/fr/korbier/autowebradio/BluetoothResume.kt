package fr.korbier.autowebradio

import kotlin.random.Random

/** Lancement de la radio à la connexion d'un des appareils Bluetooth choisis (AA-07). */
object BluetoothResume {
    /** Valeurs spéciales de [BluetoothTrigger.stationId] (aucun identifiant de station ne peut les prendre : ce sont des UUID). */
    const val RANDOM = "random"
    const val RANDOM_FAVORITE = "random-favorite"

    /**
     * Identifiant de la station à lancer, ou null si rien ne doit démarrer : l'option est désactivée, l'appareil
     * qui se connecte n'est pas l'un de ceux choisis, ou aucune station n'est utilisable. L'appareil peut avoir une
     * radio associée, ou un tirage au sort ([RANDOM], [RANDOM_FAVORITE] ; sans favori, tirage dans toute la liste) ;
     * à défaut (ou si la radio a été supprimée), la dernière radio écoutée repart.
     */
    fun stationToPlay(
        connectedAddress: String?,
        settings: AppSettings,
        stations: List<Station>,
        last: LastPlayback?,
        random: Random = Random
    ): String? {
        val trigger = settings.bluetoothDevices.firstOrNull { connectedAddress.equals(it.address, ignoreCase = true) }
        if (!settings.bluetoothPlay || trigger == null) return null
        val drawn = when (trigger.stationId) {
            RANDOM -> TagFilter.random(stations, last?.stationId, random)?.id
            RANDOM_FAVORITE ->
                TagFilter.random(stations.filter { it.favorite }.ifEmpty { stations }, last?.stationId, random)?.id
            else -> null
        }
        val candidates = listOfNotNull(drawn, trigger.stationId, last?.stationId)
        return candidates.firstOrNull { id -> stations.any { it.id == id } }
    }
}
