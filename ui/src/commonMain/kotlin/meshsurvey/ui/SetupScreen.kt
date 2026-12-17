@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package meshsurvey.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import meshsurvey.core.model.TestRole
import meshsurvey.core.radio.RadioState

/**
 * Setup tab (Radios on phones): 1 radio, 2 position. Listening starts as soon as a radio connects, so there is no third
 * "what to do" step: the map (or the phone bar) is the next place to go. Everything about connecting lives here so the other
 * tabs stay uncluttered.
 */
@Composable
fun SetupScreen(model: UiModel, onSettings: () -> Unit, onChoose: (Tab, TestRole?) -> Unit) {
    var connectOpen by remember { mutableStateOf(false) }
    val radios = activeReceivers(model)
    val fix by model.engine.fix.collectAsState()
    LaunchedEffect(model.connectRequest) { if (model.connectRequest) { connectOpen = true; model.connectRequest = false } }
    val phone = LocalUiVariant.current == UiVariant.ANDROID
    val body = if (phone) 15.sp else 13.sp
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(if (phone) Dimens.gutter else 8.dp),
        verticalArrangement = Arrangement.spacedBy(if (phone) 12.dp else 8.dp)) {
        // Phone: the Radios tab carries Settings in its header (the status bar above shows status only), as in MeshSurvey.
        if (phone) Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Radios", style = androidx.compose.material3.MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = onSettings, modifier = Modifier.heightIn(min = Dimens.touch)) { Text("Settings") }
        }
        Step("1", "Radio") {
            if (radios.isEmpty()) Text("No radio connected. Listening starts as soon as one connects, and never transmits.", fontSize = body, color = Pal.muted)
            radios.forEach { e ->
                val st by e.radioStatus.collectAsState()
                val m by e.radioMetrics.collectAsState()
                Row(Modifier.heightIn(min = if (phone) Dimens.touch else 0.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).clickable { model.engine = e }) {
                        Text((if (e === model.engine) "▸ " else "") + e.radioLabel() + " · " + radioLabel(st.state) + batteryLabel(m),
                            fontSize = if (phone) 16.sp else 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(listOfNotNull(st.info.preset, st.info.linkKind?.label, st.detail.takeIf { st.state != RadioState.READY })
                            .joinToString(" · "), fontSize = if (phone) 14.sp else 12.sp, color = Pal.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        ConnectProgressView(st.progress, Modifier.padding(top = 2.dp), compact = true)
                    }
                    TextButton(onClick = { model.engine = e; model.disconnectSelected() }, modifier = Modifier.heightIn(min = if (phone) Dimens.touch else 0.dp)) { Text("Disconnect") }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Button(onClick = { connectOpen = true }, modifier = Modifier.heightIn(min = if (phone) Dimens.touch else 0.dp)) {
                    Text(if (radios.isEmpty()) "Connect radio" else "Connect another radio")
                }
                // Logging has already started; this only saves looking for the map (the old "Just listen" step did the same).
                if (radios.any { it.radioStatus.value.state == RadioState.READY })
                    OutlinedButton(onClick = { onChoose(Tab.MAP, null) }, modifier = Modifier.heightIn(min = if (phone) Dimens.touch else 0.dp)) { Text("Open the map") }
            }
        }
        Step("2", "Position") {
            // the same short GPS state as the map pill (off, no permission, location off, waiting, stale, accuracy)
            Text(if (fix != null) gpsShort(model) else gpsShort(model) + ": receptions are logged without a position until a fix arrives.",
                fontSize = body)
            if (model.gpsStatus.isNotBlank() && model.gpsStatus != "GPS off") Text(model.gpsStatus, fontSize = 12.sp, color = Pal.muted, maxLines = 3,
                overflow = TextOverflow.Ellipsis)
            (listOf(RADIO_GPS_OPTION) + model.platform.gpsOptions()).filter { !it.needsManual }.forEach { g ->
                Row(Modifier.fillMaxWidth().heightIn(min = if (phone) Dimens.touch else 0.dp).clickable { model.startGps(g) }, verticalAlignment = Alignment.CenterVertically) {
                    RadioButton(model.gpsOption?.id == g.id, { model.startGps(g) })
                    Text(g.label, fontSize = body, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            TextButton(onClick = onSettings, modifier = Modifier.heightIn(min = if (phone) Dimens.touch else 0.dp)) { Text("Fixed position and more in Settings") }
        }
        if (!phone) OutlinedButton(onClick = onSettings) { Text("Settings") }
    }
    if (connectOpen) ConnectDialog(model) { connectOpen = false }
}

@Composable
private fun Step(n: String, title: String, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("$n  $title", style = androidx.compose.material3.MaterialTheme.typography.titleMedium)
            content()
        }
    }
}
