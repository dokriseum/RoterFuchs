package de.roterfuchs.wahlkampf.design

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// 56dp hoch, damit man sie auch mit Handschuhen trifft (BF-03)
@Composable
fun HauptKnopf(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, aktiv: Boolean = true) {
    val f = Wahlkampf.farben
    Button(
        onClick = onClick,
        enabled = aktiv,
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = f.rot,
            contentColor = Color.White,
            disabledContainerColor = f.rot.copy(alpha = 0.4f),
            disabledContentColor = Color.White.copy(alpha = 0.7f),
        ),
        modifier = modifier.fillMaxWidth().height(56.dp),
    ) {
        Text(text, style = androidx.compose.material3.MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun RahmenKnopf(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, rot: Boolean = false) {
    val f = Wahlkampf.farben
    OutlinedButton(
        onClick = onClick,
        shape = CircleShape,
        border = BorderStroke(1.dp, f.linie),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = if (rot) f.rot else f.text),
        modifier = modifier.fillMaxWidth().height(56.dp),
    ) {
        Text(text, style = androidx.compose.material3.MaterialTheme.typography.labelLarge)
    }
}

/**
 * Dritte Ebene: nur Schrift, grau. [betont] für die bestätigende Wahl im Dialog,
 * [rot] nur, wenn etwas weggeht (abmelden, löschen).
 */
@Composable
fun TextKnopf(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, rot: Boolean = false, betont: Boolean = false) {
    val f = Wahlkampf.farben
    TextButton(onClick = onClick, modifier = modifier.height(48.dp)) {
        Text(
            text,
            color = when {
                rot -> f.rot
                betont -> f.text
                else -> f.text2
            },
            style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
        )
    }
}

/**
 * Knopf in Listenzeilen und Karten. Höchstens einer pro Zeile mit [haupt]:
 * dann roter Rahmen und rote Schrift, sonst grauer Rahmen.
 */
@Composable
fun KleinKnopf(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, haupt: Boolean = false, aktiv: Boolean = true) {
    val f = Wahlkampf.farben
    OutlinedButton(
        onClick = onClick,
        enabled = aktiv,
        shape = CircleShape,
        border = BorderStroke(1.dp, if (haupt && aktiv) f.rot else f.linie),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = if (haupt) f.rot else f.text, disabledContentColor = f.text2),
        contentPadding = PaddingValues(horizontal = 16.dp),
        modifier = modifier.height(40.dp),
    ) {
        Text(text, style = androidx.compose.material3.MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp, lineHeight = 20.sp))
    }
}

/** ein Schalter für die ganze App */
@Composable
fun Schalter(an: Boolean, aendern: (Boolean) -> Unit, modifier: Modifier = Modifier, aktiv: Boolean = true) {
    val f = Wahlkampf.farben
    Switch(
        an,
        aendern,
        modifier = modifier,
        enabled = aktiv,
        colors = SwitchDefaults.colors(
            checkedTrackColor = f.gruen,
            checkedThumbColor = Color.White,
            uncheckedTrackColor = f.linie,
            uncheckedThumbColor = f.flaeche,
            uncheckedBorderColor = f.linie,
        ),
    )
}
