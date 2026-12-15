package de.roterfuchs.wahlkampf.design

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/** Leere Liste: sagen, warum sie leer ist, und den nächsten Schritt anbieten */
@Composable
fun LeerZustand(
    symbol: ImageVector,
    titel: String,
    text: String,
    modifier: Modifier = Modifier,
    knopf: String? = null,
    onKnopf: () -> Unit = {},
) {
    val f = Wahlkampf.farben
    Column(
        modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        SymbolKachel(symbol, f.text2, groesse = 56)
        Spacer(Modifier.height(16.dp))
        Text(titel, style = MaterialTheme.typography.titleMedium, color = f.text)
        Spacer(Modifier.height(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = f.text2, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (knopf != null) {
            Spacer(Modifier.height(20.dp))
            KleinKnopf(knopf, onKnopf, haupt = true)
        }
    }
}

/** Fehler: was schiefging, was man tun kann, und ein Knopf dafür */
@Composable
fun FehlerHinweis(text: String, nochmal: (() -> Unit)?, modifier: Modifier = Modifier) {
    Hinweis(text, HinweisArt.WARNUNG, modifier, knopf = nochmal?.let { "Nochmal laden" }, onKnopf = nochmal ?: {})
}

