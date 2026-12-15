package de.roterfuchs.wahlkampf.aktionen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import de.roterfuchs.wahlkampf.data.Aktion
import de.roterfuchs.wahlkampf.data.Schicht
import de.roterfuchs.wahlkampf.data.tagKurz
import de.roterfuchs.wahlkampf.data.zeitraum
import de.roterfuchs.wahlkampf.design.Gruppe
import de.roterfuchs.wahlkampf.design.HauptKnopf
import de.roterfuchs.wahlkampf.design.Kopfzeile
import de.roterfuchs.wahlkampf.design.RahmenKnopf
import de.roterfuchs.wahlkampf.design.TextKnopf
import de.roterfuchs.wahlkampf.design.Wahlkampf
import de.roterfuchs.wahlkampf.design.Zeile

@Composable
fun AngemeldetScreen(
    aktion: Aktion,
    schicht: Schicht,
    zurueck: () -> Unit,
    inKalender: () -> Unit,
    abmelden: () -> Unit,
    fertig: () -> Unit,
) {
    val f = Wahlkampf.farben
    // TODO Erinnerung wirklich planen (WorkManager?)
    var erinnern by remember { mutableStateOf(true) }

    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding().navigationBarsPadding()) {
        Kopfzeile("Angemeldet", zurueck)
        Column(Modifier.weight(1f).padding(horizontal = 20.dp)) {
            Spacer(Modifier.height(16.dp))
            Box(Modifier.size(64.dp).border(1.dp, f.gruen.copy(alpha = 0.5f), CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Outlined.Check, contentDescription = null, tint = f.gruen, modifier = Modifier.size(36.dp))
            }
            Spacer(Modifier.height(20.dp))
            Text(
                "Du bist dabei: ${tagKurz(schicht.beginn)}, ${zeitraum(schicht.beginn, schicht.ende)}",
                style = MaterialTheme.typography.headlineSmall,
                color = f.text,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                listOfNotNull(aktion.titel, aktion.treffpunkt).joinToString(", ") +
                    ". Die Ansprechperson sieht deine Zusage. Abmelden geht hier mit einem Tipp.",
                style = MaterialTheme.typography.bodyMedium,
                color = f.text2,
            )
            Spacer(Modifier.height(20.dp))
            Gruppe {
                Zeile(
                    titel = "Erinnerung am Vortag",
                    untertitel = "18 Uhr",
                    pfeil = false,
                    rechts = {
                        Switch(
                            checked = erinnern,
                            onCheckedChange = { erinnern = it },
                            colors = SwitchDefaults.colors(checkedTrackColor = f.gruen, checkedThumbColor = Color.White),
                        )
                    },
                )
            }
            Spacer(Modifier.height(16.dp))
            RahmenKnopf("In meinen Kalender", inKalender)
            Spacer(Modifier.height(8.dp))
            Row { TextKnopf("Wieder abmelden", abmelden) }
        }
        HauptKnopf("Fertig", fertig, Modifier.padding(20.dp))
    }
}
