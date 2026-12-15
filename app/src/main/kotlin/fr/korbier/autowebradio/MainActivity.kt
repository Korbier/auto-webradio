package fr.korbier.autowebradio

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import fr.korbier.autowebradio.ui.AutoWebradioTheme
import fr.korbier.autowebradio.ui.StationListScreen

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
                    probeStream = { input -> StreamProbe.probe(input) },
                    onAddStation = { name, url, logoUrl ->
                        repository.add(name, url, logoUrl)
                        stations = repository.all()
                    }
                )
            }
        }
    }
}
