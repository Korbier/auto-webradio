package fr.korbier.autowebradio

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/**
 * Notifications discrètes de l'importation des tags : « Importation des tags pour les stations x, y… » pendant la passe,
 * puis « Tags importés ». [enabled] est relu à chaque événement (réglage de l'écran de paramètres).
 */
class TagImportNotifier(private val context: Context, private val enabled: () -> Boolean) : TagEnrichment.Progress {
    override fun onStart(stations: List<Station>) {
        if (!enabled()) return
        val text = context.getString(R.string.tag_import_running, TagEnrichment.namesSummary(stations))
        show(builder().setContentText(text).setStyle(NotificationCompat.BigTextStyle().bigText(text)).setOngoing(true))
    }

    override fun onFinish(done: Int) {
        NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID)
        if (done > 0 && enabled()) {
            show(builder().setContentText(context.getString(R.string.tag_import_done)).setTimeoutAfter(DONE_TIMEOUT_MS))
        }
    }

    private fun builder(): NotificationCompat.Builder {
        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = context.getString(R.string.tag_import_channel)
            manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, name, NotificationManager.IMPORTANCE_LOW))
        }
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.app_name))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOnlyAlertOnce(true)
            .setSilent(true)
    }

    @SuppressLint("MissingPermission") // Vérifiée juste avant ; sans elle, rien n'est affiché.
    private fun show(builder: NotificationCompat.Builder) {
        val granted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (granted) NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, builder.build())
    }

    private companion object {
        const val CHANNEL_ID = "tag_import"
        const val NOTIFICATION_ID = 2
        const val DONE_TIMEOUT_MS = 6_000L
    }
}
