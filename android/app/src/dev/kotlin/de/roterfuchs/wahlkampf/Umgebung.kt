package de.roterfuchs.wahlkampf

import android.app.Application
import de.roterfuchs.wahlkampf.data.Sitzung
import de.roterfuchs.wahlkampf.demo.OfflineDemo

/** dev: Offline-Demo mit Testkonten, siehe [OfflineDemo] */
object Umgebung {
    fun demo(app: Application, sitzung: Sitzung): Demo? = OfflineDemo(app, sitzung)
}
