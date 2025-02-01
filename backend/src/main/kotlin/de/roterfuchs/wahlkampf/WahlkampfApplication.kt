package de.roterfuchs.wahlkampf

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication
import org.springframework.scheduling.annotation.EnableScheduling

@SpringBootApplication
@EnableScheduling
class WahlkampfApplication

fun main(args: Array<String>) {
    runApplication<WahlkampfApplication>(*args)
}
