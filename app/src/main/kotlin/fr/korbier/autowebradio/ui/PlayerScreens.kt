package fr.korbier.autowebradio.ui

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import fr.korbier.autowebradio.NetworkStatus
import fr.korbier.autowebradio.PlaybackUiState
import fr.korbier.autowebradio.R
import fr.korbier.autowebradio.SleepTimer
import fr.korbier.autowebradio.Station
import fr.korbier.autowebradio.TrackInfo
import fr.korbier.autowebradio.formatCountdown
import fr.korbier.autowebradio.track
import kotlinx.coroutines.delay

/** État de la lecture en une ligne de texte : le statut réseau prime, puis la connexion, la pause, le titre ICY ou « En direct ». */
@Composable
private fun playbackSubtitle(station: Station, playback: PlaybackUiState): String = when {
    playback.network == NetworkStatus.UNREACHABLE -> stringResource(R.string.stream_unreachable)
    playback.network == NetworkStatus.RECONNECTING -> stringResource(R.string.reconnecting)
    playback.isBuffering -> stringResource(R.string.connecting)
    else -> playback.track(station.name)?.oneLine() ?: stringResource(R.string.live)
}

/** Mini-lecteur persistant sur l'aplat accent ; toucher la station ouvre le lecteur plein écran. */
@Composable
fun MiniPlayer(station: Station, playback: PlaybackUiState, actions: PlaybackActions, onOpen: () -> Unit) {
    val colors = Affiche.colors
    val unreachable = playback.network == NetworkStatus.UNREACHABLE
    Column {
        Rule(5.dp)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().background(colors.accent).heightIn(min = 93.dp).padding(start = 18.dp, end = 12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 93.dp)
                    .clickable(role = Role.Button, onClickLabel = stringResource(R.string.open_player), onClick = onOpen)
            ) {
                StationCoverView(CoverLook(station.name, inverted = true), station.logoUrl, Modifier.size(52.dp))
                Spacer(Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = station.name,
                        style = AfficheText.display(22, 1f, -0.03f),
                        color = colors.onAccent,
                        maxLines = 1,
                        overflow = if (playback.isPlaying) TextOverflow.Clip else TextOverflow.Ellipsis,
                        modifier = Modifier.marqueeWhen(playback.isPlaying)
                    )
                    Text(
                        text = playbackSubtitle(station, playback),
                        style = AfficheText.mono(12),
                        color = colors.onAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (unreachable) {
                AfficheIconButton(
                    AfficheIcons.Next,
                    stringResource(R.string.next_station),
                    actions.onNext,
                    style = AfficheButtonStyle(size = 48.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            PlayPauseButton(playback.isPlaying, actions.onTogglePlayPause)
        }
    }
}

/** Bouton lecture / pause du mini-lecteur : carré noir sur l'aplat accent, icône accent selon l'état. */
@Composable
private fun PlayPauseButton(isPlaying: Boolean, onClick: () -> Unit) {
    val colors = Affiche.colors
    AfficheIconButton(
        icon = if (isPlaying) AfficheIcons.Pause else AfficheIcons.Play,
        label = stringResource(if (isPlaying) R.string.pause else R.string.play),
        onClick = onClick,
        style = AfficheButtonStyle(bordered = false, size = 60.dp, iconSize = 26.dp, container = colors.onAccent, content = colors.accent)
    )
}

/** Lecteur plein écran : pochette à gauche du nom, titre en cours en bloc inversé, minuterie sur une ligne et commandes. */
@Composable
fun PlayerScreen(station: Station, playback: PlaybackUiState, actions: PlaybackActions, onClose: () -> Unit) {
    BackHandler(onBack = onClose)
    val colors = Affiche.colors
    var infoFor by remember { mutableStateOf<TrackInfo?>(null) }
    BoxWithConstraints(Modifier.fillMaxSize().background(colors.background)) {
        val sizes = if (maxHeight < COMPACT_HEIGHT) PlayerSizes.Compact else PlayerSizes.Regular
        Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp)) {
            // Le défilement n'est qu'un filet de sécurité (police agrandie) : le contenu tient normalement sur un écran.
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                PlayerTopBar(playback, onClose)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = sizes.gap).fillMaxWidth()
                ) {
                    StationCoverView(CoverLook(station.name), station.logoUrl, Modifier.size(sizes.cover))
                    Text(
                        text = station.name,
                        style = AfficheText.display(sizes.nameSp, 1f, -0.03f),
                        maxLines = NAME_MAX_LINES,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                TrackBlock(station, playback, sizes, Modifier.padding(top = sizes.gap))
                playback.track(station.name)?.takeIf { it.artist != null && playback.network == NetworkStatus.OK }?.let { track ->
                    AfficheTextButton(
                        text = stringResource(R.string.artist_info_open),
                        onClick = { infoFor = track },
                        modifier = Modifier.padding(top = sizes.gap).fillMaxWidth().height(sizes.button)
                    )
                }
                TagsLine(station.tags, Modifier.padding(top = sizes.gap))
                if (station.hasChoice) {
                    QualityRow(
                        station = station,
                        unreachable = playback.network == NetworkStatus.UNREACHABLE,
                        onSelect = actions.onSelectStream,
                        height = sizes.button,
                        modifier = Modifier.padding(top = sizes.gap)
                    )
                }
                SleepTimerRow(playback.sleepEndsAtMs, actions.onSleepTimer, sizes, Modifier.padding(top = sizes.gap))
            }
            PlayerControls(playback, actions, sizes, Modifier.padding(top = 12.dp))
        }
        infoFor?.let { track -> TrackInfoScreen(track.artist.orEmpty(), track.title) { infoFor = null } }
    }
}

