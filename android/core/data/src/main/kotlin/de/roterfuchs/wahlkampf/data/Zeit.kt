package de.roterfuchs.wahlkampf.data

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

object InstantSerializer : KSerializer<Instant> {
    override val descriptor = PrimitiveSerialDescriptor("Instant", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: Instant) = encoder.encodeString(value.toString())
    override fun deserialize(decoder: Decoder): Instant = Instant.parse(decoder.decodeString())
}

val berlin: ZoneId = ZoneId.of("Europe/Berlin")
private val uhr = DateTimeFormatter.ofPattern("H:mm")
private val datum = DateTimeFormatter.ofPattern("d.M.")

fun uhrzeit(i: Instant): String {
    val z = i.atZone(berlin)
    return if (z.minute == 0) z.hour.toString() else uhr.format(z)
}

/** "10–14 Uhr" oder "10:30–12 Uhr" */
fun zeitraum(von: Instant, bis: Instant) = "${uhrzeit(von)}–${uhrzeit(bis)} Uhr"

/** "Sa, 19.12." */
fun tagKurz(i: Instant): String {
    val z = i.atZone(berlin)
    val tag = z.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.GERMAN).removeSuffix(".")
    return "$tag, ${datum.format(z)}"
}

/** "Samstag, 19. Dezember" */
fun tagLang(i: Instant): String = DateTimeFormatter.ofPattern("EEEE, d. MMMM", Locale.GERMAN).format(i.atZone(berlin))

fun wochentag(i: Instant): String = i.atZone(berlin).dayOfWeek.getDisplayName(TextStyle.FULL, Locale.GERMAN)
