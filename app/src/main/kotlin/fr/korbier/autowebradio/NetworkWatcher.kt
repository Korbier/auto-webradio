package fr.korbier.autowebradio

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities

/** Suit la connexion par défaut du système : appelle [onValidated] dès qu'une connexion valide (re)devient disponible. */
class NetworkWatcher(context: Context, private val onValidated: () -> Unit) {

    private val manager = context.getSystemService(ConnectivityManager::class.java)

    @Volatile
    var isAvailable: Boolean = currentlyValidated()
        private set

    private val callback = object : ConnectivityManager.NetworkCallback() {
        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            val validated = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            val wasAvailable = isAvailable
            isAvailable = validated
            if (validated && !wasAvailable) onValidated()
        }

        override fun onLost(network: Network) {
            isAvailable = false
        }
    }

    fun start() = manager.registerDefaultNetworkCallback(callback)

    fun stop() = manager.unregisterNetworkCallback(callback)

    private fun currentlyValidated(): Boolean {
        val capabilities = manager.getNetworkCapabilities(manager.activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }
}
