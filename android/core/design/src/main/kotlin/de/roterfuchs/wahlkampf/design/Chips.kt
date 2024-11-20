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
    // ausgewählt: invertiert (dunkel -> weiß, hell -> schwarz), wie im Prototyp
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (an) f.text else f.flaeche,
        contentColor = if (an) f.hintergrund else f.text,
        border = if (an) null else BorderStroke(1.dp, f.linie),
        modifier = modifier.heightIn(min = 40.dp),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp))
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
