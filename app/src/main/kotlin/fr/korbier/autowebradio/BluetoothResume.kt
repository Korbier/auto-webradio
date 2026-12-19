package fr.korbier.autowebradio

/** Lancement de la radio à la connexion d'un des appareils Bluetooth choisis (AA-07). */
object BluetoothResume {
    /**
     * Identifiant de la station à lancer, ou null si rien ne doit démarrer : l'option est désactivée, l'appareil
     * qui se connecte n'est pas l'un de ceux choisis, ou aucune station n'est utilisable. L'appareil peut avoir une
     * radio associée ; à défaut (ou si elle a été supprimée), la dernière radio écoutée repart.
     */
    fun stationToPlay(connectedAddress: String?, settings: AppSettings, stations: List<Station>, last: LastPlayback?): String? {
        val trigger = settings.bluetoothDevices.firstOrNull { connectedAddress.equals(it.address, ignoreCase = true) }
        if (!settings.bluetoothPlay || trigger == null) return null
        val candidates = listOfNotNull(trigger.stationId, last?.stationId)
        return candidates.firstOrNull { id -> stations.any { it.id == id } }
    }
}
