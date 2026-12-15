package de.roterfuchs.wahlkampf

import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException

/** 400 mit Grund, damit die App sagen kann, was nicht passt */
fun ungueltig(grund: String): Nothing = throw ResponseStatusException(HttpStatus.BAD_REQUEST, grund)

fun String?.laengerAls(max: Int) = (this?.length ?: 0) > max
