package fr.korbier.autowebradio.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import fr.korbier.autowebradio.ArtistInfo
import fr.korbier.autowebradio.ArtistInfoSource
import fr.korbier.autowebradio.ArtistKind
import fr.korbier.autowebradio.Lookup
import fr.korbier.autowebradio.R

/** Source des fiches d'artistes, fournie par l'activité ; sans elle (aperçus, tests), aucune fiche n'est disponible. */
val LocalArtistInfoSource = compositionLocalOf { ArtistInfoSource { Lookup.Offline } }

/**
 * Fiche de l'artiste en cours d'écoute. Les informations ne sont demandées qu'à l'ouverture de l'écran (jamais en
 * continu) ; les sources et leurs licences sont rappelées en bas de page.
 */
@Composable
fun TrackInfoScreen(artist: String, track: String, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    var attempt by remember { mutableIntStateOf(0) }
    val source = LocalArtistInfoSource.current
    val reply by produceState<Lookup<ArtistInfo?>?>(null, artist, attempt) {
        value = null
        value = source.lookup(artist)
    }
    Column(Modifier.fillMaxSize().background(Affiche.colors.background).verticalScroll(rememberScrollState()).padding(18.dp)) {
        AfficheIconButton(AfficheIcons.Back, stringResource(R.string.back), onBack)
        Text(
            text = artist,
            style = AfficheText.display(40, 0.95f, -0.04f),
            modifier = Modifier.padding(top = 18.dp).semantics { heading() }
        )
        Text(track, style = AfficheText.mono(14), modifier = Modifier.padding(top = 8.dp))
        Rule(3.dp, Modifier.padding(top = 18.dp))
        when (val current = reply) {
            null -> Message(stringResource(R.string.artist_info_loading))
            Lookup.Offline -> Retry(stringResource(R.string.artist_info_offline)) { attempt++ }
            Lookup.Unavailable -> Retry(stringResource(R.string.artist_info_unavailable)) { attempt++ }
            is Lookup.Found -> current.value?.let { InfoBody(it) } ?: Message(stringResource(R.string.artist_info_none))
        }
    }
}

@Composable
private fun Message(text: String) {
    Text(text, style = AfficheText.body(14), modifier = Modifier.padding(top = 16.dp))
}

@Composable
private fun Retry(text: String, onRetry: () -> Unit) {
    Message(text)
    AfficheTextButton(stringResource(R.string.artist_info_retry), onRetry, Modifier.padding(top = 12.dp))
}

@Composable
private fun InfoBody(info: ArtistInfo) {
    val kind = when (info.kind) {
        ArtistKind.PERSON -> stringResource(R.string.artist_kind_person)
        ArtistKind.GROUP -> stringResource(R.string.artist_kind_group)
        else -> null
    }
    val years = listOfNotNull(info.begin?.take(YEAR_CHARS), info.end?.take(YEAR_CHARS)).joinToString(" – ")
    listOfNotNull(
        kind?.let { stringResource(R.string.artist_field_kind) to it },
        info.area?.let { stringResource(R.string.artist_field_area) to it },
        years.takeIf { it.isNotEmpty() }?.let { stringResource(R.string.artist_field_years) to it }
    ).forEach { (label, value) ->
        SectionLabel(label, Modifier.padding(top = 16.dp))
        Text(value, style = AfficheText.body(16), modifier = Modifier.padding(top = 4.dp))
    }
    info.bio?.let { bio ->
        val uriHandler = LocalUriHandler.current
        SectionLabel(stringResource(R.string.artist_field_bio), Modifier.padding(top = 16.dp))
        Text(bio.text, style = AfficheText.body(15), modifier = Modifier.padding(top = 4.dp))
        Text(
            stringResource(R.string.artist_bio_credit, bio.lang.uppercase()),
            style = AfficheText.mono(11),
            modifier = Modifier.padding(top = 8.dp)
        )
        AfficheTextButton(stringResource(R.string.artist_bio_read_more), { uriHandler.openUri(bio.pageUrl) }, Modifier.padding(top = 8.dp))
    }
    Rule(3.dp, Modifier.padding(top = 26.dp))
    Text(stringResource(R.string.artist_info_sources), style = AfficheText.mono(11), modifier = Modifier.padding(top = 10.dp))
}

private const val YEAR_CHARS = 4
