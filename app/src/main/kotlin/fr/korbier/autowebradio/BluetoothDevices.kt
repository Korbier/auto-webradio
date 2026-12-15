package fr.korbier.autowebradio

import android.Manifest
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/** Permission d'exécution à demander à l'activation de l'option (Android 12 et plus ; avant, elle est accordée à l'installation). */
val BLUETOOTH_PERMISSION: String? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Manifest.permission.BLUETOOTH_CONNECT else null

fun hasBluetoothPermission(context: Context): Boolean =
    BLUETOOTH_PERMISSION == null || ContextCompat.checkSelfPermission(context, BLUETOOTH_PERMISSION) == PackageManager.PERMISSION_GRANTED

/** Appareils déjà appairés au téléphone, parmi lesquels l'utilisateur choisit son véhicule ; vide sans permission. */
fun pairedBluetoothDevices(context: Context): List<PairedDevice> {
    val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
    return if (adapter == null || !hasBluetoothPermission(context)) {
        emptyList()
    } else {
        runCatching {
            @Suppress("MissingPermission")
            adapter.bondedDevices.orEmpty().map { PairedDevice(it.name ?: it.address, it.address) }.sortedBy { it.name.lowercase() }
        }.getOrDefault(emptyList())
    }
}
