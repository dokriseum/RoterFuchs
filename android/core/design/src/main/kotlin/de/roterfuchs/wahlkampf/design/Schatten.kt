package de.roterfuchs.wahlkampf.design

import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Weicher Schatten für alles, was über der Karte oder dem Inhalt schwebt.
 * Ohne ihn verschwinden Knöpfe im bunten Kartenbild. Bewusst schwach.
 * Im Dunkeln sieht man Schatten kaum, dort kommt eine feine Kante dazu.
 */
@Composable
fun Modifier.schwebend(form: Shape): Modifier {
    val f = Wahlkampf.farben
    val farbe = if (f.dunkel) Color.Black else Color(0xFF3A3A4A)
    val mitSchatten = shadow(10.dp, form, clip = false, ambientColor = farbe.copy(alpha = 0.2f), spotColor = farbe.copy(alpha = 0.25f))
    return if (f.dunkel) mitSchatten.border(1.dp, f.linie, form) else mitSchatten
}
