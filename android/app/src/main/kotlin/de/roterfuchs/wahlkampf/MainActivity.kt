package de.roterfuchs.wahlkampf

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import de.roterfuchs.wahlkampf.design.WahlkampfTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WahlkampfTheme {
                WahlkampfApp((application as WahlkampfApplication).container)
            }
        }
    }
}
