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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import fr.korbier.autowebradio.ui.AutoWebradioTheme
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
            AutoWebradioTheme {
                val context = LocalContext.current
                val repository = remember { StationRepository(SharedPreferencesStationStore(context)) }
                val playback = remember { PlaybackConnection(context) }
                var stations by remember { mutableStateOf(repository.all()) }
                DisposableEffect(playback) { onDispose { playback.release() } }
                val scope = rememberCoroutineScope()

                val exportLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument("audio/x-mpegurl")
                ) { uri ->
                    if (uri != null) {
                        scope.launch {
                            val ok = withContext(Dispatchers.IO) { writeText(context, uri, StationM3u.export(repository.all())) }
                            toast(if (ok) R.string.export_done else R.string.export_failed)
                        }
                    }
                }
                val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                    if (uri != null) {
                        scope.launch {
                            val text = withContext(Dispatchers.IO) { readText(context, uri) }
                            val drafts = text?.let(StationM3u::parse).orEmpty()
                            if (drafts.isEmpty()) {
                                toast(R.string.import_empty)
                            } else {
                                val added = repository.import(drafts)
                                stations = repository.all()
                                Toast.makeText(context, getString(R.string.import_done, added), Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }

                StationListScreen(
                    stations = stations,
                    playback = playback.state,
                    onPlayStation = playback::play,
                    onTogglePlayPause = playback::togglePlayPause,
                    onDeleteStation = { station ->
                        playback.stopIfPlaying(station.id)
                        repository.remove(station.id)
                        stations = repository.all()
                    },
                    onReorder = { ids ->
                        repository.reorder(ids)
                        stations = repository.all()
                    },
                    onEditStation = { station, name, url, logoUrl ->
                        if (url != station.url) playback.stopIfPlaying(station.id)
                        repository.update(station.id, name, url, logoUrl)
                        stations = repository.all()
                    },
                    onImport = { importLauncher.launch(arrayOf("*/*")) },
                    onExport = { exportLauncher.launch("stations.m3u") },
                    probeStream = { input -> StreamProbe.probe(input) },
                    onAddStation = { name, url, logoUrl ->
                        repository.add(name, url, logoUrl)
                        stations = repository.all()
                    }
                )
            }
        }
    }

    private fun toast(message: Int) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    private fun writeText(context: Context, uri: Uri, text: String): Boolean = runCatching {
        context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) } != null
    }.getOrDefault(false)

    private fun readText(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
    }.getOrNull()
}
