package de.roterfuchs.wahlkampf.design

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** Abschnitt wie bei iOS "inset grouped": abgerundete Fläche, Zeilen mit Trennlinie */
@Composable
fun Gruppe(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Wahlkampf.farben.flaeche),
        content = content,
    )
}

@Composable
fun Trenner() {
    HorizontalDivider(color = Wahlkampf.farben.linie, thickness = 0.5.dp)
}

@Composable
fun Abschnitt(titel: String, modifier: Modifier = Modifier) {
    Text(
        titel.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = Wahlkampf.farben.text2,
        modifier = modifier.padding(start = 4.dp, top = 20.dp, bottom = 8.dp),
    )
}

@Composable
fun SymbolKachel(symbol: ImageVector, hintergrund: Color, farbe: Color, groesse: Int = 40) {
    Box(
        Modifier
            .size(groesse.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(hintergrund),
        contentAlignment = Alignment.Center,
    ) {
        Icon(symbol, contentDescription = null, tint = farbe, modifier = Modifier.size((groesse * 0.55f).dp))
    }
}

@Composable
fun Zeile(
    titel: String,
    modifier: Modifier = Modifier,
    untertitel: String? = null,
    symbol: ImageVector? = null,
    symbolRot: Boolean = false,
    pfeil: Boolean = true,
    onClick: (() -> Unit)? = null,
    rechts: @Composable (() -> Unit)? = null,
) {
    val f = Wahlkampf.farben
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (symbol != null) {
            if (symbolRot) {
                SymbolKachel(symbol, f.rotHell, f.rot)
            } else {
                SymbolKachel(symbol, if (f.dunkel) Color.Black else f.hintergrund, f.text)
            }
            Spacer(Modifier.width(14.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.Center) {
            Text(titel, style = MaterialTheme.typography.titleMedium, color = f.text)
            if (untertitel != null) {
                Text(
                    untertitel,
                    style = MaterialTheme.typography.bodySmall,
                    color = f.text2,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (rechts != null) {
            Spacer(Modifier.width(8.dp))
            rechts()
        } else if (pfeil && onClick != null) {
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = f.text2)
        }
    }
}
