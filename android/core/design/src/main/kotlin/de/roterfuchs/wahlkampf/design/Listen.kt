package de.roterfuchs.wahlkampf.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
            .clip(RoundedCornerShape(Ecken.gross))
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
        modifier = modifier.padding(start = 4.dp, top = 24.dp, bottom = 8.dp),
    )
}

/** Symbol mit feinem Rahmen. Farbe nur am Symbol, die Fläche bleibt ruhig. */
@Composable
fun SymbolKachel(symbol: ImageVector, farbe: Color, groesse: Int = 40) {
    Box(
        Modifier
            .size(groesse.dp)
            .border(1.dp, Wahlkampf.farben.linie, RoundedCornerShape(Ecken.klein)),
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
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (symbol != null) {
            SymbolKachel(symbol, if (symbolRot) f.rot else f.text)
            Spacer(Modifier.width(16.dp))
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

/** kleines Schild wie „öffentlich“: nur Rahmen und Schrift, keine Fläche */
@Composable
fun Etikett(text: String, farbe: Color = Wahlkampf.farben.text2, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.labelSmall,
        color = farbe,
        modifier = modifier.border(1.dp, farbe.copy(alpha = 0.5f), RoundedCornerShape(Ecken.klein)).padding(horizontal = 8.dp, vertical = 2.dp),
    )
}
