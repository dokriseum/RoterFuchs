package de.roterfuchs.wahlkampf

import android.app.Application
import de.roterfuchs.wahlkampf.data.AktionenRepository
import de.roterfuchs.wahlkampf.data.Anmeldung
import de.roterfuchs.wahlkampf.data.Api
import de.roterfuchs.wahlkampf.data.KontoRepository
import de.roterfuchs.wahlkampf.data.Sitzung

class WahlkampfApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

class AppContainer(app: Application) {
    val sitzung = Sitzung(app)
    val api = Api(sitzung)
    val anmeldung = Anmeldung(sitzung)
    val konto = KontoRepository(api)
    val aktionen = AktionenRepository(api)
}
