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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import fr.korbier.autowebradio.ProbeFailure
import fr.korbier.autowebradio.ProbeResult
import fr.korbier.autowebradio.R
import fr.korbier.autowebradio.Station
import fr.korbier.autowebradio.StationDraft
import fr.korbier.autowebradio.StationGroups
import fr.korbier.autowebradio.StreamUrl
import fr.korbier.autowebradio.StreamVariant
import fr.korbier.autowebradio.moved
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Étapes de l'ajout : la station n'est enregistrable qu'une fois tous ses flux vérifiés (ST-05). */
private sealed interface AddStep {
    data object Editing : AddStep

    data object Testing : AddStep

    data object Verified : AddStep

    data class Failed(val failure: ProbeResult.Failure, val typed: String) : AddStep
}

/** Champs saisis du formulaire. */
private class FormFields(
    val streams: List<StreamVariant>,
    val statuses: List<StreamStatus>,
    val name: String,
    val logoUrl: String,
    val group: String
)

/** Réactions aux saisies du nom, du logo et du groupe. */
private class FieldChanges(val onName: (String) -> Unit, val onLogo: (String) -> Unit, val onGroup: (String) -> Unit)

/** État du formulaire : flux saisis, nom, logo, étape du test, et URL déjà vérifiées (saisie → URL du flux résolue). */
private class FormState(start: StationDraft?, initial: Station?, defaultGroup: String) {
    var streams by mutableStateOf(start?.streams?.ifEmpty { null } ?: listOf(StreamVariant("", start?.url.orEmpty())))
    var name by mutableStateOf(start?.name.orEmpty())
    var logoUrl by mutableStateOf(start?.logoUrl.orEmpty())
    var group by mutableStateOf(if (initial != null) initial.group else start?.group?.ifEmpty { null } ?: defaultGroup)
    var step by mutableStateOf<AddStep>(AddStep.Editing)
    private var verified by mutableStateOf(initial?.streams?.associate { it.url to it.url }.orEmpty())

    val testing get() = step is AddStep.Testing
    val ready get() = streams.all { verified.containsKey(it.url.trim()) }
    val canTest get() = streams.all { it.url.isNotBlank() } && !testing

    /** État de chaque flux après le test : vérifié, en échec (le premier qui a échoué) ou pas encore testé. */
    fun statuses() = streams.map {
        val typed = it.url.trim()
        when {
            verified.containsKey(typed) -> StreamStatus.VERIFIED
            (step as? AddStep.Failed)?.typed == typed -> StreamStatus.FAILED
            else -> StreamStatus.PENDING
        }
    }

    /** Les flux enregistrés : URL résolues, libellés vides tant qu'il n'y a qu'un flux. */
    fun resolvedStreams() = streams.map {
        StreamVariant(if (streams.size > 1) it.label.trim() else "", verified.getValue(it.url.trim()))
    }

    fun edit(new: List<StreamVariant>) {
        streams = new
        step = AddStep.Editing
    }

    /** Teste les flux pas encore vérifiés, dans l'ordre, et s'arrête au premier échec. */
    suspend fun test(probe: suspend (String) -> ProbeResult) {
        step = AddStep.Testing
        for (stream in streams) {
            val typed = stream.url.trim()
            if (verified.containsKey(typed)) continue
            when (val result = withContext(Dispatchers.IO) { probe(typed) }) {
                is ProbeResult.Success -> {
                    if (name.isBlank()) name = result.name.orEmpty()
                    verified = verified + (typed to result.streamUrl)
                }
                is ProbeResult.Failure -> return run { step = AddStep.Failed(result, typed) }
            }
        }
        step = AddStep.Verified
    }
}

private fun Station.toDraft() = StationDraft(name, url, logoUrl, streams.takeIf { hasChoice }.orEmpty(), group)

