package fr.korbier.autowebradio.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import fr.korbier.autowebradio.ProbeFailure
import fr.korbier.autowebradio.ProbeResult
import fr.korbier.autowebradio.R
import fr.korbier.autowebradio.Station
import fr.korbier.autowebradio.StationDraft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Étapes de l'ajout : la station n'est enregistrable qu'une fois le flux vérifié (ST-05). */
private sealed interface AddStep {
    data object Editing : AddStep

    data object Testing : AddStep

    data class Verified(val streamUrl: String) : AddStep

    data class Failed(val failure: ProbeResult.Failure) : AddStep
}

/** Champs saisis du formulaire. */
private class FormFields(val url: String, val name: String, val logoUrl: String)

/**
 * Ajout d'une station par URL (ST-02) : l'utilisateur colle l'URL, teste la lecture, puis enregistre.
 * Le nom est pré-rempli si le flux le fournit (ST-06) et reste modifiable ; le logo est facultatif.
 * Avec [prefill] (résultat de l'annuaire), les champs arrivent remplis et le test démarre seul.
 * Avec [initial], le même formulaire modifie une station (ST-07) : le test de lecture n'est redemandé
 * que si l'URL change.
 */
@Composable
fun StationFormScreen(
    probe: suspend (String) -> ProbeResult,
    onDismiss: () -> Unit,
    onSave: (name: String, url: String, logoUrl: String?) -> Unit,
    initial: Station? = null,
    prefill: StationDraft? = null
) {
    val start = initial?.let { StationDraft(it.name, it.url, it.logoUrl) } ?: prefill
    var url by remember { mutableStateOf(start?.url.orEmpty()) }
    var name by remember { mutableStateOf(start?.name.orEmpty()) }
    var logoUrl by remember { mutableStateOf(start?.logoUrl.orEmpty()) }
    var step by remember { mutableStateOf<AddStep>(AddStep.Editing) }
    val scope = rememberCoroutineScope()
    val testing = step is AddStep.Testing
    val readyUrl = (step as? AddStep.Verified)?.streamUrl ?: initial?.url?.takeIf { it == url.trim() }
    // Pendant le test, on ne quitte pas l'écran (comme la boîte de dialogue d'avant).
    BackHandler { if (!testing) onDismiss() }

    fun runTest() {
        step = AddStep.Testing
        scope.launch {
            val result = withContext(Dispatchers.IO) { probe(url) }
            when (result) {
                is ProbeResult.Success -> {
                    if (name.isBlank()) name = result.name.orEmpty()
                    step = AddStep.Verified(result.streamUrl)
                }
                is ProbeResult.Failure -> step = AddStep.Failed(result)
            }
        }
    }

    // Un résultat de l'annuaire arrive pré-rempli : le test de lecture démarre tout de suite (ST-05).
    LaunchedEffect(Unit) { if (prefill != null) runTest() }

    Column(Modifier.fillMaxSize().background(Affiche.colors.background).padding(horizontal = 18.dp, vertical = 16.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            FormHeader(initial != null, name, onDismiss, !testing)
            StationFormFields(
                fields = FormFields(url, name, logoUrl),
                editable = !testing,
                onUrlChange = {
                    url = it
                    step = AddStep.Editing
                },
                onNameChange = { name = it },
                onLogoChange = { logoUrl = it }
            )
            StatusRow(step)
        }
        FormButtons(
            action = if (readyUrl != null) FormAction.SAVE else FormAction.TEST,
            enabled = if (readyUrl != null) name.isNotBlank() else url.isNotBlank() && !testing,
            testing = testing,
            onPrimary = { if (readyUrl != null) onSave(name.trim(), readyUrl, logoUrl.trim().ifEmpty { null }) else runTest() },
            onCancel = onDismiss
        )
    }
}

@Composable
private fun FormHeader(editing: Boolean, name: String, onBack: () -> Unit, backEnabled: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        AfficheIconButton(AfficheIcons.Back, stringResource(R.string.back), { if (backEnabled) onBack() })
        Box(Modifier.weight(1f))
        StationCoverView(CoverLook(name.ifBlank { "+" }), null, Modifier.width(84.dp).height(48.dp))
    }
    Text(
        text = stringResource(if (editing) R.string.edit_title else R.string.add_title),
        style = AfficheText.display(54, 0.92f, -0.045f),
        modifier = Modifier.padding(top = 18.dp)
    )
}

