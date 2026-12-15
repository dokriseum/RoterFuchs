package de.roterfuchs.wahlkampf.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Ausgewählt: Haken, rote Schrift, roter Rahmen. Nicht ausgewählt: ruhige Fläche ohne Rahmen.
 * Der Haken ist da, damit die Auswahl nicht nur an der Farbe hängt.
 */
@Composable
fun Chip(text: String, an: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    ChipFlaeche(an, onClick, modifier) {
        if (an) {
            Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun ChipFlaeche(an: Boolean, onClick: () -> Unit, modifier: Modifier, inhalt: @Composable () -> Unit) {
    val f = Wahlkampf.farben
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (an) f.flaeche else f.fuellung,
        contentColor = if (an) f.rot else f.text,
        border = if (an) BorderStroke(1.dp, f.rot) else null,
        modifier = modifier.heightIn(min = 40.dp).semantics { selected = an },
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) { inhalt() }
    }
}

/**
 * Filter mit mehreren Werten. Ein Tipp öffnet die Liste, man sieht also vorher, was es gibt,
 * statt sich durchzutippen. null heißt „alle“.
 */
@Composable
fun <T> AuswahlChip(
    titel: String,
    alle: String,
    werte: List<T>,
    gewaehlt: T?,
    text: (T) -> String,
    waehlen: (T?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var offen by remember { mutableStateOf(false) }
    Box(modifier) {
        ChipFlaeche(gewaehlt != null, { offen = true }, Modifier) {
            Text(gewaehlt?.let(text) ?: titel, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        DropdownMenu(offen, { offen = false }, containerColor = Wahlkampf.farben.flaeche) {
            MenuEintrag(alle, gewaehlt == null) { waehlen(null); offen = false }
            werte.forEach { w -> MenuEintrag(text(w), w == gewaehlt) { waehlen(w); offen = false } }
        }
    }
}

@Composable
private fun MenuEintrag(text: String, an: Boolean, onClick: () -> Unit) {
    val f = Wahlkampf.farben
    DropdownMenuItem(
        text = { Text(text, style = MaterialTheme.typography.bodyLarge, color = f.text) },
        onClick = onClick,
        trailingIcon = { if (an) Icon(Icons.Outlined.Check, contentDescription = "gewählt", tint = f.rot) },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> ChipAuswahl(
    werte: List<T>,
    gewaehlt: Set<T>,
    text: (T) -> String,
    onClick: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        werte.forEach { w -> Chip(text(w), w in gewaehlt, { onClick(w) }) }
    }
}
