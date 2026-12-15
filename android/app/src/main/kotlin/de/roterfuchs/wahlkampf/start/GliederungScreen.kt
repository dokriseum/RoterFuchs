package de.roterfuchs.wahlkampf.start

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.roterfuchs.wahlkampf.data.KontoRepository
import de.roterfuchs.wahlkampf.data.RollenZuordnung
import de.roterfuchs.wahlkampf.design.Gruppe
import de.roterfuchs.wahlkampf.design.HauptKnopf
import de.roterfuchs.wahlkampf.design.Hinweis
import de.roterfuchs.wahlkampf.design.HinweisArt
import de.roterfuchs.wahlkampf.design.Kopfzeile
import de.roterfuchs.wahlkampf.design.Trenner
import de.roterfuchs.wahlkampf.design.Wahlkampf
import de.roterfuchs.wahlkampf.design.Zeile

fun rolleText(rolle: String) = when (rolle) {
    "MITGLIED" -> "Mitglied"
    "KOORDINATION" -> "Koordination"
    "KAMPAGNENLEITUNG" -> "Kampagnenleitung"
    "UNTERSTUETZER" -> "Unterstützer"
    "GEBIETSVERWALTUNG" -> "Gebietsverwaltung"
    "ADMINISTRATION" -> "Administration"
    "KANDIDIERENDE" -> "Kandidierende"
    else -> rolle.lowercase()
}

@Composable
fun GliederungScreen(konto: KontoRepository, gewaehlt: String?, zurueck: () -> Unit, weiter: (String) -> Unit) {
    val f = Wahlkampf.farben
    var rollen by remember { mutableStateOf<List<RollenZuordnung>?>(null) }
    var fehler by remember { mutableStateOf(false) }
    var auswahl by remember { mutableStateOf(gewaehlt) }

    LaunchedEffect(Unit) {
        runCatching { konto.ich(neuLaden = true) }
            .onSuccess { ich ->
                rollen = ich.rollen
                if (auswahl == null) auswahl = ich.rollen.firstOrNull()?.gliederungId
            }
            .onFailure { fehler = true }
    }

    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding().navigationBarsPadding()) {
        Kopfzeile("Wo bist du aktiv?", zurueck)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Text(
                "Deine Rollen kommen aus dem Mitgliedernetz. Du kannst später jederzeit wechseln.",
                style = MaterialTheme.typography.bodyLarge,
                color = f.text2,
            )
            Spacer(Modifier.height(16.dp))
            val liste = rollen
            when {
                fehler -> Hinweis("Konnte deine Rollen nicht laden.", HinweisArt.WARNUNG)
                liste == null -> CircularProgressIndicator(color = f.rot)
                else -> {
                    // eine Gliederung kann mehrfach vorkommen (Mitglied + Koordination), höchste Rolle zeigen
                    val jeGliederung = liste.groupBy { it.gliederungId }
                    Gruppe {
                        jeGliederung.entries.forEachIndexed { i, (id, r) ->
                            if (i > 0) Trenner()
                            val an = id == auswahl
                            Zeile(
                                titel = r.first().gliederung,
                                untertitel = r.joinToString(" · ") { rolleText(it.rolle) },
                                symbol = if (an) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                pfeil = false,
                                onClick = { auswahl = id },
                                modifier = if (an) Modifier.border(2.dp, f.gruen, RoundedCornerShape(14.dp)) else Modifier,
                            )
                        }
                    }
                    if (liste.any { it.rolle == "KOORDINATION" || it.rolle == "KAMPAGNENLEITUNG" }) {
                        Spacer(Modifier.height(16.dp))
                        Hinweis("Für die Rolle Koordination fragen wir zusätzlich einen zweiten Faktor ab.")
                    }
                    Spacer(Modifier.height(12.dp))
                    Hinweis(
                        "Gebiet, Karten und Leitfäden werden für die Arbeit ohne Netz auf dem Gerät gespeichert, verschlüsselt.",
                        HinweisArt.OK,
                        symbol = Icons.Outlined.WifiOff,
                    )
                }
            }
        }
        HauptKnopf(
            "Weiter",
            { auswahl?.let(weiter) },
            aktiv = auswahl != null,
            modifier = Modifier.padding(20.dp),
        )
    }
}
