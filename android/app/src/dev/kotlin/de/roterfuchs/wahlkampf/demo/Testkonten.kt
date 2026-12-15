package de.roterfuchs.wahlkampf.demo

/** Gliederungen wie in backend/src/main/resources/db/demo, damit beide Demos zusammenpassen */
data class DemoGliederung(val id: String, val name: String, val typ: String, val oben: String?)

val gliederungen = listOf(
    DemoGliederung(BUND, "Bundesebene", "BUND", null),
    DemoGliederung(LV, "LV Berlin", "LV", BUND),
    DemoGliederung(KV, "Kreis Lichtenberg", "KV", LV),
    DemoGliederung(OV, "Abt. Friedrichsfelde/Rummelsburg", "OV", KV),
    DemoGliederung(KARLSHORST, "Abt. Karlshorst", "OV", KV),
)

const val BUND = "00000000-0000-0000-0000-000000000001"
const val LV = "00000000-0000-0000-0000-000000000011"
const val KV = "00000000-0000-0000-0000-000000000111"
const val OV = "00000000-0000-0000-0000-000000001111"
const val KARLSHORST = "00000000-0000-0000-0000-000000001112"

fun gliederung(id: String) = gliederungen.first { it.id == id }

/** die Gliederung und alles darunter */
fun unterbau(id: String): Set<String> {
    val ergebnis = mutableSetOf(id)
    var neu = setOf(id)
    while (neu.isNotEmpty()) {
        neu = gliederungen.filter { it.oben in neu }.map { it.id }.toSet() - ergebnis
        ergebnis += neu
    }
    return ergebnis
}

data class Testkonto(
    val kennung: String,
    val id: String,
    val name: String,
    /** Gliederung zu Rolle, die erste ist die Startgliederung */
    val rollen: List<Pair<String, String>>,
    val text: String,
) {
    fun hat(vararg r: String) = rollen.any { it.second in r }
    fun hatIn(gliederungId: String, vararg r: String): Boolean {
        // Rollen gelten auch für alles darunter
        return rollen.any { (g, rolle) -> rolle in r && gliederungId in unterbau(g) }
    }
}

/** Für jede Rolle ein Konto. Gäste haben keins, die gehen über „Ohne Konto mitmachen“. */
val testkonten = listOf(
    Testkonto(
        "tom", "1a2b3c4d-5e6f-4a7b-8c9d-0e1f2a3b4c05", "Tom Becker",
        listOf(OV to "UNTERSTUETZER"),
        "Unterstützer ohne Parteibuch",
    ),
    Testkonto(
        "mehmet", "7c3e2f10-1b8d-4c55-8f0e-5d2a9b7c4e02", "Mehmet Yılmaz",
        listOf(OV to "MITGLIED"),
        "Mitglied in Friedrichsfelde/Rummelsburg",
    ),
    Testkonto(
        "helga", "2b1d6a1e-6f0e-4d7a-9a51-0c6f3c1f9a01", "Helga Meier",
        listOf(OV to "MITGLIED", KV to "KOORDINATION", LV to "MITGLIED"),
        "Koordination im Kreis Lichtenberg",
    ),
    Testkonto(
        "jana", "4f9a8b21-3c6d-4e70-b1a2-6e5f4d3c2b03", "Jana Krüger",
        listOf(LV to "KAMPAGNENLEITUNG"),
        "Kampagnenleitung Landesverband",
    ),
    Testkonto(
        "lea", "9e8d7c65-4b3a-4219-8f7e-1a2b3c4d5e04", "Lea Schulz",
        listOf(KARLSHORST to "MITGLIED", KV to "KANDIDIERENDE"),
        "Kandidiert im Wahlkreis Lichtenberg",
    ),
    Testkonto(
        "sven", "5d4c3b2a-1f0e-4d9c-8b7a-6e5d4c3b2a06", "Sven Wolff",
        listOf(KV to "GEBIETSVERWALTUNG"),
        "Gebietsverwaltung im Kreis, die Rolle hat im Backend noch keine Rechte",
    ),
    Testkonto(
        "kai", "8a7b6c5d-4e3f-4a2b-9c1d-0e9f8a7b6c07", "Kai Lorenz",
        listOf(BUND to "ADMINISTRATION"),
        "Administration, die Rolle hat im Backend noch keine Rechte",
    ),
)

fun testkonto(kennung: String) = testkonten.firstOrNull { it.kennung == kennung }
