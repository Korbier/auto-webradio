package fr.korbier.autowebradio.ui

import fr.korbier.autowebradio.PairedDevice

/** Appareils appairés proposés pour la lecture Bluetooth (AA-07) et réaction à l'interrupteur (qui gère la permission). */
data class BluetoothChoices(val devices: List<PairedDevice>, val onToggle: (Boolean) -> Unit)
