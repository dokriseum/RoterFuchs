package de.roterfuchs.wahlkampf.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun Chip(text: String, an: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val f = Wahlkampf.farben
    // ausgewählt: roter Rahmen und rote Schrift, sonst grau umrandet
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = f.flaeche,
        contentColor = if (an) f.rot else f.text,
        border = BorderStroke(if (an) 1.5.dp else 1.dp, if (an) f.rot else f.linie),
        modifier = modifier.heightIn(min = 36.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp))
    }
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
