package fr.korbier.autowebradio.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.RawRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import fr.korbier.autowebradio.R

/** Écran des licences tierces : bibliothèques Apache 2.0, polices SIL OFL 1.1 et crédit Radio Browser. */
@Composable
fun LicensesScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().background(Affiche.colors.background).verticalScroll(rememberScrollState()).padding(18.dp)) {
        AfficheIconButton(AfficheIcons.Back, stringResource(R.string.back), onBack)
        Text(
            text = stringResource(R.string.licenses_title),
            style = AfficheText.display(60, 0.92f, -0.045f),
            modifier = Modifier.padding(top = 18.dp).semantics { heading() }
        )
        Text(stringResource(R.string.licenses_intro), style = AfficheText.body(14), modifier = Modifier.padding(top = 12.dp))
        LicenseBlock(R.string.licenses_libraries_title, R.string.licenses_libraries_list, R.raw.license_apache2)
        LicenseBlock(R.string.licenses_bricolage_title, null, R.raw.license_ofl_bricolage)
        LicenseBlock(R.string.licenses_jetbrains_title, null, R.raw.license_ofl_jetbrains)
        Rule(3.dp, Modifier.padding(top = 26.dp))
        SectionLabel(stringResource(R.string.licenses_radio_browser_title), Modifier.padding(top = 16.dp))
        Text(stringResource(R.string.licenses_radio_browser), style = AfficheText.body(14), modifier = Modifier.padding(top = 8.dp))
        Rule(3.dp, Modifier.padding(top = 26.dp))
        SectionLabel(stringResource(R.string.licenses_artist_info_title), Modifier.padding(top = 16.dp))
        Text(stringResource(R.string.licenses_artist_info), style = AfficheText.body(14), modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun LicenseBlock(titleRes: Int, listRes: Int?, @RawRes textRes: Int) {
    val context = LocalContext.current
    val text = remember(textRes) { context.resources.openRawResource(textRes).bufferedReader().use { it.readText() } }
    Rule(3.dp, Modifier.padding(top = 26.dp))
    SectionLabel(stringResource(titleRes), Modifier.padding(top = 16.dp))
    if (listRes != null) {
        Text(stringResource(listRes), style = AfficheText.body(14), modifier = Modifier.padding(top = 8.dp))
    }
    Text(text, style = AfficheText.mono(11), modifier = Modifier.padding(top = 10.dp))
}
