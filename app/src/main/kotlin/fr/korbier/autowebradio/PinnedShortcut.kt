package fr.korbier.autowebradio

import android.content.Context
import android.content.Intent
import android.content.pm.ShortcutManager
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat

/** Ce que devient le lancement d'un raccourci d'accueil : lire la station, ou expliquer pourquoi il est inopérant. */
sealed interface ShortcutLaunch {
    data class Play(val station: Station) : ShortcutLaunch

    /** La station a été supprimée ou n'est plus épinglée. */
    data object Unavailable : ShortcutLaunch
}

/** Raccourci d'écran d'accueil d'une station épinglée : il lance la lecture même si l'application n'est pas ouverte. */
object PinnedShortcut {
    const val ACTION_PLAY_STATION = "fr.korbier.autowebradio.action.PLAY_STATION"
    private const val EXTRA_STATION_ID = "station_id"
    private const val ID_PREFIX = "pinned-"

    /** Le raccourci ne fonctionne que tant que la station existe et reste épinglée. */
    fun resolve(stations: List<Station>, stationId: String?): ShortcutLaunch {
        val station = stations.firstOrNull { it.id == stationId && it.pinned }
        return if (station != null) ShortcutLaunch.Play(station) else ShortcutLaunch.Unavailable
    }

    /** Identifiant de la station visée par l'intent d'un raccourci ; null si l'intent n'en est pas un. */
    fun stationId(intent: Intent): String? =
        if (intent.action == ACTION_PLAY_STATION) intent.getStringExtra(EXTRA_STATION_ID).orEmpty() else null

    fun isSupported(context: Context): Boolean = ShortcutManagerCompat.isRequestPinShortcutSupported(context)

    /** Demande au lanceur d'ajouter le raccourci (l'utilisateur confirme dans le lanceur). */
    fun request(context: Context, station: Station): Boolean {
        val intent = Intent(context, MainActivity::class.java).setAction(ACTION_PLAY_STATION).putExtra(EXTRA_STATION_ID, station.id)
        val info = ShortcutInfoCompat.Builder(context, ID_PREFIX + station.id)
            .setShortLabel(station.name)
            .setLongLabel(station.name)
            .setIcon(IconCompat.createWithResource(context, R.mipmap.ic_launcher))
            .setIntent(intent)
            .build()
        return ShortcutManagerCompat.requestPinShortcut(context, info, null)
    }

    /** Réactive le raccourci d'une station épinglée de nouveau (sans effet s'il n'a jamais été créé). */
    fun enable(context: Context, stationId: String) {
        runCatching { context.getSystemService(ShortcutManager::class.java)?.enableShortcuts(listOf(ID_PREFIX + stationId)) }
    }

    /** Désactive les raccourcis de ces stations : le lanceur affiche le message au lieu de lancer l'application. */
    fun disable(context: Context, stationIds: List<String>) {
        if (stationIds.isEmpty()) return
        val message = context.getString(R.string.shortcut_disabled)
        runCatching { ShortcutManagerCompat.disableShortcuts(context, stationIds.map { ID_PREFIX + it }, message) }
    }
}
