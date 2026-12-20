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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import fr.korbier.autowebradio.R

/** Les sections de l'aide : titre puis texte, dans l'ordre d'affichage. */
private val helpSections = listOf(
    R.string.help_1_title to R.string.help_1_body,
    R.string.help_2_title to R.string.help_2_body,
    R.string.help_3_title to R.string.help_3_body,
    R.string.help_4_title to R.string.help_4_body,
    R.string.help_5_title to R.string.help_5_body,
    R.string.help_6_title to R.string.help_6_body,
    R.string.help_7_title to R.string.help_7_body,
    R.string.help_8_title to R.string.help_8_body
)

/** Écran d'aide : décrit l'interface section par section. */
@Composable
fun HelpScreen(onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().background(Affiche.colors.background).verticalScroll(rememberScrollState()).padding(18.dp)) {
        AfficheIconButton(AfficheIcons.Back, stringResource(R.string.back), onBack)
        Text(
            text = stringResource(R.string.help_title),
            style = AfficheText.display(60, 0.92f, -0.045f),
            modifier = Modifier.padding(top = 18.dp).semantics { heading() }
        )
        helpSections.forEach { (title, body) ->
            Rule(AfficheStroke.rule, Modifier.padding(top = 26.dp))
            SectionLabel(stringResource(title), Modifier.padding(top = 16.dp))
            Text(stringResource(body), style = AfficheText.body(14), modifier = Modifier.padding(top = 8.dp))
        }
    }
}
