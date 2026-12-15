package de.roterfuchs.wahlkampf.aktionen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.roterfuchs.wahlkampf.data.Aktion
import de.roterfuchs.wahlkampf.data.AktionenRepository
import de.roterfuchs.wahlkampf.data.AktionsTyp
import de.roterfuchs.wahlkampf.data.Sichtbarkeit
import de.roterfuchs.wahlkampf.data.berlin
import de.roterfuchs.wahlkampf.data.tagLang
import de.roterfuchs.wahlkampf.data.zeitraum
import de.roterfuchs.wahlkampf.design.Abschnitt
import de.roterfuchs.wahlkampf.design.Chip
import de.roterfuchs.wahlkampf.design.FehlerHinweis
import de.roterfuchs.wahlkampf.design.GrosserTitel
import de.roterfuchs.wahlkampf.design.Gruppe
import de.roterfuchs.wahlkampf.design.KleinKnopf
import de.roterfuchs.wahlkampf.design.LeerZustand
import de.roterfuchs.wahlkampf.design.Trenner
import de.roterfuchs.wahlkampf.design.Wahlkampf
import de.roterfuchs.wahlkampf.design.Zeile

@Composable
fun AktionenScreen(
    repo: AktionenRepository,
    gliederung: String,
    darfAnlegen: Boolean,
    oeffnen: (String) -> Unit,
    neu: () -> Unit,
) {
    val vm: AktionenViewModel = viewModel { AktionenViewModel(repo, gliederung) }
    val z by vm.zustand.collectAsStateWithLifecycle()
    AktionenInhalt(z, darfAnlegen, oeffnen, neu, vm::filtern, nochmal = { vm.laden() })
}

@Composable
fun AktionenInhalt(
    z: AktionenZustand,
    darfAnlegen: Boolean,
    oeffnen: (String) -> Unit,
    neu: () -> Unit,
    filtern: (AktionsTyp?) -> Unit,
    nochmal: () -> Unit = {},
) {
    val f = Wahlkampf.farben

    LazyColumn(
        Modifier.fillMaxSize().background(f.hintergrund).statusBarsPadding().padding(horizontal = 20.dp),
    ) {
        item {
            GrosserTitel("Aktionen") {
                if (darfAnlegen) {
                    KleinKnopf("Neue Aktion", neu, haupt = true)
                }
            }
            Filter(z.filter, filtern)
        }
        if (z.laedt) item { CircularProgressIndicator(color = f.rot, modifier = Modifier.padding(24.dp)) }
        z.fehler?.let {
            item {
                Spacer(Modifier.height(12.dp))
                FehlerHinweis("Aktionen konnten nicht geladen werden. Prüf dein Netz und lade neu.", nochmal)
            }
        }
        if (!z.laedt && z.fehler == null && z.sichtbar.isEmpty()) {
            item {
                LeerZustand(
                    Icons.Outlined.CalendarMonth,
                    if (z.filter == null) "Noch keine Aktionen geplant" else "Keine Aktion dieser Art",
                    if (darfAnlegen) "Leg die erste an, deine Abteilung sieht sie dann hier." else "Sobald deine Abteilung etwas plant, steht es hier.",
                    knopf = if (darfAnlegen) "Neue Aktion" else null,
                    onKnopf = neu,
                )
            }
        }

        val nachTag = z.sichtbar.groupBy { it.beginn.atZone(berlin).toLocalDate() }
        nachTag.forEach { (_, liste) ->
            item {
                Abschnitt(tagLang(liste.first().beginn))
                Gruppe {
                    liste.forEachIndexed { i, a ->
                        if (i > 0) Trenner()
                        AktionZeile(a) { oeffnen(a.id) }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Filter(aktiv: AktionsTyp?, waehlen: (AktionsTyp?) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Chip("Alle", aktiv == null, { waehlen(null) })
        AktionsTyp.entries.forEach { t -> Chip(t.text, aktiv == t, { waehlen(t) }) }
    }
}

@Composable
fun AktionZeile(a: Aktion, onClick: () -> Unit) {
    val frei = a.frei
    val unter = buildString {
        append(zeitraum(a.beginn, a.ende))
        if (a.schichten.isNotEmpty()) append(if (frei > 0) " · $frei Plätze frei" else " · voll")
    }
    Zeile(
        titel = a.titel,
        untertitel = unter,
        symbol = a.typ.symbol,
        symbolRot = true,
        onClick = onClick,
    )
    if (a.sichtbarkeit != Sichtbarkeit.GLIEDERUNG || a.binDabei) {
        Row(Modifier.padding(start = 70.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (a.sichtbarkeit != Sichtbarkeit.GLIEDERUNG) {
                Marke(a.sichtbarkeit.text, gruen = a.sichtbarkeit == Sichtbarkeit.OEFFENTLICH)
            }
            if (a.binDabei) Marke("angemeldet", blau = true)
        }
    }
}

@Composable
fun Marke(text: String, gruen: Boolean = false, blau: Boolean = false) {
    val f = Wahlkampf.farben
    val (hg, vg) = when {
        gruen -> f.gruen to f.gruen
        blau -> f.blau to f.blau
        else -> f.linie to f.text2
    }
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = vg,
        modifier = Modifier.border(1.dp, hg.copy(alpha = 0.5f), RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 2.dp),
    )
}
