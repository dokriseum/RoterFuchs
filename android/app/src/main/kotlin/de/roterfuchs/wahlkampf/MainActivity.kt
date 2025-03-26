package de.roterfuchs.wahlkampf

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import de.roterfuchs.wahlkampf.data.Darstellung
import de.roterfuchs.wahlkampf.design.WahlkampfTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as WahlkampfApplication).container
        setContent {
            val d by container.darstellung.wert.collectAsState()
            val dunkel = when (d) {
                Darstellung.SYSTEM -> isSystemInDarkTheme()
                Darstellung.HELL -> false
                Darstellung.DUNKEL -> true
            }
            // sonst bleiben die Symbole in der Statusleiste beim System-Stil
            DisposableEffect(dunkel) {
                val stil = if (dunkel) SystemBarStyle.dark(Color.TRANSPARENT) else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(stil, stil)
                onDispose { }
            }
            WahlkampfTheme(dunkel) {
                WahlkampfApp(container)
            }
        }
    }
}
