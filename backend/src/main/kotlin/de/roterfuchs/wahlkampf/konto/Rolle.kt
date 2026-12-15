package de.roterfuchs.wahlkampf.konto

enum class Rolle {
    GAST,
    UNTERSTUETZER,
    MITGLIED,
    KOORDINATION,
    KAMPAGNENLEITUNG,
    GEBIETSVERWALTUNG,
    ADMINISTRATION,
    KANDIDIERENDE,
    ;

    companion object {
        /** machen bei Aktionen mit, auch ohne Parteibuch */
        val AKTIVE = arrayOf(UNTERSTUETZER, MITGLIED, KOORDINATION, KAMPAGNENLEITUNG, KANDIDIERENDE)

        /** sehen interne Termine und starten Spontanaktionen */
        val MITGLIEDER = arrayOf(MITGLIED, KOORDINATION, KAMPAGNENLEITUNG)

        val LEITUNG = arrayOf(KOORDINATION, KAMPAGNENLEITUNG)

        /** Stimmbezirke und Wahlkreise gelten für alle, die darf nicht jede Abteilung überschreiben */
        val GEBIETE = arrayOf(GEBIETSVERWALTUNG, ADMINISTRATION)
    }
}
