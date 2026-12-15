package fr.korbier.autowebradio

/** Relance de la lecture à la connexion Bluetooth du véhicule choisi (AA-07). */
object BluetoothResume {
    /**
     * Vrai si la radio doit repartir : l'option est activée, l'appareil qui se connecte est celui choisi,
     * la lecture était en cours à la dernière coupure et ne joue pas déjà. Une radio en pause le reste.
     */
    fun shouldResume(connectedAddress: String?, settings: AppSettings, last: LastPlayback?, alreadyPlaying: Boolean): Boolean {
        val chosen = settings.bluetoothDevice?.address
        val sameDevice = chosen != null && connectedAddress.equals(chosen, ignoreCase = true)
        return settings.bluetoothPlay && sameDevice && !alreadyPlaying && last?.wasPlaying == true
    }
}
