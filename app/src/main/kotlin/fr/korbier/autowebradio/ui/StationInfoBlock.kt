package fr.korbier.autowebradio.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.korbier.autowebradio.R
import fr.korbier.autowebradio.StationInfo
import java.text.NumberFormat

/** Fiche de la station sur le lecteur : pays, langue, format, popularité et site web (ce que l'annuaire en sait) ; rien si vide. */
@Composable
fun StationInfoBlock(info: StationInfo, modifier: Modifier = Modifier) {
    if (info.isEmpty) return
    val colors = Affiche.colors
    val format = listOf(info.codec, if (info.bitrate > 0) stringResource(R.string.info_bitrate, info.bitrate) else "")
        .filter { it.isNotEmpty() }.joinToString(" · ")
    val clicks = if (info.clicks > 0) stringResource(R.string.info_clicks, NumberFormat.getIntegerInstance().format(info.clicks)) else ""
    Column(modifier.fillMaxWidth().border(AfficheStroke.fine, colors.rule).padding(horizontal = 12.dp, vertical = 8.dp)) {
        InfoRow(R.string.info_country, info.country)
        InfoRow(R.string.info_language, info.language)
        InfoRow(R.string.info_format, format)
        InfoRow(R.string.info_popularity, clicks)
        val uriHandler = LocalUriHandler.current
        info.website?.let { site ->
            val open = Modifier.clickable { runCatching { uriHandler.openUri(site) } }
            InfoRow(R.string.info_website, site.substringAfter("://").trimEnd('/'), open)
        }
    }
}

@Composable
private fun InfoRow(label: Int, value: String, modifier: Modifier = Modifier) {
    if (value.isEmpty()) return
    Row(modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(label).uppercase(), style = AfficheText.label, color = Affiche.colors.muted, modifier = Modifier.width(96.dp))
        Text(value, style = AfficheText.mono(13), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
    }
}
