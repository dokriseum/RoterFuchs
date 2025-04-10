package de.roterfuchs.wahlkampf.aktionen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import de.roterfuchs.wahlkampf.data.Aktion
import de.roterfuchs.wahlkampf.data.AktionenRepository
import de.roterfuchs.wahlkampf.data.Wahlkreis
import de.roterfuchs.wahlkampf.data.uhrzeit
import de.roterfuchs.wahlkampf.data.zeitraum
import de.roterfuchs.wahlkampf.design.Gruppe
import de.roterfuchs.wahlkampf.design.Hinweis
import de.roterfuchs.wahlkampf.design.HinweisArt
import de.roterfuchs.wahlkampf.design.Kopfzeile
import de.roterfuchs.wahlkampf.design.Trenner
import de.roterfuchs.wahlkampf.design.Wahlkampf
import de.roterfuchs.wahlkampf.design.Zeile
import java.time.Instant

private sealed interface Laden {
    data object Laeuft : Laden
    data class Da(val w: Wahlkreis) : Laden
    data class Fehler(val text: String) : Laden
}

@Composable
fun WahlkreisScreen(
    repo: AktionenRepository,
    karte: @Composable (List<Aktion>) -> Unit,
    zurueck: () -> Unit,
    oeffnen: (String) -> Unit,
) {
    val z by produceState<Laden>(Laden.Laeuft) {
        value = try {
            repo.wahlkreis()?.let { Laden.Da(it) } ?: Laden.Fehler("Das sehen nur Kandidierende.")
        } catch (e: Exception) {
            Laden.Fehler("Konnte nicht laden. Bist du online?")
        }
    }
    when (val l = z) {
        is Laden.Da -> WahlkreisInhalt(l.w, karte, zurueck, oeffnen)
        else -> Column(Modifier.fillMaxSize().background(Wahlkampf.farben.hintergrund).statusBarsPadding()) {
            Kopfzeile("Heute im Wahlkreis", zurueck)
            if (l is Laden.Fehler) Hinweis(l.text, HinweisArt.WARNUNG, Modifier.padding(20.dp))
            else CircularProgressIndicator(color = Wahlkampf.farben.rot, modifier = Modifier.padding(20.dp))
        }
    }
}

private fun vorOrt(a: Aktion, jetzt: Instant) =
    a.schichten.filter { !jetzt.isBefore(it.beginn) && jetzt.isBefore(it.ende) }.sumOf { it.angemeldet }

private fun personen(n: Int) = if (n == 1) "1 Person" else "$n Personen"

@Composable
fun WahlkreisInhalt(
    w: Wahlkreis,
    karte: @Composable (List<Aktion>) -> Unit,
    zurueck: () -> Unit,
    oeffnen: (String) -> Unit,
    jetzt: Instant = Instant.now(),
) {
    val f = Wahlkampf.farben
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding()) {
        Kopfzeile("Heute im Wahlkreis ${w.name}", zurueck)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).navigationBarsPadding()) {
            Box(Modifier.fillMaxWidth().aspectRatio(1.55f).clip(RoundedCornerShape(14.dp)).background(f.flaeche)) {
                karte(w.aktionen.filter { it.ort != null })
            }
            Spacer(Modifier.height(12.dp))
            if (w.aktionen.isEmpty()) {
                Hinweis("Heute ist hier nichts eingetragen.", HinweisArt.INFO)
            } else {
                Gruppe {
                    w.aktionen.forEachIndexed { i, a ->
                        if (i > 0) Trenner()
                        val vorbei = !jetzt.isBefore(a.ende)
                        val laeuft = !vorbei && !jetzt.isBefore(a.beginn)
                        val unter = when {
                            laeuft -> "jetzt · ${zeitraum(a.beginn, a.ende)} · ${vorOrt(a, jetzt)} vor Ort"
                            vorbei -> "${zeitraum(a.beginn, a.ende)} · ${personen(a.schichten.sumOf { it.angemeldet })}"
                            else -> "ab ${uhrzeit(a.beginn)} Uhr · ${personen(a.schichten.sumOf { it.angemeldet })}"
                        }
                        Zeile(
                            a.titel,
                            untertitel = unter,
                            symbol = a.typ.symbol,
                            symbolRot = true,
                            onClick = { oeffnen(a.id) },
                            rechts = if (vorbei) null else {
                                { Dazustossen(laeuft) { oeffnen(a.id) } }
                            },
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Hinweis(
                "Interne Treffpunkte sehen nur Mitglieder. Öffentlich erscheinen nur freigegebene Termine.",
                HinweisArt.OK,
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun Dazustossen(voll: Boolean, onClick: () -> Unit) {
    val f = Wahlkampf.farben
    if (voll) {
        Button(
            onClick = onClick,
            shape = CircleShape,
            colors = ButtonDefaults.buttonColors(containerColor = f.rot, contentColor = Color.White),
        ) { Text("Dazustoßen") }
    } else {
        OutlinedButton(onClick = onClick, shape = CircleShape, border = BorderStroke(1.5.dp, f.rot)) { Text("Dazustoßen", color = f.rot) }
    }
}
