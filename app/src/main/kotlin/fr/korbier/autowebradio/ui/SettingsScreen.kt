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
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import fr.korbier.autowebradio.BluetoothResume
import fr.korbier.autowebradio.BluetoothTrigger
import fr.korbier.autowebradio.PairedDevice
import fr.korbier.autowebradio.R
import fr.korbier.autowebradio.Station
import fr.korbier.autowebradio.ThemeMode

/** Écran de réglages (UI-04). Chaque changement est enregistré aussitôt ; « À propos » y vit. */
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onChange: (AppSettings) -> Unit,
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
            title = stringResource(R.string.setting_tag_notifications),
            description = stringResource(R.string.setting_tag_notifications_desc),
            checked = settings.tagNotifications,
            onCheckedChange = { onChange(settings.copy(tagNotifications = it)) }
        )
        SwitchRow(
            title = stringResource(R.string.setting_bluetooth),
            description = stringResource(R.string.setting_bluetooth_desc),
            checked = settings.bluetoothPlay,
            onCheckedChange = bluetooth.onToggle
        )
        if (settings.bluetoothPlay) {
            DeviceChoice(settings.bluetoothDevices, bluetooth) { onChange(settings.copy(bluetoothDevices = it)) }
        }
        Rule(AfficheStroke.rule)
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
                .border(AfficheStroke.rule, colors.background)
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
        Rule(AfficheStroke.rule)
        Row(Modifier.padding(vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(title, style = AfficheText.body(18).copy(fontWeight = FontWeight.Bold))
                Text(description, style = AfficheText.body(14), modifier = Modifier.padding(top = 4.dp))
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(width = 76.dp, height = 48.dp)
                    .background(if (checked) colors.accent else Color.Transparent)
                    .border(AfficheStroke.rule, colors.rule)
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
    Row(Modifier.padding(top = 8.dp).fillMaxWidth().border(AfficheStroke.rule, colors.rule)) {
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

/**
 * Liste des appareils appairés : on en coche plusieurs (coche + fond plein). Chaque appareil retenu propose la radio
 * à lancer, ou « dernière radio écoutée » par défaut.
 */
@Composable
private fun DeviceChoice(selected: List<BluetoothTrigger>, bluetooth: BluetoothChoices, onChange: (List<BluetoothTrigger>) -> Unit) {
    val colors = Affiche.colors
    Column(Modifier.padding(bottom = 16.dp)) {
        SectionLabel(stringResource(R.string.bluetooth_choose))
        if (bluetooth.devices.isEmpty()) {
            Text(
                text = stringResource(R.string.bluetooth_no_device),
                style = AfficheText.body(14),
                modifier = Modifier.padding(top = 8.dp)
            )
        } else {
            Column(Modifier.padding(top = 8.dp).fillMaxWidth().border(AfficheStroke.rule, colors.rule)) {
                bluetooth.devices.forEach { device ->
                    val trigger = selected.firstOrNull { it.address == device.address }
                    DeviceRow(device, trigger, bluetooth.stations) { updated ->
                        val others = selected.filterNot { it.address == device.address }
                        onChange(if (updated == null) others else selected.replaceOrAdd(updated))
                    }
                }
            }
        }
        if (selected.isEmpty() && bluetooth.devices.isNotEmpty()) {
            Text(stringResource(R.string.bluetooth_no_selection), style = AfficheText.body(14), modifier = Modifier.padding(top = 8.dp))
        }
    }
}

private fun List<BluetoothTrigger>.replaceOrAdd(trigger: BluetoothTrigger): List<BluetoothTrigger> =
    if (any { it.address == trigger.address }) map { if (it.address == trigger.address) trigger else it } else this + trigger

/** Une ligne cochable ; coché, elle montre en dessous la radio associée. [onChange] reçoit null quand on décoche. */
@Composable
private fun DeviceRow(device: PairedDevice, trigger: BluetoothTrigger?, stations: List<Station>, onChange: (BluetoothTrigger?) -> Unit) {
    val colors = Affiche.colors
    val isSelected = trigger != null
    Column(Modifier.fillMaxWidth().background(if (isSelected) colors.accent else Color.Transparent)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .toggleable(value = isSelected, role = Role.Checkbox) { checked ->
                    onChange(if (checked) BluetoothTrigger(device.name, device.address) else null)
                }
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
        if (trigger != null) StationPicker(trigger, stations) { onChange(trigger.copy(stationId = it)) }
    }
}

/** Menu de la radio à lancer pour un appareil : « Dernière radio écoutée », un tirage au sort ou l'une des stations. */
@Composable
private fun StationPicker(trigger: BluetoothTrigger, stations: List<Station>, onSelect: (String?) -> Unit) {
    val colors = Affiche.colors
    var open by remember { mutableStateOf(false) }
    val last = stringResource(R.string.bluetooth_last_station)
    val random = stringResource(R.string.bluetooth_random_station)
    val randomFavorite = stringResource(R.string.bluetooth_random_favorite)
    val label = when (trigger.stationId) {
        BluetoothResume.RANDOM -> random
        BluetoothResume.RANDOM_FAVORITE -> randomFavorite
        else -> stations.firstOrNull { it.id == trigger.stationId }?.name ?: last
    }
    Box(Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp)) {
        Text(
            text = stringResource(R.string.bluetooth_station_label, label),
            style = AfficheText.mono(13),
            color = colors.onAccent,
            modifier = Modifier.clickable(role = Role.DropdownList) { open = true }.heightIn(min = 40.dp).padding(vertical = 10.dp)
        )
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            val choose = { id: String? ->
                open = false
                onSelect(id)
            }
            DropdownMenuItem(text = { Text(last) }, onClick = { choose(null) })
            DropdownMenuItem(text = { Text(random) }, onClick = { choose(BluetoothResume.RANDOM) })
            DropdownMenuItem(text = { Text(randomFavorite) }, onClick = { choose(BluetoothResume.RANDOM_FAVORITE) })
            stations.forEach { station -> DropdownMenuItem(text = { Text(station.name) }, onClick = { choose(station.id) }) }
        }
    }
}
