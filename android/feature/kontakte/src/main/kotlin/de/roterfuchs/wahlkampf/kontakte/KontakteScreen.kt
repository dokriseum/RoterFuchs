package de.roterfuchs.wahlkampf.kontakte

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.roterfuchs.wahlkampf.data.Feld
import de.roterfuchs.wahlkampf.data.KontoRepository
import de.roterfuchs.wahlkampf.data.Visitenkarte
import de.roterfuchs.wahlkampf.data.VisitenkartenSpeicher
import de.roterfuchs.wahlkampf.design.GrosserTitel
import de.roterfuchs.wahlkampf.design.Gruppe
import de.roterfuchs.wahlkampf.design.Hinweis
import de.roterfuchs.wahlkampf.design.HinweisArt
import de.roterfuchs.wahlkampf.design.Wahlkampf
import de.roterfuchs.wahlkampf.design.Zeile

@Composable
fun KontakteScreen(visitenkarte: () -> Unit) {
    val f = Wahlkampf.farben
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding().padding(horizontal = 20.dp)) {
        GrosserTitel("Kontakte")
        Spacer(Modifier.height(8.dp))
        // TODO Kontaktliste mit Notiz (NET-05)
        Gruppe {
            Zeile("Meine Visitenkarte", untertitel = "teilen und Felder freigeben", symbol = Icons.Outlined.QrCode2, symbolRot = true, onClick = visitenkarte)
        }
        Spacer(Modifier.height(16.dp))
        Hinweis("Dein Adressbuch bleibt auf dem Handy. Wir laden es nicht hoch.", HinweisArt.OK)
    }
}

private val funktionen = mapOf(
    "KAMPAGNENLEITUNG" to "Kampagnenleitung",
    "KOORDINATION" to "Koordination",
    "MITGLIED" to "Mitglied",
    "UNTERSTUETZER" to "Unterstützung",
)

@Composable
fun VisitenkarteScreen(speicher: VisitenkartenSpeicher, konto: KontoRepository, zurueck: () -> Unit, teilen: () -> Unit) {
    val ich by produceState<Visitenkarte?>(null) {
        value = speicher.laden() ?: runCatching { konto.ich() }.getOrNull()?.let { i ->
            val r = i.rollen.firstOrNull()
            Visitenkarte(
                i.name ?: "Ich",
                listOfNotNull(
                    r?.let { Feld.FUNKTION to (funktionen[it.rolle] ?: it.rolle) },
                    r?.let { Feld.GLIEDERUNG to it.gliederung },
                ).toMap(),
            )
        }
    }
    var karte by remember(ich) { mutableStateOf(ich) }
    val k = karte ?: return
    VisitenkarteInhalt(
        k,
        aendern = {
            karte = it
            speicher.speichern(it)
        },
        zurueck = zurueck,
        teilen = teilen,
    )
}

@Composable
fun VisitenkarteTeilenScreen(speicher: VisitenkartenSpeicher, fertig: () -> Unit) {
    val k = remember { speicher.laden() }
    if (k == null) {
        fertig()
        return
    }
    TeilenInhalt(k, fertig)
}
