package de.roterfuchs.wahlkampf.mehr

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import de.roterfuchs.wahlkampf.data.BenachrichtigungEinstellung
import de.roterfuchs.wahlkampf.data.NachrichtenRepository
import de.roterfuchs.wahlkampf.data.standort
import de.roterfuchs.wahlkampf.design.Gruppe
import de.roterfuchs.wahlkampf.design.Hinweis
import de.roterfuchs.wahlkampf.design.HinweisArt
import de.roterfuchs.wahlkampf.design.Kopfzeile
import de.roterfuchs.wahlkampf.design.Trenner
import de.roterfuchs.wahlkampf.design.Wahlkampf
import de.roterfuchs.wahlkampf.design.Zeile
import kotlinx.coroutines.launch
import kotlin.math.round

/** auf etwa 500 m, genauer brauchen wir den Wohnort nicht */
private fun grob(x: Double) = round(x * 200) / 200

@Composable
fun BenachrichtigungenScreen(repo: NachrichtenRepository, zurueck: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var e by remember { mutableStateOf<BenachrichtigungEinstellung?>(null) }
    var fehler by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        e = runCatching { repo.einstellung() }.onFailure { fehler = true }.getOrNull()
    }

    fun speichern(neu: BenachrichtigungEinstellung) {
        e = neu
        scope.launch { runCatching { repo.speichern(neu) }.onFailure { fehler = true } }
    }

    BenachrichtigungenInhalt(
        e,
        fehler,
        zurueck,
        aendern = ::speichern,
        wohnortSetzen = {
            scope.launch {
                val ort = standort(context) ?: return@launch
                e?.let { speichern(it.copy(lat = grob(ort.latitude), lon = grob(ort.longitude))) }
            }
        },
    )
}

@Composable
fun BenachrichtigungenInhalt(
    e: BenachrichtigungEinstellung?,
    fehler: Boolean,
    zurueck: () -> Unit,
    aendern: (BenachrichtigungEinstellung) -> Unit,
    wohnortSetzen: () -> Unit,
) {
    val f = Wahlkampf.farben
    val farben = SwitchDefaults.colors(checkedTrackColor = f.gruen, checkedThumbColor = Color.White)
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding()) {
        Kopfzeile("Benachrichtigungen", zurueck)
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            if (fehler) {
                Hinweis("Einstellungen konnten nicht geladen oder gespeichert werden.", HinweisArt.WARNUNG)
                Spacer(Modifier.height(12.dp))
            }
            // TODO je Modul (Aktionen, Plakate, Haustür, Anliegen), braucht Backend
            Gruppe {
                Zeile(
                    "Spontanaktionen",
                    untertitel = "in der Nähe deines Wohnorts",
                    pfeil = false,
                    rechts = { Switch(e?.spontan == true, { an -> e?.let { aendern(it.copy(spontan = an)) } }, enabled = e != null, colors = farben) },
                )
                Trenner()
                Zeile(
                    "Auch abends",
                    untertitel = "sonst kommt alles nach der Ruhezeit",
                    pfeil = false,
                    rechts = { Switch(e?.abends == true, { an -> e?.let { aendern(it.copy(abends = an)) } }, enabled = e != null, colors = farben) },
                )
            }
            Spacer(Modifier.height(12.dp))
            Gruppe {
                Zeile("Ruhezeit", untertitel = "21:00 bis 8:00 Uhr", symbol = Icons.Outlined.Schedule, pfeil = false)
                Trenner()
                Zeile(
                    "Wohnort",
                    untertitel = if (e?.lat != null) "gesetzt, auf ca. 500 m gerundet" else "nicht gesetzt · antippen für aktuellen Standort",
                    symbol = Icons.Outlined.Home,
                    onClick = wohnortSetzen,
                )
            }
            Spacer(Modifier.height(16.dp))
            Hinweis("Nachrichten auf dem Sperrbildschirm enthalten keine Namen und keine Orte.", HinweisArt.OK)
        }
    }
}
