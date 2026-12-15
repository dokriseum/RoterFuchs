package de.roterfuchs.wahlkampf

import android.app.Application
import de.roterfuchs.wahlkampf.data.Abgleich
import de.roterfuchs.wahlkampf.data.AbgleichQuelle
import de.roterfuchs.wahlkampf.data.AktionenRepository
import de.roterfuchs.wahlkampf.data.AnliegenRepository
import de.roterfuchs.wahlkampf.data.Anmeldung
import de.roterfuchs.wahlkampf.data.Api
import de.roterfuchs.wahlkampf.data.DarstellungSpeicher
import de.roterfuchs.wahlkampf.data.HaustuerRepository
import de.roterfuchs.wahlkampf.data.KontakteRepository
import de.roterfuchs.wahlkampf.data.KontoRepository
import de.roterfuchs.wahlkampf.data.MaterialRepository
import de.roterfuchs.wahlkampf.data.NachrichtenQuelle
import de.roterfuchs.wahlkampf.data.NachrichtenRepository
import de.roterfuchs.wahlkampf.data.OrteRepository
import de.roterfuchs.wahlkampf.data.PlakatRepository
import de.roterfuchs.wahlkampf.data.Sitzung
import de.roterfuchs.wahlkampf.data.VisitenkartenSpeicher
import de.roterfuchs.wahlkampf.data.lokal.WahlkampfDb

class WahlkampfApplication : Application(), AbgleichQuelle, NachrichtenQuelle {

    lateinit var container: AppContainer
        private set

    override val abgleich get() = container.abgleich
    override val nachrichten get() = container.nachrichten
    override val angemeldet get() = container.sitzung.angemeldet.value

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        NachrichtenRepository.einrichten(this)
    }
}

class AppContainer(app: Application) {
    val sitzung = Sitzung(app)
    val demo = Umgebung.demo(app, sitzung)
    val api = Api(sitzung, listOfNotNull(demo?.abfangen))
    val anmeldung = Anmeldung(sitzung)
    val db = WahlkampfDb.oeffnen(app)
    val abgleich = Abgleich(app, db)
    val konto = KontoRepository(api)
    val aktionen = AktionenRepository(api, db, abgleich)
    val plakate = PlakatRepository(api, abgleich)
    val nachrichten = NachrichtenRepository(api)
    val haustuer = HaustuerRepository(api, abgleich)
    val material = MaterialRepository(api)
    val anliegen = AnliegenRepository(api, abgleich)
    val visitenkarte = VisitenkartenSpeicher(app)
    val kontakte = KontakteRepository(api, db)
    val darstellung = DarstellungSpeicher(app)
    val orte = OrteRepository(api)
}
