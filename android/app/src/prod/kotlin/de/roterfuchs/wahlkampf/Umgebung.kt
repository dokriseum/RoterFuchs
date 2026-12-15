package de.roterfuchs.wahlkampf

import android.app.Application
import de.roterfuchs.wahlkampf.data.Sitzung

/** prod: keine Demo. Das Paket de.roterfuchs.wahlkampf.demo gibt es in dieser Variante nicht. */
object Umgebung {
    @Suppress("UNUSED_PARAMETER")
    fun demo(app: Application, sitzung: Sitzung): Demo? = null
}
