package de.roterfuchs.wahlkampf.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

enum class HinweisArt { INFO, OK, WARNUNG }

@Composable
fun Hinweis(
    text: String,
    art: HinweisArt = HinweisArt.INFO,
    modifier: Modifier = Modifier,
    symbol: ImageVector? = null,
    knopf: String? = null,
    onKnopf: () -> Unit = {},
) {
    val f = Wahlkampf.farben
    val (hg, vg, sym) = when (art) {
        HinweisArt.INFO -> Triple(f.linie, f.blau, Icons.Outlined.Info)
        HinweisArt.OK -> Triple(f.linie, f.gruen, Icons.Outlined.Shield)
        HinweisArt.WARNUNG -> Triple(f.gelb.copy(alpha = 0.6f), f.gelb, Icons.Outlined.WarningAmber)
    }
    // Farbe nur am Symbol, bei Warnungen auch am Rahmen
    val form = RoundedCornerShape(Ecken.mittel)
    Row(
        modifier
            .fillMaxWidth()
            .clip(form)
            .background(f.flaeche)
            .border(1.dp, hg, form)
            .padding(16.dp),
    ) {
        Icon(symbol ?: sym, contentDescription = null, tint = vg, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(text, style = MaterialTheme.typography.bodyMedium, color = f.text)
            if (knopf != null) {
                Spacer(Modifier.height(12.dp))
                KleinKnopf(knopf, onKnopf)
            }
        }
    }
}
