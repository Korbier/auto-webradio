package fr.korbier.autowebradio.ui

import fr.korbier.autowebradio.PairedDevice
import fr.korbier.autowebradio.Station

/**
 * Appareils appairés proposés pour la lecture Bluetooth (AA-07), stations qu'on peut leur associer et réaction
 * à l'interrupteur (qui gère la permission).
 */
data class BluetoothChoices(val devices: List<PairedDevice>, val stations: List<Station>, val onToggle: (Boolean) -> Unit)
