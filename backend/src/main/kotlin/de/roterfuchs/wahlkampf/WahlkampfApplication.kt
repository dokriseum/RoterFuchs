package de.roterfuchs.wahlkampf

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class WahlkampfApplication

fun main(args: Array<String>) {
    runApplication<WahlkampfApplication>(*args)
}
