package fr.korbier.autowebradio.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.korbier.autowebradio.AppSettings
import fr.korbier.autowebradio.PairedDevice
import fr.korbier.autowebradio.R
import fr.korbier.autowebradio.ThemeMode

/** Écran de réglages (UI-04). Chaque changement est enregistré aussitôt ; l'import / export de la liste et « À propos » y vivent. */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onChange: (AppSettings) -> Unit,
    files: FileActions,
    bluetooth: BluetoothChoices,
    about: AboutActions,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize().background(Affiche.colors.background).verticalScroll(rememberScrollState()).padding(18.dp)) {
        AfficheIconButton(AfficheIcons.Back, stringResource(R.string.back), onBack)
        Text(
            text = stringResource(R.string.settings_title),
            style = AfficheText.display(60, 0.92f, -0.045f),
            modifier = Modifier.padding(top = 18.dp).semantics { heading() }
        )
        SectionLabel(stringResource(R.string.setting_theme), Modifier.padding(top = 26.dp))
        ThemeChoice(settings.theme) { onChange(settings.copy(theme = it)) }
        Column(Modifier.padding(top = 26.dp)) {
            SwitchRow(
                title = stringResource(R.string.setting_auto_resume),
                description = stringResource(R.string.setting_auto_resume_desc),
                checked = settings.autoResume,
                onCheckedChange = { onChange(settings.copy(autoResume = it)) }
            )
        }
        SwitchRow(
            title = stringResource(R.string.setting_bluetooth),
            description = stringResource(R.string.setting_bluetooth_desc),
            checked = settings.bluetoothPlay,
            onCheckedChange = bluetooth.onToggle
        )
        if (settings.bluetoothPlay) {
            DeviceChoice(settings.bluetoothDevice, bluetooth.devices) { onChange(settings.copy(bluetoothDevice = it)) }
        }
        Rule(3.dp)
        SectionLabel(stringResource(R.string.settings_list), Modifier.padding(top = 16.dp))
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            AfficheTextButton(stringResource(R.string.import_list), files.onImport, Modifier.weight(1f).height(54.dp))
            AfficheTextButton(stringResource(R.string.export_list), files.onExport, Modifier.weight(1f).height(54.dp))
        }
        AboutBlock(about, Modifier.padding(top = 30.dp))
    }
}

/** Bloc « À propos » inversé : version et engagements sur les données (UI-04). */
@Composable
private fun AboutBlock(about: AboutActions, modifier: Modifier) {
    val colors = Affiche.colors
    Column(modifier.fillMaxWidth().background(colors.foreground).padding(16.dp)) {
        Text(stringResource(R.string.about_title), style = AfficheText.display(26, 1f, -0.03f), color = colors.background)
        Text(
            text = stringResource(R.string.app_name) + " · " + stringResource(R.string.about_version, about.versionName),
            style = AfficheText.mono(13),
            color = colors.background,
            modifier = Modifier.padding(top = 2.dp)
        )
        Text(
            stringResource(R.string.about_privacy),
            style = AfficheText.body(14),
            color = colors.background,
            modifier = Modifier.padding(top = 10.dp)
        )
        Text(
            stringResource(R.string.about_libraries),
            style = AfficheText.body(13),
            color = colors.background,
            modifier = Modifier.padding(top = 8.dp)
        )
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier = Modifier
                .padding(top = 12.dp)
                .fillMaxWidth()
                .border(3.dp, colors.background)
                .clickable(role = Role.Button, onClick = about.onOpenLicenses)
                .heightIn(min = 52.dp)
                .padding(horizontal = 12.dp)
        ) {
            Text(stringResource(R.string.licenses_open), style = AfficheText.display(15, 1f, -0.01f), color = colors.background)
        }
    }
}

/** Version affichée et ouverture de l'écran des licences, regroupées pour limiter les paramètres de l'écran. */
class AboutActions(val versionName: String, val onOpenLicenses: () -> Unit)

/** Interrupteur à texte OUI / NON : l'état est écrit, pas seulement coloré. */
@Composable
private fun SwitchRow(title: String, description: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val colors = Affiche.colors
    Column {
        Rule(3.dp)
        Row(Modifier.padding(vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(title, style = AfficheText.body(18).copy(fontWeight = FontWeight.ExtraBold))
                Text(description, style = AfficheText.body(14), modifier = Modifier.padding(top = 4.dp))
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(width = 76.dp, height = 48.dp)
                    .background(if (checked) colors.accent else Color.Transparent)
                    .border(3.dp, colors.rule)
                    .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
                    .semantics { contentDescription = title }
            ) {
                Text(
                    text = stringResource(if (checked) R.string.setting_on else R.string.setting_off),
                    style = AfficheText.mono(14),
                    color = if (checked) colors.onAccent else colors.foreground
                )
            }
        }
    }
}

/** Choix du thème en trois segments ; le segment retenu est plein et porte une coche. */
@Composable
private fun ThemeChoice(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    val colors = Affiche.colors
    Row(Modifier.padding(top = 8.dp).fillMaxWidth().border(3.dp, colors.rule)) {
        ThemeMode.entries.forEach { mode ->
            val isSelected = mode == selected
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .background(if (isSelected) colors.accent else Color.Transparent)
                    .selectable(selected = isSelected, role = Role.RadioButton) { onSelect(mode) }
            ) {
                if (isSelected) {
                    Icon(AfficheIcons.Check, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(16.dp))
                    Box(Modifier.width(4.dp))
                }
                Text(
                    text = stringResource(themeLabel(mode)),
                    style = AfficheText.display(15, 1f, -0.01f),
                    color = if (isSelected) colors.onAccent else colors.foreground
                )
            }
        }
    }
}

private fun themeLabel(mode: ThemeMode): Int = when (mode) {
    ThemeMode.SYSTEM -> R.string.theme_system
    ThemeMode.LIGHT -> R.string.theme_light
    ThemeMode.DARK -> R.string.theme_dark
}

/** Liste des appareils appairés : celui qui est retenu est plein et porte une coche, comme le choix du thème. */
@Composable
private fun DeviceChoice(selected: PairedDevice?, devices: List<PairedDevice>, onSelect: (PairedDevice) -> Unit) {
    val colors = Affiche.colors
    Column(Modifier.padding(bottom = 16.dp)) {
        SectionLabel(stringResource(R.string.bluetooth_choose))
        when {
            devices.isEmpty() -> Text(
                text = stringResource(R.string.bluetooth_no_device),
                style = AfficheText.body(14),
                modifier = Modifier.padding(top = 8.dp)
            )
            else -> Column(Modifier.padding(top = 8.dp).fillMaxWidth().border(3.dp, colors.rule)) {
                devices.forEach { device ->
                    val isSelected = device.address == selected?.address
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .background(if (isSelected) colors.accent else Color.Transparent)
                            .selectable(selected = isSelected, role = Role.RadioButton) { onSelect(device) }
                            .padding(horizontal = 12.dp)
                    ) {
                        if (isSelected) {
                            Icon(AfficheIcons.Check, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(16.dp))
                            Box(Modifier.width(6.dp))
                        }
                        Text(
                            text = device.name,
                            style = AfficheText.display(15, 1f, -0.01f),
                            color = if (isSelected) colors.onAccent else colors.foreground
                        )
                    }
                }
            }
        }
        if (selected == null && devices.isNotEmpty()) {
            Text(stringResource(R.string.bluetooth_no_selection), style = AfficheText.body(14), modifier = Modifier.padding(top = 8.dp))
        }
    }
}
