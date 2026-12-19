package fr.korbier.autowebradio.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import fr.korbier.autowebradio.AppSettings
import fr.korbier.autowebradio.DirectoryPreview
import fr.korbier.autowebradio.PlaybackUiState
import fr.korbier.autowebradio.Station
import fr.korbier.autowebradio.ThemeMode
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Génère les captures du README (`docs/screenshots/`) en rendant les vrais écrans Compose sur la JVM.
 * Désactivé par défaut : `SCREENSHOTS_DIR=docs/screenshots ./gradlew testDebugUnitTest --tests '*ScreenshotsTest'`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "fr-w411dp-h891dp-xhdpi")
class ScreenshotsTest {
    @get:Rule
    val compose = createComposeRule()

    private val dir: String? = System.getenv("SCREENSHOTS_DIR")

    private val stations = listOf(
        Station("1", "Algorythme Drum n Bass", "https://example.org/a", position = 0),
        Station("2", "FIP", "https://example.org/b", position = 1),
        Station("3", "Radio Paradise", "https://example.org/c", position = 2),
        Station("4", "Nova", "https://example.org/d", position = 3),
        Station("5", "Jazz Radio", "https://example.org/e", position = 4)
    )
    private val playback = PlaybackUiState(stationId = "2", mediaTitle = "Khruangbin - Maria También", isPlaying = true)
    private val noop = PlaybackActions({}, {}, {}, {}, {}, { _, _ -> })

    private fun shoot(name: String, dark: Boolean, content: @Composable () -> Unit) {
        assumeTrue(dir != null)
        System.setProperty("roborazzi.test.record", "true")
        compose.setContent { AutoWebradioTheme(if (dark) ThemeMode.DARK else ThemeMode.LIGHT, content) }
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("$dir/$name.png")
    }

    @Test
    fun liste() = shoot("liste", dark = true) {
        StationListScreen(stations, playback, listActions())
    }

    @Test
    fun lecteur() = shoot("lecteur", dark = true) {
        PlayerScreen(stations[1], playback, noop) {}
    }

    @Test
    fun reglages() = shoot("reglages", dark = true) {
        SettingsScreen(AppSettings(), {}, FileActions({}, {}), BluetoothChoices(emptyList(), emptyList()) {}, AboutActions("1.0.0") {}) {}
    }

    @Test
    fun listeClair() = shoot("liste-clair", dark = false) {
        StationListScreen(stations, playback, listActions())
    }

    private fun listActions(): StationListActions {
        val edit = EditActions({ error("hors capture") }, { _, _, _ -> }, { _, _, _, _ -> }, {}, {})
        val preview = DirectoryPreview(ApplicationProvider.getApplicationContext())
        val directory = DirectoryActions(
            queries = DirectoryQueries(
                search = { error("hors capture") },
                tags = { error("hors capture") },
                searchByTags = { _, _ -> error("hors capture") },
                similar = { error("hors capture") }
            ),
            countClick = {},
            preview = preview,
            onPausePlayback = {}
        )
        return StationListActions(noop, edit, directory, ShortcutActions {}) {}
    }
}
