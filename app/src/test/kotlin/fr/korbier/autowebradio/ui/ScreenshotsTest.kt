package fr.korbier.autowebradio.ui

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureRoboImage
import fr.korbier.autowebradio.AppSettings
import fr.korbier.autowebradio.BluetoothTrigger
import fr.korbier.autowebradio.DirectoryInfo
import fr.korbier.autowebradio.DirectoryPreview
import fr.korbier.autowebradio.DirectoryStation
import fr.korbier.autowebradio.DirectoryTag
import fr.korbier.autowebradio.Lookup
import fr.korbier.autowebradio.PairedDevice
import fr.korbier.autowebradio.PlaybackUiState
import fr.korbier.autowebradio.SearchOutcome
import fr.korbier.autowebradio.SimilarResult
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
        Station("1", "Webradio Drum n Bass", "https://example.org/a", position = 0),
        Station("2", "Ma Radio Rock", "https://example.org/b", position = 1),
        Station("3", "Radio Détente", "https://example.org/c", position = 2),
        Station("4", "Webradio Soul", "https://example.org/d", position = 3),
        Station("5", "Webradio Jazz", "https://example.org/e", position = 4)
    )
    private val playback = PlaybackUiState(stationId = "2", mediaTitle = "Artiste Exemple - Titre Exemple", isPlaying = true)
    private val noop = PlaybackActions({}, {}, {}, {}, {}, { _, _ -> })

    private fun shoot(name: String, dark: Boolean, interact: ComposeContentTestRule.() -> Unit = {}, content: @Composable () -> Unit) {
        assumeTrue(dir != null)
        System.setProperty("roborazzi.test.record", "true")
        compose.setContent { AutoWebradioTheme(if (dark) ThemeMode.DARK else ThemeMode.LIGHT, content) }
        compose.waitForIdle()
        compose.interact()
        compose.waitForIdle()
        compose.onRoot().captureRoboImage("$dir/$name.png")
    }

    @Test
    fun liste() = shoot("liste", dark = true) {
        StationListScreen(stations, playback, listActions())
    }

    @Test
    fun vide() = shoot("vide", dark = true) {
        StationListScreen(emptyList(), PlaybackUiState(), listActions())
    }

    @Test
    fun lecteur() = shoot("lecteur", dark = true) {
        PlayerScreen(stations[1], playback, noop) {}
    }

    @Test
    fun reglages() = shoot("reglages", dark = true) {
        SettingsScreen(AppSettings(), {}, BluetoothChoices(emptyList(), emptyList()) {}, AboutActions("1.0.0") {}) {}
    }

    @Test
    fun listeClair() = shoot("liste-clair", dark = false) {
        StationListScreen(stations, playback, listActions())
    }

    @Test
    fun recherche() = shoot("recherche", dark = true, interact = {
        onNode(hasSetTextAction()).performTextInput("jazz")
        mainClock.advanceTimeBy(3_000)
    }) {
        DirectoryScreen(directoryActions(), { error("hors capture") }, { _, _, _, _ -> }, {})
    }

    @Test
    fun explorer() = shoot("explorer", dark = true, interact = {
        onAllNodesWithText("Style", ignoreCase = true)[0].performClick()
        waitForIdle()
        onAllNodesWithText("jazz", ignoreCase = true)[0].performClick()
        waitForIdle()
        mainClock.advanceTimeBy(3_000)
        waitForIdle()
        mainClock.advanceTimeBy(3_000)
    }) {
        DirectoryScreen(directoryActions(), { error("hors capture") }, { _, _, _, _ -> }, {})
    }

    @Test
    fun similaires() = shoot("similaires", dark = true) {
        DirectorySimilarScreen(stations[1], directoryActions(), { error("hors capture") }, { _, _, _, _ -> }, {})
    }

    @Test
    fun raccourci() = shoot("raccourci", dark = true) {
        StationListScreen(stations, playback, listActions())
        ShortcutDialog(stations[1], ShortcutActions({}, {}), {}, {})
    }

    @Test
    fun minuterie() = shoot("minuterie", dark = true) {
        PlayerScreen(stations[1], playback.copy(sleepEndsAtMs = SystemClock.elapsedRealtime() + 17 * 60_000L), noop) {}
    }

    @Test
    fun bluetooth() = shoot("bluetooth", dark = true) {
        val devices = listOf(
            PairedDevice("Ma voiture", "AA:01"),
            PairedDevice("Enceinte cuisine", "AA:02"),
            PairedDevice("Casque", "AA:03")
        )
        val settings = AppSettings(
            bluetoothPlay = true,
            bluetoothDevices = listOf(BluetoothTrigger("Ma voiture", "AA:01", "2"), BluetoothTrigger("Enceinte cuisine", "AA:02"))
        )
        SettingsScreen(settings, {}, BluetoothChoices(devices, stations) {}, AboutActions("1.3.0") {}) {}
    }

    private val found = listOf(
        DirectoryStation("u1", "Ma Radio Rock", "https://example.org/b", null, "France", "MP3", 128, listOf("jazz", "eclectic"), 5200),
        DirectoryStation("u2", "Jazz Suisse Live", "https://example.org/j", null, "Suisse", "AAC", 128, listOf("jazz", "swing"), 3100),
        DirectoryStation("u3", "Jazz Café FM", "https://example.org/t", null, "France", "MP3", 192, listOf("jazz", "news"), 2800),
        DirectoryStation("u4", "Webradio Jazz Club", "https://example.org/k", null, "Belgique", "MP3", 128, listOf("jazz"), 2500)
    )

    private fun directoryActions(): DirectoryActions {
        val tags = listOf(DirectoryTag("jazz", 4200), DirectoryTag("rock", 9100), DirectoryTag("news", 3800), DirectoryTag("pop", 8800))
        return DirectoryActions(
            queries = DirectoryQueries(
                search = { SearchOutcome.Found(found) },
                tags = { Lookup.Found(tags) },
                searchByTags = { _, _ -> SearchOutcome.Found(found) },
                similar = { Lookup.Found(SimilarResult(listOf("jazz", "eclectic", "world"), found.drop(1))) },
                tagsFor = { Lookup.Found(DirectoryInfo(emptyList())) }
            ),
            countClick = {},
            preview = DirectoryPreview(ApplicationProvider.getApplicationContext()),
            onPausePlayback = {}
        )
    }

    private fun listActions(): StationListActions {
        val edit = EditActions({ error("hors capture") }, { _, _, _, _ -> }, { _, _, _, _, _ -> }, {}, {})
        val preview = DirectoryPreview(ApplicationProvider.getApplicationContext())
        val directory = DirectoryActions(
            queries = DirectoryQueries(
                search = { error("hors capture") },
                tags = { error("hors capture") },
                searchByTags = { _, _ -> error("hors capture") },
                similar = { error("hors capture") },
                tagsFor = { error("hors capture") }
            ),
            countClick = {},
            preview = preview,
            onPausePlayback = {}
        )
        return StationListActions(noop, edit, directory, ShortcutActions({}, {}), FileActions({}, {}), NavActions({}, {}))
    }
}
