package de.roterfuchs.wahlkampf

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import de.roterfuchs.wahlkampf.data.Aktion

fun inKalender(context: Context, a: Aktion) {
    val intent = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
        .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, a.beginn.toEpochMilli())
        .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, a.ende.toEpochMilli())
        .putExtra(CalendarContract.Events.TITLE, a.titel)
        .putExtra(CalendarContract.Events.EVENT_LOCATION, a.ortText ?: a.treffpunkt)
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // Ohne Kalender-App passiert nichts.
    }
}