/** Dimensions du lecteur : « compact » pour les petits écrans, afin que tout tienne sans défilement. */
private enum class PlayerSizes(val cover: Dp, val nameSp: Int, val gap: Dp, val trackMin: Dp, val button: Dp, val controls: Dp) {
    Regular(150.dp, 30, 18.dp, 76.dp, 52.dp, 92.dp),
    Compact(92.dp, 21, 10.dp, 56.dp, 42.dp, 64.dp)
}

private val COMPACT_HEIGHT = 620.dp
private const val NAME_MAX_LINES = 4

@Composable
private fun PlayerTopBar(playback: PlaybackUiState, onClose: () -> Unit) {
    val colors = Affiche.colors
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        AfficheIconButton(AfficheIcons.Collapse, stringResource(R.string.close_player), onClose)
        Spacer(Modifier.weight(1f))
        val status = when {
            playback.network != NetworkStatus.OK -> stringResource(R.string.reconnecting)
            playback.isBuffering -> stringResource(R.string.connecting)
            playback.isPlaying -> stringResource(R.string.live)
            else -> stringResource(R.string.paused)
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.height(34.dp).background(colors.accent).padding(horizontal = 12.dp)
        ) {
            Box(Modifier.size(9.dp).background(colors.onAccent))
            Text(text = status.uppercase(), style = AfficheText.mono(13).copy(letterSpacing = 0.08f.em), color = colors.onAccent)
        }
    }
}

/** Bloc inversé du titre ICY (artiste en petit, titre en gros) ; sans titre, il dit l'état de la lecture. */
@Composable
private fun TrackBlock(station: Station, playback: PlaybackUiState, sizes: PlayerSizes, modifier: Modifier) {
    val colors = Affiche.colors
    val track = playback.track(station.name)?.takeIf { playback.network == NetworkStatus.OK && !playback.isBuffering }
    Column(
        modifier.fillMaxWidth().heightIn(min = sizes.trackMin).background(colors.foreground).padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        if (track != null) {
            val (artist, title) = track
            if (artist != null) {
                Text(
                    text = artist.uppercase(),
                    style = AfficheText.mono(12).copy(letterSpacing = 0.04f.em),
                    color = colors.background,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = title,
                style = AfficheText.display(if (sizes == PlayerSizes.Compact) 18 else 22, 1.02f, -0.03f),
                color = colors.background,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 2.dp)
            )
        } else {
            Text(
                text = playbackSubtitle(station, playback),
                style = AfficheText.mono(15),
                color = colors.background,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
    }
}

/** Minuterie d'endormissement sur une ligne : trois durées ; une fois lancée, compte à rebours et bouton d'annulation les remplacent. */
@Composable
private fun SleepTimerRow(endsAtMs: Long?, onSleepTimer: (Int) -> Unit, sizes: PlayerSizes, modifier: Modifier) {
    val colors = Affiche.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = stringResource(R.string.sleep_timer).uppercase(), style = AfficheText.mono(12).copy(letterSpacing = 0.08f.em))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().height(sizes.button)) {
            if (endsAtMs == null) {
                SleepTimer.DURATIONS_MIN.forEach { minutes ->
                    SleepChip(stringResource(R.string.sleep_minutes, minutes), Modifier.weight(1f)) { onSleepTimer(minutes) }
                }
            } else {
                Box(
                    contentAlignment = Alignment.CenterStart,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(colors.accent)
                        .border(3.dp, colors.rule)
                        .padding(horizontal = 10.dp)
                ) {
                    Text(
                        text = stringResource(R.string.sleep_remaining, rememberCountdown(endsAtMs)),
                        style = AfficheText.mono(15),
                        color = colors.onAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                SleepChip(stringResource(R.string.sleep_cancel), Modifier) { onSleepTimer(0) }
            }
        }
    }
}

/** Temps restant avant [endsAtMs], rafraîchi chaque seconde. */
@Composable
private fun rememberCountdown(endsAtMs: Long): String {
    val remaining by produceState(endsAtMs - SystemClock.elapsedRealtime(), endsAtMs) {
        while (true) {
            value = endsAtMs - SystemClock.elapsedRealtime()
            delay(COUNTDOWN_TICK_MS)
        }
    }
    return formatCountdown(remaining)
}

private const val COUNTDOWN_TICK_MS = 250L

@Composable
private fun SleepChip(label: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.fillMaxHeight().border(3.dp, Affiche.colors.rule).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp)
    ) {
        Text(text = label, style = AfficheText.mono(14))
    }
}

@Composable
private fun PlayerControls(playback: PlaybackUiState, actions: PlaybackActions, sizes: PlayerSizes, modifier: Modifier) {
    val colors = Affiche.colors
    Row(modifier.fillMaxWidth().height(sizes.controls), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        AfficheIconButton(
            AfficheIcons.Previous,
            stringResource(R.string.previous_station),
            actions.onPrevious,
            Modifier.width(sizes.controls).fillMaxSize(),
            AfficheButtonStyle(size = sizes.controls, iconSize = 28.dp)
        )
        Box(Modifier.weight(1f).fillMaxSize().background(colors.accent)) {
            AfficheIconButton(
                icon = if (playback.isPlaying) AfficheIcons.Pause else AfficheIcons.Play,
                label = stringResource(if (playback.isPlaying) R.string.pause else R.string.play),
                onClick = actions.onTogglePlayPause,
                modifier = Modifier.fillMaxSize(),
                style = AfficheButtonStyle(filled = true, size = sizes.controls, iconSize = 40.dp)
            )
        }
        AfficheIconButton(
            AfficheIcons.Next,
            stringResource(R.string.next_station),
            actions.onNext,
            Modifier.width(sizes.controls).fillMaxSize(),
            AfficheButtonStyle(size = sizes.controls, iconSize = 28.dp)
        )
    }
}
