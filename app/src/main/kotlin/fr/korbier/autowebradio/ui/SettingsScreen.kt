package fr.korbier.autowebradio.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import fr.korbier.autowebradio.AppSettings
import fr.korbier.autowebradio.R
import fr.korbier.autowebradio.ThemeMode

/** Écran de réglages (UI-04). Chaque changement est enregistré aussitôt. */
@Composable
fun SettingsScreen(settings: AppSettings, onChange: (AppSettings) -> Unit, onAbout: () -> Unit, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Scaffold { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp)) {
            ScreenHeader(stringResource(R.string.settings_title), onBack)
            SwitchRow(
                title = stringResource(R.string.setting_auto_resume),
                description = stringResource(R.string.setting_auto_resume_desc),
                checked = settings.autoResume,
                onCheckedChange = { onChange(settings.copy(autoResume = it)) }
            )
            SwitchRow(
                title = stringResource(R.string.setting_bluetooth),
                description = stringResource(R.string.setting_bluetooth_desc),
                checked = settings.bluetoothPlay,
                onCheckedChange = { onChange(settings.copy(bluetoothPlay = it)) }
            )
            ThemeChoice(settings.theme) { onChange(settings.copy(theme = it)) }
            TextButton(onClick = onAbout) { Text(stringResource(R.string.about_title)) }
        }
    }
}

/** Écran « À propos » (UI-04) : version et engagements sur les données. */
@Composable
fun AboutScreen(versionName: String, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    Scaffold { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            ScreenHeader(stringResource(R.string.about_title), onBack)
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
            Text(stringResource(R.string.about_version, versionName))
            Text(stringResource(R.string.about_privacy))
            Text(stringResource(R.string.about_libraries), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun ScreenHeader(title: String, onBack: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
        Text(text = title, style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
private fun SwitchRow(title: String, description: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }.padding(vertical = 8.dp)
    ) {
        Column(Modifier.weight(1f).padding(end = 16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(description, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun ThemeChoice(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    Column(Modifier.padding(vertical = 8.dp)) {
        Text(stringResource(R.string.setting_theme), style = MaterialTheme.typography.titleMedium)
        ThemeMode.entries.forEach { mode ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().selectable(selected = mode == selected, role = Role.RadioButton) { onSelect(mode) }
            ) {
                RadioButton(selected = mode == selected, onClick = null)
                Text(stringResource(themeLabel(mode)), modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp))
            }
        }
    }
}

private fun themeLabel(mode: ThemeMode): Int = when (mode) {
    ThemeMode.SYSTEM -> R.string.theme_system
    ThemeMode.LIGHT -> R.string.theme_light
    ThemeMode.DARK -> R.string.theme_dark
}
