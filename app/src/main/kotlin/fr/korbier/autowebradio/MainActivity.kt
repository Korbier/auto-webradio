package fr.korbier.autowebradio

import android.Manifest
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import fr.korbier.autowebradio.ui.AutoWebradioTheme
import fr.korbier.autowebradio.ui.StationListActions
import fr.korbier.autowebradio.ui.StationListScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        setContent {
            AutoWebradioTheme { AutoWebradioApp() }
        }
    }
}

@Composable
private fun AutoWebradioApp() {
    val context = LocalContext.current
    val repository = remember { StationRepository(SharedPreferencesStationStore(context)) }
    val playback = remember { PlaybackConnection(context) }
    var stations by remember { mutableStateOf(repository.all()) }
    DisposableEffect(playback) { onDispose { playback.release() } }
    val refresh = { stations = repository.all() }
    val (importList, exportList) = rememberImportExport(repository, refresh)

    StationListScreen(
        stations = stations,
        playback = playback.state,
        actions = StationListActions(
            onPlayStation = playback::play,
            onTogglePlayPause = playback::togglePlayPause,
            onDeleteStation = { station ->
                playback.stopIfPlaying(station.id)
                repository.remove(station.id)
                refresh()
            },
            onReorder = { ids ->
                repository.reorder(ids)
                refresh()
            },
            probeStream = { input -> StreamProbe.probe(input) },
            onAddStation = { name, url, logoUrl ->
                repository.add(name, url, logoUrl)
                refresh()
            },
            onEditStation = { station, name, url, logoUrl ->
                if (url != station.url) playback.stopIfPlaying(station.id)
                repository.update(station.id, name, url, logoUrl)
                refresh()
            },
            onImport = importList,
            onExport = exportList
        )
    )
}

/** Sélecteurs de fichiers système pour l'import et l'export .m3u (ST-09) ; retourne (importer, exporter). */
@Composable
private fun rememberImportExport(repository: StationRepository, onChanged: () -> Unit): Pair<() -> Unit, () -> Unit> {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    fun toast(message: String) = Toast.makeText(context, message, Toast.LENGTH_LONG).show()

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/x-mpegurl")) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) { writeText(context, uri, StationM3u.export(repository.all())) }
                toast(context.getString(if (ok) R.string.export_done else R.string.export_failed))
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val drafts = withContext(Dispatchers.IO) { readText(context, uri) }?.let(StationM3u::parse).orEmpty()
                if (drafts.isEmpty()) {
                    toast(context.getString(R.string.import_empty))
                } else {
                    val added = repository.import(drafts)
                    onChanged()
                    toast(context.getString(R.string.import_done, added))
                }
            }
        }
    }
    return Pair({ importLauncher.launch(arrayOf("*/*")) }, { exportLauncher.launch("stations.m3u") })
}

private fun writeText(context: Context, uri: Uri, text: String): Boolean = runCatching {
    context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) } != null
}.getOrDefault(false)

private fun readText(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
}.getOrNull()
