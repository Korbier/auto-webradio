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
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import fr.korbier.autowebradio.ui.AboutActions
import fr.korbier.autowebradio.ui.AutoWebradioTheme
import fr.korbier.autowebradio.ui.BluetoothChoices
import fr.korbier.autowebradio.ui.DirectoryActions
import fr.korbier.autowebradio.ui.DirectoryQueries
import fr.korbier.autowebradio.ui.EditActions
import fr.korbier.autowebradio.ui.FileActions
import fr.korbier.autowebradio.ui.LicensesScreen
import fr.korbier.autowebradio.ui.LocalArtistInfoSource
import fr.korbier.autowebradio.ui.PlaybackActions
import fr.korbier.autowebradio.ui.SettingsScreen
import fr.korbier.autowebradio.ui.StationListActions
import fr.korbier.autowebradio.ui.StationListScreen
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Écrans de l'application, sans bibliothèque de navigation (trois écrans seulement). */
private enum class Screen { LIST, SETTINGS, LICENSES }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Écran de démarrage : bascule vers le thème normal (postSplashScreenTheme) ; doit précéder super.onCreate.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // targetSdk 36 : l'affichage bord à bord est imposé ; les écrans reçoivent les marges des barres système (#109).
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        setContent { AutoWebradioRoot() }
    }
}

@Composable
private fun AutoWebradioRoot() {
    val context = LocalContext.current
    val settingsRepository = remember { SettingsRepository(SharedPreferencesSettingsStore(context)) }
    var settings by remember { mutableStateOf(settingsRepository.load()) }
    var screen by rememberSaveable { mutableStateOf(Screen.LIST) }
    val repository = remember { StationRepository(SharedPreferencesStationStore(context)) }
    var stations by remember { mutableStateOf(repository.all()) }
    val refresh = { stations = repository.all() }
    val files = rememberImportExport(repository, refresh)
    AutoWebradioTheme(settings.theme) {
        when (screen) {
            Screen.LIST -> CompositionLocalProvider(LocalArtistInfoSource provides rememberArtistInfoSource()) {
                AutoWebradioApp(repository, stations, refresh) { screen = Screen.SETTINGS }
            }
            Screen.SETTINGS -> SettingsScreen(
                settings = settings,
                onChange = {
                    settings = it
                    settingsRepository.save(it)
                },
                files = files,
                bluetooth = rememberBluetoothChoices(settings, stations) {
                    settings = it
                    settingsRepository.save(it)
                },
                about = AboutActions(versionName(context)) { screen = Screen.LICENSES },
                onBack = { screen = Screen.LIST }
            )
            Screen.LICENSES -> LicensesScreen(onBack = { screen = Screen.SETTINGS })
        }
    }
}

@Composable
private fun AutoWebradioApp(repository: StationRepository, stations: List<Station>, refresh: () -> Unit, onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    val playback = remember { PlaybackConnection(context) }
    DisposableEffect(playback) { onDispose { playback.release() } }
    val directory = rememberDirectoryActions(playback::pause)
    val activity = LocalActivity.current
    var launchHandled by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(playback) {
        val intent = activity?.intent
        if (!launchHandled && intent != null) handleLaunchIntent(context, intent, repository, playback)
        launchHandled = true
    }

    // Tags des stations qui n'en ont pas : quelques requêtes espacées par lancement, un seul essai par station.
    LaunchedEffect(directory) { if (TagEnrichment.run(repository, directory.queries.tagsFor) > 0) refresh() }

    StationListScreen(
        stations = stations,
        playback = playback.state,
        actions = StationListActions(
            playback = PlaybackActions(
                onPlayStation = playback::play,
                onTogglePlayPause = playback::togglePlayPause,
                onNext = playback::next,
                onPrevious = playback::previous,
                onSleepTimer = playback::setSleepTimer,
                onSelectStream = { station, index ->
                    repository.select(station.id, index)
                    refresh()
                    playback.reloadStation(station.id)
                }
            ),
            edit = EditActions(
                probeStream = { input -> StreamProbe.probe(input) },
                onAddStation = { name, streams, logoUrl, tags ->
                    repository.add(name, streams, logoUrl, tags)
                    refresh()
                },
                onEditStation = { station, name, streams, logoUrl, tags ->
                    if (streams != station.streams) playback.stopIfPlaying(station.id)
                    repository.update(station.id, name, streams, logoUrl, tags)
                    refresh()
                },
                onDeleteStation = { station ->
                    playback.stopIfPlaying(station.id)
                    repository.remove(station.id)
                    StationShortcut.disable(context, listOf(station.id))
                    refresh()
                },
                onReorder = { ids ->
                    repository.reorder(ids)
                    refresh()
                }
            ),
            directory = directory,
            shortcut = rememberShortcutActions(repository, refresh),
            onOpenSettings = onOpenSettings
        )
    )
}