/**
 * Ajout d'une station par URL (ST-02) : l'utilisateur colle l'URL, teste la lecture, puis enregistre.
 * Le nom est pré-rempli si le flux le fournit (ST-06) et reste modifiable ; le logo est facultatif.
 * Une station peut avoir plusieurs flux (qualités) libellés et ordonnés, venus de l'annuaire (pas d'ajout à la main) ;
 * le premier est le flux par défaut.
 * Avec [prefill] (résultat de l'annuaire), les champs arrivent remplis et le test démarre seul.
 * Avec [initial], le même formulaire modifie une station (ST-07) : seuls les flux nouveaux ou modifiés sont testés.
 */
@Composable
fun StationFormScreen(
    probe: suspend (String) -> ProbeResult,
    onDismiss: () -> Unit,
    onSave: (name: String, streams: List<StreamVariant>, logoUrl: String?, group: String) -> Unit,
    initial: Station? = null,
    prefill: StationDraft? = null
) {
    val groups = LocalGroupChoices.current
    val form = remember { FormState(initial?.toDraft() ?: prefill, initial, groups.current) }
    val scope = rememberCoroutineScope()
    // Pendant le test, on ne quitte pas l'écran (comme la boîte de dialogue d'avant).
    BackHandler { if (!form.testing) onDismiss() }

    val runTest: () -> Unit = { scope.launch { form.test(probe) } }
    // Un résultat de l'annuaire arrive pré-rempli : le test de lecture démarre tout de suite (ST-05).
    LaunchedEffect(Unit) { if (prefill != null) form.test(probe) }

    Column(Modifier.fillMaxSize().background(Affiche.colors.background).padding(horizontal = 18.dp, vertical = 16.dp)) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            FormHeader(initial != null, form.name, onDismiss, !form.testing)
            StationFormFields(
                fields = FormFields(form.streams, form.statuses(), form.name, form.logoUrl, form.group),
                editable = !form.testing,
                streamActions = StreamActions(
                    onChange = { index, value -> form.edit(form.streams.mapIndexed { i, old -> if (i == index) value else old }) },
                    onMove = { index, delta -> form.edit(form.streams.moved(index, delta)) },
                    onRemove = { index -> form.edit(form.streams.filterIndexed { i, _ -> i != index }) }
                ),
                changes = FieldChanges({ form.name = it }, { form.logoUrl = it }, { form.group = it }),
                knownGroups = groups.known
            )
            StatusRow(form.step)
        }
        FormButtons(
            action = if (form.ready) FormAction.SAVE else FormAction.TEST,
            enabled = if (form.ready) form.name.isNotBlank() else form.canTest,
            testing = form.testing,
            onPrimary = {
                if (form.ready) {
                    onSave(form.name.trim(), form.resolvedStreams(), StreamUrl.logo(form.logoUrl), StationGroups.clean(form.group))
                } else {
                    runTest()
                }
            },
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
    streamActions: StreamActions,
    changes: FieldChanges,
    knownGroups: List<String>
) {
    Column(Modifier.padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        StreamRows(fields.streams, fields.statuses, editable, streamActions)
        UnderlinedField(stringResource(R.string.add_name_label), fields.name, changes.onName, true, KeyboardType.Text)
        UnderlinedField(stringResource(R.string.add_group_label), fields.group, changes.onGroup, true, KeyboardType.Text)
        GroupSuggestions(knownGroups, fields.group.trim(), changes.onGroup)
        UnderlinedField(stringResource(R.string.add_logo_label), fields.logoUrl, changes.onLogo, true, KeyboardType.Uri)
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
            AddStep.Verified -> {
                StatusBadge(AfficheIcons.Check, colors.accent, colors.onAccent)
                Text(stringResource(R.string.add_verified), style = AfficheText.mono(13))
            }
            is AddStep.Failed -> {
                StatusBadge(AfficheIcons.Warning, colors.error, colors.background)
                Text(
                    failureMessage(step.failure),
                    style = AfficheText.mono(13),
                    color = colors.error,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive }
                )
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
