package de.roterfuchs.wahlkampf

import androidx.compose.runtime.Composable
import okhttp3.Interceptor

/**
 * Offline-Demo ohne Server. Umgesetzt ist das nur in src/dev, in prod gibt
 * Umgebung.demo() null zurück und keine der Demo-Klassen landet in der APK.
 */
interface Demo {
    /** beantwortet die API-Aufrufe aus dem Speicher statt vom Server */
    val abfangen: Interceptor

    /** Knopf und Kontowahl auf der Anmeldeseite */
    @Composable
    fun Anmeldebereich(ohneKonto: () -> Unit)
}