@Composable
private fun StationFormFields(
    fields: FormFields,
    editable: Boolean,
    onUrlChange: (String) -> Unit,
    onNameChange: (String) -> Unit,
    onLogoChange: (String) -> Unit
) {
    Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        UnderlinedField(stringResource(R.string.add_url_label), fields.url, onUrlChange, editable, KeyboardType.Uri)
        UnderlinedField(stringResource(R.string.add_name_label), fields.name, onNameChange, true, KeyboardType.Text)
        UnderlinedField(stringResource(R.string.add_logo_label), fields.logoUrl, onLogoChange, true, KeyboardType.Uri)
    }
}

/** Champ de saisie « affiche » : libellé en capitales au-dessus, gros texte, filet épais dessous. */
@Composable
internal fun UnderlinedField(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    enabled: Boolean,
    keyboardType: KeyboardType,
    modifier: Modifier = Modifier
) {
    val colors = Affiche.colors
    Column {
        SectionLabel(label)
        BasicTextField(
            value = value,
            onValueChange = onChange,
            enabled = enabled,
            singleLine = true,
            textStyle = AfficheText.body(20).copy(color = if (enabled) colors.foreground else colors.muted),
            cursorBrush = SolidColor(colors.foreground),
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            modifier = modifier.fillMaxWidth().padding(top = 4.dp).heightIn(min = 54.dp).semantics { contentDescription = label },
            decorationBox = { inner ->
                Column {
                    Box(Modifier.heightIn(min = 46.dp), contentAlignment = Alignment.CenterStart) { inner() }
                    Rule(4.dp)
                }
            }
        )
    }
}

/** État du test dit en texte et en pictogramme (jamais par la seule couleur). */
@Composable
private fun StatusRow(step: AddStep) {
    val colors = Affiche.colors
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(top = 18.dp).heightIn(min = 56.dp)
    ) {
        when (step) {
            AddStep.Editing -> Unit
            AddStep.Testing -> {
                EqualizerBars(active = true, color = colors.foreground, modifier = Modifier.height(22.dp))
                Text(stringResource(R.string.add_testing), style = AfficheText.mono(13))
            }
            is AddStep.Verified -> {
                StatusBadge(AfficheIcons.Check, colors.accent, colors.onAccent)
                Text(stringResource(R.string.add_verified), style = AfficheText.mono(13))
            }
            is AddStep.Failed -> {
                StatusBadge(AfficheIcons.Warning, colors.error, colors.background)
                Text(failureMessage(step.failure), style = AfficheText.mono(13), color = colors.error)
            }
        }
    }
}

@Composable
internal fun StatusBadge(icon: ImageVector, container: Color, content: Color) {
    Box(Modifier.size(24.dp).background(container), contentAlignment = Alignment.Center) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(16.dp))
    }
}

private enum class FormAction { SAVE, TEST }

@Composable
private fun FormButtons(action: FormAction, enabled: Boolean, testing: Boolean, onPrimary: () -> Unit, onCancel: () -> Unit) {
    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val label = when {
            testing -> R.string.add_testing
            action == FormAction.SAVE -> R.string.add_save
            else -> R.string.add_test
        }
        AfficheTextButton(
            text = stringResource(label),
            onClick = onPrimary,
            enabled = enabled && !testing,
            filled = true,
            modifier = Modifier.fillMaxWidth().height(68.dp)
        )
        AfficheTextButton(
            text = stringResource(R.string.cancel),
            onClick = onCancel,
            enabled = !testing,
            modifier = Modifier.fillMaxWidth().height(52.dp)
        )
    }
}

@Composable
private fun failureMessage(failure: ProbeResult.Failure): String = when (failure.reason) {
    ProbeFailure.INVALID_URL -> stringResource(R.string.error_invalid_url)
    ProbeFailure.UNREACHABLE -> stringResource(R.string.error_unreachable)
    ProbeFailure.HTTP_ERROR -> stringResource(R.string.error_http, failure.httpCode ?: 0)
    ProbeFailure.NOT_A_STREAM -> stringResource(R.string.error_not_a_stream)
    ProbeFailure.EMPTY_PLAYLIST -> stringResource(R.string.error_empty_playlist)
    ProbeFailure.NO_DATA -> stringResource(R.string.error_no_data)
}