/** Annuaire Radio Browser et écoute d'essai (ST-10) ; le lecteur d'essai est libéré avec l'écran. */
@Composable
private fun rememberDirectoryActions(pausePlayback: () -> Unit): DirectoryActions {
    val context = LocalContext.current
    val client = remember {
        RadioBrowserClient(ServerList(RadioBrowserServers::discoverByDns)::get, UrlTextFetcher(versionName(context)))
    }
    val preview = remember { DirectoryPreview(context) }
    DisposableEffect(preview) { onDispose { preview.release() } }
    return remember(client, preview) {
        DirectoryActions(
            queries = DirectoryQueries(
                search = { query -> withContext(Dispatchers.IO) { client.search(query) } },
                tags = { withContext(Dispatchers.IO) { client.tags() } },
                searchByTags = { tags, filters -> withContext(Dispatchers.IO) { client.searchByTags(tags, filters) } },
                similar = { station -> withContext(Dispatchers.IO) { client.similar(station) } },
                tagsFor = { station -> withContext(Dispatchers.IO) { client.tagsFor(station) } }
            ),
            countClick = { uuid ->
                withContext(Dispatchers.IO) { client.resolve(uuid) }
                Unit
            },
            preview = preview,
            onPausePlayback = pausePlayback
        )
    }
}

/** Fiches d'artistes (MusicBrainz, Wikipédia) pour le lecteur : une seule recherche à la fois, hors du thread principal. */
@Composable
private fun rememberArtistInfoSource(): ArtistInfoSource {
    val context = LocalContext.current
    return remember {
        val client = ArtistInfoClient(UrlTextFetcher(versionName(context)))
        ArtistInfoSource { artist -> withContext(Dispatchers.IO) { client.lookup(artist) } }
    }
}

private fun versionName(context: Context): String =
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()

/** Sélecteurs de fichiers système pour l'import et l'export .m3u (ST-09) ; retourne les actions pour l'écran de réglages. */
@Composable
private fun rememberImportExport(repository: StationRepository, onChanged: () -> Unit): FileActions {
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
    return FileActions(onImport = { importLauncher.launch(arrayOf("*/*")) }, onExport = { exportLauncher.launch("stations.m3u") })
}

private fun writeText(context: Context, uri: Uri, text: String): Boolean = runCatching {
    context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) } != null
}.getOrDefault(false)

/** Contenu du fichier, ou null s'il est illisible ou dépasse [StationM3u.MAX_IMPORT_BYTES] (#91). */
private fun readText(context: Context, uri: Uri): String? = runCatching {
    context.contentResolver.openInputStream(uri)?.use { input ->
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var read = input.read(buffer)
        while (read >= 0 && out.size() <= StationM3u.MAX_IMPORT_BYTES) {
            out.write(buffer, 0, read)
            read = input.read(buffer)
        }
        if (out.size() > StationM3u.MAX_IMPORT_BYTES) null else out.toByteArray().decodeToString()
    }
}.getOrNull()

private const val ACTION_PLAY_FROM_SEARCH = "android.media.action.MEDIA_PLAY_FROM_SEARCH"

/** Requête d'une commande vocale « Mets [station] » (AA-05) ; null si l'intent n'en est pas une. */
internal fun voiceSearchQuery(intent: Intent): String? =
    if (intent.action == ACTION_PLAY_FROM_SEARCH) intent.getStringExtra(SearchManager.QUERY).orEmpty() else null

/**
 * Interrupteur Bluetooth (AA-07) : la permission BLUETOOTH_CONNECT n'est demandée qu'à l'activation ;
 * refusée, l'option reste désactivée.
 */
@Composable
private fun rememberBluetoothChoices(settings: AppSettings, stations: List<Station>, onChange: (AppSettings) -> Unit): BluetoothChoices {
    val context = LocalContext.current
    var devices by remember { mutableStateOf(pairedBluetoothDevices(context)) }
    val current by rememberUpdatedState(settings)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            devices = pairedBluetoothDevices(context)
            onChange(current.copy(bluetoothPlay = true))
        } else {
            Toast.makeText(context, R.string.bluetooth_permission_denied, Toast.LENGTH_LONG).show()
        }
    }
    return BluetoothChoices(devices, stations) { enable ->
        when {
            !enable -> onChange(current.copy(bluetoothPlay = false))
            hasBluetoothPermission(context) -> {
                devices = pairedBluetoothDevices(context)
                onChange(current.copy(bluetoothPlay = true))
            }
            else -> BLUETOOTH_PERMISSION?.let(launcher::launch)
        }
    }
}
