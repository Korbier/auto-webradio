package fr.korbier.autowebradio

import android.Manifest
import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import fr.korbier.autowebradio.ui.AboutScreen
import fr.korbier.autowebradio.ui.AutoWebradioTheme
import fr.korbier.autowebradio.ui.EditActions
import fr.korbier.autowebradio.ui.FileActions
import fr.korbier.autowebradio.ui.PlaybackActions
import fr.korbier.autowebradio.ui.SettingsScreen
import fr.korbier.autowebradio.ui.StationListActions
import fr.korbier.autowebradio.ui.StationListScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Écrans de l'application, sans bibliothèque de navigation (trois écrans seulement). */
private enum class Screen { LIST, SETTINGS, ABOUT }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        setContent {
            val context = LocalContext.current
            val settingsRepository = remember { SettingsRepository(SharedPreferencesSettingsStore(context)) }
            var settings by remember { mutableStateOf(settingsRepository.load()) }
            var screen by rememberSaveable { mutableStateOf(Screen.LIST) }
            AutoWebradioTheme(settings.theme) {
                when (screen) {
                    Screen.LIST -> AutoWebradioApp { screen = Screen.SETTINGS }
                    Screen.SETTINGS -> SettingsScreen(
                        settings = settings,
                        onChange = {
                            settings = it
                            settingsRepository.save(it)
                        },
                        onAbout = { screen = Screen.ABOUT },
                        onBack = { screen = Screen.LIST }
                    )
                    Screen.ABOUT -> AboutScreen(versionName(context)) { screen = Screen.SETTINGS }
                }
            }
        }
    }
}

@Composable
private fun AutoWebradioApp(onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    val repository = remember { StationRepository(SharedPreferencesStationStore(context)) }
    val playback = remember { PlaybackConnection(context) }
    var stations by remember { mutableStateOf(repository.all()) }
    DisposableEffect(playback) { onDispose { playback.release() } }
    val activity = LocalActivity.current
    var searchHandled by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(playback) {
        val query = activity?.intent?.let(::voiceSearchQuery)
        if (!searchHandled && query != null) playback.playFromSearch(query)
        searchHandled = true
    }
    val refresh = { stations = repository.all() }
    val (importList, exportList) = rememberImportExport(repository, refresh)

    StationListScreen(
        stations = stations,
        playback = playback.state,
        actions = StationListActions(
            playback = PlaybackActions(
                onPlayStation = playback::play,
                onTogglePlayPause = playback::togglePlayPause,
                onNext = playback::next
            ),
            edit = EditActions(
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
                onDeleteStation = { station ->
                    playback.stopIfPlaying(station.id)
                    repository.remove(station.id)
                    refresh()
                },
                onReorder = { ids ->
                    repository.reorder(ids)
                    refresh()
                }
            ),
            files = FileActions(onImport = importList, onExport = exportList),
            onOpenSettings = onOpenSettings
        )
    )
}

private fun versionName(context: Context): String =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()

/** Sélecteurs de fichiers système pour l'import et l'export .m3u (ST-09) ; retourne (importer, exporter). */
@Composable
private fun rememberImportExport(repository: StationRepository, onChanged: () -> Unit): Pair<() -> Unit, () -> Unit> {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    fun toast(message: String) = Toast.makeText(context, message, Toast.LENGTH_LONG).show()

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("audio/x-mpegurl")) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) { writeText(context, uri, StationM3u.export(repository.all())) }
                toast(resources.getString(if (ok) R.string.export_done else R.string.export_failed))
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val drafts = withContext(Dispatchers.IO) { readText(context, uri) }?.let(StationM3u::parse).orEmpty()
                if (drafts.isEmpty()) {
                    toast(resources.getString(R.string.import_empty))
                } else {
                    val added = repository.import(drafts)
                    onChanged()
                    toast(resources.getString(R.string.import_done, added))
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

private const val ACTION_PLAY_FROM_SEARCH = "android.media.action.MEDIA_PLAY_FROM_SEARCH"

/** Requête d'une commande vocale « Mets [station] » (AA-05) ; null si l'intent n'en est pas une. */
private fun voiceSearchQuery(intent: Intent): String? =
    if (intent.action == ACTION_PLAY_FROM_SEARCH) intent.getStringExtra(SearchManager.QUERY).orEmpty() else null
