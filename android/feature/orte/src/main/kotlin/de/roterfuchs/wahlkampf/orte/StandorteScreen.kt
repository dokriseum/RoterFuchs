package de.roterfuchs.wahlkampf.orte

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import de.roterfuchs.wahlkampf.data.GuterOrt
import de.roterfuchs.wahlkampf.data.OrtTyp
import de.roterfuchs.wahlkampf.data.OrteRepository
import de.roterfuchs.wahlkampf.data.Tageszeit
import de.roterfuchs.wahlkampf.data.Warnung
import de.roterfuchs.wahlkampf.design.ChipAuswahl
import de.roterfuchs.wahlkampf.design.Gruppe
import de.roterfuchs.wahlkampf.design.Hinweis
import de.roterfuchs.wahlkampf.design.HinweisArt
import de.roterfuchs.wahlkampf.design.Kopfzeile
import de.roterfuchs.wahlkampf.design.RahmenKnopf
import de.roterfuchs.wahlkampf.design.Trenner
import de.roterfuchs.wahlkampf.design.Wahlkampf
import de.roterfuchs.wahlkampf.design.Zeile
import java.util.Locale

@Composable
fun StandorteScreen(
    repo: OrteRepository,
    gliederung: String,
    karte: @Composable (List<GuterOrt>) -> Unit,
    zurueck: () -> Unit,
    bewerten: (Entwurf) -> Unit,
) {
    var typ by rememberSaveable { mutableStateOf(OrtTyp.INFOSTAND) }
    var zeit by rememberSaveable { mutableStateOf<Tageszeit?>(null) }
    var orte by remember { mutableStateOf<List<GuterOrt>?>(null) }
    LaunchedEffect(typ, zeit) {
        orte = runCatching { repo.beste(gliederung, typ, zeit) }.getOrDefault(emptyList())
    }
    val warnung by produceState<Warnung?>(null, gliederung) { value = repo.warnungen(gliederung) }
    StandorteInhalt(typ, zeit, orte, warnung, karte, { typ = it }, { zeit = it }, zurueck, bewerten)
}

private fun schnitt(x: Double) = String.format(Locale.GERMANY, "%.1f", x)

@Composable
fun StandorteInhalt(
    typ: OrtTyp,
    zeit: Tageszeit?,
    orte: List<GuterOrt>?,
    warnung: Warnung?,
    karte: @Composable (List<GuterOrt>) -> Unit,
    typWaehlen: (OrtTyp) -> Unit,
    zeitWaehlen: (Tageszeit?) -> Unit,
    zurueck: () -> Unit,
    bewerten: (Entwurf) -> Unit,
) {
    val f = Wahlkampf.farben
    Column(Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding()) {
        Kopfzeile("Gute Standorte", zurueck)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            ChipAuswahl(OrtTyp.entries, setOf(typ), { it.text }, typWaehlen)
            Spacer(Modifier.height(8.dp))
            ChipAuswahl(listOf(null) + Tageszeit.entries, setOf(zeit), { it?.text ?: "Ganzer Tag" }, zeitWaehlen)
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().aspectRatio(1.6f).clip(RoundedCornerShape(14.dp)).background(f.flaeche)) {
                karte(orte.orEmpty())
            }
            Spacer(Modifier.height(12.dp))
            when {
                orte == null -> {}
                orte.isEmpty() -> Hinweis("Hier hat noch niemand bewertet.", HinweisArt.INFO)
                else -> Gruppe {
                    orte.take(10).forEachIndexed { i, o ->
                        if (i > 0) Trenner()
                        Zeile(
                            o.name,
                            untertitel = listOfNotNull(
                                schnitt(o.schnitt),
                                if (o.anzahl == 1) "1 Bewertung" else "${o.anzahl} Bewertungen",
                                o.gruende.firstOrNull()?.text,
                            ).joinToString(" · "),
                            symbol = Icons.Outlined.StarOutline,
                            onClick = { bewerten(Entwurf(o.name, o.lat, o.lon, typ)) },
                        )
                    }
                }
            }
            warnung?.let {
                Spacer(Modifier.height(12.dp))
                Hinweis("Nur für Koordination\n${it.text}", HinweisArt.WARNUNG)
            }
            Spacer(Modifier.height(16.dp))
        }
        RahmenKnopf("Diesen Ort bewerten", { bewerten(Entwurf(typ = typ)) }, Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp))
    }
}
