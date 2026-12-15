package de.roterfuchs.wahlkampf.kontakte

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.roterfuchs.wahlkampf.data.Feld
import de.roterfuchs.wahlkampf.data.KontakteRepository
import de.roterfuchs.wahlkampf.data.KontoRepository
import de.roterfuchs.wahlkampf.data.Visitenkarte
import de.roterfuchs.wahlkampf.data.VisitenkartenSpeicher
import de.roterfuchs.wahlkampf.data.berlin
import de.roterfuchs.wahlkampf.data.lokal.Kontakt
import de.roterfuchs.wahlkampf.design.Ecken
import de.roterfuchs.wahlkampf.design.GrosserTitel
import de.roterfuchs.wahlkampf.design.Gruppe
import de.roterfuchs.wahlkampf.design.Hinweis
import de.roterfuchs.wahlkampf.design.HinweisArt
import de.roterfuchs.wahlkampf.design.KleinKnopf
import de.roterfuchs.wahlkampf.design.LeerZustand
import de.roterfuchs.wahlkampf.design.TextKnopf
import de.roterfuchs.wahlkampf.design.Trenner
import de.roterfuchs.wahlkampf.design.Wahlkampf
import de.roterfuchs.wahlkampf.design.Zeile
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.format.DateTimeFormatter

@Composable
fun KontakteScreen(repo: KontakteRepository, visitenkarte: () -> Unit, einladen: () -> Unit) {
    val scope = rememberCoroutineScope()
    var suche by rememberSaveable { mutableStateOf("") }
    val liste by remember(suche) { repo.suchen(suche) }.collectAsState(emptyList())
    var bearbeiten by remember { mutableStateOf<Kontakt?>(null) }
    KontakteInhalt(liste, suche, { suche = it }, visitenkarte, einladen, oeffnen = { bearbeiten = it })
    bearbeiten?.let { k ->
        KontaktDialog(
            k,
            speichern = {
                scope.launch { repo.speichern(it) }
                bearbeiten = null
            },
            loeschen = {
                scope.launch { repo.loeschen(k.id) }
                bearbeiten = null
            },
            abbrechen = { bearbeiten = null },
        )
    }
}

private fun kurz(ms: Long): String = DateTimeFormatter.ofPattern("d.M.").format(Instant.ofEpochMilli(ms).atZone(berlin))

@Composable
fun KontakteInhalt(
    liste: List<Kontakt>,
    suche: String,
    sucheAendern: (String) -> Unit,
    visitenkarte: () -> Unit,
    einladen: () -> Unit,
    oeffnen: (Kontakt) -> Unit,
) {
    val f = Wahlkampf.farben
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
        GrosserTitel("Kontakte", rechts = {
            KleinKnopf("Einladen", einladen, haupt = true)
        })
        OutlinedTextField(
            suche,
            sucheAendern,
            Modifier.fillMaxWidth(),
            placeholder = { Text("Name, Ort oder Notiz suchen") },
            leadingIcon = { Icon(Icons.Outlined.Search, null) },
            singleLine = true,
            shape = RoundedCornerShape(Ecken.mittel),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = f.flaeche,
                unfocusedContainerColor = f.flaeche,
                unfocusedBorderColor = f.linie,
                focusedBorderColor = f.text,
                focusedTextColor = f.text,
                unfocusedTextColor = f.text,
            ),
        )
        Spacer(Modifier.height(12.dp))
        if (liste.isEmpty()) {
            if (suche.isBlank()) {
                LeerZustand(
                    Icons.Outlined.Person,
                    "Noch keine Kontakte",
                    "Wen du am Stand oder an der Tür kennenlernst, notierst du hier. Nur auf deinem Handy.",
                    knopf = "Kontakt anlegen",
                    onKnopf = { oeffnen(Kontakt(name = "")) },
                )
            } else {
                Text("Niemand gefunden für „$suche“.", style = MaterialTheme.typography.bodyMedium, color = f.text2, modifier = Modifier.padding(vertical = 12.dp))
            }
        }
        Gruppe {
            liste.forEach { k ->
                Zeile(
                    k.name,
                    untertitel = listOfNotNull(k.ort, kurz(k.kennengelernt), k.notiz?.takeIf { it.isNotBlank() }?.let { "„$it“" }).joinToString(" · "),
                    symbol = Icons.Outlined.Person,
                    onClick = { oeffnen(k) },
                )
                Trenner()
            }
            Zeile("Meine Visitenkarte", untertitel = "teilen und Felder freigeben", symbol = Icons.Outlined.QrCode2, symbolRot = true, onClick = visitenkarte)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            TextKnopf("Kontakt von Hand anlegen", { oeffnen(Kontakt(name = "")) }, Modifier.fillMaxWidth(), betont = true)
        }
        // TODO Gruppen mit Verweis auf Signal/Matrix (NET-07)
        Hinweis("Dein Adressbuch bleibt auf dem Handy. Wir laden es nicht hoch.", HinweisArt.OK)
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun KontaktDialog(k: Kontakt, speichern: (Kontakt) -> Unit, loeschen: () -> Unit, abbrechen: () -> Unit) {
    var name by remember { mutableStateOf(k.name) }
    var ort by remember { mutableStateOf(k.ort.orEmpty()) }
    var notiz by remember { mutableStateOf(k.notiz.orEmpty()) }
    AlertDialog(
        onDismissRequest = abbrechen,
        title = { Text(if (k.id == 0L) "Neuer Kontakt" else k.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true)
                OutlinedTextField(ort, { ort = it }, label = { Text("Wo kennengelernt") }, singleLine = true)
                OutlinedTextField(notiz, { notiz = it }, label = { Text("Notiz") })
            }
        },
        confirmButton = {
            TextKnopf("Speichern", betont = true, onClick = {
                if (name.isNotBlank()) speichern(k.copy(name = name.trim(), ort = ort.trim().ifEmpty { null }, notiz = notiz.trim().ifEmpty { null }))
            })
        },
        dismissButton = { if (k.id != 0L) TextKnopf("Löschen", loeschen, rot = true) else TextKnopf("Abbrechen", abbrechen) },
    )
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
        teilen = {
            // ohne Änderung war noch nichts gespeichert und der Teilen-Screen ging sofort wieder zu
            speicher.speichern(k)
            teilen()
        },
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
