package fr.korbier.autowebradio.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import fr.korbier.autowebradio.ProbeFailure
import fr.korbier.autowebradio.ProbeResult
import fr.korbier.autowebradio.R
import fr.korbier.autowebradio.Station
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

/**
 * Ajout d'une station par URL (ST-02) : l'utilisateur colle l'URL, teste la lecture, puis enregistre.
 * Le nom est pré-rempli si le flux le fournit (ST-06) et reste modifiable ; le logo est facultatif.
 * Avec [initial], le même formulaire modifie une station (ST-07) : le test de lecture n'est redemandé
 * que si l'URL change.
 */
@Composable
fun AddStationDialog(
    probe: suspend (String) -> ProbeResult,
    onDismiss: () -> Unit,
    onSave: (name: String, url: String, logoUrl: String?) -> Unit,
    initial: Station? = null
) {
    var url by remember { mutableStateOf(initial?.url.orEmpty()) }
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var logoUrl by remember { mutableStateOf(initial?.logoUrl.orEmpty()) }
    var step by remember { mutableStateOf<AddStep>(AddStep.Editing) }
    val scope = rememberCoroutineScope()
    val verified = step as? AddStep.Verified
    val testing = step is AddStep.Testing
    val readyUrl = verified?.streamUrl ?: initial?.url?.takeIf { it == url.trim() }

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

    AlertDialog(
        onDismissRequest = { if (!testing) onDismiss() },
        title = { Text(stringResource(if (initial == null) R.string.add_title else R.string.edit_title)) },
        text = {
            AddStationForm(
                url = url,
                name = name,
                logoUrl = logoUrl,
                step = step,
                onUrlChange = {
                    url = it
                    step = AddStep.Editing
                },
                onNameChange = { name = it },
                onLogoChange = { logoUrl = it }
            )
        },
        confirmButton = {
            if (readyUrl != null) {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = { onSave(name.trim(), readyUrl, logoUrl.trim().ifEmpty { null }) }
                ) { Text(stringResource(R.string.add_save)) }
            } else {
                TextButton(enabled = url.isNotBlank() && !testing, onClick = ::runTest) {
                    Text(stringResource(R.string.add_test))
                }
            }
        },
        dismissButton = {
            TextButton(enabled = !testing, onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun AddStationForm(
    url: String,
    name: String,
    logoUrl: String,
    step: AddStep,
    onUrlChange: (String) -> Unit,
    onNameChange: (String) -> Unit,
    onLogoChange: (String) -> Unit
) {
    Column {
        OutlinedTextField(
            value = url,
            onValueChange = onUrlChange,
            label = { Text(stringResource(R.string.add_url_label)) },
            singleLine = true,
            enabled = step !is AddStep.Testing,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            label = { Text(stringResource(R.string.add_name_label)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        )
        OutlinedTextField(
            value = logoUrl,
            onValueChange = onLogoChange,
            label = { Text(stringResource(R.string.add_logo_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        )
        StatusText(step)
    }
}

@Composable
private fun StatusText(step: AddStep) {
    val (text, isError) = when (step) {
        AddStep.Editing -> null to false
        AddStep.Testing -> stringResource(R.string.add_testing) to false
        is AddStep.Verified -> stringResource(R.string.add_verified) to false
        is AddStep.Failed -> failureMessage(step.failure) to true
    }
    if (text != null) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 12.dp)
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
